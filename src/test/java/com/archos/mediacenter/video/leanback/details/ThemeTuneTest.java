package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.file.Files;

/** #367 (F13): a show's theme.mp3 is found in its folder, is copied, never moved, and is off until it is chosen. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class ThemeTuneTest
{
    private static final byte[] TUNE = {'I', 'D', '3', 4, 5, 6};

    @Rule public final TemporaryFolder folder = new TemporaryFolder();

    private final Context context = RuntimeEnvironment.getApplication();

    private static Uri episode(File in)
    {
        return Uri.fromFile(new File(in, "Tidelands.S01E01.mkv"));
    }

    @Test
    public void besideTheEpisodesOrAboveTheSeason() throws Exception
    {
        File show = folder.newFolder("Tidelands");
        File season = new File(show, "Season 1");
        assertTrue(season.mkdir());
        assertNull(ThemeTune.fetch(context, episode(season)));
        File tune = new File(show, "theme.mp3");
        Files.write(tune.toPath(), TUNE);
        File above = ThemeTune.fetch(context, episode(season));
        assertNotNull(above);
        assertArrayEquals(TUNE, Files.readAllBytes(above.toPath()));
        assertNotNull(ThemeTune.fetch(context, episode(show)));
        assertArrayEquals("the show's own file is only read", TUNE, Files.readAllBytes(tune.toPath()));
    }

    @Test
    public void notFromAFolderOfManyShows() throws Exception
    {
        Files.write(new File(folder.getRoot(), "theme.mp3").toPath(), TUNE);
        assertNull(ThemeTune.fetch(context, episode(folder.newFolder("Harbour Lights"))));
    }

    @Test
    public void softlyOrNotAtAll()
    {
        assertEquals(0, ThemeTune.loudness(context), 0);
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(ThemeTune.KEY, ThemeTune.QUIET)
            .commit();
        float quiet = ThemeTune.loudness(context);
        assertTrue(quiet > 0);
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(ThemeTune.KEY, ThemeTune.NORMAL)
            .commit();
        assertTrue(ThemeTune.loudness(context) > quiet);
    }
}
