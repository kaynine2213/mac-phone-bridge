#!/bin/bash
# Installs the debug build on the running emulator and photographs its sample screens into shots/.
set -eu
pkg=io.github.kaynine.pocket
mkdir -p shots
adb install -r android/app/build/outputs/apk/oss/debug/app-oss-debug.apk
size=$(adb shell wm size | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1)
w=${size% *}; h=${size#* }
shot() { sleep 2; adb exec-out screencap -p > "shots/$1.png"; }
open() { adb shell am force-stop $pkg; adb shell am start -W -n $pkg/io.github.anmirror.phone.preview.PreviewActivity "$@"; sleep 3; }
tab() { adb shell input tap $((w * (2 * $1 + 1) / 6)) $((h - 160)); }
for mode in light dark; do
  adb shell cmd uimode night "$([ $mode = dark ] && echo yes || echo no)"
  open
  shot home-$mode
  tab 1; shot controls-$mode
  tab 2; shot settings-$mode
done
adb shell cmd uimode night no
open --ez update true; shot home-update
open --ez offline true; shot home-offline
tab 1; sleep 1; adb shell input tap $((w * 90 / 100)) $((h * 10 / 100)); shot edit
