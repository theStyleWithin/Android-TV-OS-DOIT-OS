# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""The command database (what is installed and what it does), search, and typo matching."""

import os
import re

from . import store

SYNONYMS = {
    "wifi": ["network", "wi-fi", "internet"], "internet": ["network", "download", "web"],
    "network": ["internet", "ip", "address"], "drive": ["disk", "storage", "space", "usb"],
    "disk": ["drive", "storage", "space"], "storage": ["disk", "drive", "space"],
    "delete": ["remove", "erase"], "remove": ["delete", "uninstall"],
    "install": ["package", "software"], "memory": ["ram"], "ram": ["memory"],
    "sound": ["volume", "audio"], "volume": ["sound", "audio"], "folder": ["directory"],
    "picture": ["screenshot", "image"], "update": ["upgrade"],
}
STOP_WORDS = set("how do i a an the to my is what can you me of for and on in it show".split())
NEVER_SUGGEST = {"su", "dd", "fastboot", "wipefs", "fdisk", "parted", "termux-reset", "termux-restore"}
COMMON = set("ls cd cat cp mv rm mkdir grep find nano git python pkg apt pwd echo less man ping top df du "
             "clear tar curl ssh date free doit".split())


def load_descriptions():
    return store.read_json(store.ROOT / "data" / "programs.json", {})


def find_programs():
    """Every program in the folders listed in PATH. Nothing is run."""
    programs = {}
    for folder in os.environ.get("PATH", "").split(os.pathsep):
        try:
            names = os.listdir(folder) if folder else []
        except OSError:
            continue
        for name in names:
            path = os.path.join(folder, name)
            if name not in programs and not name.startswith((".", "-")) and os.path.isfile(path) \
                    and os.access(path, os.X_OK):
                programs[name] = path
    return programs


def package_info():
    """{program path: package} and {package: summary}, read from dpkg's own files."""
    dpkg = store.prefix() / "var" / "lib" / "dpkg"
    owners, summaries = {}, {}
    try:
        name = None
        for line in (dpkg / "status").read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith("Package: "):
                name = line[9:].strip()
            elif line.startswith("Description: ") and name:
                summaries[name] = line[13:].strip()
    except OSError:
        pass
    try:
        lists = list((dpkg / "info").glob("*.list"))
    except OSError:
        lists = []
    for listing in lists:
        package = listing.name[:-5].split(":")[0]
        try:
            for path in listing.read_text(encoding="utf-8", errors="replace").splitlines():
                if "/bin/" in path:
                    owners[path] = package
        except OSError:
            continue
    return owners, summaries


def _stamp():
    """Changes whenever something is installed or removed."""
    stamp = []
    for folder in os.environ.get("PATH", "").split(os.pathsep):
        try:
            stamp.append([folder, os.stat(folder).st_mtime_ns])
        except OSError:
            continue
    return stamp


def library(rescan=False):
    """The list of installed programs, rebuilt by itself when the installed software changes."""
    saved = store.read_json(store.library_path(), {})
    stamp = _stamp()
    if not rescan and saved.get("stamp") == stamp and isinstance(saved.get("programs"), list):
        return saved["programs"]
    ours = load_descriptions()
    owners, summaries = package_info()
    result = []
    for name, path in sorted(find_programs().items()):
        package = owners.get(path, "")
        result.append({"name": name, "package": package,
                       "description": ours.get(name) or summaries.get(package, "")})
    try:
        store.write_json(store.library_path(), {"stamp": stamp, "programs": result})
    except OSError:
        pass
    return result


def query_words(query):
    words = [w for w in re.findall(r"[a-z0-9+.-]+", query.lower()) if w not in STOP_WORDS]
    return [w[:-1] if len(w) > 3 and w.endswith("s") else w for w in words]


def score(words, name, text):
    name, text = name.lower(), text.lower()
    total = 0
    for word in words:
        if word == name:
            total += 100
        elif len(word) > 2 and word in name:
            total += 30
        elif re.search(rf"\b{re.escape(word)}", text):
            total += 20
        elif any(re.search(rf"\b{re.escape(s)}\b", text) for s in SYNONYMS.get(word, [])):
            total += 8
    return total


def search(programs, query, limit=10):
    words = query_words(query)
    if not words:
        return []
    ranked = []
    for program in programs:
        points = score(words, program["name"], program["description"])
        if points:
            ranked.append((-points, program["name"], program))
    ranked.sort(key=lambda item: item[:2])
    return [item[2] for item in ranked[:limit]]


def typo_distance(a, b):
    """Typing mistakes between two words: added, missing, wrong, or two swapped letters."""
    rows = [[0] * (len(b) + 1) for _ in range(len(a) + 1)]
    for i in range(len(a) + 1):
        rows[i][0] = i
    for j in range(len(b) + 1):
        rows[0][j] = j
    for i in range(1, len(a) + 1):
        for j in range(1, len(b) + 1):
            cost = 0 if a[i - 1] == b[j - 1] else 1
            rows[i][j] = min(rows[i - 1][j] + 1, rows[i][j - 1] + 1, rows[i - 1][j - 1] + cost)
            if i > 1 and j > 1 and a[i - 1] == b[j - 2] and a[i - 2] == b[j - 1]:
                rows[i][j] = min(rows[i][j], rows[i - 2][j - 2] + 1)
    return rows[len(a)][len(b)]


def typo_suggestions(name, programs, mine=(), limit=3):
    """Up to three names that `name` is probably a typo of, best first."""
    low = name.strip().lower()
    if len(low) < 2 or "/" in low:
        return []
    allowed = 1 if len(low) <= 4 else 2
    ranked = []
    for candidate in set(programs) | set(mine):
        if candidate == name or candidate in NEVER_SUGGEST or candidate.startswith("mkfs") \
                or abs(len(candidate) - len(low)) > allowed:
            continue
        distance = typo_distance(low, candidate.lower())
        if distance > allowed:
            continue
        swapped = distance == 1 and sorted(low) == sorted(candidate.lower())
        ranked.append((distance, not swapped, candidate not in mine, candidate not in COMMON,
                       abs(len(candidate) - len(low)), candidate))
    ranked.sort()
    return [item[-1] for item in ranked[:limit]]
