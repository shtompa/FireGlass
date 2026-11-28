# 🔥 FireGlass Launcher

[![Platform](https://img.shields.io/badge/Platform-Fire%20OS%205%20%7C%20Android%205.1%20(API%2022)-FF9900.svg)](https://developer.amazon.com/docs/fire-tv/fire-os-overview.html)
[![Target Device](https://img.shields.io/badge/Device-Fire%20TV%20Stick%202nd%20Gen%20(tank)-blue.svg)](#hardware-compatibility)
[![Target FPS](https://img.shields.io/badge/Display-1080p%20%40%2060%20FPS-green.svg)](#performance--benchmarks)
[![RAM Usage](https://img.shields.io/badge/RAM%20Footprint-~54%20MB-brightgreen.svg)](#ram-benchmarks)

An ultra-fast, glassmorphic, Apple TV-inspired custom launcher engineered specifically for legacy and constrained Fire TV hardware, primarily the **Amazon Fire TV Stick 2nd Gen (`tank` / `AFTT`)**.

FireGlass replaces the sluggish, ad-bloated stock Amazon interface with a distraction-free, privacy-respecting, silky-smooth 60 FPS home screen.

---

## 📸 Screenshots

| Home Screen (Apple TV Glassmorphism) | Native Fast Settings (12 Subsystems) |
| :---: | :---: |
| ![FireGlass Home Screen](bin/screen_release.png) | ![FireGlass Settings Screen](bin/screen_settings_rel.png) |

---

## ⚡ The Problem vs. The FireGlass Solution

### The Legacy Fire TV Problem
The Fire TV Stick 2nd Generation is powered by a quad-core MediaTek MT8127 processor with only **1 GB of total system RAM**. Over successive Fire OS updates, Amazon's stock launcher (`com.amazon.tv.launcher`) has accumulated:
- Full-screen auto-playing video banner ads.
- Constant background telemetry, ad trackers, and recommendation sync engines.
- Ten background SQLite databases (`mbcache.db`, `CardDeviceAgentDB`, `producer.db`) consuming dozens of megabytes of flash I/O and RAM.
- Massive memory bloat: **~120 MB RAM footprint** (100 MB PSS + 20 MB zRAM swap), causing severe UI stuttering, frequent out-of-memory (OOM) app kills, and 3-5 second delays just pressing the remote's Home button.

### The FireGlass Solution
- **Native Android Java & Hardware Canvas**: Zero heavy frameworks, zero webviews, zero bloated ad SDKs.
- **55% Lower Memory Footprint**: Uses only **~54 MB total PSS** and **4 MB Dalvik Heap** (compared to 17.5 MB on stock).
- **Zero Background Disk Thrashing**: 0 background databases, 0 network polling in the background, 0 telemetry.
- **Locked 60 FPS Remote Navigation**: Custom hardware-accelerated rounded clipping (`RoundedTileLayout`) and spring physics for remote focus and scrolling.
- **Dual-Layer Home Button Interception**: FireGlass remains permanently locked as your home screen without requiring root access.

---

## 📊 RAM & Performance Benchmarks

Measured live via `dumpsys meminfo` on an Amazon Fire TV Stick 2nd Gen (Fire OS 5.2.9.5):

| Metric | Stock Fire TV Launcher (`com.amazon.tv.launcher`) | **FireGlass (`com.firetv.fireglass`)** | Improvement |
| :--- | :---: | :---: | :---: |
| **Total PSS Memory** | **100,186 kB (~100 MB)** | **54,384 kB (~54 MB)** | **-46% PSS** |
| **zRAM Swapped Out** | 19,510 kB (~19.5 MB) | 97 kB (< 0.1 MB) | **-99.5% Swap** |
| **Total Effective RAM** | **~120 MB** | **~54 MB** | **-55% Total RAM** |
| **Dalvik Heap Alloc** | 22,217 kB (22.2 MB) | 5,369 kB (5.3 MB) | **-76% Heap** |
| **Dalvik PSS** | 17,588 kB | 4,093 kB | **-77% Dalvik** |
| **Native Heap Alloc** | 15,197 kB | 8,741 kB | **-42% Native** |
| **SQLite DB Instances** | 10 active databases (~45 MB on disk) | **0 databases** | **100% Elimination** |
| **View Hierarchy** | 330 views | 187 views | **-43% Views** |
| **APK Footprint** | ~35 MB system package | **950 KB (R8 Shrunk)** | **-97% Disk Size** |

---

## ✨ Key Features

1. **Apple TV Glassmorphic UI**:
   - Translucent dark acrylic cards (`#18181D` / `#22222B`).
   - Dynamic focus elevation (scale 1.08x) with soft glowing borders (`#38FFFFFF` to `#60FFFFFF`).
   - Custom `Outfit` typography with live time, greeting, and date.
   - Ambient dock displaying currently selected app title and artwork.

2. **Full System Settings Screen (12 Subsystems, 6x2 Grid)**:
   - **Network & Wi-Fi**: Displays live connected SSID and signal strength; launches Fire OS Wi-Fi manager.
   - **Applications & Storage**: Real-time free storage counter (e.g., `2.0 GB Free`), Fire OS application manager, and **Manage Hidden Apps** dialog to restore hidden apps.
   - **Display & Audio**: Quick access to resolution, audio output, dynamic range, and HDMI-CEC controls.
   - **Remotes & Bluetooth**: Directly pairs Alexa Voice Remotes, gamepads, and Bluetooth headphones.
   - **My Fire TV**: Quick access to device specifications, Developer Options, and ADB debugging.
   - **Screensaver**: Configure ambient photography timeout, resolution, and sleep timers.
   - **Default Launcher**: Interactive launcher manager modal allowing 1-click in-place toggling of Home button redirection (Active vs. Paused), switching to stock Amazon launcher, and dynamic discovery of third-party sideloaded launchers (Wolf, Leanback, Projectivy).
   - **Launcher Daemon**: Real-time status of the isolated `:watcher` background process.
   - **Reload App Catalog**: Instant rescan of newly sideloaded or updated apps.
   - **System Updates**: Direct entry point to check for official Fire OS updates.
   - **Sleep Now**: Sends `KEYCODE_SLEEP` to place the Fire TV Stick into instant low-power standby.
   - **Restart Device**: High-contrast, dim-backed modal (`#F216161A` with 75% background dim) preventing accidental reboots.
   - **Anti-Overlap Pinned Header**: Top header bar with time, date, and brand stays strictly pinned while cards scroll with a 24dp vertical fading edge.

3. **Smart Bloatware Filtering**:
   - Automatically identifies and filters out built-in Amazon shopping stubs, trial demos, and system packages (`com.amazon.avod`, `com.amazon.visualsearch`, `com.amazon.bueller.music`, etc.).
   - Displays only installed streaming services, games, browsers, and utility apps.

4. **App Context Management & Long-Press SELECT**:
   - Long-press **SELECT / OK** (500ms hold) or press **MENU (☰)** on any app tile to open the quick actions sheet:
     - Pin to Top Dock / Remove from Top Dock
     - Hide App (can be restored anytime via Settings > Applications & Storage)
     - Manage App Info (clear data, clear cache, force stop, uninstall)

5. **Home Button Lock & Isolated Watcher Architecture**:
   - **Isolated Background Watcher (`:watcher` process)**:
     - Amazon Fire OS features a proprietary memory watchdog (`checkKillAppGoingIntoBg`) that forcibly terminates background third-party apps when Home is pressed to reclaim RAM for Amazon's stock launcher.
     - FireGlass solves this by decoupling `HomeWatcherService` into an isolated process (`android:process=":watcher"`). Because `:watcher` holds 0 activities/windows, Amazon's watchdog never kills it, ensuring 100% reliable interception in under 200ms.
   - **Dual-Architecture Fallback**:
     - **Foreground Service**: Runs with system `FullScreenIntent` bypass to instantly bring FireGlass forward.
     - **Detached Shell Daemon (`fireglass_daemon.sh`)**: Runs under ADB `shell` (UID 2000) listening to logcat events:
       - Intercepts Home button presses under 50ms and terminates background stock launcher renderers.
       - Executes hardware-level system commands: `ACTION_SLEEP` (`input keyevent 223`) and `ACTION_REBOOT` (`/system/bin/reboot`).
       - Native Fire OS fallbacks: Launches `HudActivity` for Sleep and `DeviceActivity` for Restart if the daemon is detached.

---

## 🛠️ Hardware & OS Compatibility

- **Primary Target**: Amazon Fire TV Stick (2nd Gen, 2016) — Codename `tank`, Model `AFTT`.
- **Target OS**: Fire OS 5.2.9.5 (Android 5.1.1 Lollipop, API Level 22).
- **Compatible Devices**:
  - Fire TV Stick 4K (mantis) / 4K Max (sheldon)
  - Fire TV Stick Lite / 3rd Gen (sheldonp)
  - Fire TV Cube (raven / gazelle)
  - Generic Android TV / Google TV boxes (API 22 through API 34).

---

## 📁 Repository Structure

```
FireTV/
├── launcher/
│   ├── src/main/
│   │   ├── AndroidManifest.xml          # Launcher intent filters & permissions
│   │   ├── java/com/firetv/fireglass/
│   │   │   ├── HomeActivity.java        # Main glassmorphic launcher & grid controller
│   │   │   ├── SettingsActivity.java    # 10-subsystem native settings hub
│   │   │   ├── GridAdapter.java         # High-performance tile adapter with LRU cache
│   │   │   ├── RoundedTileLayout.java   # GPU-accelerated squircle clipping layout
│   │   │   ├── GlassHighlight.java      # Dynamic glow border renderer
│   │   │   ├── AppLoader.java           # Package scanner with bloatware filter
│   │   │   ├── AppActionsDialog.java    # Long-press context action modal
│   │   │   ├── HomeWatcherService.java  # Foreground service interceptor
│   │   │   └── BootReceiver.java        # Auto-start on device power-on
│   │   ├── res/                         # Vector icons, selectors, layouts, strings
│   │   └── assets/fonts/Outfit.ttf      # Modern sans-serif typography
│   └── proguard-rules.pro               # R8 optimization, dead-code removal & stripping
├── bin/
│   ├── fireglass-v1.0.apk               # Final release APK (R8 optimized, 950 KB)
│   ├── fireglass_daemon.sh              # Detached Home button interceptor script
│   ├── start_fireglass_daemon.sh        # Installer & daemon supervisor
│   ├── platform-tools/adb               # Bundled Android Debug Bridge
│   └── tools/                           # Standalone toolchain (JDK 17, AAPT2, D8/R8)
└── build_fireglass.sh                   # Self-contained build pipeline (zero Gradle overhead)
```

---

## 🚀 Building From Source

FireGlass features a self-contained, reproducible build script (`build_fireglass.sh`) that compiles, links, optimizes, and signs the release APK using standalone Android build-tools and R8—without needing heavy Gradle daemons.

### Prerequisites
- macOS (arm64/x86_64) or Linux.
- OpenJDK 17 or OpenJDK 8.
- Android Build-Tools 33.0.2 + `android-28/android.jar`.

### Compilation Command
```bash
./build_fireglass.sh
```

**Build Stages:**
1. Resource compilation using `aapt2 compile`.
2. Resource linking and R.java generation using `aapt2 link`.
3. Java source compilation with `javac -source 1.8 -target 1.8`.
4. Bytecode optimization, tree-shaking, and ProGuard shrinking via `com.android.tools.r8.R8`:
   - Strips `Log.v`, `Log.d`, and `Log.i` debug calls for zero CPU overhead.
   - Enforces keep-rules for activities, custom views, and AndroidX components.
5. ZIP alignment using `zipalign -p 4`.
6. Cryptographic v1/v2 APK signing using `apksigner`.

Output: `bin/fireglass-v1.0.apk` (~950 KB).

---

## 📲 Installation on Fire TV Stick

### Step 1: Enable Developer Options & ADB Debugging on Fire TV
1. On your Fire TV, navigate to **Settings** > **My Fire TV** > **About**.
2. Highlight your device name (e.g. *Fire TV Stick*) and click **SELECT** 7 times until you see the toast: *"No need, you are already a developer"*.
3. Press **BACK**, select the newly revealed **Developer Options** menu.
4. Turn **ADB Debugging** to **ON**.
5. Turn **Apps from Unknown Sources** to **ON**.
6. Check your Fire TV's IP address in **Settings** > **My Fire TV** > **About** > **Network** (e.g. `192.168.1.50`).

---

### Method 1: Command Line via ADB (PC / Mac / Linux)

If you have ADB installed on your computer, this is the quickest method:

```bash
# 1. Connect to Fire TV over Wi-Fi
adb connect 192.168.1.50:5555

# 2. Download and install the release APK
adb install -r bin/fireglass-v1.0.apk

# 3. Launch FireGlass Home Screen
adb shell am start -n com.firetv.fireglass/.HomeActivity
```

To enable privileged Home button redirection and background watchdog bypass:
```bash
# Run the automated supervisor script
./bin/start_fireglass_daemon.sh
```

---

### Method 2: Direct on TV via Downloader App (No PC Required)

1. On your Fire TV, open the **Amazon Appstore** and search for **Downloader** (orange icon).
2. Install and open **Downloader**, and grant file storage permissions when prompted.
3. In the URL bar of Downloader, enter the direct GitHub Release link:
   ```
   https://github.com/shtompa/FireGlass/releases/latest/download/fireglass-v1.0.apk
   ```
4. Click **Go**. Downloader will fetch the ~950 KB release APK.
5. Click **Install**, then click **Open** to launch FireGlass.

---

### Method 3: Using an Android Phone (Easy Fire Tools)

1. Install **Easy Fire Tools** from the Google Play Store on your Android phone.
2. Make sure your phone is connected to the same Wi-Fi network as your Fire TV.
3. Open Easy Fire Tools, tap the **Search** icon in the top right to discover your Fire TV Stick, and tap to connect.
4. Accept the *"Always allow from this computer"* ADB prompt on your TV screen.
5. Download `fireglass-v1.0.apk` from [GitHub Releases](https://github.com/shtompa/FireGlass/releases) onto your phone.
6. In Easy Fire Tools, select **Custom APK File**, pick `fireglass-v1.0.apk`, and tap **Install**.

---

### ⚙️ Managing Launchers & Switching Back to Stock Amazon

FireGlass includes a built-in launcher switcher in Settings:
1. Open **Settings** in FireGlass (press the gear icon in the top bar or launch it from the grid).
2. Select **Default Launcher** (Card 7).
3. From the modal dialog, you can:
   - **Toggle Home Button Redirection**: Click to instantly pause redirection (`Home Button: Stock Amazon Launcher (Paused)`). Pressing Home will now open Amazon's stock launcher.
   - **Click again to re-arm**: Instantly resumes FireGlass protection (`Home Button: Redirect to FireGlass (Active)`).
   - **Switch to Stock Amazon Fire TV Home**: Pauses redirection and directly launches Amazon's stock interface.
   - **Switch to Sideloaded Launchers**: Discovers and launches any other sideloaded launchers (Wolf Launcher, Leanback, Projectivy).

---

## 🎮 Remote Control Reference

| Button | Action in FireGlass |
| :--- | :--- |
| **D-PAD Navigation** | Fluid 60 FPS directional focus change between app tiles and settings cards. |
| **SELECT / OK** | Launch the focused application or open the selected settings subsystem. |
| **LONG-PRESS SELECT** | Open the App Action Sheet (Launch, Manage Info, Uninstall). |
| **MENU (☰)** | Open the App Action Sheet for the selected app. |
| **BACK (↩)** | In Settings: return to Home screen. In Home: refocus first tile. |
| **HOME (⌂)** | Intercepted instantly; keeps you locked in FireGlass without loading Amazon ads. |

---

## 🛡️ Disclaimer

Free and open-source personal project. Shared as-is for personal use and experimentation without any warranty.
All trademarks and brand icons (YouTube, Netflix, Prime Video, JioHotstar, etc.) belong to their respective copyright holders.
