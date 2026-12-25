# CloudStream Desktop (Unofficial Client)

[![Platform: Linux & Windows](https://img.shields.io/badge/Platform-Linux%20%7C%20Windows-blue?style=for-the-badge&logo=linux)](https://github.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=for-the-badge&logo=kotlin)](https://kotlinlang.org)
[![Compose Desktop](https://img.shields.io/badge/Compose%20Multiplatform-1.7+-4285F4?style=for-the-badge&logo=jetpackcompose)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![JDK Compatibility](https://img.shields.io/badge/JDK-21%20--%2026-007396?style=for-the-badge&logo=openjdk)](https://openjdk.org)

**CloudStream Desktop** is a native Compose Multiplatform desktop JVM port of [CloudStream 3](https://github.com/recloudstream/cloudstream), designed to run `.cs3` Dalvik plugins natively on Linux and Windows without requiring an Android emulator.

---

## TV layout

The desktop client opens in TV mode. Use **Settings → Appearance → Android TV layout** to switch between the TV rail and the desktop header. The selection is saved on this device.

- **Navigation** — Use the arrow keys, Enter and Escape or a remote that sends those keys. Mouse controls are also available.
- **Home** — Choose a provider for featured titles and poster rows. Use Left and Right on the featured title to browse, then press Enter for details. With no home page available, use the Explore shortcuts or install an extension.
- **Desktop features** — Open **⋯** below Settings for Movies, TV shows, Anime, Browser and Extensions. The provider selector on Home, Search and catalog pages changes the current source.
- **Title details** — Select the synopsis to expand it. Scroll down for episodes, provider search, cast and recommendations when available. **Share** copies the public TMDB link or, if unavailable, the title.
- **Library** — Choose **+** on the details page to add a favourite or set a watch status. Use the check mark to change a saved title. The profile button on Home and **Settings → Appearance** switch between local viewers. The Default profile retains existing bookmarks and history. Downloads, extensions and settings are shared.
- **Playback** — Press Left or Right to seek 10 seconds, or drag the timeline. Space toggles play and pause. Press Up to focus the controls, then use Left and Right to choose a button and Enter to activate it. Down from the button row returns to seeking. Open the gear menu for playback speed, audio tracks and restart. Source switches links at the current position. Escape closes the menu, hides the controls, then exits playback. Desktop mode keeps the native MPV controls.

The TV layout uses Compose Desktop and libmpv. Android system features such as Watch Next launcher integration and Android voice search are unavailable. Local profiles do not sign in to external tracking services.

## 🚀 Key Features & Linux Port Enhancements

- **Cross-Platform Support:** Fully ported and optimized for Linux (tested on Arch Linux under Wayland & Hyprland) and Windows.
- **Browse Catalog:** Discover movies, shows, and anime from TMDB through the TV rail’s desktop menu or the desktop header, with genre, year, rating, original language, and sorting filters. Anime covers Japanese animation, with movie and show formats. Select a title to search installed content providers for playback; catalog browsing itself needs no extensions.
- **Embedded Hardware Video Playback:** Uses `libmpv` (System `libmpv.so.2` / `libmpv.so.1` on Linux, or bundled DLL on Windows) embedded via AWT `Canvas` and JNA.
- **Linux Wayland / Hyprland Embedding:** Uses `gpu-context=x11egl` for MPV window embedding (`--wid`) under XWayland, preventing MPV from spawning external windows.
- **C Locale Process Initializer:** Forces `LC_NUMERIC="C"` via JNA `setlocale` to prevent native `libmpv` initialization failures on non-C system locales.
- **JDK 21–26+ Compatibility:** Safe execution on JDK 24+ (e.g. OpenJDK 26) with conditional SecurityManager handling following JEP 486.
- **Playwright Cloudflare Bypass:** Integrated Playwright driver with platform-aware driver stripping (`stripPlaywrightDriver` task) to keep distribution packages optimized (reducing bundle size from 206MB down to 125MB).
- **Linux Packaging:** Built-in Gradle distribution tasks for `.deb` and `.AppImage` packages.

---

## 🛠 Architecture Overview

```text
cloudstream-desktop-unofficial/
├── android-reference/           # Submodule pointing to official CloudStream Android core
├── android-stubs/               # Mocked Android APIs (Context, Log, Uri, Intent) for plain JVM
├── common/                      # Shared data models, storage utilities, and logging interfaces
├── library/                     # Wrapper module exposing upstream scrapers to desktop JVM
├── player-abstraction/          # Pure Kotlin Video Player IPC & JNA MPV/VLC bridges
├── plugin-runtime/              # Runtime dex2jar converter & PluginSecurityVerifier (ASM analyzer)
├── plugin-sandbox/              # Testing environment for validating Dalvik bytecode
└── desktop-app/                 # Main Compose Multiplatform Desktop Application
    ├── src/main/kotlin/com/lagradost/cloudstream3/desktop/
    │   ├── Main.kt              # App entry point (Interop blending & Bootstrap initializer)
    │   ├── init/                # Startup logic (Network, Security, Proxy, Plugins, Auto-Updater)
    │   ├── logic/               # MVVM ViewModels handling business logic
    │   ├── network/             # DNS-over-HTTPS (DoH) & NiceHttp network clients
    │   ├── player/              # ComposeMpvPlayer & MpvLibrary (JNA bindings)
    │   ├── repo/                # Third-party plugin repository manager
    │   ├── storage/             # DesktopDataStore JSON configuration manager
    │   └── ui/                  # Jetpack Compose for Desktop screens & Netflix player UI
    └── build.gradle.kts         # Gradle build script with Linux DEB/AppImage packaging
```

---

## 📦 Building & Running

### Prerequisites
- **JDK 21 or higher** (Targeting JDK 21+ / JDK 26).
- **Git** (Required for cloning submodules).
- **MPV:** On Linux, install `mpv` via your system package manager (e.g., `sudo pacman -S mpv` on Arch Linux, or `sudo apt install libmpv-dev` on Ubuntu/Debian).

### 1. Clone the Repository
Always clone with `--recursive` to fetch the `android-reference` submodule:
```bash
git clone --recursive https://github.com/SusyBegula/cloudstream-desktop-unofficial.git
cd cloudstream-desktop-unofficial
```

> [!WARNING]  
> **DO NOT download as a ZIP file** from GitHub, as ZIP downloads exclude submodules and will cause compilation failures in `:library`.

### 2. Run Locally in Development Mode
```bash
./gradlew desktop-app:run
```

### 3. Run Unit Tests
```bash
./gradlew desktop-app:test
```

### 4. Package Native Linux / Windows Distributions

#### **Linux (.deb & .AppImage packages):**
```bash
./gradlew desktop-app:packageDeb
./gradlew desktop-app:packageAppImage
```
Output binaries will be generated in `desktop-app/build/compose/binaries/main/deb/` and `desktop-app/build/compose/binaries/main/appimage/`.

#### **Windows (.msi installer):**
```bash
./gradlew desktop-app:packageMsi
```
Output installer will be generated in `desktop-app/build/compose/binaries/main/msi/`.

---

## 📜 DMCA Notice & Disclaimer

**This repository acts purely as a blank-slate media player shell.**  
The application does not ship with, host, or distribute any plugins, media files, or pre-configured content sources. Everything must be explicitly installed by the user at their own discretion. The developers hold no responsibility or liability for how users utilize this software.

---

## 🙏 Acknowledgements

Acknowledgement to the original **CloudStream** project developers and contributors for their open-source Android codebase and extension architecture.
