package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenOpen;
import com.archos.mediacenter.video.people.People;
import com.archos.mediaprovider.video.VideoStore;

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
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.List;

/**
 * Remove from library, pressed on the real pages over a real library (R372, R374, R375, R376): every copy of the title
 * goes and nothing else, the notice says what it was with the remote on Understood, and Undo brings back what went.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class RemoveFromLibraryTest
{
    private static final String FILM = "smb://nas/films/The Far Shore (2001) 1080p.mkv";
    private static final String COPY = "smb://nas/films4k/The Far Shore (2001) 2160p.mkv";
    private static final String OTHER = "smb://nas/films/The Salt Road (2001).mkv";
    private static final String THIRD = "smb://nas/tv/Greenwood/Greenwood S01E03.mkv";
    private static final String THIRD_AGAIN = "smb://nas/tv4k/Greenwood/Greenwood S01E03 2160p.mkv";
    private static final String FOURTH = "smb://nas/tv/Greenwood/Greenwood S01E04.mkv";

    private Application app;
    private PeopleScreen page;
    private ActivityController<? extends Activity> behind;

    @Before
    public void anEmptyLibrary()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        RealLibrary.empty();
        Departures.clearForTest();
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        if (behind != null)
        {
            behind.pause().stop().destroy();
        }
        Departures.clearForTest();
    }

    private static Snapshot library(List<Video> videos, Tvshow... shows)
    {
        long now = System.currentTimeMillis() / 1000;
        List<Entry> files = new ArrayList<>();
        for (Video video : videos)
        {
            long show = video instanceof Episode ? shows[0].getTvshowId() : 0;
            files.add(new Entry(video, now - files.size() * 60L, show, "Drama"));
        }
        List<Entry> series = new ArrayList<>();
        for (Tvshow show : shows)
        {
            series.add(new Entry(show, now, show.getTvshowId(), "Drama"));
        }
        return PreviewLibraryLoader.build(files, series);
    }

    private static boolean gone(String path)
    {
        return RealLibrary.number(path, VideoStore.Video.VideoColumns.ARCHOS_HIDDEN_BY_USER) == 1;
    }

    private void remove(String title)
    {
        View card = Review0158Fixture.byDescription(page.pages, title);
        assertNotNull(title + " is on the page", card);
        card.requestFocus();
        assertTrue(card.performLongClick());
        page.settle();
        page.pressText("Remove from library");
    }

    /** Before: one copy went, and at the next reading the film was back from the other. */
    @Test
    public void bothCopiesOfAFilmGo() throws Exception
    {
        page = new PeopleScreen("movies", library(List.of(RealLibrary.film(FILM, "The Far Shore", 101),
                                                          RealLibrary.film(COPY, "The Far Shore", 101),
                                                          RealLibrary.film(OTHER, "The Salt Road", 102))));
        remove("The Far Shore");
        page.waitFor(() -> gone(FILM) || gone(COPY));
        assertTrue("the first copy", gone(FILM));
        assertTrue("the other copy", gone(COPY));
        assertFalse("the film beside it stays", gone(OTHER));
        assertNull("its poster went at once", Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        assertNotNull(Review0158Fixture.byDescription(page.pages, "The Salt Road"));
        assertEquals("an accidental OK doesn't undo it", "undo.notice.understood", page.focused());
    }

    @Test
    public void undoBringsBackWhatWentAndNothingElse() throws Exception
    {
        Video film = RealLibrary.film(FILM, "The Far Shore", 101);
        Video before = RealLibrary.film(COPY, "The Far Shore", 101);
        page = new PeopleScreen("movies", library(List.of(film, RealLibrary.film(OTHER, "The Salt Road", 102))));
        // One copy had been removed long ago, on its own, by somebody who only wanted the other.
        com.archos.mediacenter.video.utils.DbUtils.markAsHiddenByUser(app, before);
        page.waitFor(() -> gone(COPY));
        remove("The Far Shore");
        page.waitFor(() -> gone(FILM));
        page.press("undo.notice.undo");
        page.waitFor(() -> !gone(FILM));
        assertTrue("removed before, and still", gone(COPY));
        assertNotNull("its poster is back", Review0158Fixture.byDescription(page.pages, "The Far Shore"));
    }

    /** Before: the episode's whole show left TV Shows until Supernova was started again. */
    @Test
    public void anEpisodesCardOnHomeTakesThatEpisodeNotItsShow() throws Exception
    {
        Video third = RealLibrary.episode(THIRD, "Greenwood", 700, 1, 3);
        Video again = RealLibrary.episode(THIRD_AGAIN, "Greenwood", 700, 1, 3);
        Video fourth = RealLibrary.episode(FOURTH, "Greenwood", 700, 1, 4);
        long show = RealLibrary.number(THIRD, VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID);
        Tvshow greenwood = new Tvshow(show, "Greenwood", null, 1, 2, 0, THIRD);
        page = new PeopleScreen("home", library(List.of(third, again, fourth), greenwood));
        remove("Greenwood");
        page.waitFor(() -> gone(THIRD) || gone(THIRD_AGAIN));
        assertFalse("the episode after it stays", gone(FOURTH));
        String said = String.valueOf(((TextView) page.row("undo.notice.title")).getText());
        page.back();
        page.find("semantic:topnav.tv").performClick();
        page.settle();
        assertNotNull("its show is still on TV Shows", Review0158Fixture.byDescription(page.pages, "Greenwood"));
        assertEquals("Greenwood S1 E3", said);
        assertTrue("every copy of it went", gone(THIRD) && gone(THIRD_AGAIN));
    }

    // From the title's own page.

    public static final class PageBehind extends LeanbackActivity
    {
        @Override
        public void onCreate(Bundle saved)
        {
            super.onCreate(saved);
            setContentView(new View(this));
        }
    }

    private ActivityController<VideoDetailsActivity> details(Video film, boolean fromTheHomeScreen) throws Exception
    {
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        Intent open = new Intent(app, VideoDetailsActivity.class).putExtra(VideoDetailsFragment.EXTRA_VIDEO, film);
        if (fromTheHomeScreen)
        {
            open.putExtra(ReflectionHelpers.<String>getStaticField(HomeScreenOpen.class, "FROM_HERE"), true);
        }
        ActivityController<VideoDetailsActivity> started =
            Robolectric.buildActivity(VideoDetailsActivity.class, open).setup().visible();
        page = new PeopleScreen(started);
        page.waitFor(() -> page.find("action:More") != null);
        return started;
    }

    /** Before: the page stayed open on a title that had gone, and nothing offered Undo. */
    @Test
    @Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
    public void fromDetailsThePageClosesAndTheOneBehindOffersUndo() throws Exception
    {
        Video film = RealLibrary.film(FILM, "The Far Shore", 101);
        behind = Robolectric.buildActivity(PageBehind.class).setup().visible();
        behind.pause();
        ActivityController<VideoDetailsActivity> details = details(film, false);
        Shadows.shadowOf(details.get()).setIsTaskRoot(false);
        page.press("action:More");
        page.pressText("Remove from library");
        page.waitFor(() -> gone(FILM));
        assertTrue("its page closes", details.get().isFinishing());
        page.close();
        behind.resume();
        page = new PeopleScreen(behind);
        behind = null;
        assertNotNull("the notice is on the page behind", page.find("undo.notice"));
        assertNotNull(page.text("The Far Shore"));
        page.press("undo.notice.undo");
        page.waitFor(() -> !gone(FILM));
    }

    /** Opened from the Shield's home screen there is no page behind it: told here, and done as the notice goes. */
    @Test
    @Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
    public void fromAPageWithNothingBehindItUndoComesFirst() throws Exception
    {
        Video film = RealLibrary.film(FILM, "The Far Shore", 101);
        ActivityController<VideoDetailsActivity> details = details(film, true);
        page.press("action:More");
        page.pressText("Remove from library");
        assertNotNull(page.find("undo.notice"));
        page.press("undo.notice.undo");
        page.pass(1000);
        assertFalse("nothing went", gone(FILM));
        assertFalse(details.get().isFinishing());
        page.press("action:More");
        page.pressText("Remove from library");
        page.press("undo.notice.understood");
        page.waitFor(() -> gone(FILM));
        assertTrue(details.get().isFinishing());
    }
}
