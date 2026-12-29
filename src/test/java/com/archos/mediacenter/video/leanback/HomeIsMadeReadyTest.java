package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Looper;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.trakt.TraktRows;
import com.archos.mediacenter.video.metadata.OmdbSupplement;
import java.io.File;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** #333: Home's Trakt rows and its heroes' facts were first asked of the disk by the screen's own thread. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class HomeIsMadeReadyTest
{
    /** What the screen's own thread asked the disk for that nobody had asked for before it. */
    private static final class Watched extends ContextWrapper
    {
        final List<String> known = new CopyOnWriteArrayList<>();
        final List<String> waited = new CopyOnWriteArrayList<>();

        Watched(Context app)
        {
            super(app);
        }

        private void asked(String what)
        {
            if (!known.contains(what) && Looper.myLooper() == Looper.getMainLooper())
            {
                waited.add(what);
            }
            known.add(what);
        }

        @Override
        public Context getApplicationContext()
        {
            return this;
        }

        @Override
        public File getFilesDir()
        {
            asked("files");
            return super.getFilesDir();
        }

        @Override
        public SharedPreferences getSharedPreferences(String name, int mode)
        {
            asked(name);
            return super.getSharedPreferences(name, mode);
        }
    }

    private Watched app;

    @Before
    public void aFreshStart() throws Exception
    {
        app = new Watched(RuntimeEnvironment.getApplication());
        ArchosUtils.setGlobalContext(app);
        ReflectionHelpers.setStaticField(PreviewMetadataCache.class, "directory", null);
        Class<?> ratings = Class.forName("com.archos.mediacenter.video.metadata.OmdbRatingsCache");
        ReflectionHelpers.setStaticField(ratings, "directory", null);
    }

    private static Entry film()
    {
        Movie film = new Movie(1, "/films/1.mkv", "A Film", 550, "A synopsis.", 2024, 7, "", null, 100000, 0,
                               0, 0, false, false, false, false, 1, 1, 3840, 2160, "Atmos", null, null, null,
                               0, 1, 1000, 0);
        Entry entry = new Entry(film, 1, 0, "");
        entry.onlineId = 550;
        return entry;
    }

    @Test
    public void whatIsNotReadyIsNeverWaitedFor()
    {
        assertFalse(PreviewMetadataCache.ready(app, "movie", 550, ""));
        assertFalse(OmdbSupplement.ready(app, "movie", 550));
        assertEquals(List.of(), app.waited);
    }

    @Test
    public void homeFindsItAllInMemory() throws Exception
    {
        Snapshot library = new Snapshot();
        library.featured.add(film());
        CountDownLatch made = new CountDownLatch(1);
        BackgroundWork.run(() -> {
            PreviewPages.madeReady(app, library);
            made.countDown();
        });
        assertTrue(made.await(30, TimeUnit.SECONDS));
        assertTrue(SharedMetadata.ready(app, library.featured.get(0)));
        TraktRows.kept(app, "row");
        assertEquals(List.of(), app.waited);
    }
}
