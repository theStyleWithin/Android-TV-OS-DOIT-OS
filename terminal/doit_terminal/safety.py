# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""Seat belts: decide whether a command needs a yes before it runs.

check(command) returns (level, reason):
  "ok"      run it
  "ask"     it installs, removes, updates, or we can't see what it does
  "danger"  it could wipe or break the box: needs the whole word "yes"

This is a guard against mistakes, not a security boundary: someone who wants to
get round it can.
"""

import os
import re
import shlex

LEVELS = ("ok", "ask", "danger")

WRAPPERS = {"sudo", "doas", "env", "nohup", "time", "nice", "command", "builtin", "exec", "xargs", "timeout",
            "busybox", "toybox", "setsid", "ionice", "stdbuf", "chroot", "unshare"}
# words that can stand in front of a command in a line of shell
KEYWORDS = {"if", "then", "else", "elif", "while", "until", "do", "!", "{", "coproc"}
PUNCTUATION = set("();<>|&")

# Package tools: every word except these read-only ones needs a yes.
_HELP = {"help", "--help", "-h", "--version"}
PACKAGE_TOOLS = {
    "pkg": {"search", "se", "show", "list-all", "list-installed", "files"} | _HELP,
    "apt": {"search", "show", "list", "depends", "rdepends", "policy"} | _HELP,
    "apt-get": set(_HELP),
    "pip": {"list", "show", "freeze", "check", "search", "-V"} | _HELP,
    "npm": {"list", "ls", "view", "search", "-v"} | _HELP,
    "pnpm": {"list", "ls", "view", "search", "-v"} | _HELP,
    "yarn": {"list", "info", "-v"} | _HELP,
    "gem": {"list", "search", "info", "-v"} | _HELP,
    "cargo": {"search", "-V"} | _HELP,
}
CHANGING_VERBS = {"install", "reinstall", "uninstall", "remove", "purge", "add"}

REMOVERS = {"rm", "rmdir", "truncate", "unlink"}
_ERASES = "it can erase a drive or the whole box"
DANGEROUS = {"fastboot": "it talks to the bootloader, which can erase the box",
             "su": "it asks for root, which this terminal never needs",
             "dd": "it writes raw data and can destroy a drive",
             "shred": "it destroys what is in a file or drive for good",
             "blkdiscard": _ERASES, "wipe": _ERASES, "wipefs": _ERASES, "recovery": _ERASES,
             "mke2fs": _ERASES, "make_f2fs": _ERASES, "mkswap": _ERASES,
             "fdisk": "it changes drive partitions", "sfdisk": "it changes drive partitions",
             "cfdisk": "it changes drive partitions", "sgdisk": "it changes drive partitions",
             "parted": "it changes drive partitions", "flash_image": "it flashes the box",
             "termux-reset": "it erases everything installed in the terminal",
             "termux-restore": "it replaces the terminal's files with a backup"}
# rm -r on one of these takes everything with it
WHOLE_PLACES = {"/", "/*", "~", "~/", "~/*", "$HOME", "$HOME/*", "*", ".", "/sdcard", "/storage",
                "/storage/emulated/0", "/data"}
SH_LIKE = {"sh", "bash", "dash", "zsh", "fish"}
SHELLS = SH_LIKE | {"python", "python3", "perl", "node", "ruby"}


def _worst(a, b):
    return a if LEVELS.index(a[0]) >= LEVELS.index(b[0]) else b


def _prepare(command):
    """The line as bash would read it: comments gone, newlines turned into ";". None if it uses
    quoting this can't follow ($'...' or a here-document)."""
    if "<<" in command.replace("<<<", "") and "\n" in command:
        return None
    out = []
    single = double = False
    word_start = True
    i = 0
    while i < len(command):
        char = command[i]
        if char == "\\" and not single:
            if command[i + 1:i + 2] != "\n":  # backslash-newline joins the two lines
                out.append(command[i:i + 2])
                word_start = False
            i += 2
            continue
        quoted = single or double
        if not quoted and char == "#" and word_start:
            while i < len(command) and command[i] != "\n":
                i += 1
            continue
        if not quoted and command.startswith("$'", i):
            return None
        if char == "'" and not double:
            single = not single
        elif char == '"' and not single:
            double = not double
        if char == "\n" and not quoted:
            out.append(" ; ")
            word_start = True
        else:
            out.append(char)
            word_start = not quoted and (char in " \t" or char in PUNCTUATION)
        i += 1
    return "".join(out)


def _split(command):
    """(the separate commands, each as a list of words; what ">" would overwrite). None, None if
    the line can't be read."""
    text = _prepare(command)
    if text is None:
        return None, None
    try:
        lexer = shlex.shlex(text, posix=True, punctuation_chars=True)
        lexer.whitespace_split = True
        lexer.commenters = ""  # "a#" is a word to bash; real comments are already gone
        tokens = list(lexer)
    except ValueError:
        return None, None
    parts, current, overwritten = [], [], []
    redirect = None
    for token in tokens:
        punctuation = bool(token) and set(token) <= PUNCTUATION
        if redirect is not None and not punctuation:  # where it points, not part of the command
            if redirect in (">", "&>", ">|"):
                overwritten.append(token)
            redirect = None
            continue
        redirect = None
        if punctuation and ("<" in token or ">" in token):
            if current and current[-1].isdigit():  # the 2 of 2>/dev/null
                current.pop()
            core = token.strip("();")
            if core != token and current:
                parts.append(current)
                current = []
            redirect = core
        elif punctuation:  # ; && || | & ( ) and runs of them such as ");"
            if current:
                parts.append(current)
            current = []
        else:
            current.append(token)
    if current:
        parts.append(current)
    return parts, overwritten


def split_parts(command):
    """The separate commands in a line, each as a list of words. None if it can't be read."""
    return _split(command)[0]


def _strip_wrappers(words):
    words = list(words)
    while words:
        if re.match(r"^[A-Za-z_][A-Za-z0-9_]*=", words[0]) or words[0] in KEYWORDS:
            words = words[1:]
        elif words[0] == "function":
            words = words[2:]
        elif os.path.basename(words[0]) in WRAPPERS:
            words = words[1:]
            while words and (words[0].startswith("-") or words[0].isdigit()):
                words = words[1:]
        else:
            break
    return words


def _monkey_once(inner):
    """monkey opening one app: exactly one event, never a stream of random presses."""
    return (len(inner) == 6 and inner[:2] == ["monkey", "-p"] and inner[3] == "-c"
            and inner[4].startswith("android.intent.category.") and inner[5] == "1")


def _check_adb(args):
    rest = list(args)
    while rest and rest[0].startswith("-"):
        rest = rest[2:] if rest[0] in ("-s", "-t", "-H", "-P") else rest[1:]
    if not rest:
        return "ok", ""
    verb = rest[0]
    if verb in ("devices", "version", "help", "connect", "disconnect", "start-server", "kill-server",
                "get-state", "logcat"):
        return "ok", ""
    if verb == "sideload" or (verb == "reboot" and len(rest) > 1):
        return "danger", "it restarts the box into a mode that can install or erase the system"
    if verb == "reboot":
        return "ask", "it restarts the box"
    if verb in ("root", "disable-verity", "remount"):
        return "danger", "it asks for root or changes the system itself"
    if verb in ("shell", "exec-out"):
        joined = " ".join(rest[1:])
        inner = joined.split()
        if not inner:
            return "ask", "it opens a shell with more power than the terminal has"
        level, reason = check(joined)
        if level == "danger":
            return level, reason
        if not re.search(r"[;&|`$<>\n]", joined):
            if inner == ["screencap", "-p"] or inner[:3] == ["pm", "list", "packages"] or _monkey_once(inner):
                return "ok", ""
        return "ask", "it runs on the box with more power than the terminal has"
    return "ask", "it can change what is on the box"


def _check_one(words):
    name = os.path.basename(words[0])
    args = words[1:]
    if name in DANGEROUS:
        return "danger", DANGEROUS[name]
    if name.startswith("mkfs"):
        return "danger", "it formats a drive"
    if name == "sm" and args[:1] and args[0] in ("format", "partition", "forget"):
        return "danger", _ERASES
    if name == "reboot":
        if any(a in ("recovery", "bootloader", "fastboot", "edl") for a in args):
            return "danger", "it restarts the box into a mode that can install or erase the system"
        return "ask", "it restarts the box"
    if re.match(r"^python[0-9.]*$", name) and args[:2] == ["-m", "pip"]:
        name, args = "pip", args[2:]
    if re.match(r"^pip[0-9.]*$", name):
        name = "pip"
    if name in PACKAGE_TOOLS:
        verb = next((a for a in args if a in PACKAGE_TOOLS[name] or not a.startswith("-")), None)
        if CHANGING_VERBS & set(args) or not (verb is None or verb in PACKAGE_TOOLS[name]):
            return "ask", "it installs, removes or updates software"
        return "ok", ""
    if name == "dpkg":
        if not args or args[0] in ("-l", "-L", "-s", "-S", "--list", "--status", "--listfiles", "--search",
                                   "--version", "--help", "--print-architecture"):
            return "ok", ""
        return "ask", "it installs or removes software"
    if name in REMOVERS:
        recursive = any(a == "--recursive" or re.match(r"^-[a-zA-Z]*[rR]", a) for a in args)
        places = WHOLE_PLACES | {os.path.expanduser("~")}
        if name == "rm" and recursive and any((a.rstrip("/") or "/") in places for a in args):
            return "danger", "it deletes everything in a whole folder tree"
        return "ask", "it deletes files, and there is no Trash to get them back from"
    if name == "find" and any(a in ("-delete", "-exec", "-execdir", "-ok") for a in args):
        return "ask", "it can change or delete every file it finds"
    if name == "git" and ("clean" in args or ("reset" in args and "--hard" in args)):
        return "ask", "it deletes changes"
    if name == "adb":
        return _check_adb(args)
    if name == "pm" and args and args[0] not in ("list", "path", "help"):
        return "ask", "it changes Android apps"
    code = _code_given(name, args)
    if code is not None:
        worst = ("ask", "it runs code that can't be checked first")
        return _worst(worst, check(code)) if name == "eval" or name in SH_LIKE else worst
    return "ok", ""


def _code_given(name, args):
    """The code handed to a shell or interpreter on the line (sh -c '...'), or None."""
    if name == "eval":
        return " ".join(args)
    if name in SHELLS:
        for i, arg in enumerate(args):
            if re.match(r"^-[a-z]*c$", arg) or arg == "-e":
                return args[i + 1] if i + 1 < len(args) else ""
    return None


def check_argv(argv):
    """The check for words the shell has already split (the typed-command seat belts)."""
    argv = list(argv)
    if argv[:1] == ["command"] and argv[1:2] in (["-v"], ["-V"]):
        return "ok", ""
    words = _strip_wrappers(argv)
    result = _check_one(words) if words else ("ok", "")
    if any(os.path.basename(w) in WRAPPERS for w in argv[:len(argv) - len(words)]):
        # wrappers take options in many shapes (sudo -u x, timeout 5s): look at every tail too
        for i in range(1, len(argv)):
            if not argv[i].startswith("-"):
                result = _worst(result, _check_one(argv[i:]))
    return result


def _substitutes(command):
    """True if the shell would run something inside the line: $( ) or backticks outside '...'."""
    single = double = False
    i = 0
    while i < len(command):
        char = command[i]
        if char == "\\" and not single:
            i += 2
            continue
        if char == "'" and not double:
            single = not single
        elif char == '"' and not single:
            double = not double
        elif not single and (char == "`" or command.startswith(("$(", "<(", ">("), i)):
            return True
        i += 1
    return False


def check(command):
    """(level, reason) for a whole command line."""
    parts, overwritten = _split(command)
    if parts is None:
        return "ask", "it can't be read safely (a quote is not closed, or unusual quoting)"
    result = ("ok", "")
    if _substitutes(_prepare(command)):
        result = ("ask", "part of it is worked out only while it runs")
    for words in parts:
        result = _worst(result, check_argv(words))
    for where in overwritten:
        if where in ("/dev/null", "/dev/stdout", "/dev/stderr", "/dev/tty", "-") or where.isdigit():
            continue
        if where.startswith("/dev/"):
            result = _worst(result, ("danger", "it writes straight onto a device"))
        else:
            result = _worst(result, ("ask", "it can overwrite a file"))
    plain = re.sub(r"[\'\"\\]", "", command)
    if re.search(r"MASTER_CLEAR|FACTORY_RESET|--wipe_(data|cache)|sys\.powerctl", plain):
        result = _worst(result, ("danger", _ERASES))
    if re.search(r"\|\s*(?:\S*/)?(?:sudo\s+)?(?:ba|da|z|fi)?sh(?:\s|$)", command):
        result = _worst(result, ("ask", "it downloads or builds a script and runs it straight away"))
    return result


# ---------- routes to recovery (kept from child accounts) ----------

# adb is an allow list: anything not on it might restart into recovery or replace the system.
ADB_HARMLESS = {"devices", "version", "help", "connect", "disconnect", "start-server", "kill-server",
                "get-state", "logcat", "push", "pull", "install", "uninstall"}
ONLY_NAMES_IT = {"echo", "printf", "which", "man", "ls", "grep", "pkg", "apt", "apt-get"}
# Programs whose arguments decide whether the box leaves the system.
DECIDED_BY_ARGUMENTS = {"adb", "fastboot", "reboot", "svc", "setprop", "recovery", "wipe", "sm", "am"}
# Characters that make bash put something else in a word's place (variables, globs, braces).
EXPANDS = re.compile(r"[$*?\[{`]")


def _adb_is_harmless(args):
    rest = list(args)
    while rest and rest[0].startswith("-"):
        rest = rest[2:] if rest[0] in ("-s", "-t", "-H", "-P", "-L") else rest[1:]
    if not rest:
        return True  # just prints adb's help
    verb, more = rest[0], rest[1:]
    if verb in ADB_HARMLESS:
        return True
    if verb == "reboot":
        return not more  # a plain restart; "reboot recovery" and the like are not
    if verb in ("shell", "exec-out"):
        joined = " ".join(more)
        if re.search(r"[;&|`$<>\n]", joined):
            return False
        inner = joined.split()
        return (inner == ["screencap", "-p"] or inner[:3] == ["pm", "list", "packages"]
                or inner == ["input", "keyevent", "KEYCODE_SLEEP"] or _monkey_once(inner))
    return False


def _hidden_by_expansion(words, stripped):
    """True if which program runs, or what it is told to do, is only known once bash has expanded
    a variable, glob or brace."""
    if stripped[0] not in ("[", "[[", "{", "}") and EXPANDS.search(stripped[0]):
        return True
    wrapped = any(os.path.basename(w) in WRAPPERS for w in words[:len(words) - len(stripped)])
    if wrapped or os.path.basename(stripped[0]) in DECIDED_BY_ARGUMENTS:
        return any(EXPANDS.search(w) for w in stripped[1:] if w != "{}" and not w.startswith("-"))
    return False


def can_reach_recovery(command):
    """True if a command line could restart into recovery or the bootloader, or replace or wipe
    the system. It reads the words only: a script or program that does it is not seen."""
    plain = re.sub(r"[\'\"\\]", "", command)  # re"cov"ery is still recovery
    if re.search(r"\breboot\b", plain) and re.search(r"\b(recovery|bootloader|fastboot|sideload|edl)\b", plain):
        return True
    if re.search(r"powerctl|MASTER_CLEAR|FACTORY_RESET|--wipe_data", plain):
        return True
    mentions = re.search(r"\b(adb|fastboot)\b", plain)
    parts = split_parts(command)
    if parts is None:
        return True  # can't be read, so it fails closed
    if mentions and _substitutes(_prepare(command)):
        return True
    for words in parts:
        if words and words[0] not in ONLY_NAMES_IT | {"adb", "git"} \
                and any(re.search(r"\s|^-", w) and re.search(r"(adb|fastboot)\b", w) for w in words[1:]):
            return True  # a command line handed to another program, such as trap or env -S
        stripped = _strip_wrappers(words)
        if not stripped:
            continue
        name = os.path.basename(stripped[0])
        names = [os.path.basename(w) for w in words]
        if name in ("fastboot", "recovery", "wipe") or _hidden_by_expansion(words, stripped):
            return True
        if "xargs" in names and {"adb", "fastboot"} & set(names):
            return True  # the rest of the command arrives while it runs
        if name == "adb":
            if not _adb_is_harmless(stripped[1:]):
                return True
        elif name not in ONLY_NAMES_IT and {"adb", "fastboot"} & set(names):
            return True
        code = _code_given(name, stripped[1:])
        if code is not None and (name == "eval" or name in SH_LIKE) and can_reach_recovery(code):
            return True
        if mentions and (name in ("eval", "source", ".") or name in SHELLS):
            return True
    return False
