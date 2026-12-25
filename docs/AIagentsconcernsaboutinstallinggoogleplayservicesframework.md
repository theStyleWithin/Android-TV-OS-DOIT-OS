# AI agent's concerns about installing Google Play services framework

A note for testing after the first build. Nothing here has been tried on DOIT-OS.

## The stance

DOIT-OS has no Google apps or services. You can add Google Play services yourself
if you want to, but we don't recommend it at DO IT OS.

## The concern (raised by the AI agent)

On stock LineageOS, Google apps have to be installed right after installing the
system, before the first boot. Adding them later means a factory reset, which
erases your data. The
[LineageOS wiki page on Google apps](https://wiki.lineageos.org/gapps/) says so.

## The author's point

We are building our own version from LineageOS's resources, so stock
LineageOS's behaviour may not have to be ours.

## To test after the first build

- Can Google Play services be added later without a factory reset?
- If it can be made to work, what does it cost in security, space and gaming
  performance?
- If it cannot, say in the install guide that you must decide before the first
  boot.

This is not a priority, since we don't recommend adding Google.
