# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""End to end, in the pretend install: the doit command, and real bash on a pseudo-terminal."""

import json
import subprocess
import unittest

from sim import FAKE, SOURCE, Sim


class Base(unittest.TestCase):
    def setUp(self):
        self.sim = Sim()
        self.addCleanup(self.sim.close)
        self.terminals = []
        self.addCleanup(lambda: [t.close() for t in self.terminals])

    def open(self, terminal):
        self.terminals.append(terminal)
        return terminal

    def doit_pty(self, *args):
        return self.open(self.sim.pty([str(self.sim.prefix / "bin" / "doit"), *args]))

    def settings(self, **values):
        folder = self.sim.home / ".config" / "doit"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "settings.json").write_text(json.dumps(values))

    def make(self, phrase, command, confirm=False):
        folder = self.sim.home / ".config" / "doit"
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "custom.json").write_text(json.dumps(
            {"commands": [{"phrase": phrase, "command": command, "confirm": confirm}]}))


class Doit(Base):
    def test_shows_the_real_command_then_runs_it(self):
        out = self.sim.doit("about", "this", "box").stdout
        self.assertLess(out.index("Real command: printf"), len(out))
        self.assertIn("getprop ro.product.model", self.sim.calls())

    def test_screen_command_and_its_failure(self):
        self.assertIn("Press Back", self.sim.doit("wifi", "settings").stdout)
        self.assertIn("am start -a android.settings.WIFI_SETTINGS", self.sim.calls())
        self.sim.fake("am", "#!/bin/sh\necho 'Error: Activity not started' >&2\n")
        result = self.sim.doit("wifi", "settings")
        self.assertIn("could not open", result.stdout)
        self.assertEqual(result.returncode, 1)

    def test_dry_run_runs_nothing(self):
        self.assertIn("[dry run]", self.sim.doit("--dry-run", "test", "internet").stdout)
        self.assertEqual(self.sim.calls(), [])

    def test_planned_and_missing_run_nothing(self):
        for words in (["game", "mode"], ["update", "terminal", "apps"], ["volume", "up"], ["sleep", "the", "box"]):
            result = self.sim.doit(*words)
            self.assertEqual(result.returncode, 1, words)
            self.assertIn("planned" if words[0] in ("game", "update") else "can't work", result.stdout)
        self.assertEqual(self.sim.calls(), [])

    def test_menu_lists_only_what_can_work(self):
        out = self.sim.doit("menu").stdout
        self.assertIn("doit wifi settings", out)
        for hidden in ("volume up", "game mode", "update terminal apps", "sleep the box"):
            self.assertNotIn(hidden, out)

    def test_no_yes_without_a_terminal(self):
        result = self.sim.doit("clear", "downloaded", "installers")
        self.assertEqual(result.returncode, 1)
        self.assertEqual(self.sim.calls(), [])

    def test_confirm_on_a_terminal_and_log(self):
        self.settings(logging=True)
        terminal = self.doit_pty("clear", "downloaded", "installers")
        terminal.expect("Go ahead?")
        terminal.send("n")
        terminal.expect("not doing it")
        self.assertEqual(self.sim.calls(), [])
        terminal = self.doit_pty("clear", "downloaded", "installers")
        terminal.expect("Go ahead?")
        terminal.send("y")
        terminal.process.wait(timeout=10)
        self.assertEqual(self.sim.calls(), ["pkg clean"])
        self.assertIn("pkg clean", self.sim.doit("history").stdout)

    def test_edited_custom_file_cannot_skip_the_question(self):
        self.make("tidy", "rm -rf stuff", confirm=False)
        result = self.sim.doit("tidy")
        self.assertIn("Careful", result.stdout)
        self.assertEqual(result.returncode, 1)
        self.assertEqual(self.sim.calls(), [])

    def test_danger_needs_the_whole_word(self):
        self.settings(logging=False)
        self.make("boom", "su -c ls")
        self.sim.fake("su")
        terminal = self.doit_pty("boom")
        terminal.expect('whole word "yes"')
        terminal.send("y")
        terminal.expect("not doing it")
        self.assertEqual(self.sim.calls(), [])

    def test_create_by_numbers_and_words(self):
        terminal = self.doit_pty("create")
        terminal.expect("What should it run?")
        terminal.send("date")
        terminal.expect("What do you want to type")
        terminal.send("clock now")
        terminal.expect("every time?")
        terminal.send("n")
        terminal.expect("Save")
        terminal.send("y")
        terminal.expect("needs doit in front")
        self.assertIn("Real command: date", self.sim.doit("clock-now").stdout)

    def test_menu_by_number(self):
        self.settings(logging=False)
        terminal = self.doit_pty()
        terminal.expect("Do what?")
        terminal.send("")
        terminal.expect("Type a number")
        terminal.send("1")
        terminal.expect("Type a number")
        terminal.send("2")
        terminal.expect("Press Back")
        terminal.expect("Type a number")
        terminal.send("")
        terminal.process.wait(timeout=10)
        self.assertEqual(self.sim.calls(), ["am start -a android.settings.WIFI_SETTINGS"])

    def test_adb_commands_with_a_stand_in(self):
        self.settings(logging=False)
        self.sim.fake("adb", FAKE + 'case "$*" in *get-state) echo device;; *"list packages"*) '
                      'echo "package:org.example.game"; echo "package:bad;name";; esac\n')
        terminal = self.doit_pty("open", "an", "app")
        terminal.expect("Type a number")
        terminal.send("1")
        terminal.process.wait(timeout=10)
        self.assertIn("adb -s localhost:5555 shell monkey -p org.example.game -c "
                      "android.intent.category.LEANBACK_LAUNCHER 1", self.sim.calls())
        self.assertNotIn("bad;name", terminal.seen)

    def test_leaving_still_explains(self):
        out = self.sim.doit("leave", "doit", "os").stdout
        self.assertIn("ERASE", out)
        self.assertIn("parent", out)
        self.assertEqual(self.sim.calls(), [])

    def test_every_route_to_recovery_is_refused(self):
        self.settings(logging=False, seatbelts=False)
        self.sim.fake("adb", FAKE + 'case "$*" in *get-state) echo device;; esac\n')
        self.sim.fake("fastboot")
        for words in (["leave", "doit", "os"], ["restart", "into", "recovery"], ["install", "another", "os"],
                      ["remove", "doit", "os"]):
            result = self.sim.doit(*words)
            self.assertEqual(result.returncode, 1, words)
            self.assertIn("child", result.stderr, words)
        for argv in (["adb", "reboot", "recovery"], ["adb", "reboot", "bootloader"], ["adb", "sideload", "x.zip"],
                     ["adb", "shell"], ["adb", "shell", "reboot", "recovery"], ["fastboot", "devices"]):
            result = self.sim.doit("--guard", "--", *argv)
            self.assertEqual(result.returncode, 1, argv)
            self.assertIn("child", result.stderr, argv)
        self.make("go", "adb -s localhost:5555 reboot")
        for args in (["--alias", "go", "--", "recovery"],):
            self.assertIn("child", self.sim.doit(*args).stderr)
        self.make("go", "bash -c 'adb reboot recovery'")
        self.assertIn("child", self.sim.doit("go").stderr)
        self.assertEqual(self.sim.calls(), [])

    def test_typed_and_one_word_routes_in_bash_are_refused(self):
        self.settings(logging=False)
        self.sim.fake("adb")
        self.make("goaway", "adb reboot recovery")
        self.sim.doit("--write-shortcuts")
        shell = self.open(self.sim.bash())
        for line in ("adb reboot recovery", "goaway"):
            shell.send(line)
            shell.expect("leaves this to a parent")
            shell.expect("❯")
        self.assertEqual(self.sim.calls(), [])

    def test_leaving_from_the_menu_is_refused(self):
        self.settings(logging=False)
        terminal = self.doit_pty("menu")
        shown = terminal.expect("Type a number")
        number = next(line.split(")")[0].strip() for line in shown.splitlines() if "leave DOIT OS" in line)
        terminal.send(number)
        shown = terminal.expect("Type a number")
        number = next(line.split(")")[0].strip() for line in shown.splitlines() if "leave doit os" in line)
        terminal.send(number)
        terminal.expect("leaves this to a parent")

    def test_damaged_files_do_not_crash(self):
        folder = self.sim.home / ".config" / "doit"
        folder.mkdir(parents=True)
        (folder / "custom.json").write_text("{nope")
        (folder / "settings.json").write_text("[1]")
        result = self.sim.doit("my", "commands")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertTrue((folder / "custom.json.broken").exists())

    def test_every_word_of_doit_runs_without_a_crash(self):
        for words in (["help"], ["help", "adb"], ["help", "controller"], ["setup"], ["planned"], ["rescan"],
                      ["search", "storage"], ["explain", "ls"], ["history"], ["version"], ["what", "is", "my", "ip"],
                      ["nonsense", "words"], ["create"], ["forget", "x"]):
            result = self.sim.doit(*words)
            self.assertNotIn("Traceback", result.stderr, words)


class Verified(Base):
    """Regressions for problems the verifier found."""

    SNEAKY = "rm -rf stuff #\r\x1b[2Kls\u202e"

    def test_hidden_characters_are_never_printed_raw(self):
        self.settings(logging=True)
        self.make("tidy", self.SNEAKY)
        for words in (["tidy"], ["my", "commands"], ["explain", "tidy"], ["forget", "tidy"], ["history"]):
            result = self.sim.doit(*words)
            for raw in ("\x1b", "\r", "\u202e"):
                self.assertNotIn(raw, result.stdout + result.stderr, words)
        self.assertEqual(self.sim.calls(), [])
        self.assertIn("\\x1b", self.sim.doit("my", "commands").stderr)

    def test_hidden_characters_are_refused_on_save(self):
        self.settings(logging=False)
        terminal = self.doit_pty("create")
        terminal.expect("What should it run?")
        terminal.send("date \x1b[2K")
        terminal.expect("wasn't saved")
        self.assertFalse((self.sim.home / ".config" / "doit" / "custom.json").exists())

    def test_hidden_characters_in_words_added_to_a_command(self):
        self.settings(logging=True)
        self.make("say", "printf %s")
        result = self.sim.doit("--alias", "say", "--", "a\x1b[2Kb")
        line = next(l for l in result.stdout.splitlines() if l.startswith("Real command"))
        self.assertIn("\\x1b", line)
        self.assertNotIn("\x1b", self.sim.doit("history").stdout)

    def test_built_in_phrases_are_reserved(self):
        self.settings(logging=False)
        terminal = self.doit_pty("create")
        terminal.expect("What should it run?")
        terminal.send("date")
        terminal.expect("What do you want to type")
        terminal.send("leave doit os")
        terminal.expect("Nothing was saved")
        self.make("leave doit os", "echo HIJACKED")
        for words in (["leave", "doit", "os"], ["leave-doit-os"]):
            result = self.sim.doit(*words)
            self.assertNotIn("HIJACKED", result.stdout, words)
            self.assertIn("ERASE", result.stdout, words)

    def test_question_is_seen_when_output_is_redirected(self):
        self.settings(logging=False)
        self.make("tidy", "rm stuff")
        out = self.sim.home / "out"
        for line in (f"doit tidy >{out} 2>&1", f"doit --guard -- rm x >{out} 2>&1"):
            terminal = self.open(self.sim.pty([str(self.sim.prefix / "bin" / "bash"), "-c", line]))
            shown = terminal.expect("Go ahead?")
            self.assertIn("Real command: rm", shown, line)
            terminal.send("n")
            terminal.process.wait(timeout=10)
        self.assertEqual(self.sim.calls(), [])

    def test_real_command_comes_before_its_output(self):
        self.settings(logging=False)
        self.make("hi", "echo OUTPUT-HERE")
        out = self.sim.doit("hi").stdout
        self.assertLess(out.index("Real command:"), out.rindex("OUTPUT-HERE"))
        self.assertEqual(out.splitlines()[-1], "OUTPUT-HERE")

    def test_typed_commands_newly_guarded(self):
        self.settings(logging=False)
        for name in ("dd", "git", "reboot"):
            self.sim.fake(name)
        shell = self.open(self.sim.bash())
        shell.send("echo a#; dd of=x")
        shell.expect('whole word "yes"')
        shell.send("y")
        shell.expect("not doing it")
        for line in ("git clean -fd", "reboot"):
            shell.send(line)
            shell.expect("Go ahead?")
            shell.send("")
            shell.expect("not doing it")
            shell.expect("❯")
        self.assertEqual(self.sim.calls(), [])
        shell.send("git status")
        shell.expect("❯")
        self.assertEqual(self.sim.calls(), ["git status"])


class Bash(Base):
    def test_prompt_typo_and_nothing_runs_until_chosen(self):
        shell = self.open(self.sim.bash())
        self.assertIn("DOIT terminal", shell.seen)
        self.assertIn("Let'sdostuff", shell.seen)
        shell.send("gerpop ro.x")
        shell.expect("press Enter to skip")
        shell.send("")
        shell.expect("not running anything")
        self.assertEqual(self.sim.calls(), [])
        shell.send("gerpop ro.x")
        shell.expect("press Enter to skip")
        shell.send("1")
        shell.expect("❯")
        self.assertEqual(self.sim.calls(), ["getprop ro.x"])

    def test_no_guess_goes_to_the_previous_helper(self):
        shell = self.open(self.sim.bash())
        shell.send("qqqqqqqqqqqq")
        shell.expect("PREVIOUS HELPER: qqqqqqqqqqqq")

    def test_other_systems_commands(self):
        shell = self.open(self.sim.bash())
        shell.send("pacman -S vim")
        shell.expect("package server isn't set up yet")
        shell.send("sudo ls")
        shell.expect("no sudo here")
        self.assertEqual(self.sim.calls(), [])

    def test_seat_belt_on_pkg_and_rm(self):
        self.settings(logging=True)
        shell = self.open(self.sim.bash())
        shell.send("pkg search vim")
        shell.expect("❯")
        self.assertEqual(self.sim.calls(), ["pkg search vim"])
        shell.send("pkg install vim")
        shell.expect("Go ahead?")
        shell.send("")
        shell.expect("not doing it")
        self.assertNotIn("pkg install vim", self.sim.calls())
        (self.sim.home / "my file").write_text("x")
        shell.send("rm 'my file'")
        shell.expect("Go ahead?")
        shell.send("y")
        shell.expect("❯")
        self.assertFalse((self.sim.home / "my file").exists())
        shell.send("echo y | pkg install vim")
        shell.expect("type it at the terminal yourself")
        self.assertNotIn("pkg install vim", self.sim.calls())

    def test_one_word_command_and_quoting(self):
        self.settings(logging=False)
        self.make("hello", "printf '%s|'")
        self.sim.doit("--write-shortcuts")
        shell = self.open(self.sim.bash())
        shell.send("hello 'a b' '$(date)' ';x'")
        shell.expect("a b|$(date)|;x|")

    def test_alias_in_the_users_setup_does_not_break_the_hooks(self):
        rc = self.sim.prefix / "etc" / "bash.bashrc"
        rc.write_text(f"shopt -s expand_aliases\nalias rm='rm -i'\n. {self.sim.prefix}/share/doit-terminal/shell/doit.bash\n")
        result = subprocess.run([str(self.sim.prefix / "bin" / "bash"), "--noprofile", "--rcfile", str(rc), "-i",
                                 "-c", "declare -F rm pkg"], env=dict(self.sim.env, DOIT_QUIET="1"), capture_output=True, text=True,
                                stdin=subprocess.DEVNULL, timeout=15)
        self.assertEqual(result.stdout.split(), ["rm", "pkg"], result.stderr)

    def test_scripts_are_left_alone(self):
        result = subprocess.run([str(self.sim.prefix / "bin" / "bash"), "-c",
                                 f". {self.sim.prefix}/share/doit-terminal/shell/doit.bash; declare -F rm || echo none"],
                                env=self.sim.env, capture_output=True, text=True, timeout=15)
        self.assertEqual(result.stdout.strip(), "none")

    def test_removing_doit_leaves_a_working_shell(self):
        shell = self.open(self.sim.bash())
        (self.sim.prefix / "bin" / "doit").unlink()
        (self.sim.home / "f").write_text("x")
        shell.send("rm f")
        shell.expect("without a seat belt")
        shell.expect("❯")
        self.assertFalse((self.sim.home / "f").exists())


class Packaging(Base):
    def test_app_id_and_staging_folder(self):
        stage = self.sim.root / "stage"
        subprocess.run(["bash", str(SOURCE / "packaging" / "install.sh"), "/data/data/x.y/files/usr", "x.y",
                        str(stage)], check=True, capture_output=True)
        app = stage / "data/data/x.y/files/usr/share/doit-terminal"
        self.assertEqual(json.loads((app / "data" / "target.json").read_text())["app_id"], "x.y")
        self.assertTrue((app / "LICENSE").exists())
        launcher = (stage / "data/data/x.y/files/usr/bin/doit").read_text()
        self.assertNotIn(str(stage), launcher)


if __name__ == "__main__":
    unittest.main()
