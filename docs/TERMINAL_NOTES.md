# Terminal notes

Notes on our own terminal. The plan is in the roadmap:
[Our own terminal (planned)](ROADMAP.md#our-own-terminal-planned).

## Seat belts

A guard that catches you at the moment of a mistake. In
[Alias Maker](https://github.com/theStyleWithin/Alias-maker), when you type a
command wrong, it blocks Enter and tells you it looks like a typo.

## Training wheels

The overall design of Alias Maker. It scans your system and builds a database of
the commands it uses. It is built for beginners, so nobody has to feel stupid
using a terminal.

## AI in the terminal

Setting up AI in a terminal is hard. Our terminal makes it simpler.

- **The easy way:** set up a key and use AI from the terminal. You have to be
  comfortable that your messages go to someone else's server.
- **The harder way:** install local models yourself. Nothing stops you.

## What will shape the work

- **Packages:** Termux's packages are built for its own app ID, so a renamed
  build would likely need its own rebuilt set. That could be a bigger job than
  the interface.
- **Features:** Alias Maker is a desktop Linux program, so its features need
  rewriting for Android.
