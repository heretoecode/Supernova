package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Which files go with a deleted video, and which are never its own (0.161.1, R390). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = Application.class)
public final class CompanionsTest
{
    private static final List<String> ALONE = Collections.emptyList();

    @Test public void aFilmsOwnSubtitlesSayOnlyWhichOnesTheyAre()
    {
        for (String own : new String[] {
                 "Alien.srt", "Alien.SRT", "Alien.en.srt", "Alien.eng.ass", "Alien.English.srt", "Alien.en-US.srt",
                 "Alien.pt-BR.srt", "Alien.zh-Hant.srt", "Alien.en.forced.srt", "Alien.forced.srt", "Alien.fre.sup",
                 "Alien.en.sdh.srt", "Alien.English (SDH).srt", "Alien.en.2.srt", "Alien.ger.idx", "Alien.ger.sub",
                 "Alien.vi.srt", "Alien.Brazilian Portuguese.srt", "Alien.Signs & Songs.en.ass", "Alien.mkv.srt",
                 "Alien.mkv.en.srt"})
        {
            assertTrue(own, Companions.subtitle("Alien.mkv", own, ALONE));
        }
    }

    @Test public void anotherFilmsSubtitlesAreNeverTakenForItsOwn()
    {
        for (String other : new String[] {
                 "Alien 3.srt", "Aliens.srt", "Alien.3.srt", "Alien.2.en.srt", "Alien.II.srt", "Alien.iii.en.srt",
                 "Alien.VI.srt", "Alien.Resurrection.srt", "Alien.Resurrection.en.srt", "Alien - Covenant.srt",
                 "Alien-Covenant.en.srt", "alien.srt", "Alien.US.srt", "Alien.man.srt", "Alien.new.srt", "en.srt",
                 "Alien.en.srt.bak", "Alien.jpg", "Alien.en", "Alien.Director's Cut.srt", ".srt"})
        {
            assertFalse(other, Companions.subtitle("Alien.mkv", other, ALONE));
        }
    }

    @Test public void whatANeighbourCouldBeUsingStays()
    {
        List<String> names = Arrays.asList("Alien.srt", "Alien.en.srt", "Alien.de.srt", "Alien.nfo", "Alien.archos.nfo",
                                           "Alien-poster.archos.jpg", ".Alien.mkv.45.archos.resume.xml",
                                           ".Alien.mp4.45.archos.resume.xml");
        assertEquals("the same film in another file", Arrays.asList(".Alien.mkv.45.archos.resume.xml"),
                     Companions.beside("Alien.mkv", names, Arrays.asList("Alien.mp4")));
        assertEquals("a film named as a subtitle is", Arrays.asList("Alien.srt", "Alien.de.srt", "Alien.nfo",
                     "Alien.archos.nfo", "Alien-poster.archos.jpg", ".Alien.mkv.45.archos.resume.xml"),
                     Companions.beside("Alien.mkv", names, Arrays.asList("Alien.en.mkv")));
    }

    @Test public void itsDescriptionAndPicturesGoWithIt()
    {
        List<String> own = Arrays.asList("Alien.nfo", "Alien.archos.nfo", "Alien-poster.archos.jpg",
                                         "Alien-fanart.archos.jpg");
        List<String> others = Arrays.asList("movie.nfo", "tvshow.nfo", "Alien 3.nfo", "Alien.jpg", "poster.jpg",
                                            "Alien-poster.jpg", "Alien-tvshow.archos.nfo", "Alien-season01.archos.jpg");
        List<String> all = new java.util.ArrayList<>(own);
        all.addAll(others);
        assertEquals(own, Companions.beside("Alien.mkv", all, ALONE));
    }

    @Test public void oddNamesAreTakenAsTheyStand()
    {
        assertEquals(Arrays.asList("What (Now) [1+1]?.srt", ".What (Now) [1+1]?.mkv.3.archos.resume.xml"),
                     Companions.beside("What (Now) [1+1]?.mkv",
                                       Arrays.asList("What (Now) [1+1]?.srt", "What Now 11.srt",
                                                     ".What (Now) [1+1]?.mkv.3.archos.resume.xml"), ALONE));
        assertEquals("no ending at all", Arrays.asList("Alien.srt"),
                     Companions.beside("Alien", Arrays.asList("Alien.srt", "Aliens.srt"), ALONE));
        assertEquals(".hidden", Companions.stem(".hidden"));
    }

    @Test public void fromTheSubtitleFolderOnlyWhatItCanHaveBeenUsing()
    {
        List<String> names = Arrays.asList("Tidelands - S01E01.srt", "Tidelands - S01E01.en.srt",
                                           "Tidelands - S01E02.srt", "en.srt", "2_English.srt", "English.forced.srt",
                                           "Harbour.srt", "2.srt");
        assertEquals("other episodes are left", Arrays.asList("Tidelands - S01E01.srt", "Tidelands - S01E01.en.srt"),
                     Companions.inSubtitleFolder("Tidelands - S01E01.mkv", names,
                                                 Arrays.asList("Tidelands - S01E02.mkv")));
        assertEquals("the last one", Arrays.asList("Tidelands - S01E02.srt", "en.srt", "2_English.srt",
                     "English.forced.srt"), Companions.inSubtitleFolder("Tidelands - S01E02.mkv", names, ALONE));
        for (String folder : new String[] {"Subs", "subs", "Sub", "Subtitles", "SUBTITLE"})
        {
            assertTrue(folder, Companions.subtitleFolder(folder));
        }
        assertFalse(Companions.subtitleFolder("Submarines"));
    }
}
