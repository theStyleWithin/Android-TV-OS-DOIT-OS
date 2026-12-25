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
breakfast foster userdebug
brunch foster userdebug
```

`userdebug` is the tinkerer's build: it allows rooted debugging once the user
turns it on, at some cost to security compared with `user`. Use `sif` in place of
`foster` for the 2019 tube. Do not set `WITH_GMS`, `WITH_SU` or
`WITH_ADB_INSECURE`.

## Sign with your own keys

By default a build is signed with public test keys, which anyone can use. Before
sharing or relying on a build, follow
[LineageOS: signing builds](https://wiki.lineageos.org/signing_builds). Keep the
private keys backed up and out of any repository.
