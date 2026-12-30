# DOIT terminal guide

The DOIT terminal lets you type plain words, such as `doit wifi settings`, instead of
computer commands.

**Where it stands:** it is written for DOIT OS, which does not exist as a working
system yet. It has only run on a Linux computer with a pretend Termux folder. It has
never run on Android, in Termux or on a SHIELD, and you can't install it on a box.

**About the pictures:** they show what the real code printed, on a computer, with
stand-in Android programs that only write down what they were asked to do. They are
not from a SHIELD. No screen opened and nothing on a box changed. The text was
captured from a terminal session and drawn as an image.

## Start with the menu

Type `doit menu`, then pick by number. Press Enter on its own to go back or leave.

![The numbered menu, with the settings screens list open](docs/screenshots/menu.png)

A command whose program is missing is left out, so your menu may be shorter.
`doit setup` says what is missing and why.

## Help

`doit help` is the short page. There are more: `doit help keys`, `controller`,
`files`, `software`, `safety` and `adb`.

![The first help page](docs/screenshots/help.png)

## It shows the real command first

You say what you want, and `doit` shows the command it is about to use. Over time
you can learn the real ones.

![doit wifi settings showing the Android command before asking for the screen](docs/screenshots/real-command-first.png)

The last line says Android was asked to open the screen. Here a stand-in received
the request, so nothing opened.

## Find a command

- `doit search wifi` lists matching commands and installed programs.
- `doit explain wifi settings` says what one does and what it runs.
- `doit planned` lists what isn't built.

## The typo helper

If you mistype a command, nothing runs. You get suggestions, and you pick a number
or press Enter to skip. Here `grpe` was typed instead of `grep`, and Enter was
pressed.

![The typo helper suggesting grep and running nothing](docs/screenshots/typo-helper.png)

## Seat belts: a yes before removing

Common commands that install, remove, update or overwrite ask first. Here the
answer was `n`, and the file is still there.

![A question before deleting a file, answered no](docs/screenshots/yes-before-remove.png)

Common commands that wipe need the whole word `yes`. If you want that for every
question, type `doit answer strict`.

**Seat belts catch common mistakes. They are not a lock.** A command they don't
know runs without asking. So do `command rm file`, full paths and things done
inside scripts. Typing `>` or `mv` can write over a file without a question.
Deleted files do not go to a Trash.

## Make your own command

Type `doit create`. Say what it should run, then the words you want to type for it.

![Creating the command "read my notes" and then using it](docs/screenshots/create-command.png)

- A one-word name, such as `notes`, also works without `doit` in front.
- `doit my commands` lists yours.
- `doit forget read my notes` removes your shortcut. It doesn't remove anything the
  command points to.
- Words that `doit` already uses can't be taken.

## The command log

The first time it matters, `doit` asks whether to keep a log. `doit history` shows
recent entries. `doit logging on` and `doit logging off` change your answer.

## Leaving DOIT OS

`doit leave doit os` explains how to move to another system, including that doing
so can erase your data. The bootloader should stay unlocked.

![The explanation about leaving, followed by the refusal](docs/screenshots/leave-refused.png)

**The terminal refuses to restart into recovery, for every account, adults too.**
Child accounts must not be able to replace the OS, and nothing can yet tell the
terminal which kind of account it is in. This only closes the terminal's own route.
It can't stop the buttons at startup, a computer and cable, or Settings.

## Using a controller or remote

The menu needs only numbers and Enter. You still need a way to type those. These are
**planned and not built**: a button that opens the menu, bringing up the on-screen
keyboard with a controller, and controller access to the extra keys. No controller
or remote has been tried. A USB or Bluetooth keyboard is what `doit help keys`
assumes.

## What doesn't work yet

| Thing | Why |
|---|---|
| Installing it on a box | The terminal app (a build of Termux) has not been made |
| Downloading software with `pkg` | DOIT OS has no package server |
| Volume, on-screen messages, speech, Wi-Fi details | Needs a companion app that isn't built |
| Screenshot, sleep, restart, open an app | Needs `android-tools` and Network debugging; untested |
| Restarting into recovery | Refused until the OS can tell an adult from a child |
| Game mode, desktop mode, game library, screen recording, updating from USB, backup, file explorer, task monitor, offline mode, performance settings, AI helper | Planned. They say so and run nothing |

More detail is in the [README](README.md) and in
[what has to happen next](docs/FORK.md).

## Spirit

**Nobody has to feel stupid using a terminal.** The
[terminal notes](../docs/TERMINAL_NOTES.md) call this "training wheels": it is built
for beginners. They call the other idea "seat belts": a guard that catches you at
the moment of a mistake.

**It comes from Alias Maker.** [Alias Maker](https://github.com/theStyleWithin/Alias-maker)
is the author's own terminal, made so that someone brand new to Linux can get the
job done. The [roadmap](../docs/ROADMAP.md#our-own-terminal-planned) carries its
ideas over: your own words for commands, the real command shown, a typo helper that
waits for you, a yes before changes, a log, and a searchable list of commands.

**More options.** The project's [spirit page](../docs/SPIRIT.md) says: "I am pro
options. The more the merrier, within reason." In the terminal you can use the
menu, plain words, your own words or the real commands.

**No gatekeeping on the way out.** The roadmap's
[Leaving DOIT OS](../docs/ROADMAP.md#leaving-doit-os-planned) section says so, and
that child accounts cannot replace the OS. Both are why `leave doit os` explains
everything but holds back the restart.
