# GG Game Space — APK Reverse-Engineering Analysis

> Sample: `GG Game Space_2.1.9.apk` (57,844,492 bytes)
> Method: apktool (resources/manifest/smali) + jadx (dex decompile) + REA MCP (cross-check)
> Date: 2026-12-15

---

## 1. Summary

| field | value |
|---|---|
| App label | `GG Game Space` |
| Package | `com.zjx.gamebox` |
| versionName / versionCode | `2.1.9` / `88` |
| minSdk / targetSdk / compileSdk | 23 / 35 / 35 |
| Framework | **Native Android** (Kotlin/Java) — NOT Flutter / RN / Unity |
| dex | 8 files (`classes.dex` … `classes8.dex`) |
| Native libs | `libSignatureKiller622.so`, `libjyandroid.so`, `libhuntingmode.so`, `libmmkv.so`, `libevent_bridge.so`, … |
| Font | `assets/fonts/SourceHanSans-Bold.ttf` |
| Protection | **PairIP** (`com.pairip.licensecheck.LicenseActivity`) + **SignatureKiller** wrapper |
| Embedded payload | `assets/origin622.apk` (37,571,339 B — the untouched original) |

**What this app is:** a **gamepad / keyboard‑mouse keymapping overlay** for Android
(same category as Panda Gamepad Pro / Octopus / Mantis). It injects touch events
into games over ADB / Root / Shizuku so a physical mouse + keyboard works in
touch-only shooters (Free Fire, PUBG Mobile…). It is a **rebrand of `GG Mouse Pro`**
(`ggmousepro.com` → `gggamespace.com`). It also carries an account system
(login, check-in, points mall, tasks, VIP tiers) monetized through **Google Play Billing**.

---

## 2. Architecture

```
MainActivity (ViewPager2 + bottom TabLayout, 4 tabs)
 ├─ Games        (fragment_start_game)  — game grid, add game, start game
 ├─ Account      (fragment_account_info) — login, VIP, points, tasks, mall
 ├─ Lottery      (fragment_lottery)     — reward wheel
 └─ More         (settings / menu)      — MainMenuView slide-in grid + activation tools
```

- **Overlay engine** — `com.zjx.gamebox.adb.privileged.*`:
  `TouchPerformerSendEvent`, `TouchEventListenerNative`, `InputNative`, `ProcessObserver`.
  Touch injection is done via Linux `uinput`/`sendEvent` through a **priv-app / privileged
  content provider** (`BinderContentProvider`) so the app survives as a shell-level injector.
- **Activation** (needed for injection):
  Root · Shizuku · Shizuku Legacy · Wired/Computer · Wireless ADB · Device-by-Device
  (`RootActivationActivity`, `ShizukuActivationActivity*`, `WiredActivationActivity`,
  `WirelessActivationActivity`, `AdbPairingService`, `PairingContext`, `AdbMdns`).
- **MainService** — the resident service that keeps the floating overlay + injector alive.

### The crack wrapper (SignatureKiller / PairIP)

`assets/SignatureKiller/cfg.txt` decodes to:

```
<DER certificate — Android debug cert "Android, Mountain View, CA">
com.pairip.application.Application     # original Application class (PairIP-protected)
com.zjx.gamebox                        # package
SignatureKiller622                     # kill-method name
assets/origin622.apk                   # embedded original
files/origin622.apk                    # runtime extraction target
1
```

`libSignatureKiller622.so` hooks the app's signature + PairIP license verification at
load time so the repackaged APK runs as if it were the original Google-signed build.
The outer 2.1.9 APK drops `origin622.apk` to `files/` on first run. This is why the outer
APK has 2 extra dexes (`classes7.dex` / `classes8.dex`) — the loader is added around
the untouched original.

---

## 3. Plugins / Feature map (menu grid)

| Plugin class | Menu title (string) | Icon |
|---|---|---|
| `MappingPlugin` | Edit keymap | `ic_menu_icon_keymap` |
| `MacroPlugin` | Macro | `ic_menu_icon_macro` |
| `CrosshairPlugin` | Virtual crosshair | `ic_menu_icon_crosshair` |
| `PerformanceBoosterPlugin` | FPS Booster | `ic_menu_icon_performance_booster` |
| `MagnifierPlugin` | Vision Booster (magnifier + screen record) | `ic_menu_icon_magnifier` |
| `FFSensitivityPlugin` | Freefire Sensitivity | `ic_menu_icon_freefire_sensitivity` |
| `GeneralRCPlugin` | Recoil control | `ic_menu_icon_keymap` (rc) |
| `DeviceInfoPlugin` | Device info monitor | `ic_menu_icon_device_info` |
| `TouchStatisticsPlugin` | CPS Statistics | `ic_menu_icon_touch_statistics` |
| `StopWatchPlugin` | Game timer | `ic_menu_icon_timer` |
| `DoNotDisturbPlugin` | Do not disturb | `ic_menu_icon_do_not_disturb` |
| `SoundEffectPlugin` | Sound effect | `ic_menu_icon_equalizer` |
| `ScreenStretchPlugin` | Screen stretch | `ic_menu_icon_screen_stretch` |
| `ScreenManagementPlugin` | Resolution management | `ic_menu_icon_screen_management` |
| `ScreenOffPlugin` | Screen off | `ic_menu_icon_screen_off` |
| `ClearMemoryPlugin` | Memory booster | `ic_menu_icon_performance_booster` |
| `ProcessInfoPlugin` | Process info | `ic_menu_icon_process_info` |
| `ConverterPlugin` | Unit converter | — |

---

## 4. Design system (extracted verbatim)

### Colors (`res/values/colors.xml`, custom entries only)

| token | hex | role |
|---|---|---|
| `jy_blue_1` | `#f37016` | **primary orange** (brand) |
| `jy_blue_2` | `#f36916` | primary orange alt |
| `jy_blue_3` | `#e37030` | primary orange dark |
| `jy_blue_dark` | `#ff3d44c8` | blue accent |
| `default_jy_blue` | `#ff5a65fa` | blue accent |
| `common_bg_color` | `#61971900` | global dark-brown overlay |
| `common_item_bg_start_color` | `#ffa36d` | card gradient start |
| `common_item_bg_end_color` | `#ffa36d` | card gradient end |
| `common_item_bg_color` | `#85d48e77` | card translucent |
| `common_item_select_bg_start_color` | `#ba4f0f` | selected card |
| `common_item_separator_color` | `#b65c42` | separator |
| `main_activity_tab_bg_color` | `#85971c00` | bottom tab bar bg |
| `main_activity_tab_select_color` | `#85971c00` | selected tab bg |
| `product_card_title_bg` | `#7b210b` | dark brown title band |
| `account_premium_item_bg_color` | `#a4971900` | VIP card bg |
| `select_button_bg_color` | `#7b210b` | dark brown button |
| `warning_background` | `#8cca1f24` (drawable) | warning pill (red-translucent) |
| `gray_circle_background` | `#80000000` (drawable) | menu icon circle |
| `danger_red` | `#fff14668` | danger |
| `success_green` | `#ff48c78e` | success |
| `button_bg_complete_color` | `#37a037` | green (claimed) |
| `button_bg_incomplete_color` | `#686868` | gray |
| `button_bg_need_claim_color` | `#bd3c36` | red (claim) |
| `record_color` | `#f41616` | recording |
| `swipe_button_color` | `#1dd40c` | swipe green |
| `money_background_color` | `#a4c91a1f` | points/currency |

Material3 is present but only for stock widgets; the app's own identity is the
**orange + dark-brown** scheme above.

### Typography

- App font: `SourceHanSans-Bold` (CJK + Latin)
- Tab label: 14sp white, inline label style `BottomNavText`
- Screen title: 24dp `black`
- Menu cell label: 11sp white, centered, maxLines 2
- Game card name: 18dp white marquee (scrolling if too long)

### Layout facts

- Root: full-bleed `ImageView` background (`centerCrop`) + `#19000000` dark overlay.
- ViewPager2 fills between top and the 42dp bottom `TabLayout`.
- Bottom tab bar: `#85971c00` translucent dark-brown, white icons/text,
  selected tab gets 1dp `#ffffff` outline (`tab_bg_selector`), `tabMode=fixed`,
  inline label + icon, red notification dot overlays the Account tab.
- Game card: 150×202dp, 100dp icon, white 18dp marquee name below.
- "Add Game" button + **Start Game** button (orange PNG `start_game_button_bg`).
- Warning pills: rounded `#8cca1f24` with 1px white outline, icon + 12dp white text + arrow.
- Slide-in menu: left panel 400dp `#aa000000`, top bar with two 48dp gray-circle
  buttons (Home, Settings), 2-column grid of 50dp icon cells.

---

## 5. Screens & activities

| Activity / Fragment | Purpose |
|---|---|
| `MainActivity` | 4-tab shell (Games / Account / Lottery / More) |
| `LoginActivity` (+`login/login_with_email`, `sign_up`) | email + verification code + (optional) invite code |
| `AccountInfoActivity` | profile, nickname, avatar, invite code, level |
| `PointShoppingMallActivity` | redeem points |
| `ShoppingHistoryActivity` | purchase / redeem history |
| `AllTasksActivity` | daily / monthly / one-time tasks |
| `RootActivationActivity` | root activation |
| `ShizukuActivationActivity` / `Legacy` | shizuku activation |
| `WiredActivationActivity` | ADB over USB / computer |
| `WirelessActivationActivity` | ADB wireless pairing |
| `AddGameActivity` | pick and add a game |
| `MouseCursorPickerActivity` | choose mouse pointer style |
| `ManagePermissionActivity` | background / overlay / usage-access permissions |

---

## 6. Backend detection

**BaaS type: custom REST** (`com.zjx.jysdk` "jy" SDK + `com.zjx.gamebox.account.*`),
monetization via **Google Play Billing**.

### Endpoints / hosts (plaintext evidence)

| value | where |
|---|---|
| `http://www.gggamespace.com/android/global/tutorial/activation*.html` | classes.dex strings |
| `http://www.ggmousepro.com/android/global/macro-tutorial.html` | classes.dex strings |
| `http://www.ggmousepro.com/android/global/officials/whatsappgroup.html` | classes.dex strings |
| `https://discord.gg/26aQ8AAmN8` | classes.dex strings |
| `https://www.instagram.com/gg_gaming_app/` | classes.dex strings |
| `https://www.bilibili.com/video/BV1Yv411T7jS/` | classes.dex strings |
| `https://admob-gmats.uc.r.appspot.com/` + AdMob/mediation/fundingchoices | classes.dex strings |
| Google Play Billing v7 (`com.android.billingclient.api.*`) | classes.dex |

### Secrets / keys

| key | value | where |
|---|---|---|
| `com.google.android.gms.ads.APPLICATION_ID` | (Google Ads App ID) | AndroidManifest `<meta-data>` |
| SignatureKiller cert | Android debug cert (base64 DER) | `assets/SignatureKiller/cfg.txt` |

**Not found in plaintext:** the account/login/points REST base URL (it is built at
runtime from obfuscated/encrypted constants inside `com.zjx.jysdk`), and any
Firebase `google-services.json` (no Firebase RTDB config present — only the
firebase-encoders transitive metadata). Marked `TODO` — would need runtime traffic
capture (mitmproxy / Frida `SSL_read` hook) to recover the exact account API host.

---

## 7. Decoys / honeypot check

- `common_item_bg_color` / `common_item_select_bg_color` etc. are real (used by cards).
- The M3 (`m3_*`) palette is Google boilerplate — not the app's identity.
- `account_premium_item_bg_color = #a4971900` unused alpha 0xa4 — likely stale.
- `player_view_background #af5a65fa`, `component_settings_view_background #ff4644c8`
  (purple) are debug/per-component — not core branding.
- No obvious honeypot strings; `DEBUG=True`-style flags were not present in this build
  (unlike the TokBoost app from the operator's earlier project).

---

## 8. Rebuild recipe (this repo)

1. `website/` — responsive HTML/CSS/JS clone (see `website/README` inside `index.html`).
2. `android/` — clean Kotlin recreation (`com.zjx.gamebox` UI parity), Gradle build.
3. `.github/workflows/build.yml` — GitHub Actions APK build + release keystore signing
   (secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

> Note: a byte-identical rebuild of the *original* is not produced here — the original is
> PairIP + SignatureKiller + obfuscated native injection, and rebuilding that requires the
> original signing key and license tokens. This repo recreates the **UI/UX, colors,
> layout, and feature structure** faithfully as fresh code, which is the "identical look &
> feel" deliverable.
