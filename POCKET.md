# Pocket

A personal Android and Mac companion app, built on
[Mac Phone Bridge](https://github.com/venkataPhanindraVutla/mac-phone-bridge) (Apache License 2.0; see
LICENSE and NOTICE). Pocket is not affiliated with that project.

Changes from upstream so far (branch `pocket`):

- Android: new name, icon, colours and application ID (`io.github.kaynine.pocket`), so it installs beside Mac Phone Bridge.
- Android: the Mac controls screen (`controls/`), its Home button and its Quick Settings tile.
- CI: `.github/workflows/pocket.yml` builds and signs the APK. It needs the `POCKET_KEYSTORE` secret.

The Mac app is still upstream's.
