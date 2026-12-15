<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Air">

# Gimbo Air

**Files between PC and phone, without cables, cloud or account.**

One folder on the PC, one on the phone, always the same · only in your own Wi-Fi · free, no ads and no tracking

[Download](../../releases/latest) · [How it works](#how-it-works) · [Features](#features) · [Setup](#setup) · [Building](#building) · [Changelog](CHANGELOG.en.md)

<sub>Windows 10/11 (64-bit) · Android 8 and later · English and German</sub>

</div>

<p align="center"><img src="docs/en/handy-app.png" width="760" alt="Phone app: files, history, pairing"></p>
<p align="center"><img src="docs/en/pc.png" width="760" alt="PC: settings and tray"></p>

## How it works

1. **On the PC**, start Gimbo Air and choose a folder. It runs quietly in the tray.
2. **On the phone**, open the app. It finds the PC in your Wi-Fi by itself; both devices show the same number, confirm it once.
3. **Done.** Whatever you put into the folder on the PC lands on the phone, and the other way round. If a device was off, it catches up as soon as both are in the same Wi-Fi again, without opening the app.

## Features

| Area | What it does |
|---|---|
| **Folder** | Free choice on the PC and on the phone. Both sides stay the same, including changes, subfolders and deletions |
| **Pairing** | Like Bluetooth: the phone finds the PC in your Wi-Fi, both devices show the same number, confirm once. No account, no QR code |
| **Sync** | Right away when joining the Wi-Fi and while the app is open (changes on the PC arrive right away), up to 8 files at once, otherwise about every 15 minutes in the background. Interrupted transfers resume where they stopped |
| **Phone app** | File explorer for the Air folder with thumbnails and filters (photos, videos, music, documents, archives; every format is synced), history you can clear, “Share › Gimbo Air” from any app, “+” to add files |
| **Progress** | While transferring, a small window above the tray on the PC, a card in the app on the phone and a notification in the background. It disappears by itself and can be turned off on both sides |
| **PC** | Just a tray icon: a click shows the phone, the running transfer, the folder and the latest transfers, a right-click a small menu with pause. Plus a settings page; Windows Explorer is the real interface |
| **Safe** | Encrypted (TLS), paired devices only, no internet needed. Deleted files go to the recycle bin on the PC and stay 30 days in `.gimbo-papierkorb` on the phone (can be emptied by hand in the settings). If both sides change at once, both versions are kept. If very many files vanish at once, the app asks before deleting |

## Setup

1. **PC:** run `Gimbo-Air-Setup-….exe` from [Releases](../../releases/latest) (no administrator rights). On first start Windows asks whether Gimbo Air may use the network: **allow it for private networks**, otherwise the phone cannot find the PC.
2. **Phone:** open `Gimbo-Air-….apk` from [Releases](../../releases/latest) on the phone and install it (allow installing from this source the first time). The app asks for **access to all files** so the Air folder can be anywhere; files never leave your Wi-Fi.
3. On the phone tap **Find PC**, compare the number on both devices and confirm. Default folders: `C:\Users\<name>\Gimbo Air` on the PC and `Gimbo Air` in phone storage, both changeable any time.

**Good to know:** the PC has to be on with Gimbo Air running (setup adds it to autostart). Delete a file on the phone and it goes to the PC's recycle bin, and the other way round.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Air"></p>

## License and legal

- **License:** Gimbo Air is released under the [MIT License](LICENSE). You may use, change and share it as long as the copyright notice stays. The software comes without warranty.
- **Third parties:** The phone app contains AndroidX and Jetpack Compose by Google (Apache-2.0), the PC app the .NET runtime (MIT).
- **Privacy:** No telemetry, no account, no cloud. Files only travel directly between your devices in your own network.

## Building

**Windows** (.NET 10 SDK):

```powershell
dotnet publish windows/GimboAir.App -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=none -o publish
```

Result: `publish\GimboAir.exe`. Settings live in `%APPDATA%\Gimbo Air`. Setup: `iscc windows\installer\GimboAir.iss` (Inno Setup 6).

**Android** (JDK 17 and Android SDK, path in `android/local.properties`):

```powershell
cd android; ./gradlew assembleRelease
```

Result: `android/app/build/outputs/apk/release/app-release.apk`.

---

<div align="center"><sub>Made by <a href="https://github.com/Hiarni">Hiarni</a> · <a href="LICENSE">MIT License</a></sub></div>
