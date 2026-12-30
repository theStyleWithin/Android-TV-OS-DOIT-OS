# DOIT terminal (command layer)

The terminal planned for DOIT OS: a build of Termux made to work like
[Alias Maker](https://github.com/theStyleWithin/Alias-maker), with "training wheels"
and "seat belts". See [the roadmap](../docs/ROADMAP.md#our-own-terminal-planned).

**Status: written for an OS that does not exist yet. It has been tested only on a
Linux computer with a pretend Termux folder. It has never run on Android, in Termux
or on a SHIELD, and the OS build does not include it.** There is nothing to install
on a box yet. [What has to happen first](docs/FORK.md).

**[Guide with pictures](GUIDE.md):** how to use it, in plain words.

## What it does

- **`doit`** runs plain words: `doit wifi settings`, `doit about this box`. The real
  command is shown first.
- **`doit menu`** picks everything by number, for a controller or remote.
- **`doit create`** saves your own command under your own words. One-word ones also
  work without `doit`. `doit forget` deletes only your shortcut.
- **Typo helper:** a mistyped command runs nothing until you pick a number.
- **Seat belts:** a yes before common commands that install, remove, update or
  overwrite, typed or through `doit`. Common ones that wipe need the whole word
  `yes`.
- **Command log:** asks once whether to keep one. `doit history` shows it.
- **`doit search` and `doit explain`:** what is installed and what it does.
- **`doit help`:** short pages for a beginner.

**The seat belts catch common mistakes only.** They recognise a list of commands;
anything not on it runs without a question. They are not a security lock: `command
rm file`, a full path, a script or another program gets past them, typed `>` and
`mv` can overwrite files without a question, and `git` and `find` are only checked
for their usual deleting words.

## Commands

Say `doit` and then the words.

| Group | Words | Needs |
|---|---|---|
| Screens | open settings, wifi settings, sound settings, app settings, storage settings, date settings, language settings, keyboard settings, accessibility settings, caption settings, developer settings, about settings | `am` |
| Box | about this box, how much memory, what is running, what time is it | basic tools |
| Network | what is my ip, test internet, test names | basic tools |
| Network | wifi details | companion app |
| Software | what is installed, list android apps, clear downloaded installers | `pkg`, `pm` |
| Files | disk space, biggest folders, show files, set up storage, show shared folders | basic tools |
| Sound | volume up, volume down, mute, show volume, show a test message, say hello | companion app |
| Power | keep awake, allow sleep | basic tools |
| Leaving | leave doit os | explains always; restarting is refused until the OS can tell the account type |
| Extra | connect adb, take a screenshot, open an app, sleep the box, restart the box | `android-tools` and Network debugging |

### Leaving DOIT OS

DOIT OS should not hold anyone in. `doit leave doit os` (also: `restart into
recovery`, `install another os`) says in plain words what recovery can do, that
installing another OS can erase your data, and that the bootloader should stay
unlocked. It never flashes, wipes, unlocks or locks anything. The only thing it can
run is a restart into recovery, after you type the whole word `yes`.

**Child accounts must not be able to replace the OS.** DOIT OS has no child
accounts yet and cannot tell the terminal which kind of account it is in, so the
terminal **fails closed**: today it refuses the restart in every account, a parent's
included. The explanation still shows. The same refusal covers the menu, your own
commands, one-word commands, the typo helper and typed `adb` and `fastboot` commands
that could reach recovery (typed `adb shell` is refused too, since anything could be
run inside it). While the account is unknown, a command whose program name uses a
variable or wildcard (`$ * ? [ {`) is refused as well. When the OS can say an account is an adult's, the restart will also
need Network debugging, or a system permission that is planned and not built.

**This only blocks the terminal's own route.** It cannot stop the recovery button
combination at boot, a computer and cable, Settings or other apps (factory reset
included), or someone getting round the terminal's guard (`command adb ...`, a
script, another program). Real protection for child accounts has to come from the OS.

A command whose program is missing is left out of the menu.

**Planned, so they say so and run nothing:** update terminal apps (no package server
yet), game mode, desktop mode, game library, record screen, system update from usb,
backup, open files, task monitor, offline mode, performance, ai helper.

## Changed from Alias Maker

| Alias Maker (Linux PC) | Here |
|---|---|
| Finds which Linux it is on | Always a Termux-based terminal; `data/target.json` holds the app id |
| pacman, apt, dnf, zypper | `pkg`; other systems' commands are explained, not run |
| Uses your login shell, bash or fish | bash, the terminal's own |
| Opens a browser for `/clippy` | Left out: DOIT OS comes with no web browser |
| ☰ menu and windows | `doit menu`, by number |
| Database from manual pages | Plain descriptions of our own, then the package's summary |
| AI helper, off by default | Left for later. It needs typing a long key on a TV, its own testing and a decision on network use |

## Try the code on a computer

    cd terminal
    python3 -m unittest discover -s tests
    python3 doit --dry-run menu

`--dry-run` shows real commands without running them. Commands for Android show up
only where their programs exist.

## Files

| Path | Contents |
|---|---|
| `doit`, `doit_terminal/` | The program, Python standard library only |
| `shell/doit.bash` | Prompt, one-word commands, typo helper, seat belts |
| `data/` | Ready-made commands, descriptions, build settings |
| `packaging/` | Copies the files into a build's `$PREFIX`; a draft package recipe |
| `docs/FORK.md` | What the terminal app and its packages need next |

Settings and your commands are kept in `~/.config/doit`, the log and database in
`~/.local/share/doit`.

## Licence

Apache 2.0 (see `LICENSE` and `NOTICE`), rewritten from Alias Maker.
