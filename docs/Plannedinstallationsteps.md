# Planned installation steps

Planned only. DOIT-OS has not been built, and none of this has been tried on a
SHIELD. The unlock steps come from the
[LineageOS install guide](https://wiki.lineageos.org/devices/foster/) for
`foster`; check the guide for your model before you start.

## Unlock the bootloader

**Unlocking erases everything on the SHIELD.** Back up first, and download
NVIDIA's stock recovery image for your exact model.

**On the SHIELD:**

1. Turn on **Developer options**: in **Settings, Device Preferences, About**,
   click **Build** seven times.
2. In Developer options, turn on **USB debugging**.
3. Connect it to your PC with the USB cable.

**On your PC:**

4. Restart the SHIELD into fastboot mode. If a debugging prompt appears on the TV,
   approve it, then run this again if needed.

   ```bash
   adb -d reboot bootloader
   ```

5. Check that the PC sees it. If nothing shows up, check the cable and port, or
   try it with `sudo`.

   ```bash
   fastboot devices
   ```

6. Unlock it, and follow any prompts on the TV.

   ```bash
   fastboot oem unlock
   ```

7. If it does not restart by itself, restart it.

The wipe turns USB debugging off, so turn it on again.

## Install from a USB stick

The first time needs the PC and USB cable: after unlocking, put the recovery image
on, following the LineageOS guide. After that:

1. Copy the DOIT-OS zip onto a USB stick formatted as FAT32.
2. Plug the stick into the SHIELD.
3. Restart into recovery.
4. Choose **Apply update**, then the USB stick, then the zip.

If the stick does not show up, send the zip from the PC over the cable.
