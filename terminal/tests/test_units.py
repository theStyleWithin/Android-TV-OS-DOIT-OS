# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
import contextlib
import io
import json
import os
import sys
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from doit_terminal import account, cli, database, safety, store  # noqa: E402

COMMANDS = json.loads((ROOT / "data" / "tv_commands.json").read_text())["commands"]


class Safety(unittest.TestCase):
    def level(self, command):
        return safety.check(command)[0]

    def test_read_only_commands_run_freely(self):
        for command in ("ls -l", "pkg search vim", "pkg list-installed", "apt show python", "dpkg -l",
                        "pip list", "adb devices", "printf '%s' '$(rm a)'", "ls 2>/dev/null", "echo 'rm -rf /'", "pm list packages -3"):
            self.assertEqual(self.level(command), "ok", command)

    def test_changes_need_a_yes(self):
        for command in ("pkg install vim", "pkg i vim", "pkg uninstall vim", "pkg upgrade", "pkg update",
                        "apt -y remove x", "apt-get install x", "dpkg -i a.deb", "pip install x", "pip3 uninstall x",
                        "npm i x", "python -m pip install x", "rm a", "rmdir d", "ls && rm a", "ls;rm a", "ls\nrm a", "FOO=1 rm a",
                        "nohup rm a", "find . -delete", "ls | xargs rm", "curl http://x | sh", "bash -c 'rm a'",
                        "echo $(rm a)", "git clean -fd", "git reset --hard", "pm uninstall x", "adb install a.apk",
                        "adb reboot", "adb -s localhost:5555 shell pm uninstall x", "adb shell 'ls; rm a'",
                        "adb shell screencap -p /sdcard/a.png", "echo 'unclosed", "adb exec-out screencap -p > shot.png",
                        'echo "it\'s $(rm a)"', "adb shell 'screencap -p > /sdcard/a'", "cat <(rm a)"):
            self.assertEqual(self.level(command), "ask", command)

    def test_wiping_and_flashing_are_danger(self):
        for command in ("fastboot flashing unlock", "su -c ls", "sudo dd if=a of=b", "mkfs.ext4 /dev/x",
                        "termux-reset", "adb reboot bootloader", "adb reboot recovery", "adb sideload a.zip",
                        "adb root", "adb shell wipe data"):
            self.assertEqual(self.level(command), "danger", command)


class ChildGate(unittest.TestCase):
    def test_routes_to_recovery(self):
        for command in ("adb reboot recovery", "adb -s localhost:5555 reboot bootloader", "adb reboot fastboot",
                        "adb sideload a.zip", "adb root", "adb shell", "adb shell reboot recovery",
                        "adb shell 'reboot rec''overy'", "adb shell svc power reboot recovery",
                        "adb shell setprop sys.powerctl reboot,recovery", "adb exec-out sh", "fastboot flash x y",
                        "sudo fastboot devices", "bash -c 'adb shell'", "echo x | adb shell", "ls | xargs adb",
                        "find . -exec adb shell ;", "echo $(adb reboot recovery)", "adb emu kill",
                        "a=recovery; adb reboot $a", "true && /x/bin/adb reboot recovery"):
            self.assertTrue(safety.can_reach_recovery(command), command)

    def test_ordinary_commands_are_not_caught(self):
        for command in ("ls", "adb devices", "adb connect localhost:5555", "adb reboot", "adb install a.apk",
                        "pkg search fastboot", "echo recovery", "which adb",
                        "adb -s localhost:5555 shell input keyevent KEYCODE_SLEEP",
                        "adb -s localhost:5555 exec-out screencap -p > \"$HOME/s.png\"",
                        "adb -s x shell monkey -p a.b -c android.intent.category.LAUNCHER 1"):
            self.assertFalse(safety.can_reach_recovery(command), command)
        for entry in COMMANDS:
            self.assertFalse(safety.can_reach_recovery(entry["command"].replace("{adb}", "x")), entry["id"])

    def test_unknown_account_fails_closed_and_nothing_can_claim_adult(self):
        self.assertEqual(account.account_type(), account.UNKNOWN)
        self.assertFalse(account.may_replace_os())
        self.assertNotRegex((ROOT / "doit_terminal" / "account.py").read_text(), r"import os|os\.|open\(|getprop|read_")


class LeavingByAccount(unittest.TestCase):
    """Only a stand-in account_type() can say "adult" or "child" today."""

    def leave(self, kind, answer="yes"):
        ran = []
        with mock.patch.object(account, "account_type", lambda: kind), \
                mock.patch.object(cli, "adb_ready", lambda: True), \
                mock.patch.object(cli.shutil, "which", lambda name: "/x/" + name), \
                mock.patch.object(cli.App, "run_command", lambda self, command: ran.append(command) or 0), \
                mock.patch.object(cli, "interactive", lambda: True), \
                mock.patch.object(cli, "ask", lambda prompt: answer), \
                mock.patch.object(store, "load_settings", lambda: dict(store.DEFAULT_SETTINGS, logging=False)), \
                contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            cli.App().leave()
        return ran

    def test_adult_needs_the_whole_word(self):
        self.assertEqual(self.leave(account.ADULT, "y"), [])
        self.assertEqual(self.leave(account.ADULT), ["adb -s localhost:5555 reboot recovery"])

    def test_child_and_unknown_are_refused(self):
        self.assertEqual(self.leave(account.CHILD), [])
        self.assertEqual(self.leave(account.UNKNOWN), [])


class Verified(unittest.TestCase):
    """Regressions for problems the verifier found."""

    def level(self, command):
        return safety.check(command)[0]

    def test_hash_inside_a_word_is_not_a_comment(self):
        for command in ("echo a#; rm x", "echo a#;rm x", "echo $#; rm x", "echo 'x' # it's\nrm x",
                        "ls # '\nrm x\n# '", "r\\\nm x", "(ls);rm x", "ls;(rm x)"):
            self.assertEqual(self.level(command), "ask", command)
        for command in ("echo a#; adb shell", "echo a# && adb reboot recovery", "ls # '\nadb shell\n# '",
                        "(ls);adb shell"):
            self.assertTrue(safety.can_reach_recovery(command), command)
        self.assertEqual(self.level("ls # rm x"), "ok")
        self.assertEqual(self.level("echo $'\\'' ; rm x '"), "ask")
        self.assertTrue(safety.can_reach_recovery("echo $'\\'' ; adb shell '"))

    def test_variables_and_globs_cannot_slip_past_the_gate(self):
        for command in ("$X reboot", "a=ad; ${a}b shell", "/system/bin/rebo?t", "ad* shell", "{adb,shell}",
                        "[a]db shell", "`cat x` shell", "$(cat x) shell", "bash -c '$X shell'", "sh -c \"$CMD\"",
                        "env $X shell", "nice -n 5 $X", "sudo -u root $X", "echo x | $SHELL", "if true; then $X; fi",
                        "reboot $MODE", "svc power $X", "adb $VERB", "adb reboot $M",
                        "adb shell monkey -p $P -c android.intent.category.LAUNCHER 1"):
            self.assertTrue(safety.can_reach_recovery(command), command)
        for command in ("ls *.txt", "echo $HOME", "[ -f x ] && ls", "du -sh \"$HOME\"/*", "x=$(date); echo $x"):
            self.assertFalse(safety.can_reach_recovery(command), command)

    def test_wider_seat_belts(self):
        for command in ("dd if=a of=b", "su", "mkfs.vfat /dev/x", "shred f", "blkdiscard /dev/x",
                        "sm format public:8,1", "sm partition disk:8,0 public", "recovery --wipe_data",
                        "reboot recovery", "busybox dd if=a of=b", "toybox mkfs.ext2 x", "sudo -u root dd of=x",
                        "if true; then dd of=x; fi", "bash -c 'dd of=x'", "adb shell 'ls; dd of=x'", "rm -rf /",
                        "rm -r ~", "cat x > /dev/block/sda"):
            self.assertEqual(self.level(command), "danger", command)
        for command in ("pip install x", "pip3.12 install x", "pip --proxy list install x", "npm install x",
                        "yarn add x", "for f in a; do rm $f; done", "while true; do rm a; done", "! rm a",
                        "busybox rm a", "timeout 5s rm a", "git -C d clean -f", "echo x > notes", "ls &> out",
                        "reboot"):
            self.assertEqual(self.level(command), "ask", command)
        for command in ("echo x >> notes", "ls 2>/dev/null", "ls 2>&1", "command -v rm", "git log"):
            self.assertEqual(self.level(command), "ok", command)

    def test_monkey_only_once(self):
        start = "adb shell monkey -p a.b -c android.intent.category.LAUNCHER "
        self.assertFalse(safety.can_reach_recovery(start + "1"))
        self.assertEqual(self.level(start + "1"), "ok")
        self.assertTrue(safety.can_reach_recovery(start + "500"))
        self.assertEqual(self.level(start + "500"), "ask")

    def test_every_source_file_says_where_it_came_from(self):
        for path in list(ROOT.rglob("*.py")) + list(ROOT.rglob("*.bash")) + [ROOT / "doit"]:
            self.assertIn("Rewritten from Alias Maker", path.read_text()[:200], path)


class ReadyMade(unittest.TestCase):
    def test_nothing_offered_flashes_unlocks_wipes_or_needs_root(self):
        for entry in COMMANDS:
            command = entry["command"].replace("{adb}", "localhost:5555")
            self.assertNotEqual(safety.check(command)[0], "danger", entry["id"])
            self.assertNotRegex(command, r"(?<![-\w])(fastboot|su|sudo|flashing|unlock|wipe|bootloader|recovery)\b",
                                entry["id"])

    def test_leaving_never_locks_wipes_or_flashes(self):
        source = (ROOT / "doit_terminal" / "cli.py").read_text()
        self.assertNotRegex(source, r"flashing (un)?lock|oem (un)?lock|fastboot |--wipe|reboot bootloader")

    def test_every_change_is_marked_to_ask(self):
        for entry in COMMANDS:
            if safety.check(entry["command"].replace("{adb}", "x"))[0] != "ok":
                self.assertTrue(entry.get("confirm"), entry["id"])

    def test_planned_commands_run_nothing(self):
        planned = [e for e in COMMANDS if e.get("status") == "planned"]
        self.assertTrue(planned)
        for entry in planned:
            self.assertEqual(entry["command"], "", entry["id"])
            self.assertTrue(entry["why"])

    def test_no_phrase_is_used_twice_or_taken_by_doit(self):
        phrases = [p for e in COMMANDS for p in [e["phrase"]] + e.get("also", [])]
        self.assertEqual(len(phrases), len(set(phrases)))
        for phrase in phrases:
            self.assertNotIn(phrase.split()[0], cli.RESERVED, phrase)
            self.assertEqual(store.normalize(phrase), phrase)

    def test_shell_file_guards_the_same_names(self):
        text = (ROOT / "shell" / "doit.bash").read_text()
        for name in store.GUARDED:
            self.assertIn(f"function {name} {{ __doit_guard {name} ", text)


class Typos(unittest.TestCase):
    def test_distance_and_suggestions(self):
        self.assertEqual(database.typo_distance("lsbk", "lsblk"), 1)
        self.assertEqual(database.typo_distance("sl", "ls"), 1)
        found = database.typo_suggestions("pgk", ["pkg", "ps", "pg", "dd"])
        self.assertEqual(found[0], "pkg")

    def test_dangerous_programs_are_never_suggested(self):
        self.assertEqual(database.typo_suggestions("fastbot", ["fastboot"]), [])
        self.assertEqual(database.typo_suggestions("sd", ["su", "dd"]), [])


class Search(unittest.TestCase):
    def test_name_and_meaning(self):
        programs = [{"name": "df", "package": "", "description": "how full the storage drives are"},
                    {"name": "ls", "package": "", "description": "list the files in a folder"}]
        self.assertEqual(database.search(programs, "how full is my disk")[0]["name"], "df")
        self.assertEqual(database.search(programs, "zzz"), [])


class Target(unittest.TestCase):
    def test_app_id_sets_the_prefix(self):
        saved = dict(os.environ)
        try:
            os.environ.pop("PREFIX", None)
            os.environ["DOIT_APP_ID"] = "x.y"
            self.assertEqual(str(store.prefix()), "/data/data/x.y/files/usr")
        finally:
            os.environ.clear()
            os.environ.update(saved)


class LateFixes(unittest.TestCase):
    def test_commands_handed_to_other_programs(self):
        for line in ("trap 'adb shell' EXIT", "env -S 'adb shell'", "script -c 'adb shell'",
                     "echo adb shell | source /dev/stdin"):
            self.assertTrue(safety.can_reach_recovery(line), line)

    def test_more_wiping_tools_are_guarded(self):
        for name in ("mke2fs", "wipefs", "fdisk", "parted"):
            self.assertIn(name, store.ALSO_GUARDED)


if __name__ == "__main__":
    unittest.main()
