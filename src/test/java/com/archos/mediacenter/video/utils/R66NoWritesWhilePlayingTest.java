package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Test;

/**
 * R66 (15 Dec report: 20 settings written during two plays, after R47's fix). R47's test passed because it checked
 * only the periodic checkpoints while pause still wrote. These tests drive the hold every writer uses, and check
 * in the source that each writer the report named goes through it.
 */
public class R66NoWritesWhilePlayingTest
{
    @After
    public void tearDown()
    {
        PlaybackWriteHold.end();
    }

    @Test
    public void aPlayWithPausesWritesNothingUntilItEnds()
    {
        List<String> written = new ArrayList<>();
        PlaybackWriteHold.begin();
        for (int pause = 0; pause < 10; pause++)
        {
            PlaybackWriteHold.write("user_paused_video", () -> written.add("paused"));
            PlaybackWriteHold.write("last_time_video_played_utc", () -> written.add("last"));
        }
        PlaybackWriteHold.write("reopen_left_ms", () -> written.add("left"));
        assertTrue("nothing written while playing", written.isEmpty());
        assertEquals("three settings held, each once", 3, PlaybackWriteHold.held());
        PlaybackWriteHold.end();
        assertEquals("written once each, in order, when playback ends", List.of("paused", "last", "left"), written);
        assertFalse(PlaybackWriteHold.playing());
    }

    @Test
    public void withNoPlaybackWritesHappenAtOnce()
    {
        List<String> written = new ArrayList<>();
        PlaybackWriteHold.write("reopen_tab", () -> written.add("tab"));
        assertEquals(List.of("tab"), written);
    }

    @Test
    public void everyWriterTheReportNamedGoesThroughTheHold() throws Exception
    {
        String service = read("src/main/java/com/archos/mediacenter/video/player/PlayerService.java");
        String activity = read("src/main/java/com/archos/mediacenter/video/player/PlayerActivity.java");
        String reopen = read("src/main/java/com/archos/mediacenter/video/leanback/ReopenMemory.java");
        String app = read("src/main/java/com/archos/mediacenter/video/CustomApplication.java");
        assertTrue("last played held",
                   service.contains("PlaybackWriteHold.write(PREFERENCE_LAST_TIME_VIDEO_PLAYED_UTC"));
        assertTrue("journey held", service.contains("PlaybackWriteHold.write(\"journey:\""));
        assertTrue("viewed ranges held", service.contains("PlaybackWriteHold.write(\"viewed:\""));
        assertTrue("begin and end", service.contains("PlaybackWriteHold.begin()")
                                        && service.contains("PlaybackWriteHold.end()"));
        assertFalse("pause writes no setting directly",
                    activity.contains("PREFERENCE_USER_PAUSED_URI, mUri != null ? mUri.toString() : null)"));
        assertTrue("paused flag held",
                   activity.contains("PlaybackWriteHold.write(PlayerService.PREFERENCE_USER_PAUSED_VIDEO"));
        assertFalse("reopen writes held", reopen.contains("edit().putLong(LEFT, nowMs).apply();\n    }"));
        assertTrue("no automatic scan while playing",
                   app.contains("!com.archos.mediacenter.video.utils.PlaybackWriteHold.playing()"));
    }

    private static String read(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
