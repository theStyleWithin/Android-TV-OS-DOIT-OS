# Make your own

Take DOIT-OS and build something else with it. You don't need to ask. Change it,
rename it, give it to an AI agent, and take it wherever works for you.

The one condition: if you share these files, or a substantial portion of them,
keep the copyright notice and the [licence](../LICENSE.md), or a link to it.
Your own changes can be under any terms you like. LineageOS, Android and the
drivers keep their own licences.

You can say your project is based on DOIT-OS. Please don't suggest that DOIT-OS
or its author endorses it.

## Starter prompt for your AI agent

Fork the repository, give your agent access to your fork, and paste this:

```text
Read README.md, AGENTS.md, docs/FORKING.md and docs/ROADMAP.md. I want to make
my own version of DOIT-OS. My device is: [model]. What I want to change or keep
is: [your ideas].

First check whether my device can be unlocked and can run a custom OS, and show
me where you found that. If it can't, say so. Explain things in plain words, ask
me when you're unsure, don't call anything working until a build or my device
shows it, and ask me before anything that unlocks, flashes or erases.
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
| Supported devices | The LineageOS build target; start from a device LineageOS already supports |

The author would love to see what you make, if you choose to share it. You don't
have to.
