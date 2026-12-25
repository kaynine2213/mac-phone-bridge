#!/bin/bash
# Builds Pocket on this Mac and installs it, with nothing going through GitHub.
#
#   scripts/pocket.sh check    what is still missing on this Mac (changes nothing)
#   scripts/pocket.sh mac      build, replace /Applications/Pocket.app, open it
#   scripts/pocket.sh phone    build, sign, install on the phone over adb (USB or wireless), open it
#   scripts/pocket.sh all      both
#   scripts/pocket.sh test     the tests of both apps
#
# The phone app must always be signed with the same key or Android refuses the update. The key is
# ~/.pocket/pocket.p12 (never in the repository). It comes from pocket-signing-key.txt:
#   mkdir -p ~/.pocket && base64 -D -i ~/Downloads/pocket-signing-key.txt -o ~/.pocket/pocket.p12 && chmod 600 ~/.pocket/pocket.p12
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
key="${POCKET_KEY:-$HOME/.pocket/pocket.p12}"
out="$root/build/pocket"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
app=/Applications/Pocket.app
package=io.github.kaynine.pocket
# Minutes since December 2025: always larger than the last build, and than CI's early 1000x ones.
number=$(( ($(date +%s) - 1766000000) / 60 ))

say() { printf '\033[1m%s\033[0m\n' "$*"; }
stop() { printf '\033[31m%s\033[0m\n' "$*" >&2; exit 1; }

java_home() {
  local c
  for c in "${JAVA_HOME:-}" "$(/usr/libexec/java_home -v 21 2>/dev/null || true)" /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
    "/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
    if [ -n "$c" ] && [ -x "$c/bin/java" ]; then printf '%s' "$c"; return; fi
  done
  return 1
}

find_adb() {
  local c
  for c in "$sdk/platform-tools/adb" "$(command -v adb || true)"; do
    if [ -n "$c" ] && [ -x "$c" ]; then printf '%s' "$c"; return; fi
  done
  return 1
}

# The Apple Development certificate Xcode makes for a free Apple account, if there is one. With it
# macOS keeps the Accessibility permission between builds; an ad-hoc build loses it every time.
identity() { security find-identity -v -p codesigning 2>/dev/null | sed -n 's/.*"\(Apple Development: [^"]*\)".*/\1/p' | head -1; }

check() {
  local bad=0
  ok() { printf '  ok    %s\n' "$1"; }
  no() { printf '  FIX   %s\n        %s\n' "$1" "$2"; bad=1; }
  if xcodebuild -version >/dev/null 2>&1; then ok "$(xcodebuild -version | head -1) (26 or later is needed)"
  else no "Xcode isn't selected" "sudo xcode-select -s /Applications/Xcode.app/Contents/Developer"; fi
  command -v xcodegen >/dev/null && ok xcodegen || no "xcodegen is missing" "brew install xcodegen"
  [ -n "$(identity)" ] && ok "signs as $(identity)" ||
    no "no Apple Development certificate (optional, but without it Accessibility is lost at every update)" "Xcode > Settings > Accounts: add your Apple account, then Manage Certificates > + > Apple Development"
  java_home >/dev/null && ok "Java at $(java_home)" || no "Java 21 is missing" "brew install openjdk@21"
  [ -d "$sdk/platforms/android-37.1" ] && ok "Android SDK at $sdk" ||
    no "Android platform 37.1 is missing in $sdk" "brew install --cask android-commandlinetools, then sdkmanager --sdk_root=\"$sdk\" 'platform-tools' 'platforms;android-37.1' 'build-tools;37.0.0' and --licenses"
  find_adb >/dev/null && ok "adb at $(find_adb)" || no "adb is missing" "comes with the SDK's platform-tools"
  [ -f "$key" ] && ok "signing key at $key" || no "no signing key at $key" "see the top of this script"
  if a=$(find_adb) && [ "$("$a" get-state 2>/dev/null || true)" = device ]; then ok "phone connected: $("$a" shell getprop ro.product.model | tr -d '\r')"
  else no "no phone connected" "USB cable, Developer options > USB debugging, tap Allow on the phone. Samsung: Auto Blocker must be off"; fi
  return $bad
}

mac() {
  command -v xcodegen >/dev/null || stop "brew install xcodegen first"
  say "Building Pocket for Mac..."
  mkdir -p "$out"
  xcodegen --quiet --spec "$root/mac/project.yml" --project "$root/mac"
  local locked="$root/mac/AndroidMirroring.xcodeproj/project.xcworkspace/xcshareddata/swiftpm"
  mkdir -p "$locked"; cp "$root/mac/Packages/AMKit/Package.resolved" "$locked/"
  xcodebuild -project "$root/mac/AndroidMirroring.xcodeproj" -scheme AndroidMirroring -configuration Release \
    -derivedDataPath "$out/dd" -destination 'generic/platform=macOS' ARCHS=arm64 ONLY_ACTIVE_ARCH=NO \
    -disableAutomaticPackageResolution CURRENT_PROJECT_VERSION=$number MARKETING_VERSION=0.2 CODE_SIGN_IDENTITY=- \
    build > "$out/mac.log" 2>&1 || { grep -E "error:" "$out/mac.log" | sort -u | head -20; stop "The Mac build failed. Full log: $out/mac.log"; }
  local built="$out/dd/Build/Products/Release/Pocket.app" who
  who=$(identity)
  if [ -n "$who" ]; then
    codesign --force --options runtime --entitlements "$root/mac/Config/AndroidMirroring.entitlements" --sign "$who" "$built"
  else
    say "Signed ad hoc: macOS will forget Accessibility for Pocket. scripts/pocket.sh check says how to fix that."
  fi
  codesign --verify --deep --strict "$built"
  # Quit the running copy and wait, so its goodbye reaches the phone.
  osascript -e 'if application id "io.github.kaynine.pocket.mac" is running then tell application id "io.github.kaynine.pocket.mac" to quit' >/dev/null 2>&1 || true
  for _ in $(seq 25); do pgrep -xq Pocket || break; sleep 0.2; done
  rm -rf "$app.new"; ditto "$built" "$app.new"; rm -rf "$app"; mv "$app.new" "$app"
  open "$app"
  say "Pocket for Mac is installed and open (build $number)."
}

phone() {
  local jh adb bt apk
  jh=$(java_home) || stop "Java 21 is missing: brew install openjdk@21"
  adb=$(find_adb) || stop "adb is missing (Android SDK platform-tools)"
  [ -f "$key" ] || stop "No signing key at $key. The top of this script says how to put it there."
  [ "$("$adb" get-state 2>/dev/null || true)" = device ] || stop "No phone. Plug it in, turn on USB debugging and tap Allow."
  say "Building Pocket for the phone..."
  mkdir -p "$out"
  (cd "$root/android" && JAVA_HOME="$jh" ANDROID_HOME="$sdk" ./gradlew :app:assembleOssRelease -PpocketBuild=$number --console=plain) \
    > "$out/phone.log" 2>&1 || { grep -E "^e: |error:|What went wrong" -A2 "$out/phone.log" | head -30; stop "The phone build failed. Full log: $out/phone.log"; }
  bt=$(ls -d "$sdk"/build-tools/* | sort -V | tail -1)
  apk="$out/Pocket.apk"
  "$bt/zipalign" -P 16 -f 4 "$root/android/app/build/outputs/apk/oss/release/app-oss-release-unsigned.apk" "$out/aligned.apk"
  JAVA_HOME="$jh" "$bt/apksigner" sign --ks "$key" --ks-key-alias pocket --ks-pass pass:pocket-build --out "$apk" "$out/aligned.apk"
  if ! "$adb" install -r "$apk" > "$out/install.log" 2>&1; then
    cat "$out/install.log"
    if grep -q UPDATE_INCOMPATIBLE "$out/install.log"; then
      stop "The Pocket on the phone has a different key. Use the key it was signed with; uninstalling it instead loses its settings and pairing."
    fi
    stop "The phone refused the install. On Samsung, turn off Settings > Security and privacy > Auto Blocker."
  fi
  "$adb" shell am start -n $package/io.github.anmirror.phone.MainActivity >/dev/null
  say "Pocket is installed on the phone and open (build $number)."
}

tests() {
  (cd "$root/android" && JAVA_HOME="$(java_home)" ANDROID_HOME="$sdk" ./gradlew test lint)
  swift test --force-resolved-versions --package-path "$root/mac/Packages/AMKit"
}

case "${1:-}" in
  check) check ;;
  mac) mac ;;
  phone) phone ;;
  all) mac; phone ;;
  test) tests ;;
  *) sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
