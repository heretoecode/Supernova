package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.net.Uri;
import com.archos.filecorelibrary.MetaFile2;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P47 (owner, 30 Nov): a subtitle file beside the video in one of your languages means Supernova never downloads one
 * for it; with none, its own finding stays in use.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P47SidecarFirstTest {
    private static final Uri FOLDER = Uri.parse("sftp://seedbox.example/tv/Show/Season%201");
    private final List<Uri> asked = new ArrayList<>();
    private final NetworkSidecars.Lister real = NetworkSidecars.lister;

    @Before
    public void setUp() {
        NetworkSidecars.forget();
        NetworkSidecars.lister = folder -> {
            asked.add(folder);
            return folder.getPath().endsWith("Subs")
                ? Arrays.asList(file("Show.S01E03.fre.srt", false))
                : Arrays.asList(file("Show.S01E01.mkv", false), file("Show.S01E01.en.srt", false),
                                file("Show.S01E02.mkv", false), file("Show.S01E02.srt", false), file("Subs", true));
        };
    }

    @After
    public void tearDown() {
        NetworkSidecars.lister = real;
        PlaybackWriteHold.end();
    }

    private static MetaFile2 file(String name, boolean folder) {
        MetaFile2 file = Mockito.mock(MetaFile2.class);
        Mockito.when(file.getName()).thenReturn(name);
        Mockito.when(file.isDirectory()).thenReturn(folder);
        Mockito.when(file.getUri()).thenReturn(Uri.parse(FOLDER + "/" + name));
        return file;
    }

    private static Uri episode(int number) {
        return Uri.parse(FOLDER + "/Show.S01E0" + number + ".mkv");
    }

    @Test
    public void networkFoldersAreListedAgain() {
        assertTrue(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("sftp://seedbox.example/tv/Show.S01E01.mkv")));
        assertTrue(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("smbj://nas.example/films/Film.mkv")));
        assertFalse("local folders are read directly",
                    SubtitleDiscovery.listsNetworkSidecars(Uri.parse("file:///storage/films/Film.mkv")));
        assertFalse(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("https://example.test/Film.mkv")));
    }

    @Test
    public void aFolderIsListedOnceForAllItsEpisodes() {
        assertEquals(Collections.singleton("en"), SubtitleDiscovery.besideLanguages(episode(1)));
        assertEquals("one that doesn't say its language", Collections.singleton(""),
                     SubtitleDiscovery.besideLanguages(episode(2)));
        assertEquals("in the Subs folder", Collections.singleton("fr"),
                     SubtitleDiscovery.besideLanguages(episode(3)));
        assertEquals("the season's folder and its Subs folder, once each", 2, asked.size());
    }

    @Test
    public void aServerThatDoesNotAnswerIsNotAskedForEveryEpisode() {
        NetworkSidecars.lister = folder -> {
            asked.add(folder);
            throw new java.io.IOException("away");
        };
        assertNull(SubtitleDiscovery.besideLanguages(episode(1)));
        assertNull(SubtitleDiscovery.besideLanguages(episode(2)));
        assertEquals(1, asked.size());
    }

    @Test
    public void nothingIsListedWhileAVideoPlays() {
        PlaybackWriteHold.begin();
        assertNull(SubtitleDiscovery.besideLanguages(episode(1)));
        assertTrue("the player has the server to itself", asked.isEmpty());
    }

    @Test
    public void oneOfYourLanguagesBesideTheVideoIsEnough() {
        assertTrue(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("en")), "en,fr"));
        assertTrue(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("en")), "en"));
    }

    @Test
    public void otherwiseSupernovaStillFindsOne() {
        assertFalse(SubtitleDiscovery.covers(Collections.emptySet(), "en"));
        assertFalse(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("de")), "en,fr"));
    }

    @Test
    public void theOwnersSidecarNamesAreRead() {
        String base = "Show Title - S01E02 - Episode Title [1080p]";
        assertEquals("en", SubtitleDiscovery.sidecarLanguage(base, base + ".en.srt"));
        assertEquals("", SubtitleDiscovery.sidecarLanguage(base, base + ".srt"));
        assertEquals("fre", SubtitleDiscovery.sidecarLanguage(base, base + ".fre.ass"));
        assertNull("another episode's subtitle", SubtitleDiscovery.sidecarLanguage(base, "Show Title - S01E03.en.srt"));
        assertNull("not a subtitle", SubtitleDiscovery.sidecarLanguage(base, base + ".nfo"));
    }
}
