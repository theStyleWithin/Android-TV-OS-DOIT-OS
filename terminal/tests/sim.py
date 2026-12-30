# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
"""A pretend terminal install for the tests: PREFIX, HOME and stand-in Android programs.

The stand-ins only record what they were asked to do. Nothing here proves anything about Android.
"""

import fcntl
import os
import select
import shutil
import subprocess
import tempfile
import termios
import time
from pathlib import Path

SOURCE = Path(__file__).resolve().parent.parent

FAKE = """#!/bin/sh
echo "$(basename "$0") $*" >> "$SIM_CALLS"
"""


class Sim:
    def __init__(self):
        self.root = Path(tempfile.mkdtemp(prefix="doit-sim-"))
        self.prefix = self.root / "usr"
        self.home = self.root / "home"
        self.calls_file = self.root / "calls"
        (self.prefix / "bin").mkdir(parents=True)
        (self.prefix / "etc").mkdir()
        self.home.mkdir()
        subprocess.run(["bash", str(SOURCE / "packaging" / "install.sh"), str(self.prefix)],
                       check=True, capture_output=True)
        # only what the simulated box has: a few host tools, then the stand-ins
        for tool in ("bash", "sh", "python3", "ls", "cat", "df", "date", "ps", "grep", "du", "sort", "tail",
                     "head", "basename", "env", "clear", "mkdir"):
            found = shutil.which(tool)
            if found:
                (self.prefix / "bin" / tool).symlink_to(found)
        for name in ("pkg", "am", "getprop", "ping", "pm"):
            self.fake(name)
        self.fake("rm", FAKE + 'exec /bin/rm "$@"\n')
        self.env = {"PREFIX": str(self.prefix), "HOME": str(self.home), "PATH": str(self.prefix / "bin"),
                    "SIM_CALLS": str(self.calls_file), "TERM": "dumb", "LANG": "C.UTF-8",
                    "PYTHONDONTWRITEBYTECODE": "1"}

    def fake(self, name, script=FAKE):
        path = self.prefix / "bin" / name
        if path.is_symlink() or path.exists():
            path.unlink()
        path.write_text(script)
        path.chmod(0o755)

    def calls(self):
        return self.calls_file.read_text().splitlines() if self.calls_file.exists() else []

    def doit(self, *args, **env):
        """doit without a terminal."""
        return subprocess.run([str(self.prefix / "bin" / "doit"), *args], env=dict(self.env, **env),
                              capture_output=True, text=True, stdin=subprocess.DEVNULL, timeout=30,
                              cwd=self.home, start_new_session=True)

    def pty(self, argv):
        return Terminal(argv, self.env, self.home)

    def bash(self):
        """An interactive bash that loads the hooks the way the terminal's bashrc would."""
        rc = self.prefix / "etc" / "bash.bashrc"
        rc.write_text('command_not_found_handle() { echo "PREVIOUS HELPER: $1"; return 127; }\n'
                      f'. "{self.prefix}/share/doit-terminal/shell/doit.bash"\n')
        shell = self.pty([str(self.prefix / "bin" / "bash"), "--noprofile", "--rcfile", str(rc), "-i"])
        shell.expect("❯")
        return shell

    def close(self):
        shutil.rmtree(self.root, ignore_errors=True)


class Terminal:
    """A program on a real pseudo-terminal."""

    def __init__(self, argv, env, cwd):
        self.master, slave = os.openpty()
        self.process = subprocess.Popen(argv, stdin=slave, stdout=slave, stderr=slave, env=env, cwd=cwd,
                                        start_new_session=True, close_fds=True,
                                        # make it the controlling terminal, so /dev/tty works
                                        preexec_fn=lambda: fcntl.ioctl(0, termios.TIOCSCTTY, 0))
        os.close(slave)
        self.seen = ""
        self.mark = 0

    def expect(self, text, timeout=15):
        """Wait for text that hasn't been matched yet; returns everything up to it."""
        end = time.time() + timeout
        while True:
            at = self.seen.find(text, self.mark)
            if at >= 0:
                chunk = self.seen[self.mark:at + len(text)]
                self.mark = at + len(text)
                return chunk
            if time.time() > end:
                raise AssertionError(f"never saw {text!r}. Got:\n{self.seen[self.mark:]}")
            if select.select([self.master], [], [], 0.1)[0]:
                try:
                    self.seen += os.read(self.master, 4096).decode("utf-8", "replace")
                except OSError:
                    if self.process.poll() is not None:
                        end = 0

    def send(self, line):
        os.write(self.master, (line + "\n").encode())

    def close(self):
        if self.process.poll() is None:
            self.process.kill()
        self.process.wait()
        os.close(self.master)
