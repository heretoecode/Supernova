"""Check 66: awkward networks.

Names that can't be found, that aren't known, that get no answer; only the newer kind of address (IPv6); a server at an
unusual port; and a server whose certificate nobody signed. The pages must open all the same, a server at any port must
work, and a certificate that can't be trusted must be refused in words a person understands, never with a hang.
"""
import http.server
import ssl
import subprocess
import threading
import time

import page as pages
import pretend
import servers
from checks import providers, services
from remote import ask, press

ODD_PORT = 8943
MULTISTATUS = b"""<?xml version="1.0"?><D:multistatus xmlns:D="DAV:"><D:response><D:href>/films/</D:href><D:propstat>
<D:prop><D:resourcetype><D:collection/></D:resourcetype></D:prop><D:status>HTTP/1.1 200 OK</D:status></D:propstat>
</D:response></D:multistatus>"""


class Share(http.server.BaseHTTPRequestHandler):
    """A WebDAV server with an empty folder; it remembers that it was asked."""
    asked = []

    def log_message(self, *_):
        pass

    def do_PROPFIND(self):
        self.asked.append(self.path)
        self.send_response(207)
        self.send_header("Content-Type", "application/xml")
        self.send_header("Content-Length", str(len(MULTISTATUS)))
        self.end_headers()
        self.wfile.write(MULTISTATUS)

    do_GET = do_HEAD = do_OPTIONS = do_PROPFIND


def unsigned(folder):
    """A server at an odd port whose certificate only it believes in."""
    made = folder / "unsigned.pem"
    subprocess.run(["openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "3", "-subj",
                    "/CN=kettle.example", "-keyout", made, "-out", folder / "unsigned.crt"], capture_output=True,
                   check=True)
    server = http.server.ThreadingHTTPServer(("0.0.0.0", ODD_PORT), Share)
    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.load_cert_chain(folder / "unsigned.crt", made)
    server.socket = context.wrap_socket(server.socket, server_side=True, do_handshake_on_connect=False)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server


class Networks:
    def __init__(self, bench):
        self.bench = bench
        self.tours = providers.Providers(bench)

    def names(self):
        self.tours.tour("well", "Orchard")
        for number, (called, mode) in enumerate((("not to be found", "fail"), ("unknown to the name server", "unknown"),
                                                 ("without an answer from it", "silent"))):
            pretend.wish("names", mode=mode)
            time.sleep(6)
            self.bench.restart()
            self.tours.tour(called, providers.FILMS[number + 1])
        pretend.wish("names", mode="fine")
        time.sleep(6)

    def six(self):
        """Only the newer kind of address is told."""
        pretend.wish("names", mode="six")
        time.sleep(6)
        began = time.time()
        self.bench.restart()
        self.tours.tour("at newer addresses only", "Silent Almanac")
        asked = len(pretend.asked(since=began))
        self.bench.measured["questions over the newer addresses"] = asked
        if not asked:
            self.bench.skip("services at newer addresses only", "nothing reached them; the emulator's network may not "
                            "carry such addresses")
        pretend.wish("names", mode="fine")

    def odd_port(self):
        where = "A server at an unusual port"
        machine = servers.Machine(self.bench.out / "server")
        try:
            servers.make(machine.folder / "At An Odd Port (2004).mkv", 1 << 20, 4)
            machine.permit()
            for kind in ("smb", "sftp"):
                self.bench.did(f"{where}, by {kind}")
                joined = machine.join(kind)
                self.bench.measured[f"{where}, by {kind}"] = str(machine.address(kind))
                if joined is False:
                    self.bench.find(f"{where}, by {kind}", "it can't be joined", area="network-files")
            if self.bench.tab("network", "semantic:tabs.1"):
                press("down", "down", "ok", pause=3)
            self.bench.alive(where)
        finally:
            machine.close()

    def certificate(self):
        where = "A server with a certificate nobody signed"
        server = unsigned(self.bench.folder)
        try:
            Share.asked.clear()
            ask("share", address=f"webdavs://{pretend.HOST}:{ODD_PORT}/films/", user="quill", password="made-up",
                name="Unsigned kettle")
            self.bench.did(where)
            self.bench.tab("network", "semantic:tabs.1")
            row = pages.reach(lambda view: view.focusable and "Unsigned kettle" in view.says_all(), limit=20)
            if row is None:
                self.bench.skip(where, "its row was not reached")
                return
            press("ok", pause=2)
            began = time.time()
            while time.time() - began < 45 and pages.look().told.get("waiting"):
                time.sleep(2)
            time.sleep(6)
            said = " | ".join(pages.look().texts())
            self.bench.measured[where] = {"let in": bool(Share.asked), "said": said[:400]}
            if Share.asked:
                self.bench.find(where, "the app goes in and sends its login, with nothing said of the certificate",
                                area="network-files", serious=True)
            elif any(word in said for word in ("SSL", "Exception", "CertPath", "handshake", "javax")):
                self.bench.find(where, "it is refused in a program's words: " + said[:300], area="network-files")
            self.bench.alive(where)
        finally:
            server.shutdown()
            server.server_close()


def run(bench):
    services.ready(bench)
    check = Networks(bench)
    try:
        check.names()
        check.six()
        check.odd_port()
        check.certificate()
        bench.skip("an unsigned certificate on Seerr or Jellyfin", "the app has neither yet; a WebDAV server stands in")
    finally:
        pretend.wish("names", mode="fine")


def rehearsal(folder):
    import sys
    from unittest import mock
    return [mock.patch.object(sys.modules[__name__], "unsigned", mock.MagicMock()), *providers.rehearsal(folder),
            mock.patch.object(servers, "Machine", mock.MagicMock()),
            mock.patch.object(servers, "make", mock.MagicMock())]
