# Build script

`tools/build.sh` does the steps in [BUILD.md](BUILD.md) for `foster userdebug`.
It has not yet been run through a real build.

Run it from a copy of this repository on a Linux computer:

```bash
tools/build.sh --check                    # only check the computer
tools/build.sh                            # build the main branch
tools/build.sh --branch <name>            # build another branch
```

To keep a record of a run: `tools/build.sh 2>&1 | tee build.log`

- LineageOS asks for 400 GB of free disk and 64 GB of memory. The script stops
  below 300 GB or 16 GB unless you add `--force`.
- It tells you what to install. It never installs anything or uses `sudo`.
- DOIT-OS itself is downloaded from GitHub, so push your changes before building.
- The driver files are downloaded by the LineageOS `extract-files.sh` script.
  The LineageOS guide describes copying them from a connected device, but for
  `foster` the script downloads them unless told otherwise.
- It never flashes, unlocks or talks to a SHIELD.

`tools/build.sh --help` lists the other options.
