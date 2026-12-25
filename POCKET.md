# Pocket

A personal Android and Mac companion app, built on
[Mac Phone Bridge](https://github.com/venkataPhanindraVutla/mac-phone-bridge) (Apache License 2.0; see
LICENSE and NOTICE). Pocket is not affiliated with that project.

Changes from upstream so far (branch `pocket`):

- Android: new name, icon, colours and application ID (`io.github.kaynine.pocket`), so it installs beside Mac Phone Bridge.
- Android: the Mac controls screen (`controls/`), its Home button and its Quick Settings tile.
- Android: tabs, a new home screen and grouped settings; `scripts/pocket-shots.sh` photographs them.
- Mac: the name, icon, a menu bar panel (`mac/App/PocketPanel.swift`), a sidebar window and its own bundle ID.
- Mac: secrets in `DeviceVault` (sealed files) in place of the login keychain.
- `scripts/pocket.sh` builds and installs both apps from this Mac. `CLAUDE.md` is the handover and the plan.
- `.github/workflows/pocket*.yml` can build both apps on GitHub instead; they run on a push to `pocket`.
