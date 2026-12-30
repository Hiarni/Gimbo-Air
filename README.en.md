<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Air">

# Gimbo Air

**Files between PC and phone, without cables, cloud or account.**

One folder on the PC, one on the phone, always the same · only in your own Wi-Fi · free, no ads and no tracking

![Version](https://img.shields.io/github/v/release/Hiarni/Gimbo-Air?label=Version&color=5b6cff)
![Windows](https://img.shields.io/badge/Windows-10%2F11-0078d4?logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0naHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmcnIHZpZXdCb3g9JzAgMCAyNCAyNCcgZmlsbD0nd2hpdGUnPjxwYXRoIGQ9J00zIDNoMThhMSAxIDAgMCAxIDEgMXYxMmExIDEgMCAwIDEtMSAxaC03djJoM3YySDd2LTJoM3YtMkgzYTEgMSAwIDAgMS0xLTFWNGExIDEgMCAwIDEgMS0xem0xIDJ2MTBoMTZWNXonLz48L3N2Zz4%3D&logoColor=white)
![Android](https://img.shields.io/badge/Android-8%2B-3ddc84?logo=android&logoColor=white)
![.NET](https://img.shields.io/badge/.NET_10-WPF-512bd4?logo=dotnet&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7f52ff?logo=kotlin&logoColor=white)
![License](https://img.shields.io/badge/License-GPL--3.0-f5a623)

[**Download**](../../releases/latest) · [**All versions**](../../releases) · [**Changelog**](CHANGELOG.en.md)

<sub>Windows 10/11 (64-bit), setup or portable ZIP · Android 8 and later · English and German</sub>

</div>

<p align="center"><img src="docs/en/handy-app.png" width="900" alt="Phone app: files, history, selection, settings"></p>
<p align="center"><img src="docs/en/pc.png" width="900" alt="PC: settings and tray"></p>

## Quick start

1. **PC:** run the [setup](../../releases/latest) (no admin rights) or unpack the portable ZIP (a single EXE), then choose a folder. If Windows asks about the network: **allow it for private networks**.
2. **Phone:** install and open the [APK](../../releases/latest). The setup asks for every permission once, on Xiaomi also Autostart and battery.
3. **Find PC**, confirm the same number on both devices. Done: whatever lands in one folder shows up in the other right away.

> SmartScreen warning: *More info* → *Run anyway*. Play Protect: *Install anyway*. Gimbo Air has no purchased certificate; updates are signed with the Gimbo key.

## Fast and light on battery

Files go straight from device to device, with no server on the internet. Your Wi-Fi sets the limit, not Gimbo Air.

- **Up to 8 files at once**, large ones resume where they stopped after an interruption.
- **Right away instead of every few minutes:** with “Always connected” a change reaches the other device in a moment.
- **Huge folders in the blink of an eye:** 20,000 files read in under one second instead of about 10 (compared on a PC).
- **No battery hog:** the PC speaks up when something happens, otherwise a sign of life every 4 minutes. Without Wi-Fi the app stays completely quiet.

| 1500 photos of 40 KB each | One after the other | Gimbo Air | |
|---|---:|---:|---|
| Phone → PC | 24 s | **2.3 s** | about 10 times faster |
| PC → phone | 9.9 s | **1.7 s** | about 6 times faster |

<sub>Built-in benchmark (`BenchTest`) with a Wi-Fi-like delay of 5 ms.</sub>

## Features

| Area | What it does |
|---|---|
| **Sync** | One folder per side, free choice, both directions including subfolders and deletions, even with the app closed |
| **Pairing** | Like Bluetooth: confirm the same number on both devices, no account, no QR code; both phone and PC need at least version 1.5.0 for it |
| **Camera upload** | If you like, photos and videos from the phone go to a folder of their own on the PC by themselves, one way only |
| **Phone app** | File explorer with search, thumbnails, filters, zoom and selection (share, copy, move, rename, delete); “Share › Gimbo Air” from any app, Quick Settings tile; portrait, landscape, tablet and large text |
| **PC** | Just a tray icon with progress and recent transfers, starts with Windows if you like; right-click › Send to › Gimbo Air in Explorer |
| **Recycle bin** | On the phone, deleted files stay as long as you set, from right away up to a year; on the PC they go to the Windows recycle bin. Where there is none (USB stick, network drive, very large files), Gimbo Air keeps them itself, also for as long as you set |
| **Updates** | Signed and checked, automatic on the PC if you like; changelog in both apps |

## What works, what doesn't

- **Works:** every file format, whole folders, very large files, thousands of photos.
- **Both devices on the same Wi-Fi:** on the road everything waits until you're back home. The PC has to be on with Gimbo Air running.
- **One PC per phone** and one folder per side.
- **If the phone can't find the PC,** the firewall is almost always blocking it: Gimbo Air needs TCP 47820 and UDP 47821 on the private network.
- **Xiaomi, Redmi, Poco:** without Autostart and “No restrictions” for the battery, HyperOS puts the app to sleep.

## You can rely on

- Encrypted (TLS), paired devices only, no cloud.
- If both sides change at once, both versions are kept. If two files with the same name arrive at once, both are kept. If very many files vanish at once, the app asks before deleting. If a folder is renamed, locked or currently missing, nothing is deleted on the other side.
- Updates are installed only after checking checksum and signature, never in the middle of a transfer.
- No account, no telemetry. Only connects to GitHub (updates); the files themselves stay in your Wi-Fi.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Air"></p>

## License

[GPL-3.0](LICENSE), without warranty: anyone who passes on a modified Gimbo Air must publish the source under the same license. Versions up to 1.3.3 are under MIT. Contains AndroidX and Jetpack Compose by Google (Apache-2.0) and the .NET runtime (MIT), whose terms apply. Only use it on your own devices and networks or with permission.

## Building

**Windows** (.NET 10 SDK, plus Inno Setup 6 with `iscc` in the PATH for the setup):

```powershell
dotnet publish windows/GimboAir.App -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=none -o publish
Rename-Item publish/GimboAir.exe "Gimbo Air.exe"; Copy-Item LICENSE publish/LICENSE.txt
iscc windows\installer\GimboAir.iss
```

**Android** (JDK 21 or newer, Android SDK):

```powershell
cd android; ./gradlew assembleRelease
```

---

<div align="center"><sub>Made by <a href="https://github.com/Hiarni">Hiarni</a> · <a href="LICENSE">GPL-3.0</a></sub></div>
