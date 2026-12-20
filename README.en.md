<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Air">

# Gimbo Air

**Files between PC and phone, without cables, cloud or account.**

One folder on the PC, one on the phone, always the same · only in your own Wi-Fi · free, no ads and no tracking

[Download](../../releases/latest) · [How it works](#how-it-works) · [Fast and light on battery](#fast-and-light-on-battery) · [Features](#features) · [Setup](#setup) · [Building](#building) · [Changelog](CHANGELOG.en.md)

<sub>Windows 10/11 (64-bit) · Android 8 and later · English and German</sub>

</div>

<p align="center"><img src="docs/en/handy-app.png" width="900" alt="Phone app: files, history, selection, settings"></p>
<p align="center"><img src="docs/en/pc.png" width="900" alt="PC: settings and tray"></p>

## How it works

1. **On the PC**, start Gimbo Air and choose a folder. It runs quietly in the tray.
2. **On the phone**, open the app. It finds the PC in your Wi-Fi by itself; both devices show the same number, confirm it once.
3. **Done.** Whatever you put into the folder on the PC lands on the phone, and the other way round. If a device was off, it catches up as soon as both are in the same Wi-Fi again, without opening the app.

## Fast and light on battery

Gimbo Air sends files straight from device to device, with no detour through a server on the internet. So your own Wi-Fi sets the limit, not Gimbo Air.

- **Up to 8 files at once.** Many small files such as photos go many times faster than one after the other.
- **Right away instead of every few minutes.** With “Always connected” a change on the PC reaches the phone in a moment, and the other way round.
- **No needless round trips.** Small files go without asking first, large ones resume where they stopped after an interruption instead of starting over.
- **Huge folders in the blink of an eye.** The phone reads its folder with a single system call per file: 20,000 files in 0.07 instead of 9 seconds (measured on the PC, with identical results). Every sync and the camera upload benefit.
- **Smooth even with thousands of photos.** Thumbnails are made at most three at a time, folders you visited are back instantly, and during a transfer the app redraws at most ten times a second instead of hundreds.
- **Nothing sent for nothing.** If a file on the PC is still growing (say, a recording), the phone fetches it once it's done instead of loading it in full on every sync and throwing it away.
- **No built-in brake.** Photos and videos are already compressed, so Gimbo Air doesn't pack them again. A single large file runs at 350 to 600 MB/s locally, faster than any Wi-Fi.

**Measured** with 1500 photos of 40 KB each and a Wi-Fi-like delay (5 ms):

| Direction | Before (one after the other) | Gimbo Air | |
|---|---:|---:|---|
| Phone → PC | 24 s | **2.3 s** | about 10 times faster |
| PC → phone | 9.9 s | **1.7 s** | about 6 times faster |

<sub>Measured with the built-in benchmark (`BenchTest` in the phone app, compared with version 0.2.0). How fast it is for you depends mostly on your Wi-Fi.</sub>

**Instant, and still no battery hog.** “Always connected” is built so the phone is asleep almost all the time:

- **The PC speaks up, not the phone.** Instead of asking again and again, the phone keeps one line to the PC open. The PC answers as soon as something changes, otherwise only with a short sign of life every 4 minutes. That's about 360 small signs of life a day instead of thousands of requests.
- **Completely quiet on the go.** Without Wi-Fi, Gimbo Air doesn't even look for the PC and leaves the mobile radio alone. Only when Android reports “Wi-Fi connected” does the app wake up again.
- **Back right after deep sleep.** When the screen turns on or Android frees the network again, the phone checks in with the PC at once instead of waiting out a pause.
- **PC off? Then it gets quieter.** If the PC can't be reached, the phone asks less and less often, at most every 2 minutes. If it's reachable but paused, it waits half a minute instead of asking every second.
- **Android reports new files itself.** A system folder watcher speaks up when something is added on the phone. No scanning on a timer.

## Features

| Area | What it does |
|---|---|
| **Folder** | Free choice on the PC and on the phone. Both sides stay the same, including changes, subfolders and deletions |
| **Pairing** | Like Bluetooth: the phone finds the PC in your Wi-Fi, both devices show the same number, confirm once. No account, no QR code |
| **Sync** | With “Always connected” right away in both directions, even with the app closed and after a restart (a quiet ongoing notification keeps Gimbo Air awake). Up to 8 files at once; interrupted transfers resume where they stopped |
| **Camera upload** | If you like, photos and videos from the phone (e.g. DCIM/Camera) go to the PC by themselves, into a folder of their own (Pictures › Gimbo Air Kamera). One way only: nothing comes back to the phone, and what you delete on the phone stays on the PC |
| **Phone app** | A slim line under the title shows with a colored dot whether the PC is connected, and a thin bar while transferring. File explorer for the Air folder with search (subfolders too), thumbnails (videos with length), sorting by name, date or size, adjustable size down to a list (− / + or two fingers, anywhere on the screen) and filters (photos, videos, music, documents, archives; every format is synced). Long press selects: share, copy, move, rename, delete. “+” adds files, whole folders with subfolders or a new folder, “Share › Gimbo Air” works from any app, links and text too (saved as .txt). The “Sync now” button spins until everything is through and then tells you the result (“Everything up to date”, “3 files synced”, “PC not reachable”). Plus a Quick Settings tile that syncs with one tap |
| **Progress** | While transferring, a small window above the tray on the PC, at the top of the app on the phone and a notification in the background. It disappears by itself and can be turned off on both sides. The history of recent transfers can be turned off on both devices too |
| **PC** | Just a tray icon, a coloured dot shows connected, transferring or paused. When something arrives from the phone, Windows briefly says so, a click shows the file. A click on the icon shows the phone, the running transfer, the folder and the latest transfers, a right-click a small menu with pause and updates. Plus a settings page; Windows Explorer is the real interface, with right-click › Send to › Gimbo Air for files and whole folders |
| **Updates** | The phone app announces new versions and installs them with one tap, from Android 12 on without asking again. The PC program checks every 6 hours and can install updates by itself, never in the middle of a transfer; also right-click the tray icon › Check for updates. Both install an update only after checking its SHA-256 checksum and its signature with the Gimbo key. Every change is listed in both apps under “What's new” (on the PC in its own window) |
| **Safe** | Encrypted (TLS), paired devices only, no internet needed. Deleted files go to the recycle bin on the PC (on USB and network drives, which have none, and for files too large for the Windows recycle bin, in `.gimbo-papierkorb`, kept as long as you set, 30 days by default) and to `.gimbo-papierkorb` on the phone: you choose how long, from right away up to a year (30 days by default), and can empty it by hand. If the camera upload sends a different photo under a name that's already taken, the PC keeps both. If both sides change at once, both versions are kept and the history shows it. If the phone is full, whatever fits comes, the rest waits. If very many files vanish at once, the app asks before deleting |

## Setup

1. **PC:** run `Gimbo-Air-Setup-….exe` from [Releases](../../releases/latest) (no administrator rights). On first start Windows asks whether Gimbo Air may use the network: **allow it for private networks**, otherwise the phone cannot find the PC.
2. **Phone:** open `Gimbo-Air-….apk` from [Releases](../../releases/latest) on the phone and install it (allow installing from this source the first time). On first start the app shows a **setup** with everything it needs: **access to all files** (so the Air folder can be anywhere), notifications, battery without restrictions, installing updates and, on Xiaomi, Autostart. Confirm each permission once and the app never asks again; files never leave your Wi-Fi.
3. On the phone tap **Find PC**, compare the number on both devices and confirm. Default folders: `C:\Users\<name>\Gimbo Air` on the PC and `Gimbo Air` in phone storage, both changeable any time.

> If Windows shows a SmartScreen warning: *More info* → *Run anyway*. If Play Protect warns on the phone: *Install anyway*. Gimbo Air is open source and not signed with a purchased certificate, so Windows and Google don't know it yet. The SHA-256 checksums of all files are in the release notes, and since 1.2.0 they are also signed with the Gimbo key.

**Xiaomi, Redmi, Poco (HyperOS/MIUI):** the system is especially keen to put background apps to sleep. That is why the setup also leads to **Autostart** and **battery** (choose “No restrictions”); later any time under **Settings › Permissions**.

**Good to know:** the PC has to be on with Gimbo Air running (setup adds it to autostart). Delete a file on the phone and it goes to the PC's recycle bin, and the other way round. For updates the PC program needs access to GitHub; a firewall that blocks outgoing connections has to allow Gimbo Air.

**Phone can't find the PC although both are on the same Wi-Fi?** Almost always the PC's firewall is blocking it. Gimbo Air has to be allowed to accept incoming connections on the private network (usually TCP 47820 and UDP 47821; easiest is a rule for the program itself). This also applies to firewalls like Gimbo Wall: once it is closed, the Windows Firewall takes over again with its own rules.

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
