# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""The doit command."""

import difflib
import json
import os
import re
import shlex
import shutil
import socket
import subprocess
import sys

from . import account, database, safety, store

VERSION = "0.1"
NEVER_MIND = {"nothing", "never mind", "nevermind", "cancel", "quit", "exit", "stop", "back"}
PASS_ON = 3  # --not-found: "I had nothing to say, let Termux's own helper answer"
# first words doit keeps for itself, so a custom command can't hide behind them
RESERVED = {"help", "menu", "create", "forget", "delete", "search", "find", "explain", "history",
            "setup", "rescan", "version", "logging", "seatbelts", "planned", "answer"}

CATEGORIES = (("screens", "Open a settings screen"), ("info", "About this box"),
              ("network", "Internet and network"), ("software", "Apps and software"),
              ("files", "Files and storage"), ("sound", "Sound and screen messages"),
              ("power", "Stay awake, or leave DOIT OS"), ("adb", "Extra powers (network debugging)"))

WHAT_IT_NEEDS = {
    "api": "Needs the DOIT build of the Termux:API companion app (not built yet) and the termux-api package.",
    "adb": "Needs the android-tools package, Network debugging on, then: doit connect adb",
    "am": "Needs the am command from the terminal's termux-am package.",
}


# ---------- asking ----------

def tell(text, end="\n"):
    """Write where the person will see it even if output is redirected: the terminal itself."""
    sys.stdout.flush()
    if interactive():
        try:
            with open("/dev/tty", "w") as terminal:
                terminal.write(text + end)
            return
        except OSError:
            pass
    print(text, end=end, file=sys.stderr, flush=True)


def ask(prompt):
    try:
        tell(prompt, end="")
        return input()
    except (EOFError, KeyboardInterrupt):
        print()
        return None


def interactive():
    return sys.stdin.isatty()


def yes(settings, question, level="ask"):
    """A yes typed at the keyboard. Dangerous things need the whole word "yes"."""
    if not interactive():
        print("This needs a yes from you, so type it at the terminal yourself.")
        return False
    if level == "danger":
        answer = ask(f'{question} (type the whole word "yes") ')
        return answer is not None and answer.strip().lower() == "yes"
    words = " or ".join(f"'{w}'" for w in settings["yes_words"])
    answer = ask(f"{question} (type {words}) ")
    return answer is not None and store.normalize(answer) in {w.lower() for w in settings["yes_words"]}


def choose(count, prompt="Type a number (Enter to go back): "):
    while True:
        answer = ask(prompt)
        if answer is None or store.normalize(answer) in NEVER_MIND | {"", "0", "b", "q"}:
            return 0
        if answer.strip().isdigit() and 1 <= int(answer) <= count:
            return int(answer)
        print(f"Type a number from 1 to {count}, or press Enter to go back.")


# ---------- the TV commands ----------

def all_commands():
    """Every built-in command, ready or planned."""
    entries = store.read_json(store.ROOT / "data" / "tv_commands.json", {}).get("commands", [])
    for entry in entries:
        if entry.get("needs_repo") and not store.target()["package_repo"]:
            entry["status"] = "planned"
            entry["why"] = "it needs DOIT OS's own package server, which doesn't exist yet"
    return entries


def installed(entry):
    return all(shutil.which(n) for n in entry.get("needs", []))


def tv_commands():
    """The commands to offer: not planned, and the programs they need are here."""
    return [e for e in all_commands() if e.get("status") != "planned" and installed(e)]


def find_tv(phrase):
    for entry in all_commands():
        if phrase in [entry["phrase"]] + entry.get("also", []):
            return entry
    return None


def find_ready(phrase):
    """A ready-made command, typed with spaces or with dashes."""
    return find_tv(phrase) or find_tv(store.normalize(re.sub(r"[-_]+", " ", phrase)))


def find_custom(phrase):
    custom = {store.normalize(c["phrase"]): c for c in store.load_custom()}
    return custom.get(phrase) or custom.get(store.normalize(phrase.replace("-", " ")))


# ---------- running ----------

class App:
    def __init__(self, dry_run=False):
        self.settings = store.load_settings()
        self.dry_run = dry_run

    def first_log_question(self):
        if self.settings["logging"] is not None or not interactive():
            return
        print("Want me to keep a log of the commands I run, so you can look back later?")
        print("(Change it any time: doit logging on / doit logging off)")
        self.settings["logging"] = yes(self.settings, "Keep a log?")
        store.save_settings(self.settings)

    def run_command(self, command):
        """Run a command line. Returns its exit code."""
        shell = shutil.which("bash") or "/bin/sh"
        try:
            if command.startswith("am start "):
                # am can say "Error:" about a screen this box doesn't have
                done = subprocess.run([shell, "-c", command], capture_output=True, text=True, timeout=30)
                output = (done.stdout + done.stderr).strip()
                if done.returncode or "Error" in output:
                    print("This box could not open that screen.")
                    print(output)
                    return done.returncode or 1
                print("Asked Android to open it. Press Back to come back here.")
                return 0
            if command.startswith(("termux-volume", "termux-toast", "termux-tts", "termux-wifi")):
                # without the companion app these wait forever
                return subprocess.run([shell, "-c", command], timeout=20).returncode
            return subprocess.run([shell, "-c", command]).returncode
        except subprocess.TimeoutExpired:
            print("No answer. " + WHAT_IT_NEEDS["api"])
            return 124
        except KeyboardInterrupt:
            print()
            return 130

    def refused(self, command):
        """The child account gate. Every command doit runs for someone passes here."""
        if not safety.can_reach_recovery(command) or account.may_replace_os():
            return False
        print(account.refusal(), file=sys.stderr)
        return True

    def run(self, phrase, command, explanation="", confirm=False, warning=""):
        """Show the real command, ask when needed, run it, log it."""
        level, reason = safety.check(command)
        needs_yes = confirm or level != "ok"
        # a question must never be hidden along with redirected output
        say = tell if needs_yes and not self.dry_run and interactive() and not sys.stdout.isatty() else print
        if explanation:
            say(explanation)
        if warning:
            say(f"Heads up: {warning}")
        if level != "ok":
            say(f"{'DANGER' if level == 'danger' else 'Careful'}: {reason}.")
        say(f"Real command: {store.shown(command)}")
        sys.stdout.flush()
        if self.dry_run:
            print("[dry run] Nothing was run.")
            return 0
        if self.refused(command):
            return 1
        self.first_log_question()
        if (confirm or level != "ok") and not yes(self.settings, "Go ahead?", level):
            print("Okay, not doing it.")
            return 1
        code = self.run_command(command)
        store.write_log(self.settings, phrase, command, code)
        if code not in (0, 130):
            print(f"That didn't work (exit code {code}).")
        return code

    def run_tv(self, entry):
        if entry.get("status") == "planned":
            print(f"\"{entry['phrase']}\" is planned for DOIT OS but not built yet: {entry['why']}.")
            print("Nothing was run.")
            return 1
        if not installed(entry):
            missing = ", ".join(n for n in entry["needs"] if not shutil.which(n))
            print(f"\"{entry['phrase']}\" can't work here: {missing} is missing. "
                  + WHAT_IT_NEEDS.get(entry["tier"], ""))
            return 1
        if entry["tier"] == "adb" and entry["id"] != "adb-connect" and not self.dry_run and not adb_ready():
            print("This needs the adb connection to this box, which isn't there.")
            print("Type: doit help adb")
            return 1
        action = entry.get("action")
        if action == "volume":
            return self.volume(entry)
        if action == "open-app":
            return self.open_app()
        if action == "leave":
            return self.leave()
        if action == "local-ip":
            return local_ip()
        command = entry["command"].replace("{adb}", shlex.quote(store.target()["adb_device"]))
        return self.run(entry["phrase"], command, entry["explanation"], entry.get("confirm", False),
                        entry.get("warning", ""))

    def volume(self, entry):
        """Step the media volume up or down, or mute it."""
        try:
            done = subprocess.run(["termux-volume"], capture_output=True, text=True, timeout=20)
            music = next(s for s in json.loads(done.stdout) if s["stream"] == "music")
            now, top = int(music["volume"]), int(music["max_volume"])
        except (OSError, subprocess.TimeoutExpired, ValueError, KeyError, TypeError, StopIteration):
            print("Couldn't read the volume. " + WHAT_IT_NEEDS["api"])
            return 1
        new = {"up": min(top, now + 1), "down": max(0, now - 1), "off": 0}[entry["step"]]
        print(f"Volume is {now} of {top}; setting it to {new}.")
        return self.run(entry["phrase"], f"termux-volume music {new}", entry["explanation"])

    def open_app(self):
        """List the apps added to this box and open the one picked (through adb)."""
        device = store.target()["adb_device"]
        listing = ["adb", "-s", device, "shell", "pm", "list", "packages", "-3"]
        print(f"Real command: {shlex.join(listing)}", flush=True)
        if self.dry_run:
            print("[dry run] Nothing was run.")
            return 0
        try:
            done = subprocess.run(listing, capture_output=True, text=True, timeout=30)
        except (OSError, subprocess.TimeoutExpired):
            print("adb didn't answer.")
            return 1
        names = sorted(line[8:].strip() for line in done.stdout.splitlines()
                       if line.startswith("package:") and line[8:].strip().replace(".", "").replace("_", "").isalnum())
        if not names:
            print("No added apps found.")
            return 1
        for number, name in enumerate(names, 1):
            print(f"  {number:>2}) {name}")
        number = choose(len(names)) if interactive() else 0
        if not number:
            return 0
        package = names[number - 1]
        # TV apps use the "leanback" category; phone apps use the ordinary one
        command = " || ".join(
            f"adb -s {shlex.quote(device)} shell monkey -p {package} -c android.intent.category.{kind} 1"
            for kind in ("LEANBACK_LAUNCHER", "LAUNCHER"))
        return self.run("open app", command, f"Opens {package}.")

    def leave(self):
        """Explain how to move to another OS. The only thing this can ever do is restart into
        recovery: it does not flash, wipe, unlock or lock anything."""
        print(LEAVING)
        command = f"adb -s {shlex.quote(store.target()['adb_device'])} reboot recovery"
        if self.dry_run:
            print(f"Real command: {command}\n[dry run] Nothing was run.")
            return 0
        if self.refused(command):
            return 1
        if not (shutil.which("adb") and adb_ready()):
            print("The one-step restart into recovery is NOT available here yet. DOIT OS still needs")
            print("a restart button with system permission (planned, not built).")
            print("It can be done now through Network debugging: see  doit help adb")
            return 1
        return self.run("leave doit os", command, "Restarts into recovery. It changes nothing by itself.",
                        confirm=True, warning="Anything running will close.")

    # ---------- phrases ----------

    def handle(self, text):
        """Run a phrase. Returns an exit code, or None if it isn't known."""
        phrase = store.normalize(text)
        words = phrase.split()
        if not words:
            return 0
        first, rest = words[0], " ".join(words[1:])
        if first in ("help", "/help"):
            return show_help(rest)
        if phrase in ("menu", "list", "what can you do"):
            return self.menu()
        if phrase in ("create", "create command", "make a command", "new command"):
            return self.create()
        if first in ("forget", "delete"):
            return self.forget(rest)
        if phrase == "my commands":
            return show_custom()
        if first in ("search", "find"):
            return self.search(rest)
        if first == "explain":
            return explain(rest)
        if phrase in ("history", "show me what you did"):
            return self.history()
        if phrase in ("logging on", "logging off"):
            self.settings["logging"] = words[1] == "on"
            store.save_settings(self.settings)
            print(f"Logging is now {words[1]}.")
            return 0
        if phrase in ("answer easy", "answer strict"):
            self.settings["yes_words"] = ["y", "yes"] if words[1] == "easy" else ["yes"]
            store.save_settings(self.settings)
            print("To say yes, type: " + " or ".join(self.settings["yes_words"]))
            return 0
        if phrase in ("seatbelts on", "seatbelts off"):
            if words[1] == "off" and not yes(self.settings, "Turn the seat belts off for typed commands?"):
                print("Okay, they stay on.")
                return 1
            self.settings["seatbelts"] = words[1] == "on"
            store.save_settings(self.settings)
            print(f"Seat belts are now {words[1]}.")
            return 0
        if phrase == "setup":
            return show_setup()
        if phrase == "planned":
            return show_planned()
        if phrase == "rescan":
            print(f"Found {len(database.library(rescan=True))} programs.")
            return 0
        if phrase == "version":
            print(f"doit {VERSION} (DOIT terminal, for DOIT OS; never run on Android yet)")
            return 0
        entry = find_ready(phrase)  # first, so a saved command can't stand in for a built-in one
        if entry:
            return self.run_tv(entry)
        custom = find_custom(phrase)
        if custom:
            return self.run(phrase, custom["command"], "Your own command.", custom.get("confirm", False))
        return None

    def unknown(self, text):
        phrase = store.normalize(text)
        print(f"I don't know how to \"{store.shown(text.strip())}\" yet. Nothing was run.")
        known = [c["phrase"] for c in store.load_custom()] + [e["phrase"] for e in tv_commands()]
        guesses = difflib.get_close_matches(phrase, known, n=3, cutoff=0.6)
        if not guesses or not interactive():
            print("Try: doit menu, doit search <words>, or doit create")
            return 1
        print("Did you mean:")
        for number, guess in enumerate(guesses, 1):
            print(f"  {number}) {guess}")
        number = choose(len(guesses), "Type its number to run it, or press Enter to skip: ")
        return self.handle(guesses[number - 1]) if number else 1

    def menu(self):
        """Everything by number, so very little typing is needed."""
        if not interactive():
            for entry in tv_commands():
                print(f"  doit {entry['phrase']}")
            return 0
        while True:
            usable = tv_commands()
            groups = [(key, title) for key, title in CATEGORIES if any(e["category"] == key for e in usable)]
            titles = [title for _, title in groups] + ["My own commands", "Make a new command", "Help"]
            print("\nWhat do you want to do?")
            for number, title in enumerate(titles, 1):
                print(f"  {number}) {title}")
            number = choose(len(titles), "Type a number (Enter to leave): ")
            if not number:
                return 0
            if number == len(titles):
                show_help("")
            elif number == len(titles) - 1:
                self.create()
            elif number == len(titles) - 2:
                custom = store.load_custom()
                if not custom:
                    print("You haven't made any yet.")
                    continue
                for i, c in enumerate(custom, 1):
                    print(f"  {i}) {store.shown(c['phrase'])}  ->  {store.shown(c['command'])}")
                pick = choose(len(custom))
                if pick:
                    self.handle(custom[pick - 1]["phrase"])
            else:
                entries = [e for e in usable if e["category"] == groups[number - 1][0]]
                for i, entry in enumerate(entries, 1):
                    print(f"  {i}) {entry['phrase']}")
                pick = choose(len(entries))
                if pick:
                    self.run_tv(entries[pick - 1])

    def create(self):
        if not interactive():
            print("Making a command needs you at the terminal.")
            return 2
        print("\nLet's make your own command.")
        command = ask("What should it run? (type it, or press Enter to pick a ready-made one) ")
        if command is None:
            return 0
        command = command.strip()
        if store.hides_text(command):
            print(f"That has hidden characters in it, so it wasn't saved: {store.shown(command)}")
            return 1
        if not command:
            examples = [e for e in tv_commands() if e.get("command")]
            for number, entry in enumerate(examples, 1):
                print(f"  {number:>2}) {entry['phrase']}")
            number = choose(len(examples))
            if not number:
                return 0
            command = examples[number - 1]["command"].replace("{adb}", shlex.quote(store.target()["adb_device"]))
        level, reason = safety.check(command)
        print(f"It will run: {command}")
        if safety.can_reach_recovery(command) and not account.may_replace_os():
            print("It can be saved, but it will be refused when run:")
            print(account.refusal())
        phrase = ask("What do you want to type for it? ")
        if phrase is None:
            return 0
        phrase = store.normalize(phrase)
        if store.hides_text(phrase):
            print(f"That has hidden characters in it, so it wasn't saved: {store.shown(phrase)}")
            return 1
        if store.is_builtin(phrase):
            print(f"\"{phrase}\" is already one of doit's own commands. Nothing was saved; pick other words.")
            return 1
        if not phrase or phrase.split()[0] in RESERVED or phrase in NEVER_MIND | {"list", "what can you do", "my commands"}:
            print("That word is one of doit's own, or empty. Nothing was saved.")
            return 1
        old = find_custom(phrase)
        if old and not yes(self.settings, f"\"{phrase}\" already runs: {store.shown(old['command'])}. Replace it?"):
            return 1
        if level != "ok":
            print(f"I will always ask before running it, because {reason}.")
            confirm = True
        else:
            confirm = yes(self.settings, "Ask before running it every time?")
        if not yes(self.settings, f"Save  doit {phrase}  ->  {command} ?"):
            print("Okay, not saved.")
            return 1
        store.add_custom(phrase, command, confirm)
        print(f"Saved. Type: doit {phrase}")
        problem = store.name_problem(phrase)
        print(f"Or just: {phrase}" if problem is None else f"It needs doit in front, because {problem}.")
        return 0

    def forget(self, phrase):
        custom = find_custom(phrase) if phrase else None
        if not custom:
            print("Tell me which of your own commands to delete. See them with: doit my commands")
            return 1
        print(f"This deletes your shortcut only. What it runs ({store.shown(custom['command'])}) is not touched.")
        if not yes(self.settings, f"Delete \"{store.shown(custom['phrase'])}\"?"):
            print("Okay, kept it.")
            return 1
        store.remove_custom(custom["phrase"])
        print("Deleted.")
        return 0

    def search(self, query):
        if not query and interactive():
            query = ask("Search for what? (for example storage, wifi, delete) ") or ""
        words = database.query_words(query)
        if not words:
            print("Type: doit search <words>")
            return 1
        ready = []
        for entry in tv_commands():
            points = database.score(words, entry["phrase"], entry["phrase"] + " " + entry["explanation"])
            if points:
                ready.append((-points, entry["phrase"], entry))
        ready.sort(key=lambda item: item[:2])
        programs = database.search(database.library(), query)
        if ready:
            print("Ready-made commands:")
            for _, _, entry in ready[:8]:
                print(f"  doit {entry['phrase']:<22} {entry['explanation']}")
        if programs:
            print("Programs installed here:")
            for program in programs:
                print(f"  {store.shown(program['name']):<16} {store.shown(program['description']) or '(no description)'}")
        if not ready and not programs:
            print("Nothing matched. Try fewer or different words.")
        return 0

    def history(self):
        entries = store.read_log()
        if self.settings.get("logging") is not True:
            print("The log is off. Turn it on with: doit logging on")
        if not entries:
            print("Nothing logged.")
        for when, phrase, command, code in entries[-20:]:
            result = "worked" if code == "0" else "exit code " + code
            print(store.shown(f"  {when}  '{phrase}' -> {command}  [{result}]"))
        return 0

    # ---------- hooks used by the shell ----------

    def guard(self, argv):
        """A seat belt on a typed command: ask, then run exactly what was typed."""
        if not argv:
            return 2
        level, reason = safety.check_argv(argv)
        line = shlex.join(argv)
        if self.refused(line):  # seat belts off does not turn this off
            return 1
        if level != "ok" and (self.settings.get("seatbelts", True) or level == "danger"):
            tell(f"{'DANGER' if level == 'danger' else 'Careful'}: {reason}.")
            tell(f"Real command: {store.shown(line)}")
            if not yes(self.settings, "Go ahead?", level):
                print("Okay, not doing it.", file=sys.stderr)
                return 1
        try:
            code = subprocess.run(argv).returncode
        except KeyboardInterrupt:
            code = 130
        except OSError as error:
            print(f"{store.shown(argv[0])} didn't start: {error.strerror or error}", file=sys.stderr)
            return 127
        if level != "ok":
            store.write_log(self.settings, "typed", line, code)
        return code

    def not_found(self, words):
        """The shell didn't know a command. Explain, and run something only if it is picked."""
        if not words:
            return PASS_ON
        name, extra = words[0], words[1:]
        if find_custom(store.normalize(" ".join(words))):
            print(f"That is one of your own commands. Put doit in front: doit {store.shown(' '.join(words))}")
            return 0
        if other_system(name, extra):
            return 0
        mine = [c["phrase"] for c in store.load_custom() if " " not in c["phrase"]]
        guesses = database.typo_suggestions(name, database.find_programs(), mine)
        if not guesses:
            return PASS_ON
        print(f"\"{store.shown(name)}\" isn't a command here. It looks like a typo. Nothing was run. Did you mean:")
        for number, guess in enumerate(guesses, 1):
            print(f"  {number}) {store.shown(guess)}" + ("   (a command you made)" if guess in mine else ""))
        if not interactive():
            return 0
        number = choose(len(guesses), "Type its number to run it, or press Enter to skip: ")
        if not number:
            print("Okay, not running anything.")
            return 0
        chosen = guesses[number - 1]
        if chosen in mine:
            entry = find_custom(store.normalize(chosen))
            command = " ".join([entry["command"]] + [shlex.quote(w) for w in extra])
            self.run(chosen, command, "Your own command.", entry.get("confirm", False))
            return 0
        argv = [chosen] + extra
        line = shlex.join(argv)
        print(f"Running: {store.shown(line)}", flush=True)
        if self.dry_run:
            print("[dry run] Nothing was run.")
            return 0
        code = self.guard(argv)
        if safety.check_argv(argv)[0] == "ok":  # guard() logs the others
            store.write_log(self.settings, f"typo: {name}", line, code)
        return 0


def other_system(name, extra):
    """Say what to do here instead of a command from a PC. True if it had something to say."""
    if name in ("pacman", "dnf", "yum", "zypper", "brew", "snap", "flatpak") and not shutil.which(name):
        print(f"\"{store.shown(name)}\" is for other systems. In this terminal, software is handled by pkg.")
        if store.target()["package_repo"]:
            print("  pkg search <word>      look for software")
            print("  pkg install <name>     add it (you'll be asked first)")
            print("  pkg upgrade            update everything")
        else:
            print("DOIT OS's package server isn't set up yet, so nothing can be downloaded with it.")
    elif name == "sudo" and not shutil.which(name):
        print("There is no sudo here, and doit never needs root.")
        if extra:
            print(f"If it doesn't need root, type it without sudo: {store.shown(shlex.join(extra))}")
    elif name in ("reboot", "poweroff", "shutdown", "systemctl"):
        print("The terminal isn't allowed to restart or shut down the box. Use the box's power menu,")
        print("or see: doit help adb")
    elif name in ("ifconfig", "ip") and not shutil.which(name):
        print("To see this box's address: doit what is my ip")
    elif name == "cls":
        print("To clear the screen type: clear")
    else:
        return False
    return True


def adb_ready():
    try:
        done = subprocess.run(["adb", "-s", store.target()["adb_device"], "get-state"],
                              capture_output=True, text=True, timeout=15)
    except (OSError, subprocess.TimeoutExpired):
        return False
    return done.stdout.strip() == "device"


def local_ip():
    """This box's address on the home network. Connecting a UDP socket sends nothing."""
    probe = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        probe.connect(("192.0.2.1", 9))
        address = probe.getsockname()[0]
    except OSError:
        print("No network connection found.")
        return 1
    finally:
        probe.close()
    print(f"This box's address on your network: {address}")
    return 0


def show_custom():
    custom = store.load_custom()
    if not custom:
        print("You haven't made any yet. Try: doit create")
    for entry in custom:
        print(f"  doit {store.shown(entry['phrase']):<22} -> {store.shown(entry['command'])}"
              + ("  (asks first)" if entry.get("confirm") else ""))
    return 0


def explain(name):
    if not name:
        print("Type: doit explain <command>")
        return 1
    entry = find_ready(name)
    custom = None if entry else find_custom(name)
    program = None if custom or entry else next((p for p in database.library() if p["name"] == name), None)
    if custom:
        print(f"Your own command. It runs: {store.shown(custom['command'])}")
    elif entry and entry.get("status") == "planned":
        print(f"Planned, not built yet: {entry['why']}.")
    elif entry:
        print(f"{entry['explanation']}\nIt runs: {entry.get('command') or 'a built-in step of doit'}")
    elif program:
        print(f"{name}: {program['description'] or 'no description'}"
              + (f"  (from the {program['package']} package)" if program["package"] else ""))
        print(f"For its options, try: {name} --help")
    else:
        print(f"I don't know \"{store.shown(name)}\". Try: doit search {store.shown(name)}")
        return 1
    return 0


def show_setup():
    """What works now, and what each missing part needs."""
    built = [e for e in all_commands() if e.get("status") != "planned"]
    print(f"{len(tv_commands())} of {len(built)} ready-made commands have their programs installed.")
    for tier, text in WHAT_IT_NEEDS.items():
        missing = [e["phrase"] for e in built if e["tier"] == tier and not installed(e)]
        if missing:
            print(f"\n{text}\n  Waiting on it: {', '.join(missing)}")
    print("\nFor features that aren't built at all: doit planned")
    return 0


def show_planned():
    print("Planned for DOIT OS, not built yet (none of these run anything):")
    for entry in all_commands():
        if entry.get("status") == "planned":
            print(f"  {entry['phrase']:<22} {entry['why']}")
    return 0


LEAVING = """You can leave DOIT OS. Nothing here tries to stop you.

Back up first: installing another OS can ERASE everything on the box (apps,
saves, files and accounts).

Recovery is a small menu outside DOIT OS. From it you can:
  - restart back into DOIT OS and change nothing;
  - install an OS file made for your SHIELD model, from a USB stick or a
    computer (it may warn that the file isn't signed by DOIT OS);
  - wipe the box, which erases your data.

Other ways need a computer: going back to NVIDIA's own software uses NVIDIA's
recovery image for your exact model (download it before you start), and some
other systems need it too. Follow the other system's own install guide.

The bootloader stays unlocked. Do NOT lock it again as part of leaving.

Replacing the system is for a parent. Child accounts are not allowed to do it.
"""

HELP = {
    "": """doit runs things for you in plain words. It always shows the real command.

  doit menu                pick things by number (start here)
  doit <words>             run a command, for example: doit about this box
  doit search <words>      find a command
  doit explain <command>   what does it do?
  doit create              make your own command
  doit my commands         list yours
  doit forget <phrase>     delete one of yours
  doit history             what doit ran
  doit logging on / off    the command log
  doit answer strict/easy  say yes with "yes" only, or y/yes
  doit seatbelts on / off  the yes-first guard on typed pkg, rm and so on
  doit setup               what is missing
  doit planned             what isn't built yet
  doit leave doit os       how to move to another OS

More help: doit help keys, controller, files, software, safety, adb""",
    "keys": """Keys (with a USB or Bluetooth keyboard):
  Up arrow       the last command again
  Tab            finish a half-typed name
  Ctrl+C         stop what is running
  Ctrl+L         clear the screen
  Ctrl+D         leave""",
    "controller": """With a controller or remote, use the menu: type doit menu, then only numbers
and Enter are needed. Bringing up the on-screen keyboard and a button that opens
the menu are planned for the terminal app and not built yet.""",
    "files": """  pwd            which folder am I in?
  ls             what is here?
  cd <folder>    go into a folder        cd ..  go up        cd  go home
  mkdir <name>   make a folder
  cp a b         copy        mv a b   move or rename
  rm <file>      delete for good. There is no Trash.
For the box's shared folders: doit set up storage""",
    "software": """  pkg search <word>     look for software
  pkg install <name>    add it
  pkg uninstall <name>  remove it
  pkg upgrade           update everything
You are asked before anything changes. These need DOIT OS's package server,
which doesn't exist yet. Android apps are installed from an app store, not pkg.""",
    "safety": """Seat belts ask for a yes before common commands that install, remove, update or
wipe (wiping needs the whole word "yes"). Anything else runs without asking.
They only catch mistakes: "command rm file" skips them on purpose.
None of the ready-made commands flashes, unlocks, wipes or needs root.
Restarting into recovery or replacing the system is kept from child accounts. Until
DOIT OS can say which account this is, doit refuses it in every account.""",
    "adb": """Some things the terminal isn't allowed to do by itself (screenshot, sleep,
restart, open an app). adb can, through the box's Network debugging, which is off
until you turn it on:

  1. Settings > Developer options > Network debugging: on.
  2. doit connect adb   then say Allow on the screen.

It needs the android-tools package. Network debugging lets a computer on your
network ask to control the box: only use it at home, and turn it off after.""",
}


def show_help(topic):
    text = HELP.get(topic)
    if text is None:
        print(f"No help page called \"{topic}\". Try: doit help")
        return 1
    print(text)
    return 0


def main(argv=None):
    try:  # so what is printed comes out before the output of the command that follows
        sys.stdout.reconfigure(line_buffering=True)
    except (AttributeError, ValueError):
        pass
    argv = list(sys.argv[1:] if argv is None else argv)
    dry_run = os.environ.get("DOIT_DRY_RUN") == "1"
    if argv[:1] == ["--dry-run"]:
        dry_run, argv = True, argv[1:]
    app = App(dry_run)
    try:
        if argv[:1] == ["--guard"]:
            return app.guard(argv[2:] if argv[1:2] == ["--"] else argv[1:])
        if argv[:1] == ["--not-found"]:
            return app.not_found(argv[2:] if argv[1:2] == ["--"] else argv[1:])
        if argv[:1] == ["--write-shortcuts"]:
            store.write_shortcuts()
            return 0
        if argv[:1] == ["--alias"]:
            custom = find_custom(store.normalize(argv[1] if len(argv) > 1 else ""))
            if not custom:
                print("That command was deleted.")
                store.write_shortcuts()
                return 127
            extra = argv[3:] if argv[2:3] == ["--"] else argv[2:]
            command = " ".join([custom["command"]] + [shlex.quote(w) for w in extra])
            return app.run(custom["phrase"], command, "Your own command.", custom.get("confirm", False))
        if argv:
            text = " ".join(argv)
            code = app.handle(text)
            return app.unknown(text) if code is None else code
        if not interactive():
            return show_help("")
        text = ask("Do what? I am waiting... (Enter for the menu) ")
        if text is None or store.normalize(text) in NEVER_MIND:
            print("Okay, never mind.")
            return 0
        if text.split()[:1] == ["doit"]:
            text = text.split(None, 1)[1] if len(text.split()) > 1 else ""
        if not text.strip():
            return app.menu()
        code = app.handle(text)
        return app.unknown(text) if code is None else code
    except KeyboardInterrupt:
        print()
        return 130
