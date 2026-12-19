<div align="center">

<img src="docs/banner.svg" alt="The Dialer — Modern. Tactile. Privacy-First Material You Phone, Contacts & SMS by @modiprincekr" width="100%" />

<br/><br/>

[![Platform](https://img.shields.io/badge/Platform-Android%2010%E2%80%9317-7C3AED?style=for-the-badge&logo=android&logoColor=white)](https://github.com/modiprincekr-07/The-Dialer)
[![License](https://img.shields.io/badge/License-GNU%20GPL%20v3-4F46E5?style=for-the-badge&logo=gnu&logoColor=white)](LICENSE)
[![Latest Release](https://img.shields.io/github/v/release/modiprincekr-07/The-Dialer?style=for-the-badge&label=Latest%20Release&color=A855F7&logo=github)](https://github.com/modiprincekr-07/The-Dialer/releases)
[![Portfolio & Live Demo](https://img.shields.io/badge/Portfolio%20%26%20Live%20Demo-Visit-18181B?style=for-the-badge&logo=vercel&logoColor=white)](https://modiprincekr-portfolio.vercel.app)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Support-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/modiprince5)

</div>

---

## Overview

**The Dialer** is a modern, tactile, privacy-first open-source **Material You** replacement for Android's **Phone**, **Contacts**, and **SMS** apps—engineered with **Kotlin** and **Jetpack Compose** by **Prince Kumar Modi (`@modiprincekr`)**.

Built for users who refuse to settle for stripped-down stock dialers or ad-ridden alternatives, **The Dialer** unifies expressive multi-skin UI design, rootless Shizuku-powered **Ghost Mode** stealth, silent two-way **Call Recording**, a complete **SMS/MMS suite**, **Contact QR Studio**, and **240+ granular customization controls** inside a 100% free, ad-free, tracker-free GPL-3.0 codebase.

> [!NOTE]
> **Shizuku Tip:** Features such as **Ghost Mode** and rootless **Call Recording** use Shizuku (or Root if available). For long-running background reliability without service stops, you can use the [Shizuku Fork with Watchdog](https://github.com/thedjchi/Shizuku) and enable **Watchdog** in Shizuku's settings.

---

## Showcase & Downloads

- **Live Interactive Showcase & Demo Videos:** [modiprincekr-portfolio.vercel.app](https://modiprincekr-portfolio.vercel.app)
- **Download Latest APK:** [GitHub Releases](https://github.com/modiprincekr-07/The-Dialer/releases)

---

## Complete Features Showcase

### 🎨 4 Distinct UI Skins & Isolated Workspaces

Switch effortlessly between four handcrafted visual identities—each preserving its own independent configuration:

- **The-Dialer UI:** Signature obsidian & Material You tactile design with expressive pill navigation and dynamic Monet theming.
- **EyeOS UI:** Clean, glass-inspired dialer, contacts, and messaging interface with iOS-inspired grouped surfaces, optional frosted glass, and pill/standard tab bars.
- **Material Expressive:** Android 16/17 Material 3 Expressive cards, collapsible one-handed headers, spring physics, and expressive shape language.
- **OxygenOS UI:** Fast, minimalist AMOLED black interface with frosted glass controls and signature emerald-cobalt accents.
- **Isolated Per-Skin Workspaces:** Every skin retains its own independent layout, blur, colors, tabs, and visual settings when switching—plus one-tap per-skin factory reset.

---

### 👻 Native Shizuku Ghost Mode (Network Stealth)

Become unreachable to callers on demand while keeping mobile data active:

- **Per-SIM Stealth Simulation:** Make SIM 1, SIM 2, or All SIMs appear *"Out of Reach / Unreachable"* via Shizuku (no root required) or Root (Magisk / KernelSU / APatch), while keeping mobile data working normally.
- **Automated Schedules & Timers:** Create recurring daily, weekday, weekend, or overnight time windows, arm quick auto turn-off timers (`15m`, `30m`, `1h`, `2h`, `Until 8:00`), or sync automatically with Android Work Profile pause/resume.
- **Device & Firmware Presets:** 7 built-in command profiles (*Universal*, *Stock Android / Pixel*, *Xiaomi HyperOS / MIUI*, *Samsung One UI*, *OnePlus / OxygenOS*, *vivo / iQOO*, *Android 9–11*), plus a **Custom Preset Editor** and JSON import/export.
- **Diagnostics, Tile & Scrubbed Logs:** One-tap Quick Settings tile, live Modem & IMS diagnostics check, session duration statistics, and a privacy-scrubbed command log (automatically masking numbers, IMEI, IMSI, ICCID, IPs, MACs, and emails).

---

### 📞 Smart Calling, T9 Dialpad & Dual-SIM

- **Lightning-Fast T9 Smart Dialpad:** Predictive search by name, initials, or digits; Dialpad Memory; interactive cursor insertion/deletion; kinetic digit animations; customizable key size, button shapes, container height, spacing, and 5 dialpad sound profiles (*DTMF*, *Piano*, *Water Drop*, *Mechanical*, *Sci-Fi*).
- **Full Dual-SIM Control:** Dedicated SIM 1 / SIM 2 dialpad call buttons, interactive SIM picker cards, per-contact SIM binding, call-log-based SIM memory, last-used global SIM memory, customizable SIM colors, and color-coded SIM badges.
- **3×3 Speed Dial Grid (`1–9`):** Assign contacts to long-press keys `2–9` (with key `1` for voicemail and `0` long-press for `+` international prefix).
- **Smart Call Logs & Overview:** Summary cards (*Today*, *Incoming*, *Missed*), smart filter chips (*All*, *Missed*, *Incoming*, *Outgoing*, *Blocked*, *Unknown*, *WhatsApp*, and custom call categories), contact-based or date grouping, cumulative talk-time badges, and two-tier disk/memory caching.
- **Alternate / Temporary Numbers:** Save, tag (*Shop*, *Delivery*, *Studio*, *Work*, etc.), search, call, and message temporary numbers inside the app with **Alt Caller ID** badges—without cluttering your permanent contacts.
- **Fake Call Simulator:** Schedule realistic simulated incoming calls dispatched through Android's `TelecomConnectionService` with custom caller names, numbers, avatars, countdown timers, clock times, and repeating weekly schedules.
- **Interactive Post-Call & Missed Call Popup Card:** Draggable floating overlay showing exact ring duration (`"Rang for 18s"`), instant callback, one-tap quick-reply chips, inline message composer, WhatsApp/Telegram shortcuts, and optional always-show post-call follow-up mode.
- **USSD & Secret Diagnostic Codes Directory:** Built-in searchable directory of country-specific carrier USSD codes, standard network codes, and OEM diagnostic/hardware menus (Samsung, Xiaomi, Pixel, OnePlus), plus custom user entries.
- **Gestures, Sensors & Hardware Shortcuts:** Two-way configurable swipe gestures across **6 domains** (*Favourites*, *Call Logs*, *Contacts*, *Call Recordings*, *Notes*, *SMS*); Direct Tap-to-Call; Confirm Call dialog; Auto Redial; Auto Speakerphone; Ear-Orientation Proximity Guard; Pocket Mode; **Raise to Answer**; **Flip to Decline**; **Rain Mode** (wrist-shake answer/hangup with live tester); **Hardware Button Shortcuts** (Volume Up, Volume Down, Power button actions during calls); and **Volume Button DND** key-sequence toggle.

---

### 📲 Custom Incoming & Ongoing Call Screen

- **3 Answer Styles:** Switch between *Google Modern* horizontal swipe pill, *Google Classic* dual swipe-up buttons, and *Full Screen Calling Card* with glassmorphic controls and live preview.
- **32 Expressive PFP Shapes & Punch-Hole Physics:** Choose from 32 profile picture shapes (including 30 Material 3 Expressive rotating frames with upright counter-rotated photos), **Punch-Hole PFP Physics** (magnetic sand-clock/metaball merge into the camera punch-hole & pull-down full-bleed expansion), and a shape-aware **PFP Crop Studio**.
- **Media & Video Call Backgrounds:** Apply custom photos, auto-syncing device wallpapers, animated GIFs, or 30-second seamless looping MP4/MKV videos (dual-texture ExoPlayer crossfade) with adjustable blur, dim, zoom, pan, playback speed, and per-contact backgrounds.
- **Freeform In-Call Layout & Floating Bubble:** Freely drag and reposition in-call buttons, toggle visibility of all 10 controls, scale button sizes (`75%–150%`), customize hangup button width, merge multi-call conferences, and minimize calls into a draggable floating call bubble.
- **Ring Haptic Studio:** 6 built-in rhythmic vibration profiles (*Click*, *Tick*, *Heavy*, *Double*, *Soft Bump*, *Double Tick*), a tap-to-record **Custom Haptic Beat Timeline Editor**, live **FFT Ringtone Visualizer Beat Sync**, and **Touch Engine Routing** to bypass muted system call vibration.

---

### 🎙️ Built-in Call Recorder & WhatsApp VoIP Bubble

- **Rootless Two-Way Call Recording:** Record clear call audio without root via Shizuku and background `scrcpy-server` audio tunneling—with zero voice announcements.
- **Granular Auto-Record Rules & Codecs:** Record all calls, selected contacts, excluded contacts, unknown numbers, or record-on-answer; skip international or private calls; choose *AAC*, *OPUS*, *WAV*, *FLAC*, or *AMR-WB* with tunable bitrate (`64–320 kbps`) and sample rate (`8–48 kHz`).
- **Storage, Waveform Player & Security:** Save to public SAF folders or isolated app-private storage, customize filename templates, enable age/size auto-purge, scrub audio with a waveform visualizer, lock recordings behind Biometrics/PIN, and use post-recording notification quick actions.
- **WhatsApp & Social VoIP Integration:** View local WhatsApp & WA Business call logs in Recents, use the floating circular **WhatsApp Call Bubble** (with Playback+Mic video call recording), launch one-tap WhatsApp video handoffs during cellular calls, and trigger direct WhatsApp, Telegram/AyuGram, Google Meet, and Truecaller actions.

---

### 💬 Full-Featured SMS & MMS Messaging Suite

- **Default SMS/MMS Client & Companion:** Complete Material You SMS/MMS handler with Dual-SIM messaging, per-contact SIM memory, delivery reports, MMS size limits (`100 KB–2 MB`), auto-signature, and Unicode-to-GSM stripping.
- **Smart Inbox Filters & Finance Ledger:** Filter messages by *All*, *Finance*, *OTP*, *Unknown*, *Starred*, *Scheduled*, or custom reorderable SMS categories; track payments and recharges in the built-in Finance Ledger; pin conversations, mute threads, manage Drafts, Archive, and Trash/Bin.
- **Power Composer & Overlay:** Configurable **Undo Send** delay (`3s`, `5s`, `10s`), scheduled message dispatcher, integrated voice-to-text input, `FLAG_SECURE` screenshot blocking, direct notification quick-reply, batch selection, dedicated blocked SMS senders manager, and a resizable **Floating SMS Chat Bubble**.
- **Dedicated App Drawer Aliases:** Optionally add standalone launcher icons & custom app names for **Phone**, **SMS**, and **Contacts** directly in your app drawer.

---

### 📇 Contacts, Notes, Privacy Vault & Contact QR Studio

- **Complete Contact Manager:** Full CRUD for device, Google, and SIM contacts; Favourites (*Grid* or *List*); dedicated Groups tab; account storage filters & cross-account transfer; duplicate contact cleaner/merger; `.vcf` vCard import/export; curved A–Z fast scroll indexer; per-contact ringtones & default numbers; and customizable 12-section Contact Info hierarchy.
- **Contact QR Studio:** Generate and scan offline vCard QR codes with custom module geometry (*Diamonds*, etc.), custom palettes, 330+ searchable patterned backdrop emojis with 360° swipe, and one-tap share or image download.
- **Contacts Hider & Security Vault:** Hide sensitive contacts from Contacts, Recents, and Favourites behind a dialpad secret code (with optional stealth hiding of the Contacts Hider menu itself and hidden-caller name masking). Lock app launch or protected incoming/outgoing call actions using System Biometrics, PIN, Pattern, or Password (with Auto-Enter).
- **Per-Contact & In-Call Quick Notes:** Maintain both cloud-synced contact descriptions and private phone-only notes, jot notes mid-call via a draggable floating bubble, link notes to call recordings, and search everything in the central Notes Manager.
- **Spam & Call Blocker:** Dual engine (**The Dialer Blocker** + System Blocker sync), one-tap *Silence Unknown Callers*, and call log visibility controls.

---

### ⚙️ Deep Personalization, PC Connect & 7-Category Settings

- **240+ Controls in 7 Clean Categories:** Organized settings with scroll-collapsing search bar, cross-screen search index, search history, voice search, and per-section factory reset buttons.
- **Themes, Colors & Shapes:** 6 theme modes (*Auto*, *Light*, *Dark*, *Pure White*, *AMOLED Black*, *Auto Black/White*), Dynamic Material You (Monet), Nothing-style B/W monochrome theme, 2D HSV custom color picker, independent Light/Dark saturation sliders, 7 expressive UI Icon Shapes, and continuous corner roundness (`0–36 dp`).
- **Liquid Glass, Motion & Text Animations:** Per-element Liquid Glass & hardware-accelerated surface blur controls, Material Zoom & Windows Phone 3D tilt page transitions, velocity motion blur, predictive back gestures, and **Text & Typing Animations** with particle scatter effects (*Dust*, *Snowflakes*, *Sakura petals*, *Letters*, *Falling letters*).
- **Custom Typography Engine:** Built-in expressive fonts (*Playwrite USA Modern*, *Comfortaa*, *Patrick Hand*, *Gochi Hand*, *Advent Pro*, *Righteous*, *Silkscreen*, *DotGothic16*, *Fredoka*, *Sniglet*, etc.) plus custom `.ttf`/`.otf` loader, height/width/weight/slant sliders, and Android 12+ font corner rounding.
- **Precision Haptics:** Multi-level tap haptics with strength previewer and customizable **Scroll Haptics** (ticks per centimeter & vibration amplitude).
- **PC Connect (Bluetooth PC Sync):** Sync Favourites, Call Logs, Contacts, SMS, Notes, Contact PFPs, and Dynamic Colors with a desktop companion over Bluetooth.
- **4G/5G Network Switcher:** Force *5G NR Only*, *4G LTE Only*, or 25+ radio modes per SIM via Shizuku or Root with a Quick Settings tile, Screen/Battery Saver rules, and Per-App network automation.
- **Widgets, Languages & Backup:** Scrollable Recent Calls, 1-Tap Direct Dial, and Contact Info home screen widgets; English, Arabic (full RTL), Hindi, and Tamil translations; manual & scheduled `.everdialer` backup/restore across 8 modular categories; and in-app GitHub Releases auto-updater.

---

## 📱 Screenshots Gallery

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-1.png" alt="Material Expressive Dark Recents with Today, Incoming, Missed Summary Cards and Floating Liquid Glass Nav Bar" width="100%" /><br/>
      <sub><b>Material Expressive (Dark)</b><br/>Summary cards, Favourites &amp; WhatsApp logs</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-2.png" alt="EyeOS UI Dark Recents Screen with Frosted Liquid Glass Pill Navigation and Dialpad FAB" width="100%" /><br/>
      <sub><b>EyeOS UI (Dark)</b><br/>Glass-inspired layout &amp; custom typography</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-3.png" alt="OxygenOS UI Light Calls Screen with Emerald Accents and Segmented Filter Pill" width="100%" /><br/>
      <sub><b>OxygenOS UI (Light)</b><br/>Clean minimalist layout &amp; emerald accents</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-4.png" alt="The-Dialer Light Recents Screen with Material You Dynamic Colors and Voice Search Bar" width="100%" /><br/>
      <sub><b>The-Dialer UI (Light)</b><br/>Dynamic Material You &amp; universal search</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-5.png" alt="Contact Details Screen with Custom Illustrated Header, Expressive PFP, Social Shortcuts and Notes" width="100%" /><br/>
      <sub><b>Contact Details</b><br/>Custom header, Social apps &amp; Notes</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-6.png" alt="Contacts List with Group Chips, Expressive PFP Frames and Curved A-Z Alphabet Scrollbar" width="100%" /><br/>
      <sub><b>Contacts &amp; Groups</b><br/>Expressive PFPs &amp; A–Z fast scroll</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-7.png" alt="Messages SMS Inbox with Pinned Chats, Finance and OTP Filter Chips and Liquid Glass Nav" width="100%" /><br/>
      <sub><b>Messages &amp; Smart Filters</b><br/>Pinned threads, Finance, OTP &amp; Scheduled</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-8.png" alt="Alternate Numbers In-App Manager with Category Tags like Shop, Delivery, Studio and Work" width="100%" /><br/>
      <sub><b>Alternate Numbers</b><br/>In-app quick numbers with category tags</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-9.png" alt="Fake Call Scheduler Screen with Scheduled Incoming Call Profile and Toggle" width="100%" /><br/>
      <sub><b>Fake Call Scheduler</b><br/>Simulate real incoming calls on schedule</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-10.png" alt="Contacts Hider Privacy Vault with Dialpad Secret Code and Stealth Visibility Toggles" width="100%" /><br/>
      <sub><b>Contacts Hider</b><br/>Dialpad secret code &amp; stealth masking</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-11.png" alt="Shizuku Ghost Mode Dashboard Showing Reachable Status, SIM Selector, Schedule, Diagnostics and Preset" width="100%" /><br/>
      <sub><b>Shizuku Ghost Mode</b><br/>Per-SIM stealth, schedules &amp; diagnostics</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-12.png" alt="Contact QR Studio with Diamond QR Code, Patterned Emoji Backdrop and Scan QR Button" width="100%" /><br/>
      <sub><b>Contact QR Studio</b><br/>Custom QR styles, emoji backdrops &amp; scanner</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-13.png" alt="T9 Smart Dialpad with Liquid Glass Keys, Dual-SIM Call Buttons and Live Search" width="100%" /><br/>
      <sub><b>T9 Dual-SIM Dialpad</b><br/>Liquid Glass keys &amp; SIM 1 / SIM 2 buttons</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-14.png" alt="3x3 Speed Dial Grid for Keys 1 to 9 with Voicemail and Expressive Contact Avatars" width="100%" /><br/>
      <sub><b>3×3 Speed Dial Grid</b><br/>Instant press-and-hold calling (Keys 1–9)</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-15.png" alt="App Look Skin Switcher with Live Preview for The-Dialer, EyeOS UI, Material Expressive and OxygenOS" width="100%" /><br/>
      <sub><b>App Look Switcher</b><br/>4 isolated UI skins with live preview</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-16.png" alt="Custom Fonts Selector Showing Playwrite USA Modern, Comfortaa, Patrick Hand, Gochi Hand, Advent Pro and More" width="100%" /><br/>
      <sub><b>Typography Studio</b><br/>Designer fonts &amp; custom TTF/OTF loader</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-17.png" alt="Answer Style Selector with Google Modern, Google Classic and Full Screen Calling Card Preview" width="100%" /><br/>
      <sub><b>Answer Styles</b><br/>Modern, Classic &amp; Full Screen Calling Card</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-18.png" alt="Incoming Call Background and Contact PFP Customisation with Live Mockup Preview" width="100%" /><br/>
      <sub><b>Caller UI &amp; PFP Studio</b><br/>Custom photos, videos &amp; live preview</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-19.png" alt="Default Quick-Reply Message App Selector with Calling Card, SMS, WhatsApp, Telegram and Always Ask" width="100%" /><br/>
      <sub><b>Quick-Reply Routing</b><br/>Calling Card, SMS, WhatsApp &amp; Telegram</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-20.png" alt="Floating Interactive Call Popup Card Preview with Ring Duration, Callback and Quick Replies" width="100%" /><br/>
      <sub><b>Interactive Call Popup</b><br/>Ring duration, callback &amp; quick responses</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-21.png" alt="Hardware Buttons In-Call Shortcuts for Volume Up, Volume Down and Power Button" width="100%" /><br/>
      <sub><b>Hardware Shortcuts</b><br/>Volume &amp; Power button in-call controls</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/ss-22.png" alt="Call Recording and Floating WhatsApp Call Bubble Settings Screen" width="100%" /><br/>
      <sub><b>Call Recording &amp; VoIP</b><br/>Rootless recording &amp; WhatsApp Call Bubble</sub>
    </td>
    <td align="center" width="33%"></td>
    <td align="center" width="33%"></td>
  </tr>
</table>

---

## Support & Donations

If **The Dialer** improves your daily Android experience, consider supporting ongoing open-source development:

- **Direct UPI & QR Hub:** [modiprincekr-portfolio.vercel.app/#donate](https://modiprincekr-portfolio.vercel.app/#donate) (`7044050521-1@nyes`)
- **Buy Me a Coffee:** [buymeacoffee.com/modiprince5](https://buymeacoffee.com/modiprince5)
- **GitHub Sponsors / Star:** [github.com/modiprincekr-07/The-Dialer](https://github.com/modiprincekr-07/The-Dialer)

---

## Community & Contact

- **GitHub:** [@modiprincekr-07](https://github.com/modiprincekr-07)
- **Telegram:** [@modiprincekr](https://t.me/modiprincekr)
- **Portfolio & Showcase:** [modiprincekr-portfolio.vercel.app](https://modiprincekr-portfolio.vercel.app)

---

## License & Upstream Attribution

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full details.

**Forked from and based on the open-source Ever Dialer project.**

### Open-Source Libraries & Typography Acknowledgments

- [Ever Dialer](https://github.com/hari161008/Ever-Dialer) • [P Dialer](https://github.com/MoHamed-B-M/Pdialer) • [ShizuCallRecorder](https://github.com/kitsumed/ShizuCallRecorder) • [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) • [Quik SMS](https://github.com/quik-sms/quik) • [NetworkSwitch](https://github.com/aunchagaonkar/NetworkSwitch) • [Raise To Answer](https://github.com/TheLastProject/RaiseToAnswer) • [WallpaperExport](https://github.com/cvzi/WallpaperExport) • [LineageOS Dialer](https://github.com/Lineageos/android_packages_apps_Dialer) • [LineageOS Messaging](https://github.com/LineageOS/android_packages_apps_Messaging)
- Fonts under SIL OFL 1.1 (see [THIRD_PARTY_LICENSES/OFL-1.1.txt](THIRD_PARTY_LICENSES/OFL-1.1.txt)): [Playwrite USA Modern](https://fonts.google.com/specimen/Playwrite+US+Modern), [Comfortaa](https://fonts.google.com/specimen/Comfortaa), [Patrick Hand](https://fonts.google.com/specimen/Patrick+Hand), [Gochi Hand](https://fonts.google.com/specimen/Gochi+Hand), [Advent Pro](https://fonts.google.com/specimen/Advent+Pro).
