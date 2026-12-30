# Privacy and security hardening

The rule: **no hardening that costs gaming performance.** This is not
GrapheneOS and does not offer its level of protection.

## In this repository (not yet tested in a build)

| Change | Where |
|---|---|
| Build refuses root (`WITH_SU`), unauthenticated ADB and `eng` builds | `product.mk` |
| Build refuses Google apps | `product.mk` |
| Time sync uses `time.cloudflare.com` instead of Google | `overlay/` |
| Notifications are hidden on the lock screen by default | `overlay/` |

## Done by whoever builds

| Step | Where |
|---|---|
| Build the `userdebug` variant, keeping rooted debugging off until wanted | [BUILD.md](BUILD.md) |
| Sign with private keys | [BUILD.md](BUILD.md) |
| Install updates promptly; the automatic updater is removed | [PACKAGES.md](PACKAGES.md) |

## Candidates, each to be measured first

- Replace or disable the connectivity check.
- A TV-friendly screen for blocking an app's network access.
- Kernel hardening options. These need changes to the device's kernel config.

## Left out

- `hardened_malloc`: likely to cost performance.

## Limits of the hardware

- Assume the bootloader stays unlocked, so someone with physical access can
  change the system.
- 2015 and 2017 models have a boot ROM flaw that software cannot fix.
- The kernel is Linux 4.9, which no longer gets upstream updates.
- NVIDIA's drivers are closed and cannot be audited.
