package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.filecorelibrary.TransportOperationTrace;
import com.archos.filecorelibrary.TransportReadObserver;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 0.160.4: the report's new parts, with made-up plays, connections, drives and closes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class Report0160_4Test
{
    private static final long NOON = 1_766_404_800_000L;

    @After
    public void nobodyListens()
    {
        TransportOperationTrace.installPlaces(null);
        TransportOperationTrace.installDrives(null);
        TransportOperationTrace.installFactory(null);
    }

    private static JSONObject record(String event, Object... fields)
    {
        try
        {
            JSONObject record = new JSONObject().put("event", event).put("utc_ms", NOON);
            for (int i = 0; i < fields.length; i += 2)
                record.put((String) fields[i], fields[i + 1]);
            return record;
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    private static List<JSONObject> smoothPlay()
    {
        return Arrays.asList(
            record("playback_begin", "session", "a", "source", "webdav", "place", "WebDAV 1"),
            record("playback_decoder", "session", "a", "implementation", "hardware_api", "video_format", "HEVC"),
            record("refresh_rate_switch", "session", "a", "video_fps", 23.976, "route", "display_mode",
                   "refresh_hz_before", 59.94),
            record("refresh_rate_switch_result", "session", "a", "outcome", "switched", "refresh_hz", 23.976),
            record("audio_output", "session", "a", "format", "E-AC-3", "channels", "5.1"),
            record("audio_output", "session", "a", "output", "passthrough"),
            record("playback_frame_metrics", "session", "a", "native_available", true, "accepted_output_frames", 86_000,
                   "late_dropped_frames", 2, "early_dropped_frames", 1, "scheduled_audio_video_phase_ms", -12,
                   "initialized_decoder", "made.up.hevc.decoder"),
            record("playback_end", "session", "a", "utc_ms", NOON + 60 * 60_000));
    }

    @Test
    public void aSmoothPlayIsOneLineWithNothingToMend()
    {
        String text = DiagnosticPlays.all(smoothPlay());
        assertTrue(text, text.contains("WebDAV 1 · 60 min: HEVC, hardware (made.up.hevc.decoder)"));
        assertTrue(text, text.contains("23.976 Hz film, TV switched to 23.976 Hz"));
        assertTrue(text, text.contains("E-AC-3 passed straight through"));
        assertTrue(text, text.contains("sound and picture within 12 ms · no rebuffering · 3 frames dropped of 86000"));
        assertFalse(text, text.contains("FINDING"));
        assertEquals("a heading, the play and the gap", 3, text.split("\n", -1).length - 1);
    }

    @Test
    public void aPlayThatStrugglesSaysWhy()
    {
        String text = DiagnosticPlays.all(Arrays.asList(
            record("playback_begin", "session", "b", "source", "smb", "place", "SMB 2"),
            record("playback_decoder", "session", "b", "implementation", "software", "video_format", "AV1"),
            record("refresh_rate_switch", "session", "b", "video_fps", 25, "route", "display_mode"),
            record("refresh_rate_switch_result", "session", "b", "outcome", "failed", "refresh_hz", 60),
            record("audio_output", "session", "b", "output", "dolby_digital"),
            record("playback_frame_metrics", "session", "b", "native_available", true, "accepted_output_frames", 1000,
                   "late_dropped_frames", 40, "scheduled_audio_video_phase_ms", 140),
            record("playback_buffering_end", "session", "b", "duration_ms", 7_000),
            record("subtitle_failed", "session", "b", "track", 1)));
        assertTrue(text, text.contains("TV stayed at 60 Hz"));
        assertTrue(text, text.contains("converted to Dolby Digital"));
        assertTrue(text, text.contains("rebuffered 1×, 7 s in all"));
        assertTrue(text, text.contains("subtitles failed 1×"));
        assertTrue(text, text.contains("FINDING: decoded in software, the TV did not switch, sound and picture apart, "
                                       + "rebuffering, more than 1 frame in 1,000 dropped, subtitles that would not "
                                       + "load"));
    }

    /** #285: "decoder not reported (it never started?)" said nothing. */
    @Test
    public void aPlayThatNeverStartedSaysWhy()
    {
        String text = DiagnosticPlays.all(Arrays.asList(
            record("playback_begin", "session", "a", "source", "sftp", "place", "SFTP 1"),
            record("playback_exit_requested", "session", "a", "reason", "user_back", "utc_ms", NOON + 4_000),
            record("playback_end", "session", "a", "reason", "service_destroyed", "utc_ms", NOON + 4_200),
            record("playback_begin", "session", "b", "source", "smb", "place", "SMB 1"),
            record("player_error", "session", "b", "reason", "file not found", "utc_ms", NOON + 9_000),
            record("playback_end", "session", "b", "reason", "player_error", "utc_ms", NOON + 9_000),
            record("playback_begin", "session", "c", "source", "smb", "place", "SMB 1"),
            record("playback_begin", "session", "d", "source", "smb", "place", "SMB 1")));
        assertTrue(text, text.contains("SFTP 1 · never started: you pressed Back after 4 s, before the first picture"));
        assertTrue(text, text.contains("never started: it failed after 9 s (file not found) · FINDING"));
        assertTrue(text, text.contains("never started: another video was started instead"));
        assertTrue(text, text.contains("never started: the app was closed, or the report was saved, while"));
        assertFalse(text, text.contains("not reported"));
    }

    private static JSONObject stream(String id, String place, long bytes, long seconds, String end, String failure)
    {
        return record("transport_read", "stream_id", id, "place", place, "source", "SMBJ", "boundary", end, "bytes",
                      bytes, "read_ns", seconds * 1_000_000_000L, "open_ns", 40_000_000L, "explicit_retries", 1,
                      "failure", failure);
    }

    @Test
    public void eachConnectionHasItsOwnSpeedAndErrors()
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(stream("1", "SMB 1", 0, 0, "OPENED", "none"));
        window.add(stream("1", "SMB 1", 800L << 20, 10, "CLOSED", "none"));
        window.add(stream("2", "SMB 2", 50L << 20, 10, "FAILED", "SocketException(Connection reset)"));
        String text = DiagnosticPlaces.connections(window);
        assertTrue(text, text.contains("SMB 1: 1 file opened, 80.0 MB/s over 800 MB, answers in 40 ms (slowest 40 ms), "
                                       + "1 reconnect, 0 errors\n"));
        assertTrue(text, text.contains("SMB 2: 1 file opened, 5.0 MB/s over 50 MB"));
        assertTrue(text, text.contains("1 error · SocketException(Connection reset) ×1 · FINDING: slower than"));
        assertEquals("Drives: none read in this report\n\n",
                     DiagnosticPlaces.drives(window, Collections.emptyMap()));
    }

    @Test
    public void aFailingDriveIsAFinding()
    {
        List<JSONObject> window = Arrays.asList(
            record("drive_minute", "place", "Drive 1", "files", 200, "bytes", 400L << 20, "read_ns", 4_000_000_000L,
                   "open_ns", 2_000_000_000L, "slowest_open_ns", 900_000_000L),
            record("drive_read_fault", "place", "Drive 2", "failure", "IOException(message withheld) < "
                                                                          + "ErrnoException(EIO)"));
        String text = DiagnosticPlaces.drives(window, Map.of("Drive 1", "mounted", "Drive 3", "mounted_ro"));
        assertTrue(text, text.contains("Drive 1: 200 files opened, 100.0 MB/s over 400 MB, answers in 10 ms (slowest "
                                       + "900 ms), 0 reconnects, 0 errors · Android can read and write it\n"));
        assertTrue(text, text.contains("ErrnoException(EIO) ×1 · FINDING: read errors on a drive · not plugged in now"));
        assertTrue(text, text.contains("Drive 3: nothing read · Android has it as read only · FINDING"));
    }

    @Test
    public void readsFromADriveAreAddedUpAndOnlyListenedTo() throws Exception
    {
        List<Object[]> written = new ArrayList<>();
        DriveReads drives = new DriveReads((event, fields) -> written.add(fields));
        long[] now = {0};
        TransportOperationTrace.installDrives(uri -> read -> drives.heard("Drive 1", read, now[0]));
        for (int file = 0; file < 3; file++)
        {
            try (TransportOperationTrace read = TransportOperationTrace.drive(Uri.parse("/storage/AAAA-1111/a.nfo"));
                 InputStream in = read.observe(new ByteArrayInputStream(new byte[1000])))
            {
                while (in.read(new byte[400], 0, 400) > 0)
                    now[0] += 1;
            }
            catch (IOException unexpected)
            {
                throw new AssertionError(unexpected);
            }
        }
        assertTrue("nothing written yet", written.isEmpty());
        now[0] = DriveReads.MINUTE_MS + 1;
        drives.write(now[0]);
        assertEquals(1, written.size());
        List<Object> minute = Arrays.asList(written.get(0));
        assertEquals(3L, minute.get(minute.indexOf("files") + 1));
        assertEquals(3000L, minute.get(minute.indexOf("bytes") + 1));
    }

    @Test
    public void aFileThatIsNotThereIsNoFault()
    {
        List<TransportOperationTrace.Boundary> heard = new ArrayList<>();
        TransportOperationTrace.installDrives(uri -> read -> heard.add(read.boundary()));
        try (TransportOperationTrace read = TransportOperationTrace.drive(Uri.parse("/storage/AAAA-1111/no.nfo")))
        {
            read.missing();
        }
        assertEquals(Collections.singletonList(TransportOperationTrace.Boundary.REQUESTED), heard);
    }

    @Test
    public void aPlaceKeepsItsNumberAndNeverShowsItsAddress()
    {
        PlaceNumbers numbers = new PlaceNumbers(RuntimeEnvironment.getApplication());
        String first = numbers.name(Uri.parse("smb://made-up-nas/films/a.mkv"));
        assertEquals("SMB 1", first);
        assertEquals("SMB 2", numbers.name(Uri.parse("smb://made-up-other/films/a.mkv")));
        assertEquals("WebDAV 1", numbers.name(Uri.parse("webdavs://made-up.example/a.mkv")));
        assertEquals("Drive 1", numbers.name(Uri.parse("file:///storage/AAAA-1111/Films/a.mkv")));
        assertEquals("Internal storage", numbers.name(Uri.parse("/storage/emulated/0/Movies/a.mkv")));
        assertEquals("", numbers.name(Uri.parse("content://media/external/video/1")));
        PlaceNumbers afterARestart = new PlaceNumbers(RuntimeEnvironment.getApplication());
        assertEquals("SMB 2", afterARestart.name(Uri.parse("smbj://made-up-other/films/b.mkv")));
        Map<String, ?> kept = RuntimeEnvironment.getApplication()
                                  .getSharedPreferences("diagnostic_places", 0).getAll();
        assertFalse(kept.toString(), kept.toString().contains("made-up"));
    }

    @Test
    public void theStreamCarriesItsPlace()
    {
        List<String> places = new ArrayList<>();
        TransportOperationTrace.installPlaces(uri -> "SMB 1");
        TransportOperationTrace.installFactory(protocol -> event -> places.add(event.place()));
        try (TransportOperationTrace open = TransportOperationTrace.begin(TransportReadObserver.Protocol.SMBJ,
                                                                          Uri.parse("smb://made-up-nas/a.mkv")))
        {
            open.failed(new IOException("Broken pipe"));
        }
        assertEquals(Arrays.asList("SMB 1", "SMB 1"), places);
    }

    @Test
    public void everyCloseIsListedWithItsPageAndMemory()
    {
        String text = DiagnosticCloses.all(Arrays.asList(
            record("android_process_exit_low_memory", "reason", 3, "importance", 400, "pss_kb", 600 * 1024,
                   "exit_utc_ms", NOON - 3_600_000, "last_page", ""),
            record("previous_session_unclean_exit", "reason", 6, "importance", 100, "pss_kb", 700 * 1024, "exit_utc_ms",
                   NOON, "last_page", "movies, playing", "last_memory_kb", 690 * 1024),
            record("android_process_exit_user_stop", "reason", 10, "exit_utc_ms", NOON - 7_200_000)));
        String[] lines = text.split("\n");
        assertTrue(lines[0], lines[0].endsWith("newest first): 3"));
        assertTrue(lines[1], lines[1].contains("Stopped answering, so Android closed it, holding 700 MB · on movies, "
                                               + "playing · 690 MB when last weighed · FINDING"));
        assertTrue(lines[2], lines[2].contains("Ended by Android to free memory while in the background, holding 600 MB"
                                               + " · page not known"));
        assertFalse("Android's housekeeping is no fault", lines[2].contains("FINDING"));
        assertFalse(lines[3], lines[3].contains("FINDING"));
    }

    private static List<JSONObject> week(long coldMs, long homeMs, int freezes, int peakMb, String failure)
    {
        List<JSONObject> window = new ArrayList<>();
        window.add(record("startup_ready", "start", "cold", "first_frame_ms", coldMs));
        for (int i = 0; i < 3; i++)
            window.add(record("page_switch", "to", "home", "drawn_ms", homeMs));
        for (int i = 0; i < freezes; i++)
            window.add(record("main_thread_freeze", "waited_ms", 1500));
        for (int i = 0; i < 600; i++)
            window.add(record("performance_trend", "foreground", 1, "pss_kb", peakMb * 1024));
        window.add(record("artwork_failed", "severity", "ERROR", "reason", failure));
        return window;
    }

    @Test
    public void theNextReportOpensWithWhatChanged()
    {
        JSONObject before = DiagnosticSinceLast.digest(week(3000, 200, 4, 500, "no answer"), "0.160.3", NOON);
        JSONObject now = DiagnosticSinceLast.digest(week(2000, 400, 0, 505, "server said no"), "0.160.4", NOON);
        String text = DiagnosticSinceLast.compare(before, now);
        assertTrue(text, text.startsWith("Since last time (0.160.3, "));
        assertTrue(text, text.contains("10 h of use then, 10 h now)"));
        assertTrue(text, text.contains("Better: Cold start 2000 ms (was 3000)"));
        assertTrue(text, text.contains("Worse: home opens in 400 ms (was 200)"));
        assertTrue(text, text.contains("Better: Freezes 0, 0.0 per ten hours of use (was 4, 4.0)"));
        assertFalse("5 MB is noise: " + text, text.contains("Memory peak"));
        assertTrue(text, text.contains("New: Artwork failed: server said no"));
        assertTrue(DiagnosticSinceLast.compare(null, now).contains("first report that keeps a summary"));
        assertTrue(DiagnosticSinceLast.compare(now, now).contains("Nothing changed enough to mention"));
        assertNotEquals(before.toString(), now.toString());
    }
}
