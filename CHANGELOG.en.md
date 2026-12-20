<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="CHANGELOG.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="72" alt="Gimbo Air">

# Changelog

**Everything new in Gimbo Air, latest version first.**

[README](README.en.md)

</div>

## 1.3.3

- Settings on the PC in two columns: everything at a glance, no scrolling

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-4.svg" alt="4 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Unpairing now only forgets the PC: camera upload, recycle bin, history and the one-time setup stay as you set them |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | At most one pairing window opens at a time, even if a device on the Wi-Fi sends many requests |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | A long transfer running next to many small ones stays visible in the progress, and an update waits until it is done |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | If a file on the PC can't be deleted (currently open), it no longer shows as deleted in the history |

</details>

## 1.3.2

- Recycle bin on the PC adjustable: how long deleted files stay in `.gimbo-papierkorb` (right away up to 1 year), shows count and size, open and empty it; it's now also cleaned up at start and every hour

## 1.3.1

- Calmer buttons: buttons, switches, checkmarks and selection on the phone and the PC in one muted color instead of the colorful gradient, like Gimbo Auth

## 1.3.0

- Much faster with large folders: the phone reads 20,000 files in 0.07 instead of 9 seconds, thumbnails and the screen stay smooth even with thousands of photos
- Recycle bin on the phone: choose how long to keep things, from right away up to a year
- “Sync now” spins until the sync is done and then tells you the result
- Pinch to zoom anywhere on the files screen, also next to and below the files

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-15.svg" alt="15 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If a file changes on the phone while an older version comes from the PC, it is no longer overwritten |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A file still growing on the PC (say, a recording) is fetched once it's done instead of over and over |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Daylight saving time on USB sticks and memory cards (FAT) no longer makes every file count as changed |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If the same file changes on both sides a second time, the sync no longer gets stuck |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If a file is open on the PC (say, in Excel), syncing no longer runs every second, and a conflict no longer keeps adding copies to both recycle bins |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If a file vanishes mid-sync, the connection no longer drops |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Hidden files on the PC are synced too |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | If the PC is paused, the phone no longer asks every second, which saves battery |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Files in a folder that was just created trigger a sync right away again |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Switching between two large folders no longer briefly shows the old contents |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Deleted files with the same name no longer overwrite each other in the recycle bin |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | If the app is closed mid-sync, there's less to catch up afterwards |
| <picture><img src="https://img.shields.io/badge/Camera_upload-F59E0B?style=flat-square" alt="Camera upload"></picture> | A different photo with a name already taken no longer replaces the old one on the PC, both are kept; a photo edited on the phone replaces exactly its old version |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Files too large for the Windows recycle bin are no longer deleted for good but go to `.gimbo-papierkorb` |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | If the phone leaves the Wi-Fi without signing off, the PC frees the connection after about two minutes |

</details>

## 1.2.4

- One-time setup on the phone: file access, notifications, battery, updates and, on Xiaomi, Autostart in one place, each permission only once; later under Settings › Permissions
- Phone app updates without confirming again from Android 12 on

## 1.2.3

- The phone reconnects to the PC on its own after deep sleep

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | After deep sleep, the phone reconnects on its own as soon as the network is free or the screen turns on, instead of minutes later or not at all |

</details>

## 1.2.2

- New icon without the small G, matching the Gimbo family on the website; Windows shows it right after the update

## 1.2.1

- On the phone, a slim line under the title shows the connection to the PC, leaving more room for your files

## 1.2.0

- Updates are signed with the Gimbo key: the PC program and the phone app only install updates with a valid signature

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | The in-app update only checked the size of the downloaded file, now it checks its checksum |

</details>

## 1.1.2

- Clicking the tray icon on the PC works even after days in the background, and the phone app shows progress only once

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-2.svg" alt="2 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | After a few days without a window, clicking the tray icon could fail with an error message until the program was restarted |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With the app open, progress showed twice: in the card at the top and again in a floating card at the bottom |

</details>

## 1.1.1

- Gimbo Air stays smooth with large folders and cleans up interrupted transfers on the PC by itself after a week

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-6.svg" alt="6 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | After turning on camera upload or choosing a new Air folder, new files with “Always connected” only went after up to 15 minutes instead of right away |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Interrupted transfers of large files stayed hidden on the PC and took up space |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With folders of thousands of files the app briefly stuttered after every sync |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Files deep in subfolders could not be deleted on the phone, and new versions from the PC never arrived |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With very many subfolders, opening the app briefly stuttered |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Files with very long names never arrived on the PC |

</details>

## 1.1.0

- PC notification: when files arrive from the phone, Windows briefly shows what came in at the bottom right; a click shows the file in Explorer. A whole batch of photos becomes one notification, can be turned off in the settings
- Icon with status: a coloured dot on the tray icon shows at a glance connected (green), transferring (blue) or paused (orange)
- Sorting on the phone by name, date or size, newest or largest first; the app remembers the choice
- List view: zoomed all the way in (− / + or two fingers), the explorer shows a list with name, size and date
- Videos stand out: ▶ with the length on every video tile
- Quick toggle: Gimbo Air as a tile in Quick Settings, one tap syncs, the status shows below
- Phone settings grouped more clearly, the camera upload shows how many files are already on the PC

## 1.0.0

- Camera upload: photos and videos from the phone (e.g. DCIM/Camera) go to the PC by themselves, into a folder of their own (Pictures › Gimbo Air Kamera). One way only, nothing comes back to the phone, and what you delete on the phone stays on the PC. Turn it on and off in the settings
- Storage full: if the phone has no room left, whatever still fits comes from the PC; the rest waits, and the top shows “Storage full · n from PC waiting” instead of a broken sync
- Search: the magnifier at the top searches the folder and its subfolders by name, also together with the filters
- Conflicts visible: if a file changes on both sides, the history now says so (both versions stay, the PC one with “(PC)”)
- Sharing no longer blocks: while Gimbo Air takes over a large video, the other app stays usable

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Switching to another app while a share was being taken over cancelled it and the file was missing |

</details>

## 0.4.8

- New phone icon without a border: the Air gradient fills the whole icon, with just the arrows on top. Round, square and in the share menu it now looks right
- Show files larger or smaller: with − and + next to the folder path or with two fingers, from 2 to 6 columns. The app remembers the size
- “What's new” now shows only the current version, all earlier ones sit below, ready to unfold

## 0.4.7

- The phone app installs over the previous version again: 0.4.6 still carried the internal version number of 0.4.5, so Android refused it. The number now comes from the version and can no longer be forgotten

## 0.4.6

- Share › Gimbo Air now also takes links and text: they land in the Air folder as a .txt file

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-4.svg" alt="4 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Files from WhatsApp, the gallery, the browser and other apps arrive again. Gimbo Air closed too early, before it was allowed to read them |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Apps that hand over shared files only the newer way are recognised |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Shared files without a name or extension get the right extension instead of arriving as “Datei” |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | If a file fails, Gimbo Air says so instead of silently doing nothing |

</details>

## 0.4.5

- History can be turned off: a “Keep history” switch on the phone and the PC, off clears the list of transfers right away
- On the PC all versions now open in their own scrollable window (“Show all versions …”), the settings only show the newest

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-6.svg" alt="6 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A file that can't be saved (e.g. open in Excel on the PC or with a very long name) is just skipped and retried later; before, it stopped the whole sync |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Two phones with the same name (e.g. the same model) both stay paired instead of unpairing each other |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | On USB drives and network drives, deleted files now go to .gimbo-papierkorb (30 days) instead of Windows deleting them for good without a recycle bin |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Deleting or moving in the app no longer skips the question when very many files are missing on the PC at the same time |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | “Always connected”: new files created during a sync (e.g. a photo during a long download) go to the PC right after it instead of up to 15 minutes later |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If the Air folder on the PC is on a USB drive (exFAT/FAT32), a file from the phone no longer comes back a second time |

</details>

## 0.4.4

- Updates right at the tray icon: right-click › Check for updates (with a short Windows notification) or Install update; an update found also shows in the window at the icon and in the tooltip

## 0.4.3

- Info card at the bottom of the phone and PC settings, like the rest of the Gimbo family: version, short description and a button to the project page on GitHub

## 0.4.2

- Every change is built into the app: the phone (settings) and the PC (program update) list every version under “What's new” to expand (the newest five, older ones on request), offline too and after updating

## 0.4.1

- “Always connected” saves battery: without Wi-Fi the phone doesn't even look for the PC, when the PC is off it asks less and less often, and on the home Wi-Fi it only wakes up about every 4 minutes instead of every 20 seconds, while changes still arrive right away

## 0.4.0

- Select files and folders on the phone (long press, one by one or all) and share, copy, move, rename or delete them; create new folders
- Add whole folders at once: on the phone via “+” with all subfolders, on the PC via right-click › Send to › Gimbo Air
- “Always connected”: the phone syncs right away even with the app closed and starts by itself after a restart; on Xiaomi, Redmi and Poco the app leads you to the settings needed for autostart and battery
- Updates like the rest of the Gimbo family: the phone app announces new versions and installs them with one tap, the PC program can install them by itself

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With the app closed, nothing arrived on some phones (e.g. Xiaomi with HyperOS) because the system put the background sync to sleep |

</details>

## 0.3.0

- Up to 8 files at once: many small files such as photos sync many times faster over Wi-Fi (measured 5 to 10 times)
- Less waiting per file: small files go to the PC without asking first, and half-done transfers on the phone sit right next to their target
- Changes on the PC reach the phone right away while the app is open, instead of the app asking every 3 seconds

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The progress window counted at most 30 finished files and kept starting over with many small files |

</details>

## 0.2.0

- Transfer progress: a small window above the tray on the PC, a card in the app on the phone and a notification in the background; it disappears by itself and can be turned off
- Right-click menu and click overview on the PC in the Air design, with the running transfer, speed and “Pause” right in the menu
- History can be cleared on the PC and on the phone; the phone's recycle bin shows count and size and can be emptied by hand
- New filters Music and Archives and own icons per file type (every format is still synced)
- New app icon on the phone: the arrows without the small G, bigger and clean in every icon shape

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Clicking the tray icon or “Settings” could crash the program; unexpected errors no longer close it but go to fehler.log |

</details>

## 0.1.0

- First version: one folder on the PC and one on the phone stay the same in your own Wi-Fi, both ways, without cloud or account
- Pairing like Bluetooth: the phone finds the PC, both show the same number, encrypted and with paired devices only
- Sync right away when joining the Wi-Fi and while the app is open, otherwise about every 15 minutes in the background; interrupted transfers resume
- Phone app in its own Air design: file explorer with thumbnails, history, “Share › Gimbo Air” and a freely chosen folder
- PC app in the tray with a click overview, pause, device list and a setup without administrator rights
- Deleted files go to the recycle bin, simultaneous changes keep both versions, many deletions at once are confirmed first
