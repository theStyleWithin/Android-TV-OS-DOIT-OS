# What the terminal app and its packages need next

The command layer in this folder is only the part that runs inside a terminal. The
terminal itself, a build of Termux, does not exist yet. Nothing below has been built.

Facts about Termux here were read from the `termux-app`, `termux-packages`,
`termux-tools` and `termux-api` repositories on GitHub. Check them again when the
work starts.

## Decide first

1. **App id.** `data/target.json` uses `org.doitos.terminal` as a placeholder.
   Termux's build scripts say to keep it at 21 characters or fewer.
   - A new id means every package has to be rebuilt for the new `$PREFIX`.
   - Keeping `com.termux` could avoid rebuilding, but the app would be signed with
     our key, so people could not install official Termux over it or mix in
     official add-on apps.
2. **Package server.** Rebuilt packages need somewhere to be downloaded from. Until
   there is one, `pkg install` has nothing to use: `update terminal apps` stays
   planned (set `package_repo` in `data/target.json` once it exists), and everything
   the terminal needs must be inside the first download.
3. **Where the source is published.** Termux's app is GPL v3 only (its terminal
   emulator libraries are Apache 2.0). Anyone who gets our build must be able to get
   the matching source, including our changes. Rebuilt packages keep their own
   licences, many of them GPL, with the same duty. Plan separate public repositories,
   as the roadmap says for forked projects. This folder stays Apache 2.0.

## The app (fork of termux-app)

- Change the package name: `TermuxConstants`, the `TERMUX_PACKAGE_NAME` placeholders
  in `app/build.gradle`, and the `strings.xml` entities. Follow the instructions in
  `TermuxConstants`.
- Change the name and icon so it is not taken for official Termux, and add a TV
  banner.
- Point the bootstrap download in `app/build.gradle` at our own bootstrap zips.
- Sign it with our own key.
- Keep `targetSdkVersion=28` unless tested otherwise: apps targeting newer Android
  cannot run programs from their own data folder, which Termux relies on.
- New work for a box with a controller (none of it exists):
  - a button that types `doit menu` and Enter;
  - a way to bring up and leave the on-screen keyboard with a controller;
  - D-pad access to the extra-keys row, or a controller mapping for it;
  - a text size that reads well from a sofa, as the default;
  - later, the roadmap's "terminal panel" for Doit explorer.

## The packages (our copy of termux-packages)

- Set `TERMUX_APP__PACKAGE_NAME` in `scripts/properties.sh`.
- Build bootstraps with `scripts/build-bootstraps.sh`, which builds from source, for
  `aarch64` (and `arm` if the `sif` build turns out to need it). Its `--add` option
  puts extra packages in: at least `python` and `doit-terminal`, and `android-tools`
  if the adb commands should work offline.
- Add `packages/doit-terminal/` from `packaging/doit-terminal.build.sh` (a draft).
- Patch the bash package's `etc-bash.bashrc` to end with:

      [ -r "@TERMUX_PREFIX@/share/doit-terminal/shell/doit.bash" ] && . "@TERMUX_PREFIX@/share/doit-terminal/shell/doit.bash"

  It has to come after the `command-not-found` part, so the typo helper can hand
  over to it.
- Add the DOIT keyring and repository address in place of Termux's, and remove
  `termux-change-repo` mirrors that serve `com.termux` packages.

## Restart into recovery ("leave doit os")

Owner's requirements: DOIT OS must not gatekeep people from leaving it, and child
accounts must not be able to replace the OS. The command explains everything today,
but refuses to restart in every account because the account type is unknown.

**OS support needed for the child account gate:**

- A way for the terminal to ask the system whether the current Android user is a
  child. The child must not be able to change the answer, so not an environment
  variable, a setting or a file in their own folder. `account_type()` in
  `doit_terminal/account.py` is the one place to connect it; anything but a clear
  "adult" stays refused.
- A parent PIN check, if a parent should be able to approve from a child account.
- The same rule enforced by the OS itself, which the terminal cannot do: Developer
  options, Network debugging, factory reset and the restart menu closed to child
  accounts (debugging from a child account would get round the terminal), and the
  boot-time recovery menu protected. The roadmap already notes the last one needs
  separate work. With an unlocked bootloader, someone with the box and a computer
  can still replace the system.

For one press without Network debugging, the OS also needs one of these (not
designed or built):

- a restart-to-recovery entry in the box's power menu or developer settings, as the
  roadmap's "Restart menu" describes; or
- the terminal, or a small DOIT system app it can call, signed to hold Android's
  `REBOOT` permission. That permission is for system apps, which the terminal as an
  ordinary removable app is not, so a small system app is the likelier route. It
  should do the reboot only, after its own yes on screen.

Also needed, outside the terminal: a recovery that accepts other systems' files, an
install guide for leaving, and nothing that locks the bootloader. A system restart
button must check for a child account itself.

## The sound and Wi-Fi commands

They need the Termux:API companion app, rebuilt with the same id and signing key,
plus the `termux-api` package. Without both they are hidden. It is not decided
whether DOIT OS ships it.

## Putting it in the OS

- Not in `product.mk` and no `Android.bp` yet: there is no APK to add.
- The roadmap wants preinstalled apps to be ordinary apps installed on first boot,
  so they can be uninstalled. It is not a system app. That installer does not exist
  either.
- Record it in `docs/PACKAGES.md` when it is added.

## To check on a real build

- **Size.** Python and the bootstrap count against the 1 GB target. Measure them.
- Android 12 and later can kill an app's child processes. Test long jobs.
- Every `am start` screen: the action names were found in LineageOS 22.2's
  `TvSettings` manifest, but none has been opened on a box.
- `pm list packages`, `ps`, `ping` and `getprop` from the app on Android 15.
- Network debugging on the DOIT build: the port may not be 5555 and it may ask for a
  pairing code. `adb_device` in `data/target.json` sets the address.
- That a preinstalled app targeting API 28 installs without warnings.
