# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""Where things are kept, and the settings, custom commands, log and shortcut file."""

import json
import os
import re
import shlex
import shutil
import sys
import unicodedata
from datetime import datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_SETTINGS = {"logging": None, "yes_words": ["y", "yes"], "seatbelts": True}

# Commands the shell file guards with a seat belt (shell/doit.bash has the same list).
GUARDED = ("pkg", "apt", "apt-get", "dpkg", "pip", "pip3", "rm", "rmdir", "adb", "fastboot",
           "termux-reset", "termux-restore")
# guarded only when the program is there, or (git, find) only for the uses that delete
ALSO_GUARDED = ("dd", "su", "shred", "blkdiscard", "sm", "recovery", "reboot", "busybox", "toybox", "sudo",
                "truncate", "npm", "mkfs", "mkfs.ext4", "mkfs.vfat", "mkfs.exfat", "mkfs.f2fs", "git", "find",
                "mke2fs", "make_f2fs", "mkswap", "wipefs", "wipe", "fdisk", "sfdisk", "cfdisk", "sgdisk", "parted", "flash_image")
# bash keywords and built-ins: a shortcut with one of these names would break the shell.
BASH_WORDS = set("""! . : [ [[ ]] { } alias bg bind break builtin caller case cd command compgen complete
compopt continue coproc declare dirs disown do done echo elif else enable esac eval exec exit export false
fc fg fi for function getopts hash help history if in jobs kill let local logout mapfile popd printf pushd
pwd read readarray readonly return select set shift shopt source suspend test then time times trap true
type typeset ulimit umask unalias unset until wait while doit""".split())


_HIDING = {"Cc", "Cf", "Cs", "Co", "Zl", "Zp"}


def hides_text(text):
    """True if text holds characters that can move the cursor, reorder or hide what is shown."""
    return any(unicodedata.category(c) in _HIDING for c in text)


def shown(text):
    """Text that is safe to print: such characters are written out, for example \\x1b."""
    return "".join(c.encode("unicode_escape").decode("ascii") if unicodedata.category(c) in _HIDING else c
                   for c in str(text))


def builtin_phrases():
    """Every phrase of the ready-made and planned commands. Custom commands can't take these."""
    entries = read_json(ROOT / "data" / "tv_commands.json", {}).get("commands", [])
    return {phrase for e in entries for phrase in [e["phrase"]] + e.get("also", [])}


def is_builtin(phrase):
    phrase = normalize(phrase)
    return bool({phrase, normalize(re.sub(r"[-_]+", " ", phrase))} & builtin_phrases())


def target():
    """Which build this is for: data/target.json, with DOIT_APP_ID and friends taking over."""
    values = {"app_id": "org.doitos.terminal", "package_repo": "", "adb_device": "localhost:5555"}
    try:
        values.update(json.loads((ROOT / "data" / "target.json").read_text(encoding="utf-8")))
    except (OSError, ValueError):
        pass
    for key, variable in (("app_id", "DOIT_APP_ID"), ("package_repo", "DOIT_PACKAGE_REPO"),
                          ("adb_device", "DOIT_ADB_DEVICE")):
        if os.environ.get(variable):
            values[key] = os.environ[variable]
    return values


def prefix():
    """The terminal's folder for programs ($PREFIX). Without it, worked out from the app id."""
    return Path(os.environ.get("PREFIX") or f"/data/data/{target()['app_id']}/files/usr")


def config_dir():
    return Path(os.environ.get("XDG_CONFIG_HOME") or Path.home() / ".config") / "doit"


def data_dir():
    return Path(os.environ.get("XDG_DATA_HOME") or Path.home() / ".local" / "share") / "doit"


def custom_path():
    return config_dir() / "custom.json"


def settings_path():
    return config_dir() / "settings.json"


def shortcuts_path():
    return config_dir() / "shortcuts.bash"


def log_path():
    return data_dir() / "history.log"


def library_path():
    return data_dir() / "programs.json"


def read_json(path, default):
    """The file's contents. A missing or broken file gives the default; a broken one is kept
    aside as .broken so nothing is silently lost."""
    try:
        text = Path(path).read_text(encoding="utf-8", errors="replace")
    except OSError:
        return default
    try:
        data = json.loads(text)
    except ValueError:
        data = None
    if isinstance(data, type(default)):
        return data
    try:
        Path(path).replace(str(path) + ".broken")
        print(f"Note: {path} was damaged. I kept a copy as {path}.broken and started fresh.")
    except OSError:
        pass
    return default


def write_text(path, text):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = path.with_name(path.name + ".tmp")
    tmp.write_text(text, encoding="utf-8")
    tmp.replace(path)


def write_json(path, data):
    write_text(path, json.dumps(data, indent=2) + "\n")


def load_settings():
    settings = dict(DEFAULT_SETTINGS)
    settings.update(read_json(settings_path(), {}))
    words = settings.get("yes_words")
    if not isinstance(words, list) or not words or not all(isinstance(w, str) and w for w in words):
        settings["yes_words"] = list(DEFAULT_SETTINGS["yes_words"])
    return settings


def save_settings(settings):
    write_json(settings_path(), settings)


def normalize(text):
    """Lowercase, trim punctuation at the ends, squash spaces, drop a polite 'please'."""
    text = " ".join(text.lower().split()).strip(" !?.,")
    text = re.sub(r"^(please|pls) ", "", text)
    return re.sub(r" (please|pls)$", "", text).strip(" !?.,")


_warned = set()


def _saved_commands():
    commands = read_json(custom_path(), {}).get("commands", [])
    if not isinstance(commands, list):
        return []
    return [c for c in commands if isinstance(c, dict) and isinstance(c.get("phrase"), str)
            and isinstance(c.get("command"), str)]


def load_custom():
    """The custom commands. One with hidden characters is left out, and said so."""
    good = []
    for entry in _saved_commands():
        if not (hides_text(entry["phrase"]) or hides_text(entry["command"])):
            good.append(entry)
        elif entry["phrase"] not in _warned:
            _warned.add(entry["phrase"])
            print(f"Ignored a saved command with hidden characters in it: {shown(entry['phrase'])} -> "
                  f"{shown(entry['command'])}", file=sys.stderr)
    return good


def save_custom(custom):
    if len(load_custom()) != len(_saved_commands()):  # keep what is about to be dropped
        write_text(str(custom_path()) + ".rejected", custom_path().read_text(encoding="utf-8", errors="replace"))
    write_json(custom_path(), {"version": 1, "commands": custom})
    write_shortcuts(custom)


def add_custom(phrase, command, confirm):
    if hides_text(phrase) or hides_text(command):
        raise ValueError("hidden characters")
    if is_builtin(phrase):
        raise ValueError("doit's own phrase")
    custom = [c for c in load_custom() if normalize(c["phrase"]) != normalize(phrase)]
    custom.append({"phrase": " ".join(phrase.split()), "command": command.strip(), "confirm": bool(confirm)})
    save_custom(custom)
    return custom


def remove_custom(phrase):
    """Delete the person's shortcut only. The program it points to is never touched."""
    custom = [c for c in load_custom() if normalize(c["phrase"]) != normalize(phrase)]
    save_custom(custom)
    return custom


def names_in_bash_setup():
    names = set()
    for path in (prefix() / "etc" / "bash.bashrc", Path.home() / ".bashrc", Path.home() / ".bash_aliases"):
        try:
            text = path.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        names |= set(re.findall(r"^\s*alias\s+(?:-\S+\s+)*([^\s=]+)=", text, re.M))
        names |= set(re.findall(r"^\s*([A-Za-z0-9_.+-]+)\s*\(\)", text, re.M))
        names |= set(re.findall(r"^\s*function\s+([A-Za-z0-9_.+-]+)", text, re.M))
    return names


def name_problem(name):
    """Why a phrase can't be typed on its own (without doit). None if it can."""
    name = name.strip()
    if not re.match(r"^[A-Za-z0-9][A-Za-z0-9_.+-]*$", name):
        return "it has spaces or characters a command can't have"
    if name in BASH_WORDS or name in GUARDED or name in ALSO_GUARDED:
        return "the shell already uses that name"
    if is_builtin(name):
        return "doit already uses that name"
    if shutil.which(name):
        return "a program is already called that"
    if name in names_in_bash_setup():
        return "your shell setup already uses that name"
    return None


def write_shortcuts(custom=None):
    """Rewrite the file that makes one-word custom commands real commands. Returns their names."""
    custom = load_custom() if custom is None else custom
    lines = ["# Made by doit. Don't edit: it is rewritten when you create or delete a command."]
    names = []
    for entry in custom:
        name = entry["phrase"].strip()
        if name_problem(name) is None:
            lines.append(f'function {name} {{ command doit --alias {shlex.quote(name)} -- "$@"; }}')
            names.append(name)
    write_text(shortcuts_path(), "\n".join(lines) + "\n")
    return names


def write_log(settings, phrase, command, code):
    if settings.get("logging") is not True:
        return
    # escaped, so the log holds no tabs, newlines or terminal control codes
    fields = [shown(f) for f in (datetime.now().isoformat(timespec="seconds"), phrase, command, str(code))]
    try:
        log_path().parent.mkdir(parents=True, exist_ok=True)
        with open(log_path(), "a", encoding="utf-8") as log:
            log.write("\t".join(fields) + "\n")
    except OSError as error:
        print(f"Note: couldn't write the log: {error}")


def read_log():
    try:
        lines = log_path().read_text(encoding="utf-8", errors="replace").splitlines()
    except OSError:
        return []
    return [parts for parts in (line.split("\t") for line in lines) if len(parts) == 4]
