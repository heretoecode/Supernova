package com.archos.mediacenter.video.leanback.homescreen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;
import androidx.tvprovider.media.tv.TvContractCompat.PreviewPrograms;
import androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitchAccess;
import com.archos.mediacenter.video.player.PrivateMode;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;
import java.util.Set;

/** #78: which rows and titles are on the Shield's home screen, for whom, and what somebody's no there does. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class HomeScreenUpdateTest
{
    private static final String RECENT = "Supernova · Recently Added";
    private Application app;
    private SharedPreferences prefs;
    private FakeHomeScreen android;
    private Snapshot library;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().commit();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PeopleScreen.ready();
        People.reread();
        android = FakeHomeScreen.install();
        library = PeopleScreen.madeUp();
        HomeScreen.asking = null;
    }

    @After
    public void nobodyIsHiding() throws Exception
    {
        FakeHomeScreen.quiet();
        PrivateMode.setActive(app, false);
    }

    private void update()
    {
        HomeScreenUpdate.run(app, new HomeScreenStore(app), library, "test");
    }

    private void choose(String... rows)
    {
        prefs.edit().putStringSet(HomeScreen.ROWS, Set.of(rows)).commit();
    }

    /** The first update, and Android's yes to the rows it made. */
    private void updateAndAllow()
    {
        update();
        android.rowNames().forEach(android::allow);
    }

    @Test
    public void recentlyAddedIsThereWithTwentyTitlesInHomesOrder()
    {
        updateAndAllow();
        assertEquals(List.of(RECENT), android.rowNames());
        List<ContentValues> titles = android.titles(RECENT);
        assertEquals("20 of the 21 that nobody has started", 20, titles.size());
        assertEquals("Conclave", titles.get(0).getAsString(PreviewPrograms.COLUMN_TITLE));
        assertEquals("Flow", titles.get(1).getAsString(PreviewPrograms.COLUMN_TITLE));
        assertEquals("Film", titles.get(0).getAsString(PreviewPrograms.COLUMN_SHORT_DESCRIPTION));
        assertEquals("TV show", titles.get(19).getAsString(PreviewPrograms.COLUMN_SHORT_DESCRIPTION));
        assertEquals("started ones are in Play Next", -1, android.names(RECENT).indexOf("Anora"));
        String opens = titles.get(0).getAsString(PreviewPrograms.COLUMN_INTENT_URI);
        assertTrue(opens, opens.contains("HomeScreenOpen") && opens.contains("S.key=v1;"));
    }

    @Test
    public void everyPictureIsOneTheHomeScreenCanRead() throws Exception
    {
        updateAndAllow();
        Uri picture = Uri.parse(android.titles(RECENT).get(0).getAsString(PreviewPrograms.COLUMN_POSTER_ART_URI));
        assertEquals("content", picture.getScheme());
        assertEquals(app.getPackageName() + ".homescreen", picture.getAuthority());
        assertTrue(picture.getLastPathSegment(), picture.getLastPathSegment().matches("[0-9a-f]{40}\\.jpg"));
    }

    @Test
    public void playNextHoldsTheFilmHalfWayThroughAndTheEpisode()
    {
        update();
        assertEquals(List.of("Anora", "Slow Horses"), android.playNextTitles().stream().sorted().toList());
        ContentValues film = android.playNext("Anora");
        assertEquals(WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE,
                     (int) film.getAsInteger(WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE));
        assertEquals(42 * 60_000, (int) film.getAsInteger(WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS));
        assertEquals(102 * 60_000, (int) film.getAsInteger(WatchNextPrograms.COLUMN_DURATION_MILLIS));
        String line = film.getAsString(PreviewPrograms.COLUMN_SHORT_DESCRIPTION);
        assertTrue(line, line.endsWith(" left"));
        ContentValues episode = android.playNext("Slow Horses");
        assertEquals("S2 E3 · 29 min left", episode.getAsString(PreviewPrograms.COLUMN_SHORT_DESCRIPTION));
        assertEquals("2", episode.getAsString(WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER));
        assertEquals("3", episode.getAsString(WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER));
        String plays = episode.getAsString(PreviewPrograms.COLUMN_INTENT_URI);
        assertTrue(plays, plays.contains("l.video=100203;"));
    }

    @Test
    public void onlyOverTwoMinutesAndUnderNinetyPercent()
    {
        assertFalse("a minute in", HomeScreenUpdate.carriesOn(film(60_000), 0));
        assertTrue(HomeScreenUpdate.carriesOn(film(121_000), 0));
        assertTrue(HomeScreenUpdate.carriesOn(film(89 * 60_000), 0));
        assertFalse("the credits", HomeScreenUpdate.carriesOn(film(91 * 60_000), 0));
        assertFalse("a show nobody has begun", HomeScreenUpdate.carriesOn(episode(0), 0));
        assertTrue("its next episode", HomeScreenUpdate.carriesOn(episode(0), 4));
    }

    private static Entry film(int resume)
    {
        return new Entry(new Movie(1, "/storage/Film.mkv", "Film", 1, "", 2020, 7, "", null, 100 * 60_000, resume, 0, 0,
                                   false, false, false, false, 1, 1, 1920, 1080, null, null, null, null, 0, 1, 1000,
                                   0), 1, 0, "Drama");
    }

    private static Entry episode(int resume)
    {
        return new Entry(new Episode(5, 9, 1, 5, "Episode 5", 0, 0, "", "", "Show", "/storage/ep.mkv", null, null,
                                     2_700_000, resume, 0, 0, false, false, false, false, 1, 100, 1920, 1080, null,
                                     null, null, null, 0, 1, 1000), 1, 9, "Drama");
    }

    @Test
    public void aSecondUpdateWritesNothing()
    {
        updateAndAllow();
        int before = android.writes;
        update();
        assertEquals(before, android.writes);
        assertEquals(Set.of("recent"), HomeScreen.rows(prefs));
    }

    @Test
    public void aRowAndroidNeverShowedTurnsItselfOff()
    {
        update();
        update();
        assertTrue(android.rowNames().isEmpty());
        assertTrue(HomeScreen.rows(prefs).isEmpty());
        update();
        assertTrue("and stays away", android.rowNames().isEmpty());
    }

    @Test
    public void aRowAndroidIsBeingAskedAboutIsLeftAlone()
    {
        HomeScreen.asking = "recent";
        update();
        update();
        assertEquals(List.of(RECENT), android.rowNames());
        assertEquals(Set.of("recent"), HomeScreen.rows(prefs));
    }

    @Test
    public void aRowTakenOffOnTheShieldTurnsItsSwitchOff()
    {
        choose("recent", "watched");
        library.watched.add(library.movies.get(2));
        updateAndAllow();
        update();
        android.takeOff("Supernova · Recently Watched");
        update();
        assertEquals(List.of(RECENT), android.rowNames());
        assertEquals(Set.of("recent"), HomeScreen.rows(prefs));
    }

    @Test
    public void aTitleTakenOutOfPlayNextComesBackOnceWatchedAgain()
    {
        library.continuingMovies.get(0).playedAt = 1_778_000_500L;
        update();
        android.takeOut("Anora");
        update();
        assertEquals(List.of("Slow Horses"), android.playNextTitles());
        update();
        assertEquals("still out", List.of("Slow Horses"), android.playNextTitles());
        library.continuingMovies.get(0).playedAt = 1_778_090_000L;
        update();
        assertEquals(2, android.playNextTitles().size());
    }

    /** Check 14: taken out, then watched on before Supernova had looked again: it stayed out for good. */
    @Test
    public void aTitleWatchedStraightAfterItWasTakenOutComesBackToo()
    {
        library.continuingMovies.get(0).playedAt = 1_778_000_500L;
        update();
        android.takeOut("Anora");
        library.continuingMovies.get(0).playedAt = 1_778_090_000L;
        update();
        assertEquals(2, android.playNextTitles().size());
        assertEquals("and it can be seen", Integer.valueOf(1),
                     android.playNext("Anora").getAsInteger(WatchNextPrograms.COLUMN_BROWSABLE));
        update();
        assertEquals("and stays", 2, android.playNextTitles().size());
    }

    @Test
    public void aTitleThatIsFinishedOrGoneLeavesPlayNext()
    {
        update();
        library.continuingMovies.clear();
        update();
        assertEquals(List.of("Slow Horses"), android.playNextTitles());
        library.continuingShows.clear();
        update();
        assertTrue(android.playNextTitles().isEmpty());
    }

    @Test
    public void offKeepsPlayNextEmpty()
    {
        updateAndAllow();
        prefs.edit().putBoolean(HomeScreen.PLAY_NEXT, false).commit();
        update();
        assertTrue(android.playNextTitles().isEmpty());
        assertEquals("the row stays", 1, android.channels.size());
    }

    @Test
    public void rowsStandInHomesOrderAndTraktListsAreNotAmongThem()
    {
        choose("popular", "watched", "recent", "watchnext");
        List<String> names = HomeScreenRows.of(app, com.archos.mediacenter.video.leanback.PreviewHomeRows.toRead(app))
            .stream().map(row -> row.name).toList();
        assertEquals("Something for Tonight", names.get(0));
        assertTrue(names.indexOf("Hidden Gems") < names.indexOf("Watch Next"));
        assertFalse("it is Play Next", names.contains("Continue Watching"));
        assertTrue(names.indexOf("Recently Added") < names.indexOf("Recently Watched"));
        assertEquals("4 rows", HomeScreenRows.count(app));
        choose();
        assertEquals("None", HomeScreenRows.count(app));
        choose("recent");
        assertEquals("1 row", HomeScreenRows.count(app));
    }

    /** Hidden titles and "Only for" of users and tags hold here too: a child's shelf in the living room. */
    @Test
    public void whatAUserMayNotSeeNeverGetsThere()
    {
        People people = People.of(app);
        Person robin = people.addPerson("Robin", "Rocket");
        people.giveTo(List.of(Titles.of(library.movies.get(0))), robin.id, true);
        update();
        assertFalse("Conclave is Robin's", android.names(RECENT).contains("Conclave"));
        assertTrue(android.names(RECENT).contains("Flow"));
    }

    @Test
    public void rowsForOneUserShowTheirsWhileAnotherWatches()
    {
        People people = People.of(app);
        Person robin = people.addPerson("Robin", "Rocket");
        people.giveTo(List.of(Titles.of(library.movies.get(0))), robin.id, true);
        prefs.edit().putString(HomeScreen.FOR, Long.toString(robin.id)).commit();
        library.watched.add(library.movies.get(2));
        choose("recent", "watched");
        update();
        assertTrue("Robin's film is there", android.names(RECENT).contains("Conclave"));
        assertEquals("nobody else's Play Next under Robin's name", List.of(), android.playNextTitles());
        assertEquals("what Robin watched isn't known now", List.of(RECENT), android.rowNames());
        assertTrue(android.titles(RECENT).get(0).getAsString(PreviewPrograms.COLUMN_INTENT_URI)
                       .contains("l.user=" + robin.id + ";"));
        for (ContentValues title : android.titles(RECENT))
        {
            String line = title.getAsString(PreviewPrograms.COLUMN_SHORT_DESCRIPTION);
            assertTrue("no progress of somebody else's: " + line, line.equals("Film") || line.equals("TV show"));
        }
    }

    @Test
    public void whoeverWatchedLastIsWhoTheRowsAreFor()
    {
        People people = People.of(app);
        Person robin = people.addPerson("Robin", "Rocket");
        Person first = people.user(Person.FIRST);
        assertEquals(first.id, HomeScreenUpdate.rowsFor(people, HomeScreen.WHOEVER, first).id);
        assertEquals(robin.id, HomeScreenUpdate.rowsFor(people, HomeScreen.WHOEVER, robin).id);
        assertEquals(robin.id, HomeScreenUpdate.rowsFor(people, Long.toString(robin.id), first).id);
        assertEquals("a user who has gone", first.id, HomeScreenUpdate.rowsFor(people, "77", first).id);
    }

    @Test
    public void privateModeAndGuestLeaveItAsItIs()
    {
        updateAndAllow();
        int before = android.writes;
        PrivateMode.setActive(app, true);
        HomeScreen.now(app, "test");
        PrivateMode.setActive(app, false);
        Person guest = People.of(app).addGuest();
        UserSwitchAccess.now(app, guest.id);
        HomeScreen.now(app, "test");
        assertEquals(before, android.writes);
    }

    @Test
    public void switchedOffEverythingGoes()
    {
        updateAndAllow();
        prefs.edit().putBoolean(HomeScreen.ON, false).commit();
        HomeScreen.now(app, "test");
        assertTrue(android.channels.isEmpty());
        assertTrue(android.playNext.isEmpty());
        assertNull(prefs.getStringSet(HomeScreen.SHOWN, null));
        assertEquals("which rows were chosen is kept", Set.of("recent"), HomeScreen.rows(prefs));
    }

    @Test
    public void whatChangesWhileTheLibraryIsBeingReadGetsItsOwnUpdate() throws Exception
    {
        updateAndAllow();
        SlowLibrary slow = SlowLibrary.install();
        HomeScreen.soon(app, "test", 0);
        slow.waitUntilRead();
        prefs.edit().putBoolean(HomeScreen.ON, false).commit();
        HomeScreen.settingChanged(app);
        slow.done();
        SlowLibrary.waitFor(() -> android.channels.isEmpty());
        assertTrue(android.playNext.isEmpty());
    }

    @Test
    public void aBoxWithoutSuchAHomeScreenGoesOnAsBefore()
    {
        android.broken = true;
        prefs.edit().putBoolean(HomeScreen.ON, false).commit();
        HomeScreen.now(app, "test");
        android.broken = false;
        assertTrue(android.channels.isEmpty());
    }
}
