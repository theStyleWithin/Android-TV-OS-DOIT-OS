# DOIT-OS

## **Android with a Linux attitude**

**An OS that just lets you effing DOIT!**

**A lightweight Android operating system for use with the NVIDIA SHIELD TV.**

## Mission statement

**Your NVIDIA SHIELD TV should be yours after it's been sold to you. But by the
design of the box's "OS", it says otherwise. DOIT OS is designed to reclaim
ownership of the box you bought and paid for.**

## Rules

- **Everyone's welcome to report bugs, AI fans or not.** This is a pro-AI project,
  and that isn't up for debate in Issues.
- **Bring bugs, leave the baggage.**
- DOIT OS is **NOT** and "never-will-become" a community driven project. DOIT OS
  is an "isolated empire" on its own island in cyberspace, and the project author
  is the OS's emperor. "Community driven" forks live outside of the OS's original
  repository, created by the project author, aka the DOIT OS emperor.
- **Bug reports welcome, pull requests aren't.**

## About

An offline-first, debloated, Android-based desktop OS for gaming and tinkering,
made only for the NVIDIA SHIELD TV set-top box, with local accounts and a planned
KDE-style taskbar and game mode. A pro-AI project.

DOIT-OS is a layer on top of [LineageOS](https://lineageos.org) 22.2 (Android 15).
LineageOS supplies the kernel and hardware support; this repository holds only
what DOIT-OS changes.

**Status: starter layout. It has not been built or run on a device.**

## Targets

| Build | Models |
|---|---|
| `foster` | SHIELD TV 2015, 2015 Pro, 2017, 2019 Pro |
| `sif` | SHIELD TV 2019 (tube) |

## Goals

- No Google apps or services. You can add Google Play services yourself if you
  want to, but we don't recommend it at DO IT OS.
- No NVIDIA apps. NVIDIA drivers and services stay only where the hardware or
  gaming performance needs them.
- Works without any online account, with several local users.
- No background network connections you did not ask for.
- Hardened for privacy and security, but not at the cost of gaming performance. See [hardening](docs/HARDENING.md).
- Gaming performance measured against plain LineageOS.

## Apps

Two apps of our own, both first versions. Neither has run on a SHIELD or on DOIT
OS, and neither is part of the OS build yet.

### Doit explorer

The file manager, aiming to be as close to KDE's Dolphin as Android allows: tabs,
split view, a Trash you can restore from, zip, and a search for your files only.
No web search bar and no permission to use the network.

![Doit explorer in split view, on the Android emulator](explorer/docs/screenshots/split.png)

*From the Android 15 emulator on a computer, with made-up files. Not a SHIELD.*

**Spirit:** more options, offline, and yours.

[How it works](explorer/GUIDE.md) · [Build and controls](explorer/README.md)

### DOIT terminal

Type plain words such as `doit wifi settings`. It shows you the real command,
helps with typos, asks before common commands that change things, and lets you
make your own commands. It can't be installed on a box yet.

![The DOIT terminal's numbered menu](terminal/docs/screenshots/menu.png)

*Real output from the code, run on a computer with stand-in Android programs. Not
a SHIELD.*

**Spirit:** nobody has to feel stupid using a terminal.

[How it works](terminal/GUIDE.md) · [Details](terminal/README.md)

## Layout

| Path | Contents |
|---|---|
| `product.mk` | Build changes, picked up by LineageOS as `vendor/extra/product.mk` |
| `apps/debloat/` | Stub app that removes unwanted apps from the build |
| `overlay/` | Android settings overrides |
| `bootanimation/` | Boot animation and the script that makes it |
| `tools/` | [Build script](docs/BUILD_SCRIPT.md), not yet run through a real build |
| `explorer/` | [Doit explorer](explorer/README.md), the file manager; tried on an Android emulator only |
| `terminal/` | The planned terminal's [command layer](terminal/README.md), not yet run on Android; Apache 2.0 |
| `manifests/doitos.xml` | Adds this repository to a LineageOS source tree |
| `docs/` | [roadmap](docs/ROADMAP.md), [build](docs/BUILD.md), [flashing](docs/FLASHING.md), [packages](docs/PACKAGES.md), [network](docs/NETWORK.md), [replacements](docs/REPLACEMENTS.md) |

## Make your own

Use this as a base for your own project, with or without an AI agent. No
permission needed. See [docs/FORKING.md](docs/FORKING.md), which has a starter
prompt to paste into your AI agent.

**Wish it ran on your device?** DOIT-OS is made only for the SHIELD TV, but if
your device can be unlocked and takes a custom OS, you're encouraged to fork it
and [make your own version](docs/FORKING.md#want-it-on-a-different-box-or-device).

## Licence

This project's own files are under the [REE Open Source License 2.0](LICENSE.md)
([source](https://github.com/theStyleWithin/REE-Open-Source-License-REE-1.0-)).
The exception is `terminal/`, rewritten from Alias Maker, which is under Apache
2.0 (see [its licence](terminal/LICENSE) and [notice](terminal/NOTICE)).
LineageOS, Android, the kernel and vendor drivers keep their own licences.
