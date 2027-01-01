<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="CHANGELOG.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="72" alt="Gimbo Air">

# Changelog

**Everything new in Gimbo Air, latest version first.**

[README](README.en.md)

</div>

## 1.5.2

- Thumbnails on the phone are now sharp, including tall screenshots, panoramas and videos
- Large files: after a Wi-Fi drop they continue right where they stopped, and what you move or delete in the meantime is no longer sent for nothing
- If a different stick is plugged into the PC or the Air folder is missing, the phone deletes nothing and tells you what's wrong
- Camera upload: photos and videos already saved are not sent to the PC again, and the first large upload no longer holds up other files

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-19.svg" alt="19 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Files-F59E0B?style=flat-square" alt="Files"></picture> | Thumbnails are now sharp: they are loaded to fit the tile size, including tall screenshots, panoramas and videos |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | If a large file is moved, deleted or changed while it is being transferred, the transfer now stops right away instead of sending all of it and then deleting it (both sides need the new version) |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | After a Wi-Fi drop, large files continue right where they stopped, even if the PC has not noticed the drop yet, and no longer hang for minutes when the PC goes to sleep |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A damaged or locked file no longer holds up the rest of the sync |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Free space is calculated correctly: a half-loaded file only counts with what is left, and several large uploads at once no longer fill up the PC drive |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Leftovers of interrupted transfers no longer take up space, and a conflict on a large file no longer downloads it again on every attempt |
| <picture><img src="https://img.shields.io/badge/Camera-EC4899?style=flat-square" alt="Camera"></picture> | If a photo was deleted on the phone and a sync ran after that, a new one with the same name no longer replaces the old one on the PC |
| <picture><img src="https://img.shields.io/badge/Camera-EC4899?style=flat-square" alt="Camera"></picture> | After pairing again or switching to the folder above, photos and videos already saved are not sent to the PC again |
| <picture><img src="https://img.shields.io/badge/Camera-EC4899?style=flat-square" alt="Camera"></picture> | Turning it off stops a running camera upload, turning it on uses your chosen folder again, and the first large upload no longer holds up other files |
| <picture><img src="https://img.shields.io/badge/Camera-EC4899?style=flat-square" alt="Camera"></picture> | If the camera folder on the phone is missing, the app now says so instead of silently saving nothing |
| <picture><img src="https://img.shields.io/badge/Folder-F97316?style=flat-square" alt="Folder"></picture> | If a different stick uses the same drive letter on the PC or the Air folder was created again, the phone no longer deletes anything but merges |
| <picture><img src="https://img.shields.io/badge/Folder-F97316?style=flat-square" alt="Folder"></picture> | If the Air folder on the PC is missing, the phone says exactly that instead of “not reachable”, and photos are still saved |
| <picture><img src="https://img.shields.io/badge/Folder-F97316?style=flat-square" alt="Folder"></picture> | A folder the phone cannot read at the moment no longer counts as deleted |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | Unpairing takes effect right away on both sides, even if the PC is paused or a file is being transferred |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | After pairing again, files of the same size with different content are recognized and both versions are kept |
| <picture><img src="https://img.shields.io/badge/Background-64748B?style=flat-square" alt="Background"></picture> | After an interruption or a PC restart, syncing continues by itself, and the phone no longer falls asleep during it with the screen off |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | Phone: if the install prompt is left or does not appear, the button stays and shows it again |
| <picture><img src="https://img.shields.io/badge/Updates-3B82F6?style=flat-square" alt="Updates"></picture> | PC: automatic updates wait until nothing is being transferred and no window is open, and without a network they try again soon instead of hours later |
| <picture><img src="https://img.shields.io/badge/Folder-F97316?style=flat-square" alt="Folder"></picture> | If the Air folder is on a NAS that is switched off, Gimbo Air on the PC still starts right away, and photos and unpairing keep working |

</details>

## 1.5.1

- Files with the same name arriving at the same time no longer overwrite each other: both are kept
- The phone app now also fits with large text, on small screens and in split screen
- The PC windows also fit at high scaling and on small screens

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-11.svg" alt="11 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | When two files with the same name arrive at the same time, e.g. when sharing, both are kept |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | The comparison number is fully visible right away on small and split screens too |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Changing the font size or connecting a keyboard while sharing no longer copies files twice |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Large text and small phones: “Delete” and the other selection buttons are always fully visible |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | The status next to the PC name, e.g. “3 not transferred”, is no longer cut off |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | File and folder names on small tiles are no longer cut off at the bottom |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Settings: with large text, buttons sit below the text instead of squeezing it |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Selection and pairing in progress survive a font size change |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The settings window fits the screen at 200% scaling too |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The tray window no longer sticks out at the top on small screens |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Uninstalling also removes a half-finished update download |

</details>

## 1.5.0

- Pairing is safer: the comparison number also protects against a device sitting in between on the Wi-Fi. New pairing needs both phone and PC up to date; existing pairings stay
- Missing, renamed or locked folders no longer delete anything on the other side
- What couldn't be transferred is named instead of showing “up to date”

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-44.svg" alt="44 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | The pairing window on the PC no longer allows with the Enter key |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | Cancelled on the phone: the PC window closes and the next try works right away |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | Unpairing, pausing and changing the folder on the PC take effect right away, even during a sync |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | Phone leaves the Wi-Fi while pairing: the window on the PC closes after 25 seconds |
| <picture><img src="https://img.shields.io/badge/Pairing-14B8A6?style=flat-square" alt="Pairing"></picture> | Tapping the PC twice no longer breaks pairing |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Saved on the PC while the phone is still sending other files: both versions stay instead of the PC one going to the recycle bin |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A file the PC can't store (drive full, over 4 GB on a FAT32 stick, no write access) no longer stops the sync |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Air folder on the PC renamed or drive missing: it is no longer created empty, the phone keeps all files |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A subfolder Windows can't read right now no longer counts as deleted on the phone |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | USB stick or network drive reconnected: changes reach the phone right away again |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Files with a very long path (260 characters or more) can be deleted and replaced from the phone |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | A dropped connection can no longer make the PC unreachable |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Many files deleted on the go or a big folder renamed: the PC follows later without asking |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Deleted on the PC, edited on the phone at the same moment: the edited file stays |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Big file changed on both sides and too little space on the phone: everything else still syncs |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Wi-Fi drops right after a transfer: no more duplicate “(PC)” file with the same content |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Files that can't be transferred are named instead of “Everything up to date”; invalid names are adjusted when adding |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Folder changed during a sync: the new one syncs right after |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Files locked on the PC are named on the phone instead of “up to date” |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Choosing another folder while a network drive isn't responding: nothing gets deleted on the phone |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Air folder renamed or deleted on the phone: everything stays on the PC and the phone loads it again |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Names that differ only in upper and lower case are synced |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | Helper files such as Thumbs.db or desktop.ini on the phone are quietly skipped |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | “Sync anyway” also works while a sync is running |
| <picture><img src="https://img.shields.io/badge/Sync-8B5CF6?style=flat-square" alt="Sync"></picture> | File deleted on the phone whose name has different upper and lower case on the PC: it no longer comes back |
| <picture><img src="https://img.shields.io/badge/Camera_upload-F59E0B?style=flat-square" alt="Camera upload"></picture> | PC changed while photos are still uploading: the new PC still gets all of them |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Rotating and switching between light and dark keep the folder, selection and a running pairing |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Files added with “+” show right away, even without the PC; if something fails, it tells you |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Folders always open at the top, going back returns to where you were |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Sharing very many files at once no longer closes the app |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Search › “All” › delete or move also works when a folder and files inside it are selected |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | If copying fails (storage full), no partial file goes to the PC anymore |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Tile and notification tell you when files weren't transferred |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Landscape on narrow phones: “Delete” and “Settings” are no longer cut off |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Shared links with a preview picture arrive as a link, not just the picture |
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Other apps can no longer get private Gimbo Air data through “Share” |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The window at the tray icon shows “connected” as long as the phone is really there |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Interrupted transfers show “interrupted” instead of “done” in the progress window |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The PC settings open right away even if a network drive is missing |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Uninstalling closes Gimbo Air and also removes the “Send to” entry |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | If the settings file is briefly locked at startup, pairings and folders are no longer lost |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Automatic updates also wait if a transfer starts while downloading |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Read-only files are now removed from the Gimbo Air recycle bin too |
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | “Change” opens the folder picker even if the previous network drive is missing |

</details>

## 1.4.0

- Landscape and tablet: side bar with “+”, nothing sits under the notch or system bars anymore
- More room used: more columns in the grid; Connect, Setup and folder picker in two columns

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-2.svg" alt="2 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | A long folder path above the files stays on one line and scrolls sideways, the current folder is always visible |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | Landscape side bar: “Settings” gets smaller with large system fonts instead of being cut off |

</details>

## 1.3.4

- New license: GPL-3.0 (versions up to 1.3.3 stay MIT)
- Built with the latest Android libraries

## 1.3.3

- PC settings in two columns, everything at a glance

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

- Recycle bin on the PC adjustable: how long to keep, open and empty

## 1.3.1

- Calmer single-colour buttons and switches on phone and PC

## 1.3.0

- Much faster with large folders, smooth even with thousands of photos
- Phone recycle bin: keep from right away up to a year
- “Sync now” shows the result; pinch to zoom anywhere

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

- One-time setup of all permissions on the phone
- Updates without asking again from Android 12 on

## 1.2.3

- Phone reconnects by itself after deep sleep

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | After deep sleep, the phone reconnects on its own as soon as the network is free or the screen turns on, instead of minutes later or not at all |

</details>

## 1.2.2

- New icon without the small G

## 1.2.1

- Slim connection line on the phone, more room for files

## 1.2.0

- Updates signed with the Gimbo key and checked

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | The in-app update only checked the size of the downloaded file, now it checks its checksum |

</details>

## 1.1.2

- Tray icon click works even after days, progress shown only once on the phone

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-2.svg" alt="2 bug fixes – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | After a few days without a window, clicking the tray icon could fail with an error message until the program was restarted |
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With the app open, progress showed twice: in the card at the top and again in a floating card at the bottom |

</details>

## 1.1.1

- Smooth with large folders, interrupted transfers are cleaned up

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

- PC notification for new files, tray icon with status
- Sorting, list view and video length on the phone
- Quick Settings tile

## 1.0.0

- Camera upload from phone to PC
- Search, visible conflicts and syncing when storage is full

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Sharing-EC4899?style=flat-square" alt="Sharing"></picture> | Switching to another app while a share was being taken over cancelled it and the file was missing |

</details>

## 0.4.8

- New borderless phone icon, show files larger or smaller

## 0.4.7

- Phone app installs over the previous version again

## 0.4.6

- Share › Gimbo Air also takes links and text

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

- History can be turned off, all versions on the PC in their own window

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

- Updates right at the tray icon

## 0.4.3

- Info card with GitHub link in the settings

## 0.4.2

- Changelog built into both apps

## 0.4.1

- “Always connected” saves battery

## 0.4.0

- Select, share, copy, move, rename and delete on the phone
- Send whole folders
- “Always connected” also syncs in the background
- Updates in both apps

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/Phone-10B981?style=flat-square" alt="Phone"></picture> | With the app closed, nothing arrived on some phones (e.g. Xiaomi with HyperOS) because the system put the background sync to sleep |

</details>

## 0.3.0

- Up to 8 files at once, changes reach the phone right away

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | The progress window counted at most 30 finished files and kept starting over with many small files |

</details>

## 0.2.0

- Transfer progress on both sides
- History and recycle bin can be emptied, new filters and app icon

<details>
<summary><picture><img align="absmiddle" src="https://cdn.jsdelivr.net/gh/Hiarni/Gimbo-Air@main/docs/badges/fix-en-1.svg" alt="1 bug fix – Show list"></picture></summary>

<br>

| Area | What is better now |
|:--|:--|
| <picture><img src="https://img.shields.io/badge/PC-3B82F6?style=flat-square" alt="PC"></picture> | Clicking the tray icon or “Settings” could crash the program; unexpected errors no longer close it but go to fehler.log |

</details>

## 0.1.0

- First version: a folder on PC and phone stay the same over Wi-Fi
- Pairing like Bluetooth, encrypted
