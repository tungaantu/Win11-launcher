<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Min%20SDK-28%20(Pie)-blue?style=for-the-badge" />
  <img src="https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-blue?style=for-the-badge" />
  <img src="https://img.shields.io/badge/License-Proprietary-red?style=for-the-badge" />
</p>

<h1 align="center">🪟 Win11 Launcher</h1>

<p align="center">
  <strong>A modern, feature-rich Android launcher inspired by the Windows 11 desktop experience.</strong>
  <br />
  <em>Bring the elegance of Windows 11 to your Android device.</em>
</p>

<p align="center">
  <a href="#-features">Features</a> •
  <a href="#-screenshots">Screenshots</a> •
  <a href="#%EF%B8%8F-tech-stack">Tech Stack</a> •
  <a href="#-getting-started">Getting Started</a> •
  <a href="#-project-structure">Project Structure</a> •
  <a href="#-license">License</a>
</p>

---

## ✨ Features

### 🖥️ Desktop Experience
- **Windows 11-style home screen** with draggable desktop icons and auto-grid alignment
- **Custom wallpaper support** — 6+ built-in gradient wallpapers or pick from your gallery
- **Desktop context menu** — right-click-style long-press menu (View, Sort, Refresh, Personalize)
- **Edge-to-edge display** with proper system bar inset handling

### 📋 Start Menu
- **Centered start menu** with frosted glass aesthetic
- **Pinned apps grid** — quick access to your favorite apps
- **Recommended section** — recently used apps at a glance
- **Real-time search** — instantly filter all installed apps
- **Customizable** — column count, background color, transparency slider

### 📌 Taskbar
- **Windows 11-style taskbar** with Start button, Search, Widgets, and pinned apps
- **System tray** with Wi-Fi, battery indicators, and live clock
- **Configurable alignment** — Left or Center layout
- **Pin/Unpin apps** via long-press context menu

### 🧩 Desktop Widgets
- **Clock widget** — large, elegant time and date display
- **Weather widget** — time-of-day based weather with emoji icons
- **Search widget** — Google search bar styled like Windows 11
- **Slide animations** — smooth reveal/hide with interpolators
- **Toggle individually** — enable/disable each widget from Settings

### 📁 File Manager
- **Windows Explorer-inspired** file browser with sidebar navigation
- **6 view modes** — Extra Large Icons, Large Icons, Medium Icons, Small Icons, List, Details, Tiles
- **Drive detection** — shows storage volumes with capacity progress bars
- **Quick navigation** — Desktop, Documents, Downloads, Music, Pictures, Videos
- **Sort by** Name, Date, Type, or Size
- **File type icons** — distinct icons for APK, Archive, Audio, Document, Image, PDF, Video

### 🎨 Personalization Settings
| Setting | Options |
|---------|---------|
| **Wallpaper** | 6+ built-in gradients, system wallpaper, browse from device |
| **Accent Color** | 12 color choices with live preview |
| **Icon Size** | Adjustable via SeekBar (24dp–64dp) |
| **Taskbar Alignment** | Left / Center |
| **Start Menu Columns** | 3 / 4 / 5 / 6 |
| **Start Menu Transparency** | Full range slider (0–100%) |
| **Start Menu Background** | 8 dark color presets |
| **Widgets** | Toggle Clock / Weather / Search individually |
| **Gestures** | Swipe up for Start Menu, Double-tap to sleep |
| **Recommended Section** | Show / Hide toggle |

### 👆 Gestures
- **Swipe up** — open Start Menu
- **Swipe down** — close Start Menu
- **Single tap** — dismiss open menus & widgets
- **Long press** — desktop context menu
- **Drag & drop** — reposition desktop icons with auto grid-snap

---

## 📸 Screenshots

> _Screenshots coming soon — build and run the app to see the Windows 11 experience on your Android device!_

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| **Language** | Kotlin 100% |
| **UI Framework** | AndroidX + Material Components 3 |
| **Layouts** | ConstraintLayout, RecyclerView, CardView |
| **Window Management** | WindowCompat (Edge-to-Edge), WindowInsetsCompat |
| **Storage** | SharedPreferences, File API, FileProvider |
| **Image Loading** | BitmapFactory + Content Resolver |
| **Build System** | Gradle 9.1 + Kotlin DSL + Version Catalog |
| **Min SDK** | API 28 (Android 9.0 Pie) |
| **Target SDK** | API 35 (Android 15) |

### Dependencies

```
androidx.core:core-ktx:1.10.1
androidx.appcompat:appcompat:1.6.1
com.google.android.material:material:1.10.0
androidx.constraintlayout:constraintlayout:2.1.4
androidx.recyclerview:recyclerview:1.3.2
androidx.cardview:cardview:1.0.0
```

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Ladybug (2024.x) or later
- **JDK 11** or higher (bundled with Android Studio)
- **Android SDK** API 35 installed
- An Android device or emulator running **API 28+**

### Build & Run

```bash
# 1. Clone the repository
git clone https://github.com/tungaantu/Win11-launcher.git

# 2. Open in Android Studio
#    File → Open → select the project folder

# 3. Sync Gradle
#    Android Studio will auto-sync. If not: File → Sync Project with Gradle Files

# 4. Run the app
#    Select a device/emulator → Click ▶ Run
```

### Build via Command Line

```bash
# Set JAVA_HOME if needed (Windows)
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr

# Build debug APK
./gradlew assembleDebug

# Output APK location
# app/build/outputs/apk/debug/app-debug.apk
```

### Set as Default Launcher

1. Install and open the app
2. You'll be prompted to set Win11 Launcher as your default home app
3. Alternatively: **Settings → Apps → Default apps → Home app → Win11 Launcher**

---

## 📂 Project Structure

```
Win11-Launcher/
├── app/
│   ├── build.gradle.kts              # App-level build config
│   ├── src/main/
│   │   ├── AndroidManifest.xml        # Permissions, activities, intent filters
│   │   ├── java/com/tap/win11launcher/
│   │   │   ├── LauncherActivity.kt    # Main home screen (desktop, taskbar, start menu, widgets)
│   │   │   ├── AllAppsActivity.kt     # Full app drawer with search
│   │   │   ├── FileManagerActivity.kt # Windows Explorer-style file manager
│   │   │   ├── DesktopSettingsActivity.kt  # Personalization settings
│   │   │   ├── AppUtils.kt           # App query & launch utilities
│   │   │   ├── WallpaperUtils.kt     # Built-in wallpaper gradients
│   │   │   ├── AppInfo.kt            # App data model
│   │   │   ├── FileItem.kt           # File data model
│   │   │   ├── PinnedAppsAdapter.kt   # Start menu pinned apps grid
│   │   │   ├── RecommendedAdapter.kt  # Start menu recommended apps
│   │   │   ├── AllAppsAdapter.kt      # All apps list adapter
│   │   │   ├── TaskbarAppsAdapter.kt  # Taskbar pinned apps
│   │   │   ├── FileAdapter.kt        # File browser multi-view adapter
│   │   │   └── DriveAdapter.kt       # Storage drive cards
│   │   └── res/
│   │       ├── drawable/              # 60+ vector drawables & backgrounds
│   │       ├── layout/                # 15 XML layouts
│   │       ├── values/                # Colors, strings, themes, dimensions
│   │       └── mipmap-*/             # App launcher icons
├── gradle/
│   ├── libs.versions.toml             # Version catalog
│   └── wrapper/
├── build.gradle.kts                   # Root build config
├── settings.gradle.kts
├── LICENSE
└── README.md
```

---

## 🎯 App Architecture

```
┌──────────────────────────────────────────────────┐
│                 LauncherActivity                  │
│  ┌─────────┐  ┌──────────┐  ┌─────────────────┐ │
│  │ Desktop  │  │  Start   │  │    Taskbar      │ │
│  │  Area    │  │  Menu    │  │ ┌─────┬────────┐│ │
│  │┌───────┐ │  │┌────────┐│  │ │Start│ Pinned ││ │
│  ││Widgets│ │  ││ Pinned ││  │ │Btn  │  Apps  ││ │
│  │└───────┘ │  ││  Apps  ││  │ └─────┴────────┘│ │
│  │┌───────┐ │  │├────────┤│  │ ┌──────────────┐│ │
│  ││ Icons │ │  ││Recomm- ││  │ │  System Tray ││ │
│  │└───────┘ │  ││ ended  ││  │ │  WiFi│🔋│🕐  ││ │
│  └─────────┘  │└────────┘│  │ └──────────────┘│ │
│               └──────────┘  └─────────────────┘ │
└──────────────────────────────────────────────────┘
         │                │               │
    ┌────▼────┐    ┌──────▼──────┐  ┌─────▼─────┐
    │ Desktop │    │  AllApps    │  │  Desktop   │
    │Settings │    │  Activity   │  │  Settings  │
    │Activity │    └─────────────┘  │  Activity  │
    └─────────┘                     └────────────┘
         │
    ┌────▼────────┐
    │    File     │
    │   Manager   │
    │  Activity   │
    └─────────────┘
```

---

## 📋 Permissions

| Permission | Reason |
|-----------|--------|
| `QUERY_ALL_PACKAGES` | Enumerate all installed apps for Start Menu & App Drawer |
| `READ_EXTERNAL_STORAGE` | File Manager access to storage |
| `WRITE_EXTERNAL_STORAGE` | File Manager write operations |
| `READ_MEDIA_IMAGES` | Gallery wallpaper selection (API 33+) |
| `MANAGE_EXTERNAL_STORAGE` | Full file system access for File Manager |

---

## 🤝 Contributing

This project is under a **proprietary license**. Contributions are welcome via issues and pull requests, but please read the [LICENSE](LICENSE) before contributing. All contributions become subject to the project's license terms.

---

## 📄 License

This project is licensed under a **Proprietary License** — see the [LICENSE](LICENSE) file for details.

**In summary:**
- ✅ You may view and study the source code
- ✅ You may build and use the app for personal, non-commercial purposes
- ❌ You may **not** modify and redistribute the code
- ❌ You may **not** use this code for commercial purposes
- ❌ You may **not** publish derivative works

---

<p align="center">
  <strong>Built with ❤️ using Kotlin & Android</strong>
  <br />
  <sub>© 2026 Win11 Launcher. All rights reserved.</sub>
</p>
