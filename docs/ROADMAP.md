# Roadmap

DOIT-OS is part of an "open-garden" software suite: software you control, can
change and can leave. It aims to feel like an Android desktop gaming computer.

This is a plan. Nothing here has been built or run on a device yet.

## What it should be

**Open and yours**
- Offline-first, with local accounts only.
- No Google apps or services.
- No NVIDIA apps, such as GeForce NOW. NVIDIA drivers and services stay only
  where the hardware or gaming performance needs them.
- **Every app can be uninstalled, including the ones that come with the OS.** No
  blocked uninstall buttons.
- A base that others can fork and build on, with or without an AI agent, without
  asking.

**Desktop**
- A KDE-style taskbar, familiar to Linux users.
- Fast and smooth, with snappy, bubbly transitions.
- Extremely customizable, as Linux is.

**Game mode**
- Should feel like playing on a Steam Deck.
- Ultra customizable: whole new interfaces can take over game mode.
- Gets its own customization system, our version of the idea behind Decky Loader.
- Anyone can take it to an AI agent and say, "Hey, make me a new interface to use
  with DO IT OS."

**Privacy, security and performance**
- Hardened, but never at the cost of gaming performance.

**"Zero mascots."** DOIT-OS does not need one to sell itself; people will like it
when they try it.

## Gaming focus

**The games you bring.** The OS does not push games on anyone. In this order:

1. **Native Android games run great:** a steady frame rate, low input lag and
   controllers that just work.
2. **Your library is only yours:** what you installed or added, with no store
   banners, suggestions or sponsored tiles.
3. **Adding your own is easy,** including your emulators and ROMs. **"Zero
   emulators"** come preinstalled. They show up in the same library, with save
   states and switching where they allow it.
4. **PC streaming as a bonus:** Moonlight is preinstalled and needs a PC that does
   the heavy lifting.

The test for a new feature: does it help you play your game? If it is there to get
you to play something else, it is out.

## Size target

**Goal:** the whole vision here, working and playable, in no more than **1 GB** installed.

- The SHIELD has limited storage, so every part has to earn its space.
- Count the OS and the apps that come with it. Games, saves, recordings and kept
  system versions are not counted; show the space they use.
- Record the size of each release, and of each thing added.

Still to check: the official LineageOS 22.2 download for `foster` dated
2026-12-14 is listed at 770 MiB, about 807 MB, before anything of ours is added.
That is the compressed file; the space it takes once installed is larger and has
not been measured. Measure it on the first build.

### Trimming plan

Build from LineageOS's source and choose what goes into the image, rather than
deleting things afterwards.

- Leave out LineageOS apps we do not need. Record each one in `docs/PACKAGES.md`.
- Trim extra languages, sounds, wallpapers and fonts.
- Remove unused features and drivers, checking them one at a time.
- Compress the system partition, if the SHIELD build supports it.
- Measure the size after each cut.

Most of the space is the Android core, the kernel and NVIDIA's hardware drivers,
which the box needs. Compression and some other space savers can cost speed, and
gaming performance comes first.

### Install attempts

Start with the 1 GB target. Expect the first install of the final product to fail.

1. **First attempt fails:** scan for errors, bugs and glitches, then fine-tune.
2. **Second attempt fails:** go back to the drawing board. Scan for errors, bugs
   and glitches again, fix them, fine-tune what needs it, and build again.
3. **Third attempt fails:** question whether to raise the target a notch, to 2 GB.

## Lightweight goal

**Aim:** a light operating system that is not demanding on the hardware. Android
itself takes a good share of memory, so light means adding as little as possible
on top.

- **Run less in the background:** only start what you are using.
- **Let games have the box:** pause the desktop, widgets and effects while you
  play.
- **Keep the eye candy optional:** glass, pop2 and live wallpapers can be turned
  down or off.
- **Choose small apps:** check the cost of anything preinstalled.
- **Measure against plain LineageOS:** memory and processor use. If we make it
  heavier or slower, fix it or cut it.

## Developer mode

A tinkerer's OS: developer mode is on by default, and the user can turn it off.

| Setting | Default |
|---|---|
| Developer options menu | On |
| Debugging from a computer (USB or network) | Off until the user turns it on |
| Rooted debugging | Off until the user turns it on |

Rooted debugging needs a `userdebug` build, which the build docs use. Full root for apps would need a tool such as Magisk, added by
the user.

## Desktop design

**Taskbar**

*Left: app menu button.* Click it, or press the Windows/Super key.

*Middle: apps.*
- Pinned apps stay put; running ones get an underline.
- Click to open, click again to minimise.
- Right-click to pin, open a new window or close.
- Drag to reorder.
- Several windows of one app group into one icon.
- Hover or highlight an app to see a preview of its window.
- A game left paused shows here, ready to resume.

*Right: tray.*
- Volume, Wi-Fi, Bluetooth and USB drives, with safe eject.
- Notifications, with a Do not disturb switch.
- Account picture, to switch users.
- Clock, which opens a calendar.
- **Game mode** button.

*Far corner:* show desktop.

*Options.*
- **Position:** bottom (default), top, left or right.
- **Size:** Small, Medium or Large.
- **Auto-hide:** off by default.
- **Look:** solid, see-through or glass, to match your game mode style.
- **Lock the taskbar** so it cannot be moved by accident.

*Controller:* a button jumps to the taskbar, then the D-pad moves along it.

![Taskbar mockup](media/taskbar.png)

**App menu**

*Opening it.* The **DO IT** button or the Windows/Super key. It opens from the
taskbar; Esc or clicking outside closes it.

*Layout.*
- Search bar at the top, already active, so you can just type.
- Categories down the left: Favourites, All apps, Games, Internet, Media, Tools,
  Settings, Recent.
- Apps on the right.
- Account and power along the bottom.

*Search.*
- Finds apps, settings and your files.
- Enter opens the top result.
- Stays on the box; no web results.

*For each app (right-click).*
- Open, or open in a new window.
- Pin to taskbar, add to desktop, add to favourites.
- App info, hide, uninstall.

*Options.*
- View as Grid or List.
- Size: Compact, Normal or Full screen.
- Make and rename your own categories.

*Power:* lock, switch account, game mode, sleep, restart, shut down.

*Controller:* D-pad to move, shoulder buttons to change category, on-screen
keyboard for search.

*Accounts.* Each account has its own favourites and hidden apps. Child accounts
see only allowed apps, and cannot uninstall unless a parent allows it.

![App menu mockup](media/app-menu.png)

**Windows**

*Title bar.* App icon and name; minimise, maximise and close. Double-click to
maximise.

*Moving and sizing.*
- Drag the title bar to move; drag edges or corners to resize.
- Snap to halves and quarters by dragging to an edge or corner.
- Windows remember their size and place.

*Switching.*
- Alt+Tab, with a preview of each window.
- Overview: see every open window at once.
- Show desktop in the taskbar corner.

*Virtual desktops.* Up to 4, and a window can be sent to another one.

*Right-click the title bar:* keep on top, move to another desktop, fullscreen,
force close.

*Controller:* hold a button to move or snap the focused window with the D-pad;
another button opens the overview.

*Looks:* animations and corner style match your theme, and animations can be
turned off.

*Limits.*
- Games open fullscreen by default.
- Some apps will not resize. They open at a fixed size, and the box says so.
- A background window may be closed to save memory, and reloads when you return.

![Windows mockup](media/windows.png)

**Desktop**

*Wallpaper.*
- A picture, a slideshow or a plain colour.
- Live wallpapers as an option, paused while a window covers them or a game runs.
- Use a screenshot as the background.

*Icons.*
- Shortcuts to apps, games, files and folders.
- A USB drive appears when you plug it in.
- Snap to grid, sort, choose the size, or hide all icons.

*Trash.* Deleted files go to a Trash you can restore from.

*Widgets.*
- Clock and date, system monitor, storage space, notes and media controls.
- Drag to place, resize, lock in place.
- Community widgets through our customization system.
- No weather widget by default, since it needs the internet; it could be an
  add-on.

*Right-click menu:* new folder or file, paste, change wallpaper, add widget,
display settings, open terminal here.

*Controller:* the D-pad moves between icons; one button opens the menu.

*Accounts.* Each account has its own desktop. A parent can lock the layout for a
child account.

![Desktop mockup](media/desktop.png)

**Included tools**
- Doit explorer, our own terminal, settings and a task monitor to see and close
  what is running.

**Customizing**

*Themes.* **DO IT Dark is the default theme** on first boot, in both desktop and
game mode: ink and navy backgrounds, a mint accent with sky blue and lavender,
orange for warnings, and glass panels. You can change to light, pick your own
accent colour, window and panel style (solid, see-through or glass), and square
or rounded corners.

![DO IT Dark theme mockup](media/doit-dark.png)

*Appearance.*
- Icon packs and swappable launchers.
- Fonts and text size.
- Mouse pointer style and size.
- Sounds for startup, notifications and clicks, each can be off. See also the
  bell in [Notifications](#notifications-planned) and menu sounds in
  [Display and sound](#display-and-sound-settings-planned).
- Animations: bubbly, calm or off.

*Layouts.*
- Presets to start from: KDE-style (default), classic, dock and TV.
- Add more panels and choose what is on each.

*Sharing.*
- Save your setup (theme, layout and widgets) as one file.
- Export and import by USB.
- Community themes through our customization system.
- Anyone can take it to an AI agent and ask for a new one.

*Safety net.*
- Preview before applying, and undo.
- Reset to default.
- If a theme breaks the desktop, it starts in the default look.
- Imported themes show what they can access before installing.

*Accounts.* Each account has its own look. A parent can lock customizing for a
child account.

*Game mode* starts in DO IT Dark too, so both match. You can give it its own
look.

*Size:* fonts, icon packs and sounds count against the 1 GB target, so extras are
optional downloads or added by USB.

![Customize screen mockup](media/customize.png)

**Input**
- Mouse and keyboard are the best experience.
- Controller: the stick moves a pointer, with an on-screen keyboard.
- Keyboard shortcuts you can change.

**Accounts**
- Each account has its own desktop.
- Child accounts get only their allowed apps.

**Build in stages:** taskbar and app menu first, then windows, then customizing.

Still to check: Android 15's built-in windowing is basic, so much of this may be
our own work or borrowed from open-source projects. Some apps will not resize
well, and with 2 or 3 GB of memory only a few windows are likely to stay running.

## Game mode design

- Full screen and controller-first.
- Game library and recent games.
- A [quick access menu](#quick-access-menu-planned).
- One button to switch between game mode and the desktop.
- Visual effects pared back while a game runs.

Steam's own interface does not run natively on the Shield, so this is our own.

### Quick access menu (planned)

Slides in from the right over whatever you are playing, a bit like the Steam
Deck's.

**Opening it**
- **Hold the Home button,** or a button combo you choose.
- **The same press closes it,** and you are straight back in the game.

**Quick**
- **Volume and brightness** (brightness dims the picture; the box cannot control
  the TV's backlight).
- **Wi-Fi, Bluetooth and Offline mode.**
- **Screenshot and screen recording.**
- **Go to desktop.**
- **Sleep, restart, shut down.**

**Performance**
- **Profile:** maximum speed, balanced or quiet.
- **Frame rate limit.**
- **Performance overlay:** see [Performance settings](#performance-settings-planned).
- **Save for this game.**

**Controller**
- **Battery and player number.**
- **Act as:** Xbox, PlayStation, Nintendo and so on.
- **Button mapping** for this game.

**Game**
- **Save and load state,** where the emulator supports it.
- **Switch game** from recent ones.
- **Close game.**

**Look**
- **Switch layout** without restarting.
- **Highlight effect and icon frames.**

**Make it yours**
- **Choose which tiles appear** and their order.
- **Add community tiles** through our own customization system.
- **Child accounts** see volume, controller, accessibility and close game.

Still to check: performance profiles, frame limits and save states need testing
on the Shield, and save states depend on each emulator.

The mockup shows the menu over a sample game:

![Quick access menu mockup](media/quick-access.png)

#### Taking a screenshot (planned)

**The moment you press it**
1. The menu slides away first, so it is not in the picture.
2. The screen flashes and plays a shutter sound.
3. A small preview appears in the corner for a few seconds. The game keeps
   running.

**From the preview**
- **View** it full screen.
- **Delete** it.
- **Copy to USB.**
- **Use as** this game's icon or background.

**Where it goes**
- A **Screenshots** gallery on the box, sorted by game.
- Each account keeps its own.
- Saved at the screen's resolution, as **PNG** (default, no quality lost) or
  **JPG** (smaller file).
- Nothing uploads on its own.

**Faster ways**
- A button combo of your choice, without opening the menu.
- Hold it to start a screen recording instead.

**Choices in settings**
- **Save as:** PNG or JPG, also changeable from the preview.
- **Flash and sound:** On or Off.
- **Where to save:** box or USB drive.

**Child accounts** keep the short menu. A parent can turn on the screenshot
button combo for them.

Some video apps block screenshots; the box should say so instead of saving a
blank picture.

![Screenshot preview mockup](media/screenshot-preview.png)

#### Screen recording (planned)

**Starting**
- Press **Record screen** in quick access, or hold the screenshot button combo.
- The menu slides away and a 3-second countdown runs.

**While it records**
- A small red dot and timer sit in a corner and are not part of the video.
- Open quick access to pause or stop.
- It warns when space is low and stops safely before the drive is full.

**When you stop**
- A corner preview, like screenshots: **Play**, **Delete**, **Trim**, **Copy to
  USB**.

**Settings**
- **Quality:** 720p, 1080p or 4K (1080p by default).
- **Frame rate:** 30 or 60 (30 by default).
- **Sound:** game sound, microphone, both or none. Microphone off by default.
- **Maximum length:** 5, 15 or 30 minutes, or no limit.
- **Save to:** box or USB drive.
- **Instant replay:** see Instant replay below.

**Where it goes**
- A **Recordings** gallery, sorted by game, kept per account.
- Nothing uploads on its own.

**Child accounts** cannot record unless a parent allows it.

Still to check: recording must not cost gaming performance, so measure it on the
Shield, especially 4K, 60 frames and instant replay. Some apps block recording.

![Screen recording mockup](media/screen-recording.png)

#### Instant replay (planned)

**Turning it on**
- Off by default.
- Turn it on in quick access or settings, for all games or just chosen ones.
- A small icon shows while it is running.

**How it works**
- It keeps only the last stretch of play and throws away anything older.
- **Length:** 15 or 30 seconds, or 1, 2 or 5 minutes. 30 seconds by default.

**Saving a moment**
- Press **Save replay** in quick access, or a button combo of your choice.
- The game keeps running.
- A corner preview appears: **Play**, **Trim**, **Delete**, **Copy to USB**,
  **Open in editor**.
- Saved as MP4 or MKV into the Recordings gallery.

**Privacy and safety**
- Microphone off unless you turn it on.
- Nothing is kept after you close the game, unless you saved it.
- Nothing uploads.
- Child accounts only if a parent allows it.

**Protecting performance**
- 720p or 1080p at 30 frames; no 4K for replay.
- Turns itself off if the game starts to stutter or space runs low, and says so.

Still to check: replay records the whole time you play, so it is the feature most
likely to slow a game, and its constant writing adds storage wear. A rough
estimate at 1080p is 45 MB for 30 seconds. Measure all of it on the Shield.

![Instant replay mockup](media/instant-replay.png)

#### Video trimmer and editor (planned)

The game menu opens it as its own screen, built to be used with a controller.

**Trim**
- Cut the start and end. Quick, with no loss of quality; the cut may land a
  second or so off unless the video is re-made.

**Edit**
- Join clips and cut out the middle.
- Change speed.
- Add text or music, or mute the sound.
- Save as a new video, so the original stays.

**Save as**
- **MP4,** the default.
- **MKV,** needs FFmpeg, listed under Licences.

Saving an edit re-makes the video, so it waits until no game is running.

Possible base: [Media3 Transformer](https://developer.android.com/media/media3/transformer),
Android's free video editing library. Still to check: speed on the Shield.

![Video editor mockup](media/video-editor.png)

#### Save and load states (planned)

A save state freezes the game at that exact moment, so you can jump back to it.

**Saving**
- Press **Save state** in quick access, or a button combo.
- 10 slots per game, plus a quick slot.
- Each slot shows a picture, date and play time.
- It asks before overwriting a slot.

**Loading**
- Pick a slot from the list, seeing its picture first.
- Asks before loading, since unsaved progress is lost.
- **Undo load** brings you back to where you were.

**Automatic**
- Auto-save on closing a game, and offer **Resume** next time.
- Timed auto-save every few minutes, off by default, in its own slots so it never
  overwrites yours.

**How the slots are shown** (remembered for next time)
- **View:** Grid, List or Preview (one large picture beside the slot names).
- **Size:** Small, Medium or Large, for Grid and List.

**Looking after them**
- **Lock** a slot so it cannot be overwritten or deleted.
- Name or delete slots.
- Back up and restore on USB.
- Each account keeps its own, and ejecting an account takes them along.
- Nothing uploads.

**Where it works**
- Only in emulators that support it. Android games do not generally offer save
  states, so the menu greys out and says why.
- A state may stop loading after an emulator update, so warn about it. The game's
  own in-game save is the safer long-term one.
- Some achievement modes, such as RetroAchievements' hardcore mode, do not allow
  loading states.

Still to check: how our menu talks to each emulator you add. Test each one; some
may not work with it.

![Save state slots mockup](media/save-states.png)

Small grid:

![Save slots as a small grid](media/save-states-small.png)

List:

![Save slots as a list](media/save-states-list.png)

#### Switch game (planned)

**Opening it**
- Choose **Switch game** in quick access, or hold a button combo.
- A row of your recent games appears over the one you are playing.
- Each shows a picture, name and when you last played.

**Switching**
- Pick a game and it opens.
- **Quick swap** jumps between your last two games.
- **Keep running:** a game still in memory resumes where it was.
- **Closed:** if the box had to close it, it says so before you pick.

**Not losing progress**
- **Emulators:** auto-saves a state before switching, then offers **Resume**.
- **Android games** have no save state, so it warns you first if the game might
  be closed.

**Managing**
- Close a game from the row.
- **Pin** favourites so they are always there.
- **Browse library** for anything not listed.

**Limits**
- **How many games to remember:** 3, 5 or 10.
- Only one game is in focus at a time; the others are paused, with no sound.
- Instant replay and recording stop when you switch.
- Child accounts only see games they are allowed to play.

Still to check: SHIELD models have only 2 or 3 GB of memory, so big games are
likely to be closed in the background. Test how many stay running.

![Switch game row mockup](media/switch-game.png)

#### Game library (planned)

Everything you can play, in one place. No games come with the box.

**Browsing**
- A grid of games, with the chosen one's details beside it.
- **Filters:** All, Recent, Favourites, Android, each emulated system, your
  collections, Hidden.
- **Sort:** name, last played, play time or newest.
- **Search** with an on-screen keyboard.

**Adding games**
- Installed Android games appear by themselves.
- Emulated games come from a USB drive or a folder on the box.

**For each game**
- Play, favourite, add to a collection, hide.
- **Change artwork:** your own picture or a screenshot. Downloading box art is
  off by default.
- **Remove:** asks first, and keeps your saves unless you say otherwise.

Each account has its own library, favourites and collections. Child accounts see
only the games they are allowed to play.

![Game library mockup](media/game-library.png)

#### Switching between game mode and desktop (planned)

**Going to the desktop**
- **Go to desktop** in quick access, or a button combo you choose.

**Coming back**
- A **Game mode** button on the taskbar, or the same combo.

**Your game**
- It is paused and muted, and shows on the taskbar.
- Resume it or close it from the desktop.
- Emulated games auto-save a state first, in case the box has to close them.
- Recording and instant replay stop.

**Settings**
- **Start in:** game mode (default), desktop, or whichever you used last.
- **Child accounts:** a parent chooses whether the desktop is allowed.

The desktop in this mockup is a placeholder; see [Desktop design](#desktop-design).

![Desktop switching mockup](media/desktop-switch.png)

#### Performance settings (planned)

**Profile**
- **Balanced** (default): full speed when a game needs it, slower and quieter
  when it does not.
- **Max:** holds speed high for heavy games. Warmer, and the fan is louder.
- **Quiet:** caps speed to keep the fan slow, for light and older games.

**Frame rate limit**
- 60 (default), 30 or Off. A limit of 30 can steady a heavy game and run cooler.

**Performance overlay**
- Off (default), frame rate, or everything: frame rate, processor, graphics,
  memory and temperature.

**Per game**
- **Save for this game** remembers the profile and limit for it.

Child accounts do not see these.

Still to check: which of these LineageOS can control on the Shield (processor
and graphics speed, fan, frame limit). Test each before offering it.

![Performance settings mockup](media/performance.png)

### Console-style layouts

Give game mode the look of your favourite console's interface. The interface is
eye candy: your games and settings stay the same underneath.

- **Console style layouts are not available to select at first.** You have to
  import them as template files that you made, whether you coded it yourself or
  got an AI to do it for you.
- The starting templates and console list are in
  [Console style layouts "planned" templates](CONSOLE_STYLE_LAYOUTS.md).
- **The card row is the default layout.**
- A layout changes the whole arrangement, not only the colours.
- Switch layouts from the quick menu without restarting.
- Built in from the start: card row, cross menu and tile dashboard, with our own
  art and sounds. No console styles.
- People can make and share more as template files.

### Card row highlight effect: "pop2" (chosen look)

Every game in the card row gets it, one at a time, as you highlight it with the
joystick. Each glows in its own colour:

- The card grows and pulses like a heartbeat, with a glow in the game's colour.
- The other cards dim.
- A white ring bursts outward as you land on it, with a quick flash.
- Window-glass bands (one broad, three thin) with icy blue and pink tints slide
  across it from right to left, fade out and repeat every 2.2 seconds.
- A star sparkle turns in the top-right and bottom-left corners.
- The card's edge lights up and dims as the bands cross.

It was tried as a web mockup only. Still to do: build it in the Android
interface, check that it stays smooth on the Shield, and offer a setting to calm
it down or turn it off.

### Highlight effect: "Calm"

The quieter choice beside pop2:

- The card grows a little, with a soft white glow.
- One faint, wide glass band drifts from right to left every 5 seconds.
- The other cards dim only slightly.
- No heartbeat, ring burst, flash, sparkles or colour tints.

### Game icon frames (planned)

The user picks the shape of their game icons: **Circle, Square, Portrait or
Landscape**.

- First-time setup, on the first boot after installing, asks which shape to start
  with and shows a preview of each.
- It can be changed later in Settings, UI interface settings, Game mode UI
  settings.
- The pop2 effect follows whichever shape is picked.
- The pop2 look on all four shapes is chosen.
- Game art has to look good when cropped to each shape.

Videos of the mockup (made-up games):

- [pop2](media/pop2.mp4)
- [pop2 moving across the games](media/pop2-all-games.mp4)
- [pop2 on Portrait, Landscape, Square and Circle](media/pop2-shapes.mp4)

### First-run setup (planned)

**Aim:** offline-first, with an offline install. We tweak it until it is right.

- The install carries everything it needs, so the download is bigger than an
  online install would be. With the same apps, the installed size is about the
  same.
- Extras stay optional, added later from USB or a store.
- The system is first flashed from a computer; then setup appears.

**Steps**
1. **Welcome:** language.
2. **Accessibility:** large text, high contrast, screen reader and reduce motion,
   before anything else.
3. **Controller:** pair it; the SHIELD remote or a USB keyboard also works.
4. **Screen:** resolution, and fit the picture to your TV.
5. **Internet:** Wi-Fi, Ethernet or **Stay offline**, offered as a normal choice.
6. **Date and time:** set by hand if offline.
7. **Account:** name, picture and optional lock, no email.
8. **Start in:** game mode or desktop.
9. **Look:** icon shape and highlight effect.
10. **Apps:** untick any preinstalled app you do not want.
11. **Privacy summary:** what is on and off, in plain words.
12. **Done:** a short tour you can skip.

**Rules**
- **Back** works on every step, and most steps can be skipped.
- No sign-in to any service.
- **Restore from USB** is offered at the start, for a backup or an ejected
  account.
- Everything chosen can be changed later in settings.

![First-run setup mockup](media/first-run-setup.png)

### Sign-in and lock screen (planned)

**Who's playing?**
- A row of accounts with name and picture, moved through with a controller.
- Hidden users are not on this row. They are in the hidden users list, where
  blurred ones stay blurred.
- With one account and no PIN, the box goes straight in.

**Unlocking**
- Your choice: none, a PIN, a password, or a button pattern on the controller.
  A keyboard works too.
- After 5 wrong tries there is a wait that gets longer.

**The lock screen**
- Clock and date over your wallpaper.
- Sleep, restart and shut down.
- Notifications do not show unless you turn them on, and you can still hide
  their text.

**When it locks**
- After waking from sleep.
- After an idle time you choose, off by default.
- Never while a game or video is playing.

**Child accounts**
- A parent sets their PIN and can reset it.
- Screen time limits show here: "Time's up for today".

**Forgotten PIN**
- There is no email recovery, since there are no online accounts.
- That account's data may be unrecoverable, so setup should say so and suggest a
  USB backup.

**Boot animation**
- A short DO IT logo. Load a custom one by USB, or turn it off.

![Boot animation mockup](media/boot-animation.png)

- [Boot animation video](media/boot-animation.mp4)

Still to check: TV builds normally have no lock screen like this, so it may need
our own work. The controller pattern would be ours to build.

![Lock screen mockup](media/lock-screen.png)

### Backup and recovery (planned)

**Backup**
- To a USB drive you choose; nothing uploads.
- Pick what goes in: accounts, settings, game saves, apps list, screenshots and
  recordings.
- Manual, or a reminder every so often (off by default).
- It checks the file reads back before saying it is done.
- Optional password on the backup.

**Restore**
- From first-run setup or settings.
- Restore everything or just parts.

**When something goes wrong**
- **Safe mode:** starts with your added apps and themes off.
- The default look comes back if a theme or layout breaks the screen.
- Go back to an earlier system version (see System versions below).
- Factory reset is not available to child accounts.

**System versions**
- **Downgrade system version** is an option.
- The box stores backups of previous system versions, to revert to whenever you
  like.
- No limit on how many times you downgrade, or upgrade again after a downgrade,
  as long as the file is on the system.
- Add a version file from USB, or delete a kept one to free space. The running
  version's file is kept.
- It asks you to back up first.

Still to check: Android does not normally allow going back. Data written by a newer
version may not work on an older one, so a downgrade may need a wipe and a
restore. Test this on the SHIELD. Each kept version is large (the LineageOS
download alone is about 800 MB), so the list shows the space used.

**When it will not start**
- **Recovery menu:** restart, install an update file or wipe.
- Last resort: reflash from a computer, which erases the box.
- A plain-language rescue guide ships with each release.

Still to check: what the SHIELD's recovery allows, including going back to an
older version, and whether you can return to NVIDIA's original software.

![Backup and recovery mockup](media/backup-recovery.png)

![System versions mockup](media/system-versions.png)

### On-screen keyboard (planned)

A built-in keyboard is preinstalled; which one is not chosen yet. The controller
typing, terminal keys and theming below are what we want from it.

**Autocorrect is off by default.** You can turn it on in the keyboard settings.

**When it shows**
- Automatically when you select a text box.
- Hidden when a real keyboard is plugged in.

**Typing with a controller**
- D-pad or stick moves the highlight.
- Button shortcuts for delete, space, shift and enter.
- Shoulder buttons move the cursor.
- A faster Steam-style mode: each stick picks letters on its half.

**Layouts**
- QWERTY, AZERTY, QWERTZ, Dvorak and Colemak.
- Numbers, symbols and emoji.
- Terminal row: Ctrl, Alt, Tab, Esc and arrows.

**Look and size**
- Follows your theme.
- Small, Medium or Large; docked or floating, out of the way of the text box.

**Privacy**
- No internet access.
- Word suggestions stay on the box, per account, with a clear button.
- Nothing is learned from password fields.

**Also**
- Clipboard history, off by default.
- Swap in another keyboard app and remove ours.
- Child accounts cannot add keyboards unless allowed.

Still to check: which keyboard to build on, its size and licence, that it asks
for no internet permission, and how well it works with a controller on the
SHIELD.

![Keyboard mockup](media/keyboard.png)

### Notifications (planned)

**Where they show**
- A small pop-up in a corner.
- A list in quick access (game mode).
- A bell in the taskbar (desktop mode).

**Bell sound**
- The bell's sound is customizable: use your own MP3.
- Pick the file from storage or a USB drive, hear it before saving, and go back
  to the default at any time.

**While you play**
- Quiet by default in games: they wait in the list.
- Low controller battery and storage full still show.
- A Do not disturb switch in quick access.

**Control**
- Turn notifications on or off per app.
- Choose the corner, how long pop-ups stay, and sound on or off.
- Clear one or clear all.

**Privacy and accounts**
- Each account sees only its own.
- Hide message text, showing just the app name.
- Nothing shows on the lock screen unless you turn it on.
- Child accounts: parents choose which apps can notify.

**No ads**
- Nothing from us pushes ads or news.
- No Google push service, so some apps may only notify while open or running in
  the background, and some not at all.

**What the system tells you**
- A screenshot or recording was saved.
- A download or backup finished.
- A controller connected.
- A USB drive with an update file was plugged in.

Still to check: whether the TV build shows Android's notification list properly,
or we need to build our own.

![Notifications mockup](media/notifications.png)

### Doit explorer (planned)

Our own file manager, built by us. The aim is to get as close to KDE's Dolphin as
an Android version can, rather than an Android-style file manager.

**Layout**
- Places sidebar: your folders, Trash, network and devices.
- Icons, Compact and Details views, with zoom.
- Tabs and split view.
- Address bar with back, forward and up.
- Info panel with actions for the selected file.
- Terminal panel that follows the folder you are in.

**What it does**
- Browse the box, USB drives and network shares.
- Copy, move, rename, delete, make folders, select several at once.
- Zip and unzip.
- Install an APK from a file, with a warning first.
- Open with a chosen app.
- Sort and search, show hidden files.
- Trash you can restore from, emptied when you choose.
- Works with controller, mouse and keyboard.

**Accounts**
- Each account sees only its own files, plus a shared folder.
- Child accounts: an APK waits on standby, not installed, until a parent approves
  it. No network shares unless allowed.

![Doit explorer mockup](media/file-manager.png)

### Task monitor (planned)

- What is running, with memory and processor use for each.
- Close or force stop an app.
- Total memory, processor, storage and temperature.
- The game overlay, as set in
  [Performance settings](#performance-settings-planned).
- See which apps start at boot, and turn them off.
- Developer view: the process list, only with developer mode on.
- Child accounts: view only.

It is likely ours to build as part of the system, since Android limits what an
ordinary app can see.

Still to check: which readings the SHIELD reports, such as temperature and frame
rate.

![Task monitor mockup](media/task-monitor.png)

### Accessibility (planned)

**Seeing**
- Text size and whole-screen scaling.
- High contrast and bold text.
- Colour blind filters.
- A magnifier you can toggle from a controller shortcut.
- Screen reader and spoken menus.

**Hearing**
- Subtitles: size, colour and background.
- Mono audio and left/right balance.
- On-screen flash when the bell rings.

**Controls**
- Remap any button; one-handed layouts.
- Sticky keys and hold-instead-of-tap timing.
- Stick dead zone and a slower pointer.
- Voice control: later, if it can run fully offline.

**Calm and focus**
- Reduce motion, which turns off the shine and Pop2 effects.
- A No flashing option. It also keeps the bell flash off.
- Quiet mode for sounds and pop-ups.

**Where it lives**
- A page in settings, plus a shortcut in quick access.
- Offered in first-run setup, before anything else.
- Saved per account.

Still to check: which screen reader and voice can run offline. Android's usual
one is TalkBack. They count against the 1 GB target, so they could be optional.

![Accessibility mockup](media/accessibility.png)

### Language, date and time (planned)

**Language**
- Pick the system language, and a fallback for anything not translated.
- Per account, and per app where the app allows it.
- Keyboard layout and spoken voice are set separately.
- Extra languages are optional, from a download or USB, to protect the 1 GB
  target.

**Klingon (tlhIngan Hol)**, just for shits and giggles
- A selectable language.
- Written in ordinary letters; the Klingon alphabet (pIqaD) could be an optional
  font.
- We translate our own menus; other apps and Android screens fall back to
  English.
- Labelled unofficial, since some translations will be rough.

**Date and time**
- Set by hand, or automatic when online, with a switch.
- You choose the time zone; no location lookup.
- 12 or 24 hour, date order and first day of the week.
- The clock in the taskbar, lock screen and quick access can each be hidden.

**Stardate**, just for shits and giggles
- The system time can show as a stardate.
- Files, backups and updates keep normal time underneath, so nothing breaks.

**Region**
- Number and temperature units.

Still to check: how long the SHIELD keeps time while unplugged, since an offline
box may need the clock set again; and which stardate formula to use.

![Language, date and time mockup](media/language-time.png)

### Main settings screen (planned)

Sections down the left, the chosen section's options on the right:

- **UI interface:** Game mode UI settings, desktop and taskbar, theme and
  wallpaper, start in game mode or desktop.
- **Network and internet:** Wi-Fi, Ethernet, network time.
- **Controllers and Bluetooth:** pairing and button mapping.
- **Display and sound:** resolution, HDMI-CEC, audio output.
- **Notifications:** pop-ups, bell sound, privacy, per-app control.
- **Accounts:** local users, up to 8, no sign-in or email, an optional lock.
- **Apps:** installed apps, F-Droid and Obtainium, default apps.
- **Storage:** internal storage and USB drives, Doit explorer and task monitor.
- **Privacy and security:** app permissions, unknown apps, private DNS.
- **Backup and recovery:** back up, restore, system versions, safe mode and
  recovery.
- **Accessibility:** seeing, hearing, controls, calm and focus.
- **Language, date and time:** language, keyboard, clock, stardate and units.
- **Developer mode:** menu on, computer debugging off, rooted debugging off.
- **About:** version, licences, restart or shut down.

![Main settings mockup](media/main-settings.png)

### Network and internet settings (planned)

**Connection**
- **Wi-Fi:** on or off, pick a network, saved networks, forget a network.
- **Ethernet:** status, automatic or manual address.
- **Network info:** IP address, signal strength, speed.

**Offline first**
- **Offline mode:** one switch that turns off Wi-Fi and Ethernet.
- **Network access per app:** block any app from the internet.

**Privacy**
- **Private DNS:** Automatic, a server you choose, or Off.
- **Network time:** `time.cloudflare.com`, or your own server.
- **Connection check:** the box's "am I online?" ping; keep it, change the
  server or turn it off.
- **Random Wi-Fi address:** On or Off.

**Advanced**
- **VPN:** add and connect.
- **Proxy:** off or manual.

Still to check: which of these LineageOS already provides on the Shield. Per-app
blocking and the connection check get measured first, see
[NETWORK.md](NETWORK.md) and [HARDENING.md](HARDENING.md).

![Network and internet settings mockup](media/network-settings.png)

### Controllers and Bluetooth settings (planned)

Must have: a built-in button mapper like Steam's, friendly to any third-party
controller, and brand detection.

**Devices**
- **Connected controllers:** name, brand, battery, player number.
- **Pair a new device:** controller, keyboard, mouse or headset.
- **Saved devices:** rename or forget.
- **Bluetooth:** On or Off.

**Brand detection**
- Xbox, PlayStation, Nintendo, NVIDIA Shield, 8BitDo, Logitech, Razer and
  RedMagic pads.
- Shows the matching button icons on screen.
- Many third-party pads say they are Xbox controllers, so recognise them in this
  order: check the device and Bluetooth names and IDs; use shared community
  layouts such as
  [SDL_GameControllerDB](https://github.com/mdqinc/SDL_GameControllerDB); ask
  "Wrong brand?" once and remember the answer.

**Act as another controller**
- Any connected controller can be told to act as Xbox, PlayStation, Nintendo or
  NVIDIA Shield, whatever it really is.
- The chosen layout takes over how its buttons respond. For example, a RedMagic
  pad acting as Nintendo gives B on the bottom button, A on the right, Y on the
  left and X on top, and the on-screen icons match.
- Proposed: the choice is remembered per controller, and "Itself" undoes it.
- To check: whether games can be made to see the pad as that brand on the
  Shield, not only receive the swapped buttons.

**Third-party friendly**
- **Unknown controller:** a short wizard ("press the bottom button") until every
  button and stick is set.
- The profile is saved, so the pad is recognised next time.
- Share or import profiles as small files.

**Button mapper**
- Remap any button on a picture of your controller.
- Per-game profiles that load on their own.
- Dead zone, sensitivity and invert for sticks and triggers.
- Extra layers: hold one button to give the others a second job.
- Macros and turbo, off by default.
- Controller as mouse and keyboard for the desktop.
- A test screen showing each press live.
- Reset to default.

**Players**
- Choose who is player 1.
- Vibration On or Off, with a test.

Still to check: what the Shield supports for pairing, battery and vibration, what
a RedMagic controller reports over Bluetooth and cable (it may look exactly like
an Xbox pad), and whether RedMagic is in the community list. Gyro aiming comes
later, if the Shield can handle it.

The mockup shows a sample RedMagic controller acting as Nintendo:

![Controllers and Bluetooth settings mockup](media/controller-settings.png)

### Display and sound settings (planned)

**Picture**
- **Resolution:** Auto, 4K, 1080p, 720p.
- **Refresh rate:** Auto or a fixed rate.
- **Match the content:** switch rate to suit the video.
- **HDR:** Auto or Off.
- **Screen fit:** shrink the picture if the TV cuts off the edges.
- **Colour:** brightness and warmth, plus a night mode.

**Sound**
- **Output:** HDMI, Bluetooth or USB.
- **Volume.**
- **Speaker setup:** stereo or surround, with a test tone.
- **Surround passthrough:** send sound untouched to a receiver.
- **Audio delay:** fix sound that is out of step with the picture.
- **Menu sounds:** On or Off.

**TV control**
- **HDMI-CEC:** let the TV remote control the box.
- **Turn the TV on and off with the box.**

**Gaming**
- **Game display mode:** favour speed over picture extras.
- **Per-game resolution:** run a heavy game lower for smoother play.

**Power**
- **Screen saver:** choose one, or none.
- **Sleep after:** never, or a set time.

Still to check: 4K, HDR and surround depend on NVIDIA's hardware support in
LineageOS, so test them on the Shield before promising them. NVIDIA's AI
upscaling is not planned.

![Display and sound settings mockup](media/display-settings.png)

### Accounts settings (planned)

Built around offline, local accounts.

**Your account**
- **Name and picture.**
- **Screen lock:** none, PIN, password or button pattern.
- **Switch user.**

**People on this box**
- **Add a user:** just a name and picture. No email, phone or card.
- **Up to 8 users.**
- **Guest:** temporary, wiped when they leave.
- **Child account:** choose which apps and games they can use.
- **Delete a user** and everything of theirs.

**Child account limits** are all in one place, under
[Privacy and security](#privacy-and-security-settings-planned).

**Click a user** and a drop-down list appears with three options:
- **Open:** selects this account and opens it. It becomes the active sandbox,
  separate from the other accounts.
- **Hide:** hides this user and adds them to a hidden users list. Hidden users
  also have the option to blur their name and profile image.
- **Eject account:** works like Eject account in Anti-Social.
  1. Saves everything of that account to a file.
  2. Checks that the file reads back. If saving or checking fails, nothing is
     removed.
  3. Asks you to confirm you have the file, then removes the account from the
     box.
  It is not a delete: importing the file brings the account back, on this box or
  another. You can give the file a password; without one, keep it somewhere safe.
  The screen lock is not saved and can be set again on import.

**What each person keeps to themselves**
- Apps, game saves and settings.
- Game mode look: layout, icon frames and highlight effect.
- Controller profiles.

**Sharing**
- **Shared games folder:** one copy of a game, separate saves.
- **Guest can play my games:** On or Off.

**Signing in**
- **Pick a user at startup,** or go straight in as one person.
- **Online accounts are optional:** added inside the apps that need them, like
  GitHub, and never required to use the box.

**Your data**
- **Back up to a USB drive** and restore.
- **Move your account** to another DO IT OS box.

Still to check: child accounts, the shared games folder, hiding users and saving
a whole account to a file go beyond what Android gives for free. Android does
not normally let the first (owner) account be removed, and some apps block
saving their data.

The mockup shows sample users, one with the drop-down list open:

![Accounts settings mockup](media/accounts-settings.png)

### Apps settings (planned)

**Installed apps**
- **See everything,** including what came with the OS.
- **Sort** by name, size or last used.
- **Show as** a list or a grid.

**Click an app** and a drop-down list appears, like on Accounts:
- **Open.**
- **Hide:** off the home screen, still installed.
- **Uninstall.**
- **More:** permissions, network access on or off, force stop, clear data, move
  to USB.

**Get apps**
- **F-Droid:** the app store.
- **Droid-ify:** another way to get F-Droid apps.
- **Obtainium:** apps from GitHub releases, no account.
- **GitHub app:** find open-source software; needs a GitHub account.
- **Install from USB or a file.**
- **Moonlight:** stream games from your PC.

**Updates**
- **Check for app updates:** only when you ask.
- **Automatic updates:** Off unless you turn it on.

**Defaults**
- **Default apps** for web, video, music and files.
- **Launcher and keyboard:** swap them, then remove the old one if you like.

**Put back**
- **Restore an app that came with the OS** without a factory reset.

Still to check: turning network access off per app and restoring a single
preinstalled app need testing on a real build.

The mockup shows sample apps, one with the drop-down list open:

![Apps settings mockup](media/apps-settings.png)

### Storage settings (planned)

**Overview**
- **Space bar:** how much is used and free.
- **What is using it:** games, apps, videos, pictures and other files.
- **Per user:** how much each person takes up.

**Drives**
- A list of the box's own storage, USB drives, SD cards and network shares.
- **Click a drive** for a drop-down list, like on Accounts: **Open**, **Eject**,
  **Rename** and **Format**.
- **Format** asks twice, because it erases everything on the drive.

**USB drives**
- **Use as:** removable drive, or extra space for apps and games.
- **Move** apps and games between drives.

**Network shares**
- **Add a folder from your PC or NAS** to play files and games from it.

**Games**
- **Choose where ROMs live,** so emulators look in one place.
- **Choose where saves live,** and back them up.

**Clean up**
- **Clear caches.**
- **Find big files.**
- **Find apps you have not used** in a while.
- **Nothing is deleted on its own:** you pick what goes.

**Files**
- **Doit explorer** handles files, see [Doit explorer](#doit-explorer-planned).

Still to check: using a USB drive as extra app space and network shares need
testing on the Shield. SD cards apply only where a model or adapter can read
them.

The mockup shows sample drives, one with the drop-down list open:

![Storage settings mockup](media/storage-settings.png)

### Privacy and security settings (planned)

**Parental controls** (locked behind a parent PIN). The Child account option
under Accounts opens this screen, so the rules live in one place.
- **Pick a child account** to set its rules.
- **App limit:** how many apps the child can install.
- **Storage limit:** a cap on how much space the child can fill.
- **Allow or block by category,** for example games yes, social media no.
- **Ask a parent:** the child requests an app and a parent approves it with their
  PIN. If the box cannot tell what an app is, it waits for approval.
- **Website blocking,** so a blocked app's website is blocked too.
- **Screen time:** daily hours and a bedtime.
- **Approved games just work:** a child can play any game a parent has approved.

*Installing from a file*
- A child can pick an APK from storage or USB. It waits on standby and is not
  installed until a parent approves it with their PIN.
- Once approved, it installs and the child can play it.
- If the parent says no, it is never installed.

*No side doors*
- The rules apply to every way of installing: F-Droid, Droid-ify, Obtainium,
  GitHub, USB and files.
- Child accounts cannot use developer mode, computer debugging or factory reset.
- Only a parent can change or turn off the limits.

Still to check: this needs our own code on top of Android. Apps do not reliably
say what kind they are, so we would likely keep our own category list that
parents can correct.

*Gaps to improve.* Planned for after testing, once we see how things work.
- **Bypassing:** with an unlocked bootloader, a child with a computer and some
  know-how could get around the limits.
- **Age ratings:** none are planned yet, so nothing says what suits what age.
- **Sorting apps:** apps do not reliably say what they are, so the category list
  has to be kept right.
- **Our own code:** it needs careful testing, including by someone trying to break
  it.

**App permissions**
- **See which apps** can use the microphone, camera, location and files.
- **Network access per app:** block any app from the internet.
- **Unknown apps:** choose which apps can install others.

**Locks**
- **Screen lock and parent PIN.**
- **Lock certain apps** behind a PIN.

**Privacy**
- **Offline mode, private DNS and random Wi-Fi address:** shortcuts to the
  Network page.
- **No Google apps and no tracking sign-ins.**
- **Activity record:** see what apps accessed; it stays on the box.

**Security**
- **System update:** from a file on USB only, see below.
- **Encryption and root status,** shown plainly.
- **Antivirus-style scanning:** left out.

Still to check: parental controls, screen time and website blocking need our own
code. With an unlocked bootloader, someone with the box and a computer could get
around them.

The mockup shows sample settings for one child account:

![Privacy and security settings mockup](media/privacy-settings.png)

### System updates: USB only (planned)

The box does not fetch or install system updates over the internet. Updates are
applied by hand, so the owner decides if and when the system changes.

- **No over-the-air updater.** LineageOS's `Updater` is already left out, see
  [PACKAGES.md](PACKAGES.md).
- **Update from a file on a USB drive:** download the file on any computer, copy
  it to the drive and choose it on the box.
- **Check before installing:** the file must be signed for DOIT-OS; show its
  version and ask for a yes.
- **Nothing is forced:** no update pop-ups or deadlines.
- App updates are separate and stay optional, see Apps.

Still to check: applying a signed file from USB on the Shield, through recovery
or a settings screen. Because nothing is pushed to the box, owners need to look
for security fixes themselves.

### Developer mode settings (planned)

A mix of LineageOS's developer options and the SHIELD TV's original ones.
Defaults are in [Developer mode](#developer-mode).

**Main switch**
- **Developer options:** On by default, can be turned off.
- **No tapping the build number seven times** to unlock it.

**Debugging** (all off until you turn it on)
- **USB debugging.**
- **Network debugging:** shows the box's IP address and port on screen, like the
  SHIELD.
- **Rooted debugging** (from LineageOS).
- **Forget all paired computers.**

**From the SHIELD**
- **Stay awake:** stops the box sleeping.
- **USB port mode:** normal drives and controllers, or connect to a computer.
- **Processor speed:** not set here. It links to the Profile in
  [Performance settings](#performance-settings-planned), so there is one control.

**Tinkering**
- **Performance overlay:** shortcut to the same one in
  [Performance settings](#performance-settings-planned).
- **Animation speed.**
- **Running services.**
- **Logs:** view them and save to USB.
- **Restart menu:** restart to recovery or bootloader.
- **Terminal:** shortcut to our own terminal.

**Safety**
- **Child accounts cannot open this page.**
- **Plain warnings** before anything that could break the box.
- **Reset developer settings** in one press.

Still to check: NVIDIA's own developer options, read from the author's SHIELD
before flashing. LineageOS may need extra work for USB port mode.

![Developer mode settings mockup](media/developer-settings.png)

### About settings (planned)

**This box**
- **Name:** rename your box.
- **Model:** which SHIELD it is.
- **Storage and memory** totals.

**Version**
- **DO IT OS version.**
- **Android and LineageOS versions.**
- **Kernel version and build date.**
- **Signed by:** whose key signed this build.

**System update**
- **Update from USB,** see System updates above.
- **What changed:** notes for the installed version.

**The project**
- **"Android with a Linux attitude".**
- **What an open garden is** and the **spirit of DO IT OS,** readable offline.
- **Source code:** the GitHub repository, with a QR code to open it on a phone.
- **Licences:** REE for this project's own code; other projects keep theirs.
- **Credits:** LineageOS and the apps we borrow from.

**Help**
- **Guides stored on the box,** so they work offline.
- **Save a report to USB:** version and logs, sent nowhere on its own.

**Power**
- **Restart.**
- **Shut down.**
- **Sleep.**

**Reset**
- **Factory reset:** asks twice, needs the parent PIN if there are child
  accounts, and brings back the preinstalled apps.
- **Child accounts have no factory reset:** it is hidden and cannot be reached
  from their account.

Still to check: the recovery menu can also wipe the box, outside any account.
Keeping children out of that needs separate work.

![About settings mockup](media/about-settings.png)

### Game mode UI settings (planned)

Found in Settings, UI interface settings, Game mode UI settings.

**Look**
- **Layout:** Card row (default), Cross menu, Tile dashboard, or imported ones.
- **Game icon frames:** Portrait, Landscape, Square, Circle.
- **Icon size:** Small, Medium, Large.
- **Background:** the highlighted game's art, your own picture or a plain colour.

**Effects**
- **Highlight effect:** pop2, Calm or Off.
- **Glow colour:** match the game, or pick your own.
- **Dim other games:** On or Off.
- **Menu sounds:** On or Off, with a volume level. The same setting as in Display
  and sound.

**Library**
- **Tabs:** choose and reorder Recent, Favourites and All games.
- **Game art:** replace a game's picture with your own.

**System**
- **Quick menu:** choose which shortcuts appear in it.
- **Start in game mode:** boot to game mode or the desktop.
- **Reset to default look.**

The settings screen mockup has the four pages on the left, the settings in the
middle and a live preview on the right:

![Game mode UI settings mockup](media/settings-screen.png)

### Our own customization system (planned)

Our own version of the idea behind
[Decky Loader](https://github.com/SteamDeckHomebrew/decky-loader), built into
game mode. Decky works on Steam's interface, so ours is written for DOIT-OS.

- Customization settings to preview, switch and import layouts.
- Prototype layouts for several interfaces that can take over game mode. The
  built-in ones are not console styles.
- A starter kit you or an AI agent can work from: a template, an example and
  instructions.

Proposed: a layout is a folder that describes what goes where, with its art,
sounds and colours, and runs no code of its own, so a downloaded one cannot snoop
or break the box. Full plugins could come later, off until the user turns them on.

To import a layout, its folder is packed into one template file.

Styles wanted, each imported as a template file rather than built in:

| Maker | Consoles |
|---|---|
| Nintendo | GameCube, Wii, DS, 3DS, Wii U, Switch and Switch 2 |
| PlayStation | PSP, PS Vita, PS3, PS4, PS5 |
| Sega | Dreamcast |
| Xbox | Xbox 360, Xbox One, Xbox Series X |
| Just for shits and giggles | Ouya, Google Stadia |

**Build this early.** Keep games, settings and the quick menu separate from the
look, so a new layout only changes what you see. Adding this later would mean
rebuilding much of game mode.

![Layouts screen mockup](media/layouts.png)

## Apps

All preinstalled apps should be installed as ordinary apps on first boot, so they
uninstall cleanly. A factory reset brings them back. The core the box cannot run
without, such as Settings and the system interface, is the exception. The
launcher and keyboard become removable once another is installed.

| App | Purpose | Status |
|---|---|---|
| F-Droid | App store | Preinstalled |
| GitHub's Android app | Find and get open-source software; needs a GitHub account | Preinstalled |
| [Droid-ify](https://github.com/Droid-ify/client) | Another client for F-Droid apps, filling the "foss" slot | Preinstalled |
| Obtainium | Installs apps from GitHub releases, no account | Preinstalled |
| Moonlight | Streams games from your own PC | Preinstalled |

**Zero emulators** come with the box, in the spirit of DO IT OS. You add your own
in your own time.

- Out of the box, only Android games work until you add an emulator.
- Save and load states, and auto-save when switching, work only with an emulator
  you added that supports them. Until then the menu greys them out.
- Emulated system filters appear in the library only when there is something to
  show in them.

**No web browser and no media player** come with the box. You add your own from
F-Droid, Obtainium or USB.

- If LineageOS brings its own along, remove them and record why in
  docs/PACKAGES.md.
- Screenshot preview and the video editor still play your own clips, and the bell
  sound still works, including your MP3.
- Android's web view stays, because other apps need it to show web pages.
- Opening a link, song or video says you need an app first.
- Wi-Fi sign-in pages, like at hotels, keep Android's small built-in screen.
- Setup and help guides must be readable on the box without a browser.

Still to check: what the LineageOS TV build includes, and that Wi-Fi sign-in works
with no browser.

## Our own terminal (planned)

Instead of bundling Termux, we build our own terminal for DOIT-OS: a new build of
[Termux](https://github.com/termux/termux-app) made to work like
[Alias Maker](https://github.com/theStyleWithin/Alias-maker), the author's own
terminal, with "training wheels" and "seat belts". It assumes the person using it
is new to terminals.

Ideas to carry over from Alias Maker:
- A searchable database of installed commands and what they do.
- Custom commands in your own words, showing the real command first.
- A typo helper that runs nothing until you choose.
- A yes before anything that installs, removes or updates.
- A command log, so you can check what happened.

To check:
- Termux is GPL v3, so our build of it must share its source under GPL v3. Alias
  Maker is Apache 2.0.
- Termux packages are built for its own app ID. A renamed build would likely need
  its own rebuilt packages.
- Alias Maker is a desktop Linux program, so its features need rewriting for
  Android.

![Terminal mockup](media/terminal.png)

## Building on other projects

We borrow open-source code and rebuild our own versions where that is faster.

| Part | Project | Licence | Plan |
|---|---|---|---|
| Taskbar and app menu | [Taskbar](https://github.com/farmerbb/Taskbar) | Apache 2.0 | Fork and restyle |
| Game mode | [Pegasus](https://github.com/mmatyas/pegasus-frontend) | GPL v3 | Fork as the library |
| PC streaming | [Moonlight](https://github.com/moonlight-stream/moonlight-android) | GPL v3 | Bundle |
| GitHub apps | [Obtainium](https://github.com/ImranR98/Obtainium) | GPL v3 | Bundle |
| App store | [F-Droid](https://github.com/f-droid/fdroidclient) | GPL v3 | Bundle |
| App store client | [Droid-ify](https://github.com/Droid-ify/client) | GPL v3 | Bundle |
| Home screen ideas | [Lawnchair](https://github.com/LawnchairLauncher/lawnchair) | Mixed, to check | Reference |

Borrowed code keeps its own licence and notices. The REE licence covers what this
project writes itself. Each forked project goes in its own repository.

## Leaving DOIT OS (planned)

No gatekeeping on the way out. If you want to leave DOIT OS, installing another
OS should be really easy.

- A clear **Leave DOIT OS** choice, and a terminal command for it, that restarts
  into recovery. It asks first and says that installing another OS can erase data.
- Install the new OS from a USB stick, or from a PC.
- DOIT OS never locks the bootloader again, so the unlock step does not have to be
  done a second time.
- **Child accounts cannot replace the OS.** The Leave DOIT OS choice and the
  terminal command refuse a child account.

This blocks DOIT OS's own ways out. It may not stop someone who uses the startup
button combo to reach recovery.

The first unlock still happens before DOIT OS is on the box, so DOIT OS cannot
change it. Still to check: recovery and the USB stick on a real SHIELD, which
controllers and keyboards work there, how the box knows an account is a child's,
and whether the startup button combo can be blocked.

## Coming soon

- **"Potential" Google Play services framework support** (low priority). To be
  tested after the first build, see
  [the notes](AIagentsconcernsaboutinstallinggoogleplayservicesframework.md).
- **Install from a USB stick** (planned). To be tried after the OS is built, see
  [the planned installation steps](Plannedinstallationsteps.md).

## Phases

| Phase | Goal | Done when |
|---|---|---|
| 0. Groundwork (done) | Layout, licence, fork docs, first hardening | On `main` |
| 1. First boot | Build LineageOS for `foster` and run it | It boots; controller, Wi-Fi, sound and video work |
| 2. Clean-up and apps | Check apps and network traffic; removable apps; stores; keyboard, terminal, Doit explorer and task monitor | Everything has a reason to be there and can be uninstalled |
| 3. Desktop | Taskbar, app menu, windows, themes, notifications | It works with mouse, keyboard and controller |
| 4. Game mode | Switchable layouts from the start; library, quick menu, switching, parental controls | It can be used with a controller alone, in at least two layouts |
| 5. Gaming performance | Measure against plain LineageOS and tune | At least as good |
| 6. Sharing | Releases, USB update files, backup and recovery, install guide | A stranger can install and fork it |
| 7. Comfort | Accessibility, languages, date and time, first-run setup | Someone new can set it up their own way |

## After it works: just effing do it

For when DOIT OS is fully working and people are using it. Making your own version
is not the only thing to do on the side. Have an idea for an app that does not
exist yet? Take this repository and the
[starter prompt](FORKING.md#tell-your-ai-agent) to an AI agent,
tell it what you have in mind, bring your idea to life and just effing do it.

## Things to check

- **Which Shield the author has.** Phase 1 assumes a `foster` model. The 2019 tube
  (`sif`) has only 2 GB of RAM.
- **Windowed mode.** Android 15's is basic; test Taskbar on it early.
- **Build machine.** Ideally Linux with a few hundred GB free.
- **Frame rate.** Aim for a steady 60 fps.
