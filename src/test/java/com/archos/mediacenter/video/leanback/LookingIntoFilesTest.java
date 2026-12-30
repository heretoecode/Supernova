package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Looper;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;
import com.archos.medialib.IMediaMetadataRetriever;
import com.archos.mediaprovider.video.VideoStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowMediaMetadataRetriever;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.shadows.util.DataSource;
import org.robolectric.util.ReflectionHelpers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/** R383: the library's files are looked into in the background, and nobody notices. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class LookingIntoFilesTest
{
    private static final int FILES = 6;
    private Context app;
    private final List<Entry> files = new ArrayList<>();
    private final Snapshot library = new Snapshot();
    private final AtomicInteger notices = new AtomicInteger();
    private final ContentObserver listener = new ContentObserver(null) {
        @Override
        public void onChange(boolean self, Uri uri)
        {
            notices.incrementAndGet();
        }
    };

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreviewAsyncFixtures.offlineTransport();
        RealLibrary.empty();
        for (int number = 1; number <= FILES; number++)
        {
            String path = "/storage/films/Lantern " + number + ".mkv";
            Video film = RealLibrary.film(path, "Lantern " + number, 100 + number);
            film = film != null ? film : new Video(number, path, "Lantern", null, 0, 0, 0, 0, false, false, false,
                                                   false, 0, 1000);
            Entry file = new Entry(film, 0, 0, "");
            file.modified = 50;
            files.add(file);
            DataSource source = DataSource.toDataSource(path);
            ShadowMediaMetadataRetriever.addMetadata(source, IMediaMetadataRetriever.METADATA_KEY_NB_VIDEO_TRACK, "1");
            ShadowMediaMetadataRetriever.addMetadata(source, IMediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH, "3840");
            ShadowMediaMetadataRetriever.addMetadata(source, IMediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT, "1600");
            ShadowMediaMetadataRetriever.addMetadata(
                source,
                IMediaMetadataRetriever.METADATA_KEY_VIDEO_TRACK
                    + IMediaMetadataRetriever.METADATA_KEY_VIDEO_TRACK_COLOR_TRC,
                "18");
        }
        library.technical.addAll(files);
        // Every notice of the library; on the TV each one reaches whoever listens to a part of it.
        app.getContentResolver().registerContentObserver(VideoStore.ALL_CONTENT_URI, true, listener);
        // The remote has been still for a while.
        ReflectionHelpers.setStaticField(RemoteIdle.class, "lastKey", -RemoteIdle.QUIET_MS);
    }

    @After
    public void close() throws Exception
    {
        PlaybackWriteHold.end();
        app.getContentResolver().unregisterContentObserver(listener);
        PreviewAsyncFixtures.drain();
        PreviewLibraryLoader.cached = null;
    }

    private long lookedInto()
    {
        return files.stream().filter(file -> "HLG".equals(file.hdr)).count();
    }

    private static boolean within(long mostMs, BooleanSupplier done) throws InterruptedException
    {
        long until = System.nanoTime() + mostMs * 1_000_000;
        while (!done.getAsBoolean())
        {
            if (System.nanoTime() > until)
            {
                return false;
            }
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(10);
        }
        return true;
    }

    /** #318: looked into before the languages were kept, a file is looked into again once a page wants them. */
    @Test
    public void aFileWithoutItsLanguagesIsLookedIntoAgainWhenAPageWantsThem() throws Exception
    {
        Entry file = files.get(0);
        file.measured = true;
        assertFalse("not by itself", PreviewMetadata.waiting(library, 0).containsValue(file));
        int before = PreviewMetadata.looks();
        PreviewMetadata.tracks(app, java.util.List.of(file));
        assertTrue(within(5000, () -> file.tracks != null));
        assertEquals(before + 1, PreviewMetadata.looks());
    }

    @Test
    public void whatIsFoundIsWrittenDownTogetherSoThePagesReadTheLibraryOnce() throws Exception
    {
        PreviewMetadata.library(app, library, 0);
        assertTrue(within(20_000, () -> lookedInto() == FILES));
        assertTrue("the library knows", within(5_000, () -> widths() == FILES));
        assertTrue(files.stream().allMatch(file -> "4K".equals(file.resolution)));
        // The notice follows a moment after what it tells of.
        assertTrue("the pages are told", within(5_000, () -> notices.get() > 0));
        assertEquals("one notice for all of them", 1, notices.get());
    }

    private long widths()
    {
        long known = 0;
        try (Cursor rows = app.getContentResolver().query(
                 Uri.parse("content://" + VideoStore.AUTHORITY + "/raw/files"), new String[] {"width"}, null, null,
                 null))
        {
            while (rows.moveToNext())
            {
                known += rows.getInt(0) == 3840 ? 1 : 0;
            }
        }
        return known;
    }

    @Test
    public void noFileIsReadWhileAFilmPlays() throws Exception
    {
        PlaybackWriteHold.begin();
        PreviewMetadata.library(app, library, 0);
        assertTrue("a film plays from the same drive", !within(1_500, () -> lookedInto() > 0));
    }

    @Test
    public void noFileIsReadWhileTheRemoteIsInUse() throws Exception
    {
        RemoteIdle.touch();
        PreviewMetadata.library(app, library, 0);
        assertTrue("the remote was pressed just now", !within(1_500, () -> lookedInto() > 0));
        ShadowSystemClock.advanceBy(Duration.ofMillis(RemoteIdle.QUIET_MS));
        assertTrue("and then they are", within(20_000, () -> lookedInto() == FILES));
    }

    /** The pages may have read the library again while a file was being looked into. */
    @Test
    public void theLibraryAsItIsNowLearnsOfItToo() throws Exception
    {
        Snapshot now = new Snapshot();
        for (Entry file : files)
        {
            Entry again = new Entry(file.media, 0, 0, "");
            again.modified = file.modified;
            now.technical.add(again);
        }
        PreviewLibraryLoader.cached = now;
        PreviewMetadata.library(app, library, 0);
        assertTrue(within(20_000, () -> lookedInto() == FILES));
        assertTrue(within(5_000, () -> now.technical.stream().allMatch(file -> "HLG".equals(file.hdr))));
    }
}
