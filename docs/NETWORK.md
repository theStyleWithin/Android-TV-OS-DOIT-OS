# Background network use

Nothing here has been measured on a device yet.

| Connection | Plan |
|---|---|
| Connectivity (captive portal) check | Unchanged; needs a choice of replacement server |
| Network time sync | Changed from Google's server to `time.cloudflare.com` in `overlay/` |
| LineageOS updater | Removed, see [PACKAGES.md](PACKAGES.md) |
| Private DNS probing | Measure |

Measure a freshly booted, idle box at the router before and after each change.
