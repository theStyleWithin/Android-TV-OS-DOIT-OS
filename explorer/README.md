# Doit explorer

The file manager for DOIT OS, a first version modelled on KDE's Dolphin. See
[the roadmap](../docs/ROADMAP.md#doit-explorer-planned).

**Status: it compiles, its file logic passes tests on a computer, and much of it
has been tried on the Android 15 emulator. It has not been run on a SHIELD or on
DOIT OS.** DOIT OS does not build it yet: this folder has no `Android.bp`.

[**Guide with screenshots**](GUIDE.md), including what was and was not tried.

Java and the Android framework only, with no libraries in the app.

## In this version

- Places sidebar, with box storage and USB drives.
- Icons, Compact and Details views, zoom, sorting and hidden files.
- Tabs, split view, breadcrumb or typed path, back, forward and up.
- Info panel with actions.
- Copy, move, rename, new folder, delete and multi-select.
- A Trash on each drive, with restore.
- Zip and unzip.
- Open with another app.
- Search of file names, on this box and its drives only.
- Mouse, keyboard and controller input.

## Planned, not built

Each needs support from DOIT OS, or is left for later.

| Part | What happens now |
|---|---|
| Installing an APK, parent approval | The file stays on standby; nothing installs |
| Telling an adult account from a child's | Every account counts as unknown |
| Shared folder between accounts | Says it is planned |
| Network shares | Says it is planned; the app has no network access |
| Terminal panel | Says it is planned |
| Ejecting and formatting drives | Not offered |
| Jobs that carry on after the app closes | Closing the app cancels the job |
| Thumbnails, drag and drop, folder merging, remembered tabs | Not built |

The Compact view fills row by row, not column by column as in Dolphin.

## Offline

DOIT OS is offline and ships no browser. This app has no web search, no web links
and no `INTERNET` permission. A test fails if the permission is added.

## Keeping files safe

- Nothing is overwritten without asking. **Replace** sends the old item to the
  Trash.
- A copy is made under a temporary name, read back and compared, then named. The
  read back may come from memory, so it does not prove what is on the drive.
- A move between drives removes only the files it copied and checked.
- A zip with an unsafe path in it is refused whole, and so is one with too many
  items, folders or empty files.
- A USB drive has one Trash, in `.doit-trash` on the drive. **Any account that
  uses the drive sees it** and can restore or delete what is in it, including
  what another account put there.
- App packages are never installed or handed to another app from here. This is
  not a security boundary: DOIT OS itself has to stop a child installing.

## Leftovers after a crash

If the box loses power, a drive is pulled or the app is killed during a copy,
move, zip or unzip, a hidden `.doit-part-...` file or folder can stay in the
destination. The original is not removed before the copy is complete. The app
does **not** delete these on its own: on a shared drive one could belong to a job
that is still running. Turn on **Show hidden files** and delete them yourself
once nothing is running.

A hidden `.doit-rename-...` item is different. It is your own file, caught in the
middle of a change of capital letters. Rename it; do not delete it.

## Controls

| Action | Keyboard | Controller | Mouse |
|---|---|---|---|
| Open | Enter | A | Double click |
| Select more | Space | X, or hold A | Ctrl or Shift and click |
| Menu | Menu | Y or Start | Right click |
| Back | Back, Alt+Left | B | Back button |
| Switch tab | Ctrl+Tab | L1, R1 | Click |

Also: Ctrl+C, X, V, A, H (hidden), T, W, F, L, 1 to 3 (views), Ctrl+Shift+N (new
folder), F2 (rename), F3 (split), F5 (refresh), F11 (info), Del (Trash),
Shift+Del (delete), Ctrl+wheel (zoom), middle click (folder in a new tab).

## Building

Needs JDK 17 or newer, Gradle 8.14, and the Android SDK with platform 35 and
build tools 35.0.0. Set `ANDROID_HOME`, then:

```sh
cd explorer
gradle testDebugUnitTest assembleDebug
```

The app asks for "All files access" the first time it starts.

## Licence

[REE Open Source License 2.0](../LICENSE.md). No code was copied from another
project.
