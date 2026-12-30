# Building

Follow the LineageOS build guide for your device first. It covers the host
setup, the `repo` tool and the proprietary driver files. A full build needs
hundreds of GB of disk. [The build script](BUILD_SCRIPT.md) does these steps
for `foster`; it has not been run through a real build.

- [foster build guide](https://wiki.lineageos.org/devices/foster/build/variant1/)
  (the Android TV variant)
- [sif build guide](https://wiki.lineageos.org/devices/sif/build/)

After `repo init` for `lineage-22.2`, add DOIT-OS and sync:

```bash
mkdir -p .repo/local_manifests
curl -o .repo/local_manifests/doitos.xml https://raw.githubusercontent.com/theStyleWithin/Android-TV-OS-DOIT-OS/main/manifests/doitos.xml
repo sync
```

Then prepare one target. `breakfast` also downloads the device and kernel
sources:

```bash
source build/envsetup.sh
breakfast foster userdebug
```

Next, add NVIDIA's proprietary files. For `foster` no SHIELD is needed: the
script downloads them.

```bash
cd device/nvidia/foster && ./extract-files.sh && croot
```

Run `breakfast` again if it failed for lack of them. Then build:

```bash
brunch foster userdebug
```

`userdebug` is the tinkerer's build: it allows rooted debugging once the user
turns it on, at some cost to security compared with `user`. Use `sif` in place of
`foster` for the 2019 tube; the 2019 Pro uses `foster`. Do not set `WITH_GMS`,
`WITH_SU` or `WITH_ADB_INSECURE`.

## Sign with your own keys

By default a build is signed with public test keys, which anyone can use. Before
sharing or relying on a build, follow
[LineageOS: signing builds](https://wiki.lineageos.org/signing_builds). Keep the
private keys backed up and out of any repository.
