# Packages

Read from the LineageOS `lineage-22.2` source trees. Not yet confirmed in a built
image, and NVIDIA's proprietary files were not looked at.

## Removed

| Module | What it is | Why |
|---|---|---|
| `TegraZone_Next` | NVIDIA games hub | NVIDIA app |
| `Updater` | LineageOS over-the-air updater | Would offer stock LineageOS builds over DOIT-OS, and uses the network |

`TegraZone_Next` is in the stock build because
`vendor/lineage/product/nvidia.mk` sets `NV_ANDROID_FRAMEWORK_ENHANCEMENTS`.

Removing `Updater` leaves its init script, `init.lineage-updater.rc`, which
`vendor/lineage/config/common.mk` copies separately. It only creates a folder.

DOIT-OS does not update over the internet. System updates are applied by hand
from a file on USB, see [ROADMAP.md](ROADMAP.md).

## Kept

| Module | Why |
|---|---|
| `NvCPLSvc` | NVIDIA performance and app profiles; test gaming impact before removing |
| `NvAudioSvc` | Part of the NVIDIA audio stack |
| `Catapult` | LineageOS TV launcher |
| `LineageCustomizer` | Added by LineageOS to TV builds; what it does is not checked |
| `LeanbackIME` | On-screen keyboard |
| `LineageSetupWizard` | First-boot setup |

This is not the full list of apps: Android and Android TV bring others.

## Not in a stock `foster` or `sif` build

The trees define these, but the settings that include them are not set in the
trees read, so there is nothing to remove:

| Module | Needs |
|---|---|
| `NvShieldTech`, `NvAccessories`, `NvAccProxy`, `AccessoryUiTv` | `NV_ANDROID_SHIELDTECH_ENHANCEMENTS` |
| `NvShieldService`, `NvCustomize` | Defined with the accessory apps, but not requested by name |
| `BeyonderServer` | `NV_ANDROID_BEYONDER_ENHANCEMENTS` |
| `DolbyAudioService` | `TARGET_TEGRA_DOLBY` containing `audio` (`sif` sets only `video`) |
| `Jelly` (web browser), `ExactCalculator` | A build that is not Android TV |

## To check in a built image

- `adb shell pm list packages` gives the real list of apps.
- Confirm that `Jelly` is absent. It depends on the order in which the product
  files are read.
- SHIELD remote and controller features, without the accessory apps.
- Whether any settings screen still points at the removed updater.
