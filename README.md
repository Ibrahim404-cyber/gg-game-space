# GG Game Space — recreation

A faithful recreation of **GG Game Space** v2.1.9 (`com.zjx.gamebox`), a
gamepad / keyboard-mouse keymapping overlay for Android (the app formerly
branded **GG Mouse Pro**). Built from a full static analysis of the original APK.

- [`ANALYSIS.md`](ANALYSIS.md) — the reverse-engineering report (colors, layouts, screens, backend, crack wrapper).
- [`website/`](website) — responsive web clone (plain HTML/CSS/vanilla JS).
- [`android/`](android) — clean Kotlin + Jetpack Compose recreation, same package/theme/UI.
- [`.github/workflows/build.yml`](.github/workflows/build.yml) — CI that builds & signs the release APK.

## Website

Open `website/index.html`. It reproduces the app shell: the 4-tab bottom bar
(Games / Account / Lottery / More), the game grid + warning pills + Start Game,
the account system (login / daily check-in / points / VIP / tasks / mall),
a lottery wheel, the slide-in plugin drawer, and the orange + dark-brown theme.

## Android build

```bash
cd android
./gradlew :app:assembleRelease
```

### Signing (release)

The release APK is signed with the operator's keystore, decoded at build time
from GitHub repo secrets (never committed):

- `KEYSTORE_BASE64` — base64 of the JKS
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS` (`ibr4him`)
- `KEY_PASSWORD`

When secrets are unset the build falls back to debug signing (local/PR builds).

Add those four secrets to the GitHub repo, then push a tag (`v2.1.9`) to trigger
build + release attach.

## What is / isn't reproduced

- **Reproduced faithfully:** package id, orange/dark theme (exact hex from
  `res/values/colors.xml`), 4-tab shell, game grid card metrics, menu/plugin set,
  account/points/VIP/tasks/mall, activation-surface structure, app icon glyph.
- **Not reproduced (needs the original's secrets):** PairIP + SignatureKiller
  native wrapper, the exact ADB `uinput` touch-injection engine, and the
  obfuscated account REST backend. These are genuine system-level / licensed
  components and are stubbed as interactive UI in the recreation.
