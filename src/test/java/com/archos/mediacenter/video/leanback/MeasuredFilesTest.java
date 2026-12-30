package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** R383: what looking into each file found, kept in a table of its own instead of four settings a file. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class MeasuredFilesTest
{
    private static final long NOW = 1_800_000_000_000L;
    private Context app;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
    }

    private static Entry file(long number, long bytes, long modified)
    {
        Video video = new Video(number, "/storage/films/Lantern " + number + ".mkv", "Lantern", null, 10_000, 0, 0, 0,
                                false, false, false, false, 0, bytes);
        Entry file = new Entry(video, 0, 0, "");
        file.modified = modified;
        return file;
    }

    /** The same file as the library's next reading gives it. */
    private Entry readAgain(long number, long bytes, long modified)
    {
        Entry file = file(number, bytes, modified);
        MeasuredFiles.onto(app, List.of(file));
        return file;
    }

    @Test
    public void whatWasFoundIsKnownAtTheNextReadingUnlessTheFileHasChanged()
    {
        Entry file = file(7, 1000, 50);
        MeasuredFiles.onto(file, "Dolby Vision", 8, 1);
        file.tracks = "23.976|en,fr|en";
        MeasuredFiles.found(app, List.of(file));
        Entry same = readAgain(7, 1000, 50);
        assertTrue(same.measured);
        assertEquals("Dolby Vision", same.hdr);
        assertEquals("#318: its frame rate and languages too", "23.976|en,fr|en", same.tracks);
        assertEquals("Dolby Vision", ((Video) same.media).getPreviewDynamicRange());
        assertEquals(8, ((Video) same.media).getPreviewDolbyVisionProfile());
        assertEquals(1, ((Video) same.media).getPreviewDolbyVisionCompatibility());
        assertFalse("written anew", readAgain(7, 1000, 51).measured);
        assertEquals("", readAgain(7, 1000, 51).hdr);
        assertFalse("another size", readAgain(7, 2000, 50).measured);
        assertFalse("another file", readAgain(8, 1000, 50).measured);
    }

    @Test
    public void whatTheOldSettingsKnewComesAlongAndTheyGo()
    {
        SharedPreferences.Editor old = app.getSharedPreferences(MeasuredFiles.SETTINGS, 0).edit();
        for (int number = 1; number <= 3; number++)
        {
            String key = "135:" + number + ":1000:50";
            old.putBoolean("complete:" + key, true).putString("hdr:" + key, number == 1 ? "HLG" : "")
                .putInt("dv-profile:" + key, number == 2 ? 5 : 0).putInt("dv-compat:" + key, 0);
        }
        old.putLong("retry:135:4:1000:50", NOW).putBoolean("complete:135:five:1000:50", true).commit();
        File settings = new File(app.getDataDir(), "shared_prefs/" + MeasuredFiles.SETTINGS + ".xml");
        assertTrue(settings.exists());

        assertEquals("HLG", readAgain(1, 1000, 50).hdr);
        assertTrue(readAgain(1, 1000, 50).measured);
        assertEquals(5, ((Video) readAgain(2, 1000, 50).media).getPreviewDolbyVisionProfile());
        assertTrue(readAgain(3, 1000, 50).measured);
        assertFalse(readAgain(4, 1000, 50).measured);
        assertFalse("the settings are gone from the disk", settings.exists());
    }

    @Test
    public void aFileThatCannotBeReadIsTriedAgainAfterEverLongerWaits()
    {
        long now = NOW;
        long[] minutes = {30, 120, 480, 1920, 7680, 10_080, 10_080};
        for (long wait : minutes)
        {
            Entry file = readAgain(9, 1000, 50);
            assertFalse(file.measured);
            MeasuredFiles.failed(app, file, now);
            long again = readAgain(9, 1000, 50).measureAgainAt;
            assertEquals(wait, TimeUnit.MILLISECONDS.toMinutes(again - now));
            assertEquals(again - now, PreviewMetadata.pause(app, readAgain(9, 1000, 50), now));
            assertEquals("its time has come", 0, PreviewMetadata.pause(app, readAgain(9, 1000, 50), again));
            now = again;
        }
        assertEquals("a clock put back by a month makes no file wait a month", 0,
                     PreviewMetadata.pause(app, readAgain(9, 1000, 50), now - TimeUnit.DAYS.toMillis(31)));
        Entry mended = readAgain(9, 1000, 60);
        assertEquals("a new file under the name is looked into at once", 0, PreviewMetadata.pause(app, mended, now));
    }

    @Test
    public void filesNoLongerInTheLibraryAreForgottenButNeverAllOfThem()
    {
        RealLibrary.empty();
        MeasuredFiles.found(app, List.of(file(1, 1000, 50), file(2, 1000, 50)));
        MeasuredFiles.tidy(app);
        assertTrue("an empty library is no reason to forget everything", readAgain(1, 1000, 50).measured);

        Video film = RealLibrary.film("smb://nas/films/Lantern (2001).mkv", "Lantern", 11);
        MeasuredFiles.found(app, List.of(file(film.getId(), 1000, 50)));
        MeasuredFiles.tidy(app);
        assertTrue(readAgain(film.getId(), 1000, 50).measured);
        for (long gone = 1; gone <= 2; gone++)
        {
            assertEquals(gone == film.getId(), readAgain(gone, 1000, 50).measured);
        }
    }

    @Test
    public void aWholeLibraryIsReadInOneGo()
    {
        List<Entry> many = new ArrayList<>();
        for (int number = 1; number <= 1000; number++)
        {
            Entry file = file(number, 1000, 50);
            MeasuredFiles.onto(file, number % 2 == 0 ? "HDR10+" : "", 0, 0);
            many.add(file);
        }
        MeasuredFiles.found(app, many);
        List<Entry> again = new ArrayList<>();
        for (int number = 1; number <= 1000; number++)
        {
            again.add(file(number, 1000, number == 500 ? 51 : 50));
        }
        MeasuredFiles.onto(app, again);
        for (int number = 1; number <= 1000; number++)
        {
            Entry file = again.get(number - 1);
            assertEquals(number != 500, file.measured);
            assertEquals(number % 2 == 0 && number != 500 ? "HDR10+" : "", file.hdr);
        }
    }
}
