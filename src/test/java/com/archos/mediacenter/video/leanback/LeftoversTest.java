package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.presenter.CardPosters;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.IOException;

/** R434: what the app kept for itself and nobody asks for any more goes; everything else stays. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class LeftoversTest
{
    private static final long DAY = 86_400_000;

    private final Context app = RuntimeEnvironment.getApplication();
    private final long now = System.currentTimeMillis();

    @Before
    public void thisTestsOwnFolder()
    {
        ReflectionHelpers.setStaticField(CardPosters.class, "folder", null);
    }

    private File kept(String folder, String name, int daysOld) throws IOException
    {
        return aged(new File(new File(app.getFilesDir(), folder), name), daysOld);
    }

    private File aged(File file, int daysOld) throws IOException
    {
        file.getParentFile().mkdirs();
        assertTrue(file.createNewFile());
        assertTrue(file.setLastModified(now - daysOld * DAY));
        return file;
    }

    @Test
    public void onlyWhatIsNeitherOursNorRecentGoes() throws Exception
    {
        Snapshot library = BigLibrary.of(3, 1, 2);
        Entry film = library.movies.get(0);
        assertTrue(film.media instanceof Movie && film.onlineId > 0);
        Entry show = library.shows.get(0);
        File ourFilm = kept("preview-metadata", "movie_" + film.onlineId + "__en-GB.json", 400);
        File ourShow = kept("preview-metadata", "tv_" + show.onlineId + "_season_1_en-GB.json", 400);
        File ourRatings = kept("preview-metadata", "movie_" + film.onlineId + "_omdb.json", 400);
        File lookedAtLately = kept("preview-metadata", "movie_987654_credits_en-GB.json", 20);
        File lookedAtLongAgo = kept("preview-metadata", "movie_987654__en-GB.json", 40);
        File longGoneShow = kept("preview-metadata", "tv_987655_season_2_en-GB.json", 40);
        File notOurs = kept("preview-metadata", "something else", 400);
        File shown = kept("card-posters", "aa-240x360.jpg", 50);
        File unused = kept("card-posters", "bb-240x360.jpg", 70);

        Leftovers.clear(app, library, now);

        for (File stays : new File[] {ourFilm, ourShow, ourRatings, lookedAtLately, notOurs, shown})
        {
            assertTrue(stays.getName(), stays.exists());
        }
        for (File goes : new File[] {lookedAtLongAgo, longGoneShow, unused})
        {
            assertFalse(goes.getName(), goes.exists());
        }
    }

    @Test
    public void whatWasCutOffGoesOnceNothingCanStillBeUsingIt() throws Exception
    {
        File cache = app.getCacheDir();
        File upload = aged(new File(cache, "webdav_upload_123.tmp"), 3);
        File uploading = aged(new File(cache, "webdav_upload_124.tmp"), 1);
        File backup = aged(new File(cache, "supernova-logical-backups/Supernova-1.zip"), 3);
        File other = aged(new File(cache, "preview-library-v42"), 400);
        File stage = new File(cache, "restore-01234567-89ab-cdef-0123-456789abcdef");
        aged(new File(stage, "databases/media.db"), 3);
        assertTrue(stage.setLastModified(now - 3 * DAY));

        Leftovers.clear(app, new Snapshot(), now);

        assertFalse(upload.exists());
        assertFalse(backup.exists());
        assertFalse(stage.exists());
        assertTrue(uploading.exists());
        assertTrue(other.exists());
    }

    @Test
    public void nothingThereIsNothingToDo()
    {
        Leftovers.clear(app, new Snapshot(), now);
        File[] posters = new File(app.getFilesDir(), "card-posters").listFiles();
        assertEquals(0, posters == null ? 0 : posters.length);
    }
}
