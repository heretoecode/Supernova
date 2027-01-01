package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.people.People;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.BiPredicate;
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
 * Deleting, pressed on the real pages: real files on a made-up server, over a real library (LIBRARY.md › Delete
 * warnings, DETAILS.md; 0.161.1). What is asked, what goes, what stays, and where it is told.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class DeletionTest
{
    private static final String FILM = "Films/The Far Shore 2160p.mkv";
    private static final String SMALLER = "Films/The Far Shore 1080p.mkv";
    private static final String OTHER = "Films/The Salt Road.mkv";
    private static final String TV = "TV/Greenwood ";

    private final BiPredicate<Context, Collection<VideoDbInfo>> online = Deletion.trakt;
    private Application app;
    private ServedFolder server;
    private PeopleScreen page;
    private ActivityController<? extends Activity> behind;
    /** What Trakt was asked to forget. */
    private final List<String> forgotten = new ArrayList<>();
    private boolean traktAnswers = true;

    @Before
    public void aLibraryOnAServer() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
        Departures.clearForTest();
        RealLibrary.empty();
        RealLibrary.tellsAsAndroidDoes();
        server = new ServedFolder();
        RealLibrary.folders(server.at("Films"), server.at("TV"), "upnp://4711/1");
        Deletion.trakt = (context, titles) -> {
            titles.forEach(title -> forgotten.add(title.isShow ? title.scraperEpisodeId : title.scraperMovieId));
            return traktAnswers;
        };
    }

    @After
    public void close() throws Exception
    {
        server.answer();
        Deletion.trakt = online;
        if (page != null)
        {
            page.close();
        }
        if (behind != null)
        {
            behind.pause().stop().destroy();
        }
        server.close();
        Departures.clearForTest();
    }

    private Video film(String path, String title, long online) throws Exception
    {
        return RealLibrary.film(server.add(path), title, online);
    }

    private Video episode(int season, int number) throws Exception
    {
        return RealLibrary.episode(server.add(TV + "S0" + season + "E0" + number + ".mkv"), "Greenwood", 700, season,
                                   number);
    }

    private boolean listed(String path)
    {
        return RealLibrary.number(server.at(path), "_id") >= 0;
    }

    private static String card(Video episode)
    {
        return "episode:" + episode.getId();
    }

    private void movies(Video... films)
    {
        long now = System.currentTimeMillis() / 1000;
        List<Entry> files = new ArrayList<>();
        for (Video film : films)
        {
            Entry file = new Entry(film, now - files.size() * 60L, 0, "Drama");
            // Nothing looks into the made-up files meanwhile
            file.measured = true;
            files.add(file);
        }
        Snapshot library = PreviewLibraryLoader.build(files, new ArrayList<>());
        page = new PeopleScreen("movies", library);
        // As the app's own main screen says of itself
        PageInFront.arrived((FragmentActivity) page.activity());
    }

    private void details(Video film) throws Exception
    {
        ActivityController<VideoDetailsActivity> started =
            Robolectric.buildActivity(VideoDetailsActivity.class, new Intent(app, VideoDetailsActivity.class)
                                          .putExtra(VideoDetailsFragment.EXTRA_VIDEO, film));
        page = new PeopleScreen(started.setup().visible());
        Shadows.shadowOf(started.get()).setIsTaskRoot(false);
        page.waitFor(() -> page.find("action:More") != null);
    }

    private void show(Video one) throws Exception
    {
        long show = RealLibrary.show(one.getFileUri().toString());
        ActivityController<PreviewShowActivity> started =
            Robolectric.buildActivity(PreviewShowActivity.class, PreviewShowActivity.intent(app, show));
        page = new PeopleScreen(started.setup().visible());
        Shadows.shadowOf(started.get()).setIsTaskRoot(false);
        page.waitFor(() -> page.find(card(one)) != null);
    }

    /** OK held on this card, and this row of its menu. */
    private void hold(View card, String row) throws Exception
    {
        assertTrue(card.requestFocus());
        page.settle();
        assertTrue(card.performLongClick());
        page.settle();
        page.pressText(row);
        asked();
    }

    private void fromMore(String row) throws Exception
    {
        page.press("action:More");
        page.pressText(row);
        asked();
    }

    private void asked() throws Exception
    {
        page.waitFor(() -> page.find("delete.warning") != null);
    }

    private String says(String tag)
    {
        return ((TextView) page.row(tag)).getText().toString();
    }

    /** What the page's notice says, or null. */
    private String told()
    {
        View notice = page.activity().findViewById(android.R.id.content).findViewWithTag("preview-notice");
        return notice == null ? null : ((TextView) notice).getText().toString();
    }

    private void waitForNotice(String words) throws Exception
    {
        page.waitFor(() -> words.equals(told()));
    }

    // From a poster's menu

    @Test
    public void theWarningNamesTheFileAndThePlaceAndTheFilmGoesAtOnce() throws Exception
    {
        FilesPageData.rename(app, Uri.parse(server.at("")), "Attic box");
        Video film = film(FILM, "The Far Shore", 101);
        server.add("Films/The Far Shore 2160p.en.srt");
        movies(film, film(OTHER, "The Salt Road", 102));
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"), "Delete file");
        assertEquals("Delete The Far Shore?", says("delete.heading"));
        assertEquals("The Far Shore 2160p.mkv", says("delete.name"));
        assertTrue(says("delete.facts"), says("delete.facts").endsWith("2.1 GB · Attic box"));
        assertNull("a folder can't go over this kind of connection", page.find("delete.cleanup.folder"));
        assertEquals("delete.keep", page.focused());
        page.press("delete.confirm");
        assertNull("its poster goes at once", Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        assertEquals("Deleting The Far Shore · 1 file", told());
        waitForNotice("Deleted");
        assertEquals(List.of("The Salt Road.mkv"), server.in("Films"));
        assertFalse(listed(FILM));
        assertTrue(listed(OTHER));
    }

    @Test
    public void aFilmThatCannotBeDeletedComesBackAndTheNoticeSaysWhy() throws Exception
    {
        FilesPageData.rename(app, Uri.parse(server.at("")), "Attic box");
        movies(film(FILM, "The Far Shore", 101));
        server.refuse("The Far Shore 2160p.mkv", 403);
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"), "Delete file");
        // The server takes its time, or the film is back before anyone has looked
        server.hold();
        page.press("delete.confirm");
        assertNull("its poster goes at once", Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        server.answer();
        waitForNotice("The Far Shore 2160p.mkv: Attic box didn't allow this file to be deleted.");
        assertNotNull("its poster is back", Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        assertTrue(listed(FILM));
    }

    /** With one of two versions gone the film stays on the page. */
    @Test
    public void aVersionThatStaysKeepsTheFilm() throws Exception
    {
        movies(film(FILM, "The Far Shore", 101), film(SMALLER, "The Far Shore", 101));
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"), "Delete file");
        page.press("delete.file:The Far Shore 1080p.mkv");
        page.press("delete.confirm");
        assertNotNull(Review0158Fixture.byDescription(page.pages, "The Far Shore"));
        waitForNotice("Deleted");
        assertFalse(listed(FILM));
        assertTrue(listed(SMALLER));
        assertEquals(List.of("The Far Shore 1080p.mkv"), server.in("Films"));
    }

    @Test
    public void nothingIsAskedForAFileOnAMediaServer() throws Exception
    {
        Video film = RealLibrary.film("upnp://4711/1/The Far Shore.mkv", "The Far Shore", 101);
        movies(film);
        View card = Review0158Fixture.byDescription(page.pages, "The Far Shore");
        card.requestFocus();
        assertTrue(card.performLongClick());
        page.settle();
        assertNotNull(page.text("Remove from library"));
        assertNull("it can't be deleted there", page.text("Delete file"));
        page.back();

        String path = "upnp://4711/1/Greenwood S01E01.mkv";
        RealLibrary.episode(path, "Greenwood", 700, 1, 1);
        Tvshow show = new Tvshow(RealLibrary.show(path), "Greenwood", null, 1, 1, 0, path);
        Deletion.of(page.activity(), show, "Greenwood");
        waitForNotice("The media server doesn't allow deleting files over this connection.");
        assertNull(page.find("delete.warning"));
    }

    // On Details

    @Test
    public void oneVersionGoesAndItsPageGoesOnWithTheOther() throws Exception
    {
        Video film = film(FILM, "The Far Shore", 101);
        film(SMALLER, "The Far Shore", 101);
        details(film);
        fromMore("Delete file");
        page.press("delete.file:The Far Shore 1080p.mkv");
        page.press("delete.confirm");
        waitForNotice("Deleted");
        page.waitFor(() -> page.text("The Far Shore 1080p.mkv") != null);
        assertNull("it goes on with the other", page.text("The Far Shore 2160p.mkv"));
        assertFalse(page.activity().isFinishing());
        assertEquals("action:More", page.focused());
        fromMore("Delete file");
        assertEquals("The Far Shore 1080p.mkv", says("delete.name"));
        page.press("delete.confirm");
        page.waitFor(() -> page.activity().isFinishing());
        assertEquals(List.of(), server.in("Films"));
    }

    @Test
    public void withItsTitleThePageClosesAndTheOneBehindItTells() throws Exception
    {
        behind = Robolectric.buildActivity(RemoveFromLibraryTest.PageBehind.class).setup().visible();
        behind.pause();
        details(film(FILM, "The Far Shore", 101));
        fromMore("Delete file");
        page.press("delete.confirm");
        page.waitFor(() -> page.activity().isFinishing());
        page.close();
        behind.resume();
        page = new PeopleScreen(behind);
        behind = null;
        assertEquals("Deleted", told());
    }

    /** Another page has come to the front since: it tells, and the title's own closes behind it. */
    @Test
    public void whatCameOfItIsToldOnThePageThatHasTheScreen() throws Exception
    {
        details(film(FILM, "The Far Shore", 101));
        server.hold();
        fromMore("Delete file");
        page.press("delete.confirm");
        PeopleScreen first = page;
        first.paused(true);
        page = new PeopleScreen(Robolectric.buildActivity(RemoveFromLibraryTest.PageBehind.class).setup().visible());
        server.answer();
        waitForNotice("Deleted");
        assertTrue(first.activity().isFinishing());
        assertFalse(page.activity().isFinishing());
        page.close();
        page = first;
        page.paused(false);
    }

    // A show's episodes

    @Test
    public void aSeasonGoesWithWhatTheLibraryMissesOfItAndNothingElse() throws Exception
    {
        Video first = episode(1, 1);
        episode(1, 2);
        Video later = episode(2, 1);
        server.add(TV + "S01E09.mkv");
        server.add("TV/Tidelands S01E01.mkv");
        film("TV/The Last Crossing.mkv", "The Last Crossing", 105);
        show(first);
        hold(page.row("season-card"), "Delete season");
        assertEquals("Delete Season 1?", says("delete.heading"));
        assertNotNull(page.text("S1 E1 · Part 1"));
        assertNotNull(page.text("S1 E9 · Episode 9"));
        assertNotNull(page.text("Not in library"));
        assertNull(page.text("Tidelands"));
        assertNull(page.text("Last Crossing"));
        assertEquals("Delete 3 files", says("delete.confirm"));
        page.press("delete.confirm");
        waitForNotice("Deleted");
        assertEquals(List.of("Greenwood S02E01.mkv", "The Last Crossing.mkv", "Tidelands S01E01.mkv"),
                     server.in("TV"));
        page.waitFor(() -> page.find(card(first)) == null);
        assertNotNull(page.find(card(later)));
        assertFalse(page.activity().isFinishing());

        hold(page.row(card(later)), "Delete episode file");
        assertEquals("Delete Part 1?", says("delete.heading"));
        assertNull("nothing comes before it", page.find("delete.earlier"));
        page.press("delete.confirm");
        page.waitFor(() -> page.activity().isFinishing());
    }

    /** `details-v3/tv/28`. */
    @Test
    public void theEarlierEpisodesGoOnlyWhenAskedFor() throws Exception
    {
        Video first = episode(1, 1);
        episode(1, 2);
        Video third = episode(1, 3);
        episode(1, 4);
        LibraryActions.markWatched(app, first, true);
        ViewingHistory.awaitWrites();
        show(first);
        hold(page.row(card(third)), "Delete episode file");
        assertEquals("‹  Watched only · E1  ›", says("delete.earlier.value"));
        View row = page.row("delete.earlier");
        assertTrue(row.requestFocus());
        assertTrue(row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT)));
        assertEquals("‹  All earlier · E1 and E2  ›", says("delete.earlier.value"));
        assertEquals("Delete 3 files", says("delete.confirm"));
        assertTrue(row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)));
        page.press("delete.confirm");
        assertEquals("Deleting Greenwood · 2 files", told());
        waitForNotice("Deleted");
        assertEquals(List.of("Greenwood S01E02.mkv", "Greenwood S01E04.mkv"), server.in("TV"));
    }

    @Test
    public void bothCopiesOfAnEpisodeAreListed() throws Exception
    {
        Video first = episode(1, 1);
        RealLibrary.episode(server.add("TV/Greenwood S01E01 2160p.mkv"), "Greenwood", 700, 1, 1);
        episode(1, 2);
        show(first);
        View card = page.find(card(first));
        hold(card, "Delete episode file");
        assertNotNull(page.text("You have 2 copies. Tick the ones to delete."));
        page.press("delete.confirm");
        waitForNotice("Deleted");
        assertEquals(List.of("Greenwood S01E02.mkv"), server.in("TV"));
    }

    // While a server is slow

    @Test
    public void whileItLooksThePageSaysSo() throws Exception
    {
        Video first = episode(1, 1);
        episode(2, 1);
        show(first);
        server.hold();
        page.row("season-card").requestFocus();
        page.settle();
        assertTrue(page.row("season-card").performLongClick());
        page.settle();
        page.pressText("Delete season");
        page.pass(600);
        assertEquals("Looking for its files…", told());
        server.answer();
        asked();
    }

    // Clean Up

    private List<Boolean> watched(String... keys)
    {
        List<Boolean> watched = new ArrayList<>();
        for (String key : keys)
        {
            ViewingHistory.Record record = ViewingHistory.read(app).get(key);
            watched.add(record != null && record.completed);
        }
        return watched;
    }

    /** Before: the whole show's history went, and Trakt's switch did the same. */
    @Test
    public void onlyTheHistoryOfWhatWentIsCleared() throws Exception
    {
        Video first = episode(1, 1);
        Video second = episode(1, 2);
        LibraryActions.markWatched(app, first, true);
        LibraryActions.markWatched(app, second, true);
        ViewingHistory.awaitWrites();
        String[] both = {"tmdb:tv:700:1:1", "tmdb:tv:700:1:2"};
        assertEquals(ViewingHistory.read(app).keySet().toString(), Arrays.asList(true, true), watched(both));
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up").commit();
        show(first);
        hold(page.row(card(first)), "Delete episode file");
        page.press("delete.cleanup.history");
        page.press("delete.confirm");
        waitForNotice("Deleted");
        page.waitFor(() -> !watched(both).get(0));
        assertEquals("the one that stays is still watched", Arrays.asList(false, true), watched(both));
        assertEquals("Trakt wasn't asked", List.of(), forgotten);

        hold(page.row(card(second)), "Delete episode file");
        page.press("delete.cleanup.trakt");
        page.press("delete.confirm");
        page.waitFor(() -> !forgotten.isEmpty());
        assertEquals(List.of("7000102"), forgotten);
        page.pass(1000);
        ViewingHistory.awaitWrites();
        assertEquals("and here it still counts as watched", Arrays.asList(false, true), watched(both));
    }

    @Test
    public void aFileThatStaysKeepsItsHistory() throws Exception
    {
        Video film = film(FILM, "The Far Shore", 101);
        LibraryActions.markWatched(app, film, true);
        ViewingHistory.awaitWrites();
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up").commit();
        server.refuse("The Far Shore 2160p.mkv", 403);
        movies(film);
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"), "Delete file");
        page.press("delete.cleanup.history");
        page.press("delete.cleanup.trakt");
        page.press("delete.confirm");
        waitForNotice("The Far Shore 2160p.mkv: 127.0.0.1 didn't allow this file to be deleted.");
        page.pass(1000);
        ViewingHistory.awaitWrites();
        assertEquals(List.of(true), watched("tmdb:movie:101"));
        assertEquals(List.of(), forgotten);
    }

    @Test
    public void whenTraktDoesNotAnswerThePageSaysSo() throws Exception
    {
        traktAnswers = false;
        Video film = film(FILM, "The Far Shore", 101);
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up").commit();
        movies(film);
        hold(Review0158Fixture.byDescription(page.pages, "The Far Shore"), "Delete file");
        page.press("delete.cleanup.trakt");
        page.press("delete.confirm");
        waitForNotice("Trakt didn't answer, so some history may be left there. Try again later.");
        assertFalse(listed(FILM));
    }
}
