# Building

Follow the LineageOS build guide for your device first. It covers the host
setup, the `repo` tool and the proprietary driver files. A full build needs
hundreds of GB of disk.

- [foster build guide](https://wiki.lineageos.org/devices/foster/)
- [sif build guide](https://wiki.lineageos.org/devices/sif/)

After `repo init` for `lineage-22.2`, add DOIT-OS and sync:

```bash
mkdir -p .repo/local_manifests
curl -o .repo/local_manifests/doitos.xml https://raw.githubusercontent.com/theStyleWithin/Android-TV-OS-DOIT-OS/main/manifests/doitos.xml
repo sync
```

Then build one target:

```bash
source build/envsetup.sh
breakfast foster
brunch foster
```

Use `sif` in place of `foster` for the 2019 tube. Do not set `WITH_GMS`.
