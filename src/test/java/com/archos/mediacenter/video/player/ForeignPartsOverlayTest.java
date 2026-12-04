package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Subtitles › Also translate other languages (Experimental; owner decided 3 Dec 2026): a foreign-parts file beside the
 * video is found, read and timed, so its lines show together with the chosen subtitle.
 */
public class ForeignPartsOverlayTest
{
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsTheFileAndShowsTheLineOnScreenAtThatMoment()
    {
        List<ForeignPartsOverlay.Cue> cues = ForeignPartsOverlay.parseSrt(
            "\uFEFF1\r\n00:00:01,000 --> 00:00:02,500\r\n<i>Where is the station?</i>\r\n\r\n"
            + "2\n00:01:00.5 --> 00:01:03,000\nTwo lines\nof Elvish\n");
        assertEquals(2, cues.size());
        assertEquals(1000, cues.get(0).start);
        assertEquals(60500, cues.get(1).start);
        assertEquals("Where is the station?", ForeignPartsOverlay.at(cues, 1500));
        assertEquals("", ForeignPartsOverlay.at(cues, 3000));
        assertEquals("Two lines\nof Elvish", ForeignPartsOverlay.at(cues, 61000));
    }

    @Test
    public void findsOnlyAForcedOrForeignFileBesideTheVideo() throws Exception
    {
        File video = folder.newFile("Fixture Film (2026).mkv");
        folder.newFile("Fixture Film (2026).en.srt");
        assertNull("a full subtitle is not foreign parts", ForeignPartsOverlay.find(video));
        File forced = folder.newFile("Fixture Film (2026).en.forced.srt");
        Files.write(forced.toPath(), "1\n00:00:01,000 --> 00:00:02,000\nHello\n".getBytes("UTF-8"));
        assertEquals(forced, ForeignPartsOverlay.find(video));
        assertTrue(ForeignPartsOverlay.foreignParts(".en.foreign.srt"));
        assertFalse(ForeignPartsOverlay.foreignParts(".en.sdh.srt"));
    }
}
