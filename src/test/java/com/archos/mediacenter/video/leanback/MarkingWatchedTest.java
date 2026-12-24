package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.database.Cursor;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.trakt.TraktService;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Season;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediaprovider.VideoDb;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Mark as watched and Reset watch status, pressed on the real pages over a real library (LIBRARY.md, DETAILS.md
 * `details-v3/tv/17`; 0.161.1).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class MarkingWatchedTest
{
    private static final String FILM = "smb://nas/films/The Far Shore (2003).mkv";
    private static final String GREENWOOD = "smb://nas/tv/Greenwood/Greenwood ";
    private static final long MINUTE = 60_000;

    private Application app;
    private PeopleScreen page;

    @Before
    public void anEmptyLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
        RealLibrary.empty();
        RealLibrary.folders("smb://nas/tv", "smb://nas/films");
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
    }

    private static Video episode(int season, int number)
    {
        return RealLibrary.episode(path(season, number), "Greenwood", 700, season, number);
    }

    private static String path(int season, int number)
    {
        return GREENWOOD + "S0" + season + "E0" + number + ".mkv";
    }

    private static boolean watched(String path)
    {
        return RealLibrary.read(path).isWatched();
    }

    /** The whole library as the pages read it. */
    private PreviewLibraryLoader.Snapshot library()
    {
        PreviewLibraryLoader.cached = null;
        PreviewLibraryLoader loader = new PreviewLibraryLoader(app);
        try (Cursor rows = loader.loadInBackground())
        {
            assertNotNull(rows);
            return loader.snapshot;
        }
        finally
        {
            loader.reset();
        }
    }

    private void show(Video first) throws Exception
    {
        ActivityController<? extends Activity> started = Robolectric.buildActivity(
            PreviewShowActivity.class, PreviewShowActivity.intent(app, RealLibrary.show(path(1, 1))));
        page = new PeopleScreen(started.setup().visible());
        page.waitFor(() -> page.find("section:Episodes") != null);
        page.row("section:Episodes").requestFocus();
        page.settle();
        page.waitFor(() -> page.find("episode:" + first.getId()) != null);
    }

    private void hold(View card)
    {
        assertNotNull(card);
        card.requestFocus();
        assertTrue(card.performLongClick());
        page.settle();
    }

    /** Somebody else is writing in the library, as a scan does; it stops when told, or by itself after ten seconds. */
    private final class Scan implements AutoCloseable
    {
        private final CountDownLatch writing = new CountDownLatch(1);
        private final CountDownLatch told = new CountDownLatch(1);
        private final Thread thread = new Thread(() -> {
            android.database.sqlite.SQLiteDatabase library = VideoDb.getHolder(app).get();
            library.beginTransactionNonExclusive();
            try
            {
                writing.countDown();
                told.await(10, TimeUnit.SECONDS);
            }
            catch (InterruptedException stopped)
            {
                Thread.currentThread().interrupt();
            }
            finally
            {
                library.endTransaction();
            }
        }, "a-scan");

        Scan() throws InterruptedException
        {
            thread.start();
            assertTrue(writing.await(20, TimeUnit.SECONDS));
        }

        boolean stillWriting()
        {
            return thread.isAlive();
        }

        @Override
        public void close() throws InterruptedException
        {
            told.countDown();
            thread.join(TimeUnit.SECONDS.toMillis(20));
        }
    }

    /** Before: the page stood still until the scan had finished what it was writing. */
    /** R425: signed in to Trakt with "Scrobble while watching" off, a season marked by hand goes no further. */
    @Test
    public void signedInAndScrobblingOff() throws Exception
    {
        Video first = episode(1, 1);
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up").commit();
        long show = RealLibrary.show(path(1, 1));
        assertTrue(DbUtils.markAsRead(app, new Season(show, "Greenwood", null, 1, 1, 0)).get());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(watched(path(1, 1)));
        try (Cursor row = VideoDb.get(app).rawQuery("SELECT Archos_traktSeen FROM files WHERE _id=" + first.getId(),
                                                    null))
        {
            assertTrue(row.moveToFirst());
            assertEquals("counted here", Trakt.TRAKT_DB_MARKED, row.getInt(0));
        }
        assertFalse(traktIsAsked());
    }

    /** R427: with it on and Trakt out of reach, the tick is there all the same, and Trakt is told once it answers. */
    @Test
    public void scrobblingOnAndTraktAway() throws Exception
    {
        episode(1, 1);
        PreferenceManager.getDefaultSharedPreferences(app).edit().putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up")
            .putBoolean(Trakt.KEY_TRAKT_LIVE_SCROBBLING, true).commit();
        Season season = new Season(RealLibrary.show(path(1, 1)), "Greenwood", null, 1, 1, 0);
        assertTrue(DbUtils.markAsRead(app, season).get());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(watched(path(1, 1)));
        assertTrue(traktIsAsked());
        try (Cursor row = VideoDb.get(app).rawQuery("SELECT * FROM playback_watches", null))
        {
            assertEquals("waiting for Trakt", 1, row.getCount());
        }
    }

    private boolean traktIsAsked()
    {
        Intent asked = Shadows.shadowOf(app).getNextStartedService();
        while (asked != null && !TraktService.class.getName().equals(asked.getComponent().getClassName()))
        {
            asked = Shadows.shadowOf(app).getNextStartedService();
        }
        return asked != null;
    }

    @Test
    public void aScanThatIsWritingDoesNotHoldThePage() throws Exception
    {
        Video film = RealLibrary.film(FILM, "The Far Shore", 101);
        long now = System.currentTimeMillis() / 1000;
        List<Entry> files = new ArrayList<>(List.of(new Entry(film, now, 0, "Drama")));
        page = new PeopleScreen("movies", PreviewLibraryLoader.build(files, new ArrayList<>()));
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        try (Scan scan = new Scan())
        {
            page.pressText("Mark as watched");
            assertTrue("the page waited for the scan", scan.stillWriting());
        }
        page.waitFor(() -> watched(FILM));
    }

    /** Before: with a last season of one episode the show went on from that one. */
    @Test
    public void aResetShowStartsFromItsBeginning() throws Exception
    {
        Video first = episode(1, 1);
        episode(1, 2);
        Video last = episode(2, 1);
        for (Video video : List.of(first, last))
        {
            LibraryActions.markWatched(app, video, true);
        }
        ViewingHistory.awaitWrites();
        PreviewLibraryLoader.Snapshot before = library();
        Tvshow show = (Tvshow) before.shows.get(0).media;
        PreviewSeriesJourney.select(app, before.episodes);
        LibraryActions.markWatched(app, show, false);
        ViewingHistory.awaitWrites();
        PreviewSeriesJourney.Selection next = PreviewSeriesJourney.select(app, library().episodes);
        Episode up = (Episode) next.episode.media;
        assertEquals("S1 E1", "S" + up.getSeasonNumber() + " E" + up.getEpisodeNumber());
    }

    /** `details-v3/tv/17`, with R245's Reset watch status. */
    @Test
    public void anEpisodesMenuReadsAsApproved() throws Exception
    {
        episode(1, 1);
        episode(1, 2);
        Video third = episode(1, 3);
        RealLibrary.stopped(path(1, 3), 50 * MINUTE, 19 * MINUTE);
        show(third);
        hold(page.row("episode:" + third.getId()));
        assertNotNull(page.text("Resume · 31 min left"));
        assertNotNull(page.text("Play from the start"));
        assertNotNull(page.text("Mark as watched"));
        assertNotNull(page.text("Mark earlier episodes as watched"));
        assertNotNull(page.text("Subtitles"));
        assertNotNull(page.text("Delete episode file"));
    }

    @Test
    public void theEarlierEpisodesAreMarkedTogether() throws Exception
    {
        episode(1, 1);
        episode(1, 2);
        Video third = episode(1, 3);
        episode(1, 4);
        episode(2, 1);
        show(third);
        hold(page.row("episode:" + third.getId()));
        page.pressText("Mark earlier episodes as watched");
        page.waitFor(() -> watched(path(1, 1)) && watched(path(1, 2)));
        ViewingHistory.awaitWrites();
        assertFalse(watched(path(1, 3)));
        assertFalse(watched(path(1, 4)));
        assertFalse(watched(path(2, 1)));
        page.waitFor(() -> "Resume S1 E3".contentEquals(((TextView) page.row("action:Play")).getText()));
        hold(page.row("episode:" + third.getId()));
        assertNotNull(page.text("Mark as watched"));
        assertNull("there is nothing left to mark before it", page.text("Mark earlier episodes as watched"));
    }
}
