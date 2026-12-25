# Packages

Read from the LineageOS `lineage-22.2` trees. Not yet confirmed in a built image.

## Removed

| Module | What it is | Why |
|---|---|---|
| `TegraZone_Next` | NVIDIA games hub | NVIDIA app |
| `Updater` | LineageOS over-the-air updater | Would offer stock LineageOS builds over DOIT-OS, and uses the network |

DOIT-OS does not update over the internet. System updates are applied by hand
from a file on USB, see [ROADMAP.md](ROADMAP.md).

## Kept

| Module | Why |
|---|---|
| `NvCPLSvc` | NVIDIA performance and app profiles; test gaming impact before removing |
| `NvAudioSvc` | Part of the NVIDIA audio stack |
| `DolbyAudioService` | Only in builds with Dolby audio enabled |
| `Catapult` | LineageOS TV launcher |
| `LeanbackIME` | On-screen keyboard |
| `LineageSetupWizard` | First-boot setup |

## To check in a built image

The trees also define `NvShieldTech`, `NvAccessories`, `NvAccProxy`,
`NvShieldService`, `NvCustomize`, `AccessoryUiTv` and `BeyonderServer`. Their
build flags are not set in the trees read so far. Some may handle SHIELD
controller and remote features, so check what breaks before removing any.

`adb shell pm list packages` on a built image gives the real list.
