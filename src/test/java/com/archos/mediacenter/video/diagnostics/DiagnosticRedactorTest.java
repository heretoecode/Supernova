package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.leanback.WorkDone;

import org.junit.Test;

/** Full-detail inputs must remain cheap to sanitise, including hostile long keys and values. */
public class DiagnosticRedactorTest
{
    @Test(timeout = 3000) public void longUnbrokenDiagnosticTextIsPreservedWithoutBacktracking()
    {
        String text = "x".repeat(80 * 1024);
        assertEquals(text, DiagnosticRedactor.clean(text));
        String repeatedKeys = "token".repeat(16 * 1024);
        assertEquals(repeatedKeys, DiagnosticRedactor.clean(repeatedKeys));
    }

    @Test(timeout = 3000) public void longQuotedSecretsAndQualifiedKeysAreRedactedWithoutRecursion()
    {
        String key = "x".repeat(80 * 1024) + ".password";
        String clean = DiagnosticRedactor.clean(key + "=\""
                                                + "CANARY".repeat(16 * 1024) + "\" remaining=42");
        assertEquals(key + "=\"[redacted]\" remaining=42", clean);
        assertFalse(clean.contains("CANARY"));
    }

    @Test public void escapedQuotesAndNestedSecretAssignmentsDoNotLeakValues()
    {
        String clean = DiagnosticRedactor.clean("{\"settings\":{\"api_key\":\"first\\\"SECOND_CANARY\","
                                                + "\"count\":2},\"message\":\"failed password=THIRD_CANARY\"}");
        assertFalse(clean.contains("first"));
        assertFalse(clean.contains("SECOND_CANARY"));
        assertFalse(clean.contains("THIRD_CANARY"));
        assertTrue(clean.contains("\"count\":2"));
        assertTrue(clean.contains("failed"));
    }

    @Test public void bearerHeadersAndUnterminatedQuotedSecretsRemainPrivate()
    {
        String clean = DiagnosticRedactor.clean("Authorization: Bearer HEADER_CANARY\npassword='UNCLOSED_CANARY");
        assertFalse(clean.contains("HEADER_CANARY"));
        assertFalse(clean.contains("UNCLOSED_CANARY"));
        assertTrue(clean.contains("[redacted]"));
    }

    @Test public void locationsAreRemovedEvenAfterNumericPrefixes()
    {
        String clean = DiagnosticRedactor.clean("failed 42https://user:AUTH_CANARY@host/FILE_CANARY"
                                                + "?token=QUERY_CANARY /storage/PATH_CANARY");
        for (String canary : new String[] {"AUTH_CANARY", "FILE_CANARY", "QUERY_CANARY", "PATH_CANARY"})
            assertFalse(clean.contains(canary));
        assertTrue(clean.contains("failed"));
    }

    private static void says(String expected, String raw)
    {
        String clean = DiagnosticRedactor.clean(raw);
        assertEquals(expected, clean);
        assertEquals("cleaned twice", expected, DiagnosticRedactor.clean(clean));
    }

    /** R338: a name with a space in it was only taken out up to the space. */
    @Test public void aFilesWholeNameGoesAndTheReasonStays()
    {
        says("[path]: open failed: ENOENT (No such file or directory)",
             "/storage/emulated/0/My Film (2020)/My Film.mkv: open failed: ENOENT (No such file or directory)");
        says("java.io.FileNotFoundException: [path]: open failed: EACCES (Permission denied)\n\tat android.system.Os.open",
             "java.io.FileNotFoundException: /storage/ABCD-1234/Film: Subtitle (2024)/Film: Subtitle.mkv: open failed: "
             + "EACCES (Permission denied)\n\tat android.system.Os.open");
        says("[path]: open failed: EACCES", "/storage/ABCD-1234/Film: Subtitle (2024): open failed: EACCES");
        says("[path]", "/storage/ABCD-1234/Somebody's Eleven");
        says("can't read [path] now", "can't read /storage/ABCD-1234/Somebody's Eleven.mkv now");
        says("[path]: open failed", "/storage/A/Film.2019.1080p.BluRay.DTS.x264-GRP.mkv: open failed");
        says("rename [path] to [path] failed", "rename /storage/a b/c.mkv to /storage/d e/f.mkv failed");
        says("Cannot list [path] because it is busy", "Cannot list /storage/Films because it is busy");
        says("[location] not found", "smb://nas/Films/My Film.mkv not found");
        says("[location]: STATUS_OBJECT_NAME_NOT_FOUND", "smb://nas/Films/My Film.mkv: STATUS_OBJECT_NAME_NOT_FOUND");
        says("Create failed for [path]", "Create failed for \\\\nas\\Films\\My Film.mkv");
        says("copied [location] to [path] in 4 s", "copied smb://nas/films to /storage/ABCD-1234/My Film.mkv in 4 s");
        says("moved [path] to [location]", "moved /storage/ABCD-1234/Films to smb://nas/films");
    }

    /** R338: a path in quotes or brackets, after an equals sign or in a setting's list stayed whole. */
    @Test public void aPathInQuotesOrBracketsGoesToo()
    {
        says("Cannot open database '[path]'", "Cannot open database '/data/user/0/app/databases/media.db'");
        says("file=[path] size=12", "file=/storage/emulated/0/a.mkv size=12");
        says("Failed to copy ([path]) after 3 tries", "Failed to copy (/storage/emulated/0/My Film (2020)) after 3 tries");
        says("{\"folders\":[\"[path]\",\"[location]\"],\"n\":2}",
             "{\"folders\":[\"\\/storage\\/emulated\\/0\\/My Films\",\"smb:\\/\\/nas\\/TV Shows\\/\"],\"n\":2}");
        says("{\"url\":\"[location]\",\"count\":2}", "{\"url\":\"https://host/x y\",\"count\":2}");
    }

    /** R338: the names and numbers of the owner's own servers; which online service failed still shows. */
    @Test public void yourOwnServersAreNotNamed()
    {
        says("Unable to resolve host \"[server]\": No address", "Unable to resolve host \"nas.local\": No address");
        says("Unable to resolve host \"api.themoviedb.org\": No address",
             "Unable to resolve host \"api.themoviedb.org\": No address");
        says("failed to connect to [address] (port 445) from [address] (port 40112) after 5000ms: isConnected failed",
             "failed to connect to nas.local/192.0.2.4 (port 445) from /192.0.2.7 (port 40112) after 5000ms: isConnected"
             + " failed");
        says("Failed to connect to api.trakt.tv/[address]:443", "Failed to connect to api.trakt.tv/192.0.2.4:443");
        says("Failed to connect to [server]:445", "Failed to connect to nas:445");
        says("host key for `[server]` on port 22", "host key for `my-server.example` on port 22");
        says("[address]", "192.0.2.4");
    }

    /** #351: the other ways a failure says a server's name, and numbers of the newer kind. */
    @Test public void aServerIsNotNamedHoweverTheFailureSaysIt()
    {
        says("java.net.UnknownHostException: [server]", "java.net.UnknownHostException: nas.example.net");
        says("JSchException: java.net.UnknownHostException: [server]\n\tat a.B.c(B.java:1)",
             "JSchException: java.net.UnknownHostException: nas\n\tat a.B.c(B.java:1)");
        says("java.net.UnknownHostException: Unable to resolve host \"[server]\": No address",
             "java.net.UnknownHostException: Unable to resolve host \"nas\": No address");
        says("java.net.UnknownHostException: api.trakt.tv", "java.net.UnknownHostException: api.trakt.tv");
        says("CLEARTEXT communication to [server] not permitted by network security policy",
             "CLEARTEXT communication to nas.example.net not permitted by network security policy");
        says("UnknownHostKey: [server]. ED25519 key fingerprint is SHA256",
             "UnknownHostKey: nas.example.net. ED25519 key fingerprint is SHA256");
        says("HostKey has been changed: [server]", "HostKey has been changed: nas");
        String certificate = DiagnosticRedactor.clean("Hostname nas.example.net not verified:\n    certificate: "
            + "sha256\n    DN: CN=nas.example.net\n    subjectAltNames: [nas.example.net, films.example.net]");
        assertFalse(certificate, certificate.contains("example.net"));
        assertTrue(certificate, certificate.contains("not verified"));
        for (String number : new String[] {"nas/2001:db8::5", "/2001:db8::5", "nas/2001:db8:1:2:3:4:5:6", "/fe80::1%wlan0"})
        {
            says("failed to connect to [address] (port 445) from [address] (port 40000) after 5000ms",
                 "failed to connect to " + number + " (port 445) from " + number + " (port 40000) after 5000ms");
        }
        says("12:30:45 took 00:01:02", "12:30:45 took 00:01:02");
    }

    @Test public void whatOnlyLooksLikeAPathStays()
    {
        for (String words : new String[] {"video/avc 1920/1080 5 / 10 and/or 24/7", "12:30 / 14:00", "a // comment",
                                          "Shield 9.1.1.33.2.0.157", "0.160.6 (1618)", "connect to the server",
                                          "ProcessRecord{abc 123:app.supernova.player/u0a77} (pid=1)", "yes \"no\" / x"})
            says(words, words);
    }

    /** 0.162.1: the address's own word had already gone with the path before it, and the clean-up failed. */
    @Test public void anAddressStraightAfterAPathGoesToo()
    {
        for (String words : new String[] {"/storage/Harbour-Lights.mkv://nas/films/b", "x /data/x.srt://nas/b", "/storage/a.srt:///storage/films/nas"})
        {
            String clean = DiagnosticRedactor.clean(words);
            assertFalse(clean, clean.contains("nas") || clean.contains("films"));
        }
    }

    /**
     * Longer than any crash's text, all of it paths: read again from every path, it took 20 seconds (0.162.1). Measured
     * against the same words in sixty shorter lines, so a slow machine is no fault and a time that grows with the
     * square of the length still is.
     */
    @Test public void aLongLineOfPathsIsReadOnce()
    {
        readOnce("/a.mkv ", "mkv");
        readOnce("/storage/a ", "storage");
        readOnce("/storage/a.b ", "storage");
        readOnce("'/a ", "/a");
        readOnce("(/storage/a ", "storage");
    }

    private static void readOnce(String path, String gone)
    {
        String piece = path.repeat(2_000);
        String whole = path.repeat(120_000);
        double least = Double.MAX_VALUE;
        // In time worked, and the best of three: a shared build machine can be held up in the middle of either.
        for (int attempt = 0; attempt < 3 && least >= 3; attempt++)
        {
            long start = WorkDone.nanos();
            for (int i = 0; i < 60; i++)
            {
                assertFalse(DiagnosticRedactor.clean(piece).contains(gone));
            }
            long pieces = WorkDone.nanos() - start;
            start = WorkDone.nanos();
            assertFalse(DiagnosticRedactor.clean(whole).contains(gone));
            least = Math.min(least, (double) (WorkDone.nanos() - start) / pieces);
        }
        assertTrue("One long line of " + path + "took " + least + " times as long as sixty short ones", least < 3);
    }
}
