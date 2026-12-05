# MintDroid — Linux Mint Cinnamon Launcher for Android

MintDroid recreates the **Linux Mint Cinnamon (`Mint-Y Dark`)** desktop experience as a native Android Home Launcher (`CATEGORY_HOME`).

## Key Features
- **System Home Launcher Only**: Registers `android.intent.category.HOME` (without `CATEGORY_LAUNCHER`) so it does not clutter your previous launcher's app drawer, and excludes itself from its own desktop & Cinnamon Start Menu.
- **Authentic Cinnamon Desktop**:
  - Selectable Linux Mint wallpapers (`Mint-Y Dark Geometric`, `Mint Leaf Classic`, `Vera Emerald`, `Wilma Waves`).
  - Draggable, minimizable, maximizable, closable multi-window desktop (`CinnamonWindowFrame`).
  - Bottom Cinnamon Panel with **LM Menu**, quick launchers, window task tabs, **Wi-Fi**, **Audio/Mic**, **Battery**, and **Clock + Calendar** popups.
  - 3-column Cinnamon Start Menu with category filters, live search, real Android app launching, and long-press **Pin to Desktop**.
- **Built-in Mint Apps**:
  - **Nemo File Manager**: Browse `/sdcard`, create/rename/delete folders, view images in Mint Image Viewer, open files via `FileProvider`.
  - **Mint Terminal**: Interactive terminal with `neofetch`, filesystem commands, app launcher (`apps`, `launch`), and Android `/system/bin/sh` execution.
  - **Mint Camera**: Built-in CameraX preview & photo capture saved to `Pictures/MintDroid/`.
  - **Sound Recorder**: Live audio amplitude waveform, AAC `.m4a` recording, and playback.
  - **Mint Connect (Wi-Fi Pairing)**: Local HTTP server (`http://<phone-ip>:8765`) with 6-digit PIN pairing for LAN file upload/download, desktop notifications, app launching, Wireless ADB shortcut, and user-consented `MediaProjection` screen mirroring.

## Activating MintDroid as Home Screen
1. Build or download the APK from **GitHub Actions** (`Actions → Build MintDroid APK`) or **Releases** (`latest-build`).
2. Install `app-debug.apk` or `app-release.apk` on your Android device.
3. Open **Android Settings → Apps → Default apps → Home app** and select **MintDroid**.
4. Inside MintDroid, open **System Settings** to grant **Camera**, **Microphone**, **All Files (Folders)**, and **Wi-Fi/Location** permissions.
