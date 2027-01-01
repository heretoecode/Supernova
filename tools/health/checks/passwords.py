"""Check 34: saved passwords.

Remember password is honoured (#346), what is saved lies scrambled on the disk with a key of this television's own, and
a login goes when its connection does (#349): not while Undo is still offered, and not while another folder of the same
server is there. The robot does it with the remote, and reads the app's own database after every step.
"""
import time

import connections
import page as pages
import places
import servers
from remote import press

NAME = "The SMB machine"
SEALED = "k1:"


def kept(machine):
    """The logins kept for this machine."""
    return [login for login in connections.logins() if str(servers.SMB) in login[0]]


def judged(logins, wanted, password):
    """What is wrong with what lies on the disk, or "". Pure."""
    if wanted and not logins:
        return "no login is kept"
    if not wanted and logins:
        return f"{len(logins)} login(s) of it are still kept"
    for login in logins:
        if any(password in str(part) for part in login):
            return "the password lies there to be read"
        if not str(login[2]).startswith(SEALED):
            return "the password isn't sealed with this television's key"
    return ""


class Passwords:
    def __init__(self, bench, machine):
        self.bench = bench
        self.machine = machine

    def told(self, where, wanted):
        self.bench.did(where)
        time.sleep(2)
        wrong = judged(kept(self.machine), wanted, servers.network.PASSWORD)
        if wrong:
            self.bench.find("Saved passwords, " + where, wrong, area="files", serious=True, key="passwords|" + where)
        return not wrong

    def on(self, label):
        """The connection's row, and one of its buttons pressed."""
        if connections.row(self.bench, NAME) and connections.button(label):
            return True
        self.bench.find("Files › Connections", f"{label} of {NAME} was never reached", area="finding the way")
        return False

    def forgotten(self):
        """Edit › Remember password off › Save."""
        if not self.on("Edit"):
            return
        if pages.reach("files.form.switch:Remember password", limit=24) is None:
            self.bench.find("The connection form", "Remember password was never reached", area="finding the way")
            press("back", pause=1)
            return
        press("ok", pause=1)
        if pages.reach("files.form.button:Save", limit=12) is None:
            self.bench.find("The connection form", "Save was never reached", area="finding the way")
        press("ok", pause=4)
        self.told("Remember password switched off", False)
        self.bench.restart()
        self.told("Remember password switched off, after a restart", False)

    def asks(self):
        """Without a saved login the connection asks for it, and says so in words."""
        where = "Opening a connection whose password isn't kept"
        self.bench.did(where)
        if not self.on("Open"):
            return
        connections.waits(2)
        said = connections.words()
        if not any(word in said for word in ("Log in", "Password", "sign in", "Sign in")):
            self.bench.find(where, "it doesn't ask for the password: " + said[:300], area="files")
        press("back", pause=1.5)

    def removed(self):
        self.machine.join("smb")
        time.sleep(5)
        self.told("the connection saved again", True)
        if self.on("Remove"):
            self.told("Remove pressed, Undo still offered", True)
            if not places.undo():
                self.bench.find("Files › Connections › Remove", "no Undo is offered", area="files")
            time.sleep(9)
            self.told("Remove undone", True)
        if self.on("Remove"):
            time.sleep(14)
            self.told("Remove, and the notice gone", False)
            self.bench.restart()
            self.told("Remove, after a restart", False)


def run(bench):
    machine = servers.Machine(bench.out / "server")
    servers.make(machine.folder / "A Film On A Share (2001).mkv", 1 << 20, 1)
    machine.permit()
    machine.join("smb")
    time.sleep(6)
    check = Passwords(bench, machine)
    try:
        check.told("a connection with Remember password on", True)
        bench.restart()
        check.told("Remember password on, after a restart", True)
        check.forgotten()
        check.asks()
        check.removed()
        bench.alive("Saved passwords")
    finally:
        machine.close()
