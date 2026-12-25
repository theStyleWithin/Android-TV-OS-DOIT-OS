# Make your own

Take DOIT-OS and build something else with it. You don't need to ask. Change it,
rename it, give it to an AI agent, and take it wherever works for you.

**One rule:** if you share these files, or a big part of them, keep the copyright
notice and the [licence](../LICENSE.md) (or a link to it) with them.

**Your own stuff is yours.** Do what you like with it.

**Borrowed stuff keeps its own rules.** That means things like LineageOS, Android,
the drivers, Termux and Moonlight. Some of them say that if you change them and
share it, you have to share your changes too.

## Starter prompt for your AI agent

Use it to make your own version of DOIT-OS, or to build an app idea of your own.
For your own version, fork the repository and give your agent access to your
fork. For an app, giving it this repository's address is enough. Then paste this:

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

## Want it on another device?

DOIT-OS itself is made only for the NVIDIA SHIELD TV. If you like it and wish it
ran on something else, you are encouraged to take these design plans
([ROADMAP.md](ROADMAP.md)), fork this repository and clank away at your own
version for any device you like, to your heart's content.

The one thing your device needs: **it can be unlocked and supports installing a
custom OS.** You also need the means, the motivation and a way to build.

- **Easier:** LineageOS already supports your device. Start from its build.
- **Much harder:** it does not. You or someone else has to get Android running on
  it first.
- **Before you start:** unlocking and flashing usually erase the device and can
  break it, so back up and find out how to get back to the original system.
- **What will not carry over:** parts made for the Shield, such as the NVIDIA
  choices in [PACKAGES.md](PACKAGES.md). Check them for your device.

## Start

1. Fork this repository.
2. In `manifests/doitos.xml`, change the `fetch` address, project `name` and
   `revision` to yours.
3. In `docs/BUILD.md`, change the `curl` address to yours.
4. Follow [BUILD.md](BUILD.md).

## Where to change things

| To change | Edit |
|---|---|
| Which apps are left out | `apps/debloat/Android.bp`, and record why in [PACKAGES.md](PACKAGES.md) |
| Which apps are added | `PRODUCT_PACKAGES` in `product.mk` |
| Android settings | `overlay/` |
| Which device | The LineageOS build target. Any device you can unlock and put a custom OS on; it is easiest if LineageOS already supports it |

## From the project author

The project author would love to see what projects are made with DOIT OS. But in
the spirit of DOIT OS, what you do with your project on your own time is your
business. You don't need to ask the project author, tell them, show it off or
brag about it. **Apart from keeping the licence notice when you share the project
author's files, you owe the project author nothing.**

You can say your project is based on DOIT OS. Just don't say the project author
endorses it. That is nothing against your project: the project author simply
doesn't endorse projects, and you still don't need their permission.

If the project author comes across your project, they will look on their own
terms. The project author likes to be left alone and has obligations to no one,
so please keep your distance and have fun with your new toys. This makes it easy
for everyone.
