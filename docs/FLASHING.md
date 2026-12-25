# Flashing

Unlocking the bootloader **erases the device**. Back up first.

Follow the LineageOS install guide for your model, using your DOIT-OS zip in
place of the LineageOS one:

- [foster](https://wiki.lineageos.org/devices/foster/)
- [sif](https://wiki.lineageos.org/devices/sif/)

## Installing from a USB stick (planned)

To be tried once the OS is built. It has not been tested on a SHIELD.

The first time needs a PC and a USB cable: unlock the bootloader and put the
recovery image on, as in the guide above. After that:

1. Copy the DOIT-OS zip onto a USB stick formatted as FAT32.
2. Plug the stick into the SHIELD.
3. Restart into recovery.
4. Choose **Apply update**, then the USB stick, then the zip.

If the stick does not show up, send the zip from the PC over the cable.

## Returning to stock

NVIDIA publishes stock recovery images for SHIELD TV. Download the one for your
exact model before you flash anything, and keep it.

## Expect

HD playback in some streaming apps may be lost or degraded.
