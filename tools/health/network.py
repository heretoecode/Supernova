#!/usr/bin/env python3
"""The audit's bad network (0.161.1, check 16): shares on this machine, reached through a line that can be made poor.

The emulator sees this machine as 10.0.2.2. A share answers on its own port; a Line stands in front of it, passes
everything on, and can be slowed, cut, left hanging or taken away altogether while a film plays.
"""
import select
import socket
import subprocess
import threading
import time
from pathlib import Path

HOST = "10.0.2.2"
USER, PASSWORD = "lantern", "Kettle and Quill 7"


class Line:
    """A TCP line: `speed` in bytes a second (0 for as fast as it goes), or one of the states below."""

    UP, HANGING, GONE = "up", "hanging", "gone"

    def __init__(self, port, to):
        self.port = port
        self.to = to
        self.state = self.UP
        self.speed = 0
        self.passed = 0
        self.taken = 0
        self.pairs = []
        self.lock = threading.Lock()
        self.door = None
        self.open()

    def open(self):
        self.door = socket.socket()
        self.door.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        self.door.bind(("0.0.0.0", self.port))
        self.door.listen(64)
        threading.Thread(target=self.greet, args=(self.door,), daemon=True).start()

    def greet(self, door):
        while True:
            try:
                near, _ = door.accept()
            except OSError:
                return
            self.taken += 1
            if self.state == self.GONE:
                near.close()
                continue
            try:
                far = socket.create_connection(("127.0.0.1", self.to), timeout=10)
            except OSError:
                near.close()
                continue
            with self.lock:
                self.pairs.append((near, far))
            threading.Thread(target=self.carry, args=(near, far), daemon=True).start()

    def carry(self, near, far):
        """Both ways in one thread; what a slow line has not let through yet stays with the sender."""
        try:
            while True:
                if self.state == self.HANGING:
                    time.sleep(0.2)
                    continue
                ready, _, _ = select.select([near, far], [], [], 0.5)
                for end in ready:
                    piece = 16384 if not self.speed else max(512, min(16384, self.speed // 10))
                    data = end.recv(piece)
                    if not data:
                        return
                    (far if end is near else near).sendall(data)
                    self.passed += len(data)
                    if self.speed:
                        time.sleep(len(data) / self.speed)
        except OSError:
            pass
        finally:
            near.close()
            far.close()
            with self.lock:
                if (near, far) in self.pairs:
                    self.pairs.remove((near, far))

    def drop(self):
        """Every connection cut at once; new ones are welcome."""
        with self.lock:
            pairs = list(self.pairs)
        for ends in pairs:
            for end in ends:
                try:
                    end.shutdown(socket.SHUT_RDWR)
                except OSError:
                    pass

    def go(self):
        """The server is switched off: nothing answers on its port."""
        self.state = self.GONE
        self.door.shutdown(socket.SHUT_RDWR)
        self.door.close()
        self.drop()

    def back(self):
        self.state = self.UP
        self.open()


def run(command, **more):
    subprocess.run(command, shell=True, check=True, **more)


def shares(folder):
    """The folder as a Windows share (port 445) and over SFTP (port 22), with one made-up login."""
    folder = Path(folder).resolve()
    run("sudo apt-get install -y -q samba smbclient openssh-server > /dev/null")
    run(f"id {USER} > /dev/null 2>&1 || sudo useradd -m {USER}")
    run(f"echo '{USER}:{PASSWORD}' | sudo chpasswd")
    run(f"printf '%s\\n%s\\n' '{PASSWORD}' '{PASSWORD}' | sudo smbpasswd -s -a {USER} > /dev/null")
    settings = f"""[global]
server role = standalone server
map to guest = never
[films]
path = {folder}
valid users = {USER}
force user = {USER}
read only = no
"""
    run("sudo tee /etc/samba/smb.conf > /dev/null", input=settings.encode())
    run("sudo tee /etc/ssh/sshd_config.d/00-health.conf > /dev/null",
        input=b"PasswordAuthentication yes\nKbdInteractiveAuthentication yes\n")
    run(f"chmod -R a+rwX '{folder}'")
    for above in folder.parents:
        subprocess.run(["sudo", "chmod", "a+x", str(above)], check=False)
    run("sudo systemctl restart smbd ssh || sudo service smbd restart")
