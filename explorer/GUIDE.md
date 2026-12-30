# Doit explorer guide

Doit explorer is the file manager for DOIT OS. You use it to look through your
files, move them around and keep them tidy.

**Where the pictures come from:** every screenshot here is from the official
Android 15 emulator on a computer, set to a 1920x1080 screen. **None is from a
SHIELD.** The files in them are made-up examples. The app has not been run on a
SHIELD or on DOIT OS.

![Home folder shown as icons](docs/screenshots/icons.png)

## The first time

Doit explorer asks for **All files access**. Without it, it cannot show your
files. If you said no, open the menu and pick **Allow file access**. (This
question was not tried on the emulator.)

## The screen

- **Top:** back, forward, up, the three views, where you are, and buttons to type
  a path (✎), split, show the info panel, search, open the menu (☰) and close
  the app (×).
- **Left:** places, such as Downloads, Trash and your drives.
- **Middle:** your files.
- **Right:** the info panel, with buttons for what you have picked.
- **Bottom:** how many items there are, zoom and free space.

## Controls

"A", "B", "Y" and so on are the buttons of a game controller. The emulator tests
used the direction pad, centre, back and menu keys, **not a real controller**.

| To do this | Controller | Mouse | Keyboard |
|---|---|---|---|
| Move around | D-pad | Point | Arrows, Tab |
| Open | A | Double click | Enter |
| Pick several | Hold A, or X, then A on more | Ctrl+click, Shift+click for a run | Space |
| Menu | Y or Start | Right click | Menu |
| Go back | B | Back button, or ← | Alt+Left |
| Go up a folder | ↑ button | ↑ button | Backspace |

With a mouse, one click picks a file and two clicks open it.

## Looking around

Move to a place on the left and press it, or open a folder. **Back**, **forward**
and **up** work as in a desktop file manager. To go straight to a
folder, press ✎ (or Ctrl+L), type the path and press Enter.

**Views.** Pick **Icons**, **Compact** or **Details** at the top (Ctrl+1, 2, 3).

![Compact view](docs/screenshots/compact.png)

![Details view](docs/screenshots/details.png)

- **Size:** − and + at the bottom, Ctrl and − or +, or Ctrl+mouse wheel.
- **Sorting:** menu, then **Sort by**. In Details view you can also press a
  column name; press it again to reverse.
- **Hidden files:** menu, then **Show hidden files** (Ctrl+H).
- **Refresh:** menu, then **Refresh** (F5).
- **Info panel:** **Info** at the top (F11).

**Tabs** hold several folders at once. Press **+** for a new one (Ctrl+T), and
**Close tab** to close it (Ctrl+W). Switch with L1 and R1, a click, or Ctrl+Tab.
A middle click on a folder opens it in a new tab.

**Split view** shows two folders side by side: **Split** at the top (F3). The
blue frame marks the side you are using.

![Split view](docs/screenshots/split.png)

## Doing things with files

Pick a file, then use the buttons on the right or the menu.

![The menu with two items picked](docs/screenshots/menu.png)

| Task | How | Keyboard |
|---|---|---|
| Copy | **Copy**, go to the folder, menu, **Paste** | Ctrl+C, Ctrl+V |
| Move | **Move**, go to the folder, menu, **Paste** | Ctrl+X, Ctrl+V |
| Copy or move across a split | **Copy to other side** / **Move to other side** | |
| Rename | **Rename**, type the name, OK | F2 |
| New folder | menu, **New folder** | Ctrl+Shift+N |
| Pick everything | menu, **Select all** | Ctrl+A |
| Drop the picks | menu, **Clear selection** | Esc |

If the name is already used, nothing changes until you choose. **Replace** puts
the old file in the Trash.

![A name that is already used](docs/screenshots/name-clash.png)

**Zip** packs files into one. **Unzip here** unpacks a zip into a new folder.
Opening a zip also offers it (a zip that holds an app file stays on standby; use **Unzip here** in the menu). A zip with unsafe contents is refused.

![Opening a zip file](docs/screenshots/zip.png)

**Open with** hands a file to another app on the box. If no app can open it,
Doit explorer tells you.

## Trash

**Move to Trash** (Del) is the safe way to remove something. Open **Trash** on
the left, pick the file and press **Restore** to put it back.

**Delete for good** (Shift+Del) cannot be undone. It asks first, with **Keep**
already picked. In the Trash, the menu also has **Empty Trash**.

![The Trash](docs/screenshots/trash.png)

*The Trash and menu pictures are from a slightly earlier build. The quote marks
around the name on the right have since been removed.*

A USB drive has one Trash for everyone who uses the drive.

## Search

Press **Search** (Ctrl+F), type part of a file name and press Enter. It looks in
the folder you are in and the folders inside it. **It only searches names of
files on this box and its drives. It never searches the internet.**

![Search results](docs/screenshots/search.png)

## App files (APK)

Doit explorer **does not install apps**. An app file stays where it is, marked
"on standby". An app may only install for an account that is shown to be an
adult's, and DOIT OS cannot show that yet. This is not a lock on the box: DOIT OS
itself still has to stop a child installing apps.

![An app file on standby](docs/screenshots/apk-standby.png)

## What does not work yet

| Part | What happens now |
|---|---|
| Installing apps, parent approval | Planned. Nothing installs |
| Telling adult accounts from child accounts | Planned |
| A shared folder for all accounts | Planned |
| Network shares | Planned. The app has no network access |
| Terminal panel | Planned |
| Ejecting and formatting drives | Not offered |
| Jobs that carry on after you close the app | Closing it cancels the job |
| Picture previews, drag and drop, merging folders, remembering tabs | Not built |

The Compact view fills row by row, not column by column as Dolphin does.

## What has been tried

**Worked on the emulator:** opening the app, moving with the D-pad, the three
views, split view, holding centre to pick several, the menu, Trash and restore,
copy and paste with a name clash, rename, unzip, search, handing a text file to another app (Android's viewer
opened, but was still loading when last seen), and the app file staying on standby.

**Not tried yet:** a real controller, right and middle click, Ctrl+click and
Shift+click, tabs, making a zip, deleting for good, USB drives, and the file
access question.

**Changed after the last emulator run, so not yet seen working:** keeping your
place on a new folder or a renamed file.

## Spirit

The [spirit of DOIT OS](../docs/SPIRIT.md) begins: "I am pro options. The more
the merrier, within reason." The [roadmap](../docs/ROADMAP.md) asks for a system
that is offline first and "open and yours". In Doit explorer that means:

- **Options.** Three views, tabs, split view, and controller, mouse or keyboard.
- **Offline.** No web search bar, no web links, no permission to use the network.
- **Yours.** Your own files on your own box and drives, with no store, adverts or
  suggestions.
- **Desktop-like.** It aims to be as close to KDE's Dolphin as Android allows.
  Where something cannot be done yet, it says so.
