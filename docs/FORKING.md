# Make your own

Take DOIT-OS and build something else with it. You don't need to ask. Change it,
rename it, give it to an AI agent, and take it wherever works for you.

The one condition: if you share these files, or a substantial portion of them,
keep the copyright notice and the [licence](../LICENSE.md), or a link to it.
Your own changes can be under any terms you like. LineageOS, Android and the
drivers keep their own licences.

You can say your project is based on DOIT-OS. Please don't suggest that DOIT-OS
or its author endorses it.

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
