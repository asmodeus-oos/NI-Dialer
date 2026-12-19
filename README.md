# NI-Dialer

**NI-Dialer** is a fast, tactile Android **Dialer, Contacts, Call Notes Journal & Rootless Call Recorder (`NI-Rec`)** built with Kotlin, Jetpack Compose, and **Haze 2.2.0** frosted glass.

Designed around physical-digital instrumentation principles with dual tuned themes — **OLED Dark** (`#000000`) and **Warm Champagne Light** (`#FAF6F2`) — paired with **Geist**, **Geist Mono**, and a custom 5×7 LED dot-matrix timer.

<p align="center">
  <a href="https://github.com/asmodeus-oos/NI-Dialer/releases/tag/v1.0.0">
    <img src="https://img.shields.io/badge/Release-v1.0.0-FF5500?style=for-the-badge" alt="Release v1.0.0" />
  </a>
  <img src="https://img.shields.io/badge/Android-12%2B%20(API%2031)-121212?style=for-the-badge" alt="Android 12+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge" alt="Kotlin Compose" />
  <img src="https://img.shields.io/badge/Root%20%2F%20Shizuku-Not%20Required-15803D?style=for-the-badge" alt="No Root Required" />
</p>

---

## Screenshots

### Frosted Glass Top Bar, Navbar & Tabs FAB (v1.0.0)
| Light Mode (Unified Frosted Top Bar) | Dark Mode (OLED Frosted Blur) | Dark Mode (At Rest) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/ni-dialer/recents-light-frosted.png" width="260" alt="NI-Dialer Light Mode Unified Frosted Top Bar" /> | <img src="docs/screenshots/ni-dialer/recents-dark-frosted.png" width="260" alt="NI-Dialer Dark Mode Frosted Blur" /> | <img src="docs/screenshots/ni-dialer/recents-dark-rest.png" width="260" alt="NI-Dialer Dark Mode At Rest" /> |

### Bottom Capsule Navbar & Contacts
| Warm Champagne Navbar | OLED Dark Navbar | Contacts + Favorites & A–Z Rail |
| :---: | :---: | :---: |
| <img src="docs/screenshots/ni-dialer/recents-light-clean.png" width="260" alt="NI-Dialer Light Mode Frosted Navbar" /> | <img src="docs/screenshots/ni-dialer/recents-dark-clean.png" width="260" alt="NI-Dialer Dark Mode Frosted Navbar" /> | <img src="docs/screenshots/ni-dialer/contacts-fast-scroll.png" width="260" alt="NI-Dialer Contacts with Favorites and A-Z Scroller" /> |

### Earlier Clear Optical Glass & Design System Mocks
| Clear Glass (Light) | Clear Glass (Dark) | 20-Mock Design System Overview |
| :---: | :---: | :---: |
| <img src="docs/screenshots/ni-dialer/recents-crystal-light.png" width="260" alt="NI-Dialer Clear Optical Glass Light" /> | <img src="docs/screenshots/ni-dialer/recents-crystal-dark.png" width="260" alt="NI-Dialer Clear Optical Glass Dark" /> | <img src="docs/screenshots/ni-dialer/design-system-mocks.png" width="260" alt="NI-Dialer Design System Mockups" /> |

---

## Key Features

### Frosted Glass Navigation & Design System
- **Haze 2.2.0 `hazeBlur` Engine:** Hardware-accelerated GPU Gaussian blur (`20.dp`, `0.03f` subtle frost grain) with crisp specular rims and zero interior shadow bleed.
- **Unified Floating Top Bar:** `Recents` (`ALL CALLS / MISSED`) and `Notes` (`SORT` + filter strip) keep their tabs pinned directly inside the frosted header while content scrolls and blurs smoothly underneath.
- **120fps Floating Capsule Dock:** 4 swipeable tabs (**Recents · Contacts · NI-Rec · Notes**) synced via `HorizontalPager` with a RenderThread-driven sliding active lens and optional tab labels toggle.
- **Translucent Tabs FAB Only:** Only the primary floating tab FAB uses frosted accent blur (`10.dp`); top-bar buttons are crisp solid `#FFFFFF` in Light Mode and elevated dark circles in Dark Mode, eliminating unnecessary shader passes on the keypad and dialogs.

### Dialer, Telephony & Dual SIM
- **Full Custom In-Call UI:** `148.dp` caller portrait, generously padded `NI-REC` and `ADD NOTE` pills, mute, speaker/audio route, hold, multi-call swap, add call, and a rounded margined DTMF keypad overlay with tap-outside dismiss.
- **Floating Call Bubble:** Draggable overlay bubble showing a live ticking `MM:SS` call duration timer.
- **Call Notifications:** Android 12+ `CallStyle` notifications using separate incoming (`4101`) and ongoing (`4102`) IDs on a silent `IMPORTANCE_HIGH` ongoing channel, with an automatic standard-notification fallback for strict OEM ROMs.
- **Smart Dual-SIM Picker:** Tapping the call button on **Recents**, **Contacts**, or **Notes** cards opens a tactile **Choose SIM** popup (`SIM 1` / `SIM 2`).
- **T9 Dialpad & MMI/USSD Dialog:** Smart T9 matching with highlighting, long-press speed-dial shortcuts (`0→+`, `1→Voicemail`, `2–9`), long-press backspace to clear all, tap-outside dismiss, and a custom **`MmiUssdDialog`** for `*#06#` and interactive carrier USSD sessions.

### Contacts & Performance
- **Fast Loading Architecture:** Instant top-40 disk snapshot cache, parallel `Dispatchers.IO` loading, two-stage incremental cursor batching, precomputed T9/sort keys, and lifecycle-safe `ContentObserver`.
- **Memory-Safe Avatars:** Byte-budgeted `LruCache` (`maxMemory / 16`) with `inSampleSize` downsampling and grapheme-safe initials for emoji & RTL Arabic names.
- **Merged Favorites & A–Z Rail:** Scrollable horizontal Favorites carousel and fast alphabetical index scroller inside the Contacts tab.
- **In-App Contact Editor & Google Sync:** Create/edit contacts with multi-Google-account sync selection, plus automatic **WhatsApp** and **WhatsApp Business** detection for direct voice, video, chat, and SMS actions.
- **Dual Monet Adaptive Icons:** Custom Lawnicons-style adaptive icons for **Dialer** and **Contacts** only.

### NI-Rec (Rootless Call Recording)
- Integrated loopback ADB wireless debugging (`:libadb` + `shellserver`) — **no root and no Shizuku required**.
- Default filename format: `ContactName_YYYY-MM-DD_HH-mm-ss_dir.ogg`.
- Recording filter rules: **All Contacts** (default), **Only Selected**, **All Except**, and **Record Unknown Callers** toggle.
- Inline playback controls, Keep/Save, and Share inside the **NI-Rec** tab.

### Call Notes Journal
- Spacious from-scratch journal UI with floating frosted header, `52.dp` search pill, and horological summary counters (`NOTES · PINNED · TASKS · TIME`).
- Date-grouped timeline (`PINNED`, `TODAY`, `YESTERDAY`, `THIS WEEK`, `EARLIER`), filter chips (`ALL · PINNED · TASKS · REMINDERS · NI-REC · CALLS`), and `NEWEST / DURATION / A–Z` sort toggle.
- Generously padded note cards with one-tap **Call Back** (with SIM picker), auto-captured call metadata pills, tags, interactive inline checklists, and a full-width **`PIN · SHARE · DELETE`** action row with 5-second **Undo Delete**.
- Spacious editor dialog featuring a `54.dp` subject input, `190.dp` min-height writing canvas, quick templates, preset/custom tags, checklist builder, and `AlarmManager` follow-up reminders.

### Customization
- 8 accent presets, hue spectrum slider, custom HEX input, and Android 12+ **Monet** dynamic accent toggle.
- Font switcher (**Geist** / **System** / custom `.ttf` or `.otf` import) and live **80%–120% Font Size Slider**.
- Granular haptic vibration strength, UI click sounds, dialpad DTMF tones, navbar labels toggle, notification toggles, feature flags, and built-in **Permission Center**.

---

## Project Structure

```text
NI-Dialer/
├── app/            # Jetpack Compose UI, DialerViewModel, Telephony, Call Notes, Themes
├── jemrec/         # NI-Rec rootless call recording library module
├── libadb/         # Vendored SPAKE2 loopback ADB pairing module
├── shellserver/    # On-device audio capture server compiled into jemrec-capture.jar
└── docs/           # Documentation & live NI-Dialer screenshots
```

---

## Download & Install

Grab the latest signed release APK from the **[Releases page](https://github.com/asmodeus-oos/NI-Dialer/releases/tag/v1.0.0)**:

- **APK:** `NI-Dialer-1.0.0-release.apk` (~17 MB, minified & shrunk with R8, LeakCanary stripped)
- **Min SDK:** Android 12 (API 31) · **Target SDK:** Android 15 (API 35)
- **SHA-256:** `cae3242159f2363e96acb8acc2f88bb65948544092f6bcf141e58560e1bcd151`

### Building from Source

```bash
git clone https://github.com/asmodeus-oos/NI-Dialer.git
cd NI-Dialer

# Run unit tests
./gradlew :app:testDebugUnitTest --no-daemon

# Build debug APK
./gradlew :app:assembleDebug --no-daemon

# Build signed release APK (provide keystore.properties at project root)
./gradlew :app:assembleRelease --no-daemon
```

---

## License

See [LICENSE](LICENSE), [NOTICE](NOTICE), and [THIRD_PARTY_LICENSES/](THIRD_PARTY_LICENSES/) for licensing details.
