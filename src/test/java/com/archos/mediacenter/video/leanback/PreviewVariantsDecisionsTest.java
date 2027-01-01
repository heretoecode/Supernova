package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** #388 (R459): which of several copies plays, each choice on both sides of where it changes. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewVariantsDecisionsTest
{
    private static Movie film(long id, int width, int height, int minutes, long size)
    {
        return film(id, width, height, minutes, size, 0);
    }

    private static Movie film(long id, int width, int height, int minutes, long size, long playedAt)
    {
        return new Movie(id, "smb://nas.example/films/" + id + ".mkv", "The Salt Road", 1, "", 2026, 7f, "", null,
                         minutes * 60_000, 0, 0, 0, false, false, false, false, 42, playedAt, width, height, "", "", null,
                         null, 0, 1, size, 0);
    }

    private static Entry episode(long id, int season, int number, String folder)
    {
        Episode episode = new Episode(id, id, season, number, "Part " + number, 0, 7f, "", "", "Quiet Shore",
                                      "smb://nas.example/" + folder + "/" + id + ".mkv", null, null, 2_400_000, 0, 0,
                                      0, false, false, false, false, 0, 0, 1920, 1080, "", "", null, null, 0, 1,
                                      1_000_000_000L);
        return new Entry(episode, 0, 40, "");
    }

    private static void plays(Video best, Video other)
    {
        assertSame(best, Collections.min(List.of(other, best), PreviewVariants.BEST_FIRST));
        assertSame(best, Collections.min(List.of(best, other), PreviewVariants.BEST_FIRST));
    }

    @Test
    public void theSharperCopyPlaysHoweverItIsCut()
    {
        plays(film(2, 3840, 1600, 120, 9_000), film(1, 1920, 1080, 120, 9_000));
        plays(film(2, 1728, 720, 120, 9_000), film(1, 1727, 1039, 120, 9_000));
        plays(film(2, 1440, 1040, 120, 9_000), film(1, 1440, 1039, 120, 9_000));
        plays(film(2, 1200, 500, 120, 9_000), film(1, 1199, 719, 120, 9_000));
        plays(film(2, 640, 360, 120, 9_000), film(1, 0, 0, 120, 9_000));
        plays(film(2, 3840, 1600, 120, 9_000), film(1, 3000, 2159, 120, 9_000));
    }

    @Test
    public void ofTwoAsSharpTheFullerFileThenTheFirst()
    {
        plays(film(2, 1920, 1080, 120, 20_000_000_000L), film(1, 1920, 1080, 120, 8_000_000_000L));
        plays(film(2, 1920, 1080, 60, 8_000_000_000L), film(1, 1920, 1080, 120, 8_000_000_000L));
        plays(film(1, 1920, 1080, 120, 8_000_000_000L), film(2, 1920, 1080, 120, 8_000_000_000L));
    }

    @Test
    public void highDynamicRangeBeatsPlainButNotAStepInSharpness()
    {
        Movie plain = film(1, 1920, 1080, 120, 9_000);
        Movie hdr = film(2, 1920, 1080, 120, 9_000);
        hdr.setPreviewDynamicRange("HDR (PQ)");
        plays(hdr, plain);
        plays(film(3, 3840, 2160, 120, 9_000), hdr);
    }

    @Test
    public void aFilesBadgeSaysItsSize()
    {
        assertEquals("4K", PreviewVariants.fileBadge(null, film(1, 3840, 1600, 120, 9_000)));
        assertEquals("1080p", PreviewVariants.fileBadge(null, film(1, 1920, 800, 120, 9_000)));
        assertEquals("720p", PreviewVariants.fileBadge(null, film(1, 1280, 720, 120, 9_000)));
        assertEquals("640 × 360", PreviewVariants.fileBadge(null, film(1, 640, 360, 120, 9_000)));
        assertEquals("", PreviewVariants.fileBadge(null, film(1, 0, 0, 120, 9_000)));
        assertEquals("", PreviewVariants.fileBadge(null, null));
        Movie hdr = film(1, 1920, 1080, 120, 9_000);
        hdr.setPreviewDynamicRange("HLG");
        assertEquals("1080p · HLG", PreviewVariants.fileBadge(null, hdr));
    }

    @Test
    public void nextAndPreviousStepOverCopiesAndSeasons()
    {
        List<Entry> show = List.of(episode(1, 1, 1, "a"), episode(2, 1, 2, "a"), episode(3, 1, 2, "b"),
                                   episode(4, 2, 1, "b"));
        assertEquals("the same folder's copy", 2, PreviewVariants.adjacentEpisode(show, 1, 1).getId());
        assertEquals("never the other copy", 4, PreviewVariants.adjacentEpisode(show, 2, 1).getId());
        assertEquals("back into the same folder", 3, PreviewVariants.adjacentEpisode(show, 4, -1).getId());
        assertEquals(1, PreviewVariants.adjacentEpisode(show, 3, -1).getId());
        assertNull("nothing after the last", PreviewVariants.adjacentEpisode(show, 4, 1));
        assertNull("nothing before the first", PreviewVariants.adjacentEpisode(show, 1, -1));
        assertNull(PreviewVariants.adjacentEpisode(show, 1, 0));
        assertNull(PreviewVariants.adjacentEpisode(show, 99, 1));
    }

    @Test
    public void anotherCopyIsTheSameEpisodeAndNotTheFailedFile()
    {
        List<Entry> show = new ArrayList<>(List.of(episode(1, 1, 2, "a"), episode(2, 1, 2, "b"),
                                                   episode(3, 1, 2, "a"), episode(4, 1, 3, "a"),
                                                   episode(5, 2, 2, "a")));
        List<Long> copies = PreviewVariants.otherCopies(show, 1).stream().map(Video::getId).toList();
        assertEquals("the same folder first", List.of(3L, 2L), copies);
        assertTrue(PreviewVariants.otherCopies(show, 99).isEmpty());
        assertTrue(PreviewVariants.otherCopies(show, 4).isEmpty());
    }

    @Test
    public void whereATitleStoppedComesFromTheCopyPlayedLast()
    {
        Movie early = film(1, 1920, 1080, 120, 9_000, 100);
        Movie late = film(2, 1920, 1080, 120, 9_000, 200);
        Movie chosen = film(3, 3840, 2160, 120, 9_000);
        early.setResumeMs(5_000);
        late.setResumeMs(65_000);
        PreviewVariants.restoreTitleResume(List.of(early, late, chosen), chosen);
        assertEquals(65_000, chosen.getResumeMs());
        Movie alone = film(4, 1920, 1080, 120, 9_000);
        PreviewVariants.restoreTitleResume(List.of(late), alone);
        assertEquals("one file has only its own", 0, alone.getResumeMs());
        PreviewVariants.restoreTitleResume(List.of(alone, film(5, 1920, 1080, 120, 9_000)), alone);
        assertEquals("nothing was ever played", 0, alone.getResumeMs());
    }

    @Test
    public void foldersAndPlacesAreReadFromTheAddress()
    {
        assertEquals("smb://nas.example/films", PreviewVariants.folderOf("smb://nas.example/films/a.mkv"));
        assertNull(PreviewVariants.folderOf("/a.mkv"));
        assertNull(PreviewVariants.folderOf("a.mkv"));
        assertNull(PreviewVariants.folderOf(null));
        Video a = (Video) episode(1, 1, 1, "a").media;
        assertTrue(PreviewVariants.sameFolder(a, (Video) episode(2, 1, 2, "a").media));
        assertFalse(PreviewVariants.sameFolder(a, (Video) episode(2, 1, 2, "b").media));
        assertFalse(PreviewVariants.sameFolder(null, null));
        assertEquals("SMB · nas.example/films/a.mkv",
                     PreviewVariants.safeLocation(Uri.parse("smb://someone:secret@nas.example/films/a.mkv")));
        assertEquals("Local storage · /storage/a.mkv",
                     PreviewVariants.safeLocation(Uri.parse("file:///storage/a.mkv")));
        assertEquals("Location unavailable", PreviewVariants.safeLocation(null));
    }

    @Test
    public void copiesOfOneTitleAreOneChoice()
    {
        Entry sharp = new Entry(film(2, 3840, 2160, 120, 9_000), 0, 0, "");
        Entry plain = new Entry(film(1, 1920, 1080, 120, 9_000), 0, 0, "");
        List<Entry> choices = PreviewVariants.logicalChoices(List.of(plain, sharp, episode(7, 1, 1, "a"),
                                                                     episode(8, 1, 2, "a")));
        assertEquals(3, choices.size());
        assertSame("the better copy stands for both", sharp, choices.get(0));
        assertEquals("movie:42", PreviewVariants.logicalKey(plain));
        assertEquals("episode:40:1:2", PreviewVariants.logicalKey(episode(8, 1, 2, "a")));
    }
}
