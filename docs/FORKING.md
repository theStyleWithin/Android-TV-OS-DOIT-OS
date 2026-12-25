# Make your own

Take DOIT-OS and make something new with it. You don't need to ask. Change it,
rename it, hand it to an AI agent, go wild.

**One rule:** if you share these files, or a big part of them, keep the copyright
notice and the [licence](../LICENSE.md) (or a link to it) with them.

**Your own stuff is yours.** Do what you like with it.

**Borrowed stuff keeps its own rules.** That means things like LineageOS, Android,
the drivers, Termux and Moonlight. Some of them say that if you change them and
share it, you have to share your changes too.

## Tell your AI agent

You can use this to make your own DOIT-OS, or to build an app you've dreamed up.

- **Your own OS:** make your own copy of this project on GitHub (called a "fork")
  and let your agent work on it.
- **An app:** just give your agent this project's web address.

Then copy this, fill in the [blanks], and paste it in:

```text
Read README.md, AGENTS.md, docs/FORKING.md and docs/ROADMAP.md from
https://github.com/theStyleWithin/Android-TV-OS-DOIT-OS (or from my fork).

I want to: [make my own version of DOIT-OS / build an app that runs on it].
My device is: [model]. My idea, and what I want to change or keep: [your ideas].

If it's my own version: first check whether my device can be unlocked and can run
a custom OS, and show me where you found that. If it can't, say so.

If it's an app: build it as its own project, not as a change to the OS, and make
it work with a controller, mouse and keyboard on a TV.

Explain things in plain words, ask me when you're unsure, don't call anything
working until it has been built and run, and ask me before anything that unlocks,
flashes or erases.
```

## Want it on a different box or device?

DOIT-OS is made only for the NVIDIA SHIELD TV. Want it on something else? Go for
it: take the plans ([the roadmap](ROADMAP.md)), fork the project and clank away to
your heart's content.

**Your device must be able to be unlocked and take a custom OS.** You also need
the time, the want-to and a computer that can build it.

- **Easier:** LineageOS (the system we build on) already supports your device.
- **Much harder:** it doesn't. Someone has to get Android running on it first.
- **Careful:** unlocking and installing usually wipes the device and can break it.
  Save your stuff first, and find out how to go back.
- **Shield parts:** some choices here are only for the Shield, like the NVIDIA
  [ones](PACKAGES.md). Check them for your device.

## Doing it by hand

1. Fork this project.
2. In `manifests/doitos.xml`, change the `fetch` address, project `name` and
   `revision` to yours.
3. In `docs/BUILD.md`, change the `curl` address to yours.
4. Follow [the build guide](BUILD.md).

## What to change where

| To change | Edit |
|---|---|
| Apps to leave out | `apps/debloat/Android.bp`, and write down why in [PACKAGES.md](PACKAGES.md) |
| Apps to add | `PRODUCT_PACKAGES` in `product.mk` |
| Android settings | `overlay/` |
| Which device | The LineageOS build target |

## From the project author

The project author would love to see what you make with DOIT OS. But what you do
on your own time is your business. You don't need to ask, tell, show off or brag.
**You can do what you want without thanking the project author for anything. Just
have a blast!**

You should say your project is based on DOIT OS. That's not paying credit, just
saying where it came from. **Apart from that and keeping the licence notice when
you share the project author's files, you owe the project author nothing.**

Just don't say the project author endorses your project. It's nothing against it:
the project author just doesn't endorse projects, and you still don't need
permission.

If the project author comes across your project, they'll look on their own terms.
They like to be left alone and owe nobody anything, so keep your distance and
have fun with your new toys. Easy for everyone.
