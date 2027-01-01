package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.OutsideActivity;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.requests.PersonActivity;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.archos.mediacenter.video.requests.Discover;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * #364 (DISCOVER_REQUEST.md): Search's titles outside the library and its landing, a person's page, Home › Coming to
 * Your Library and Files › Your Requests, each pressed and pictured, with a made-up Seerr and Sonarr.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DiscoverRequest0163Test
{
    private Application app;
    private FakeServer seerr;
    private FakeServer sonarr;
    private PeopleScreen screen;
    private Snapshot library;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        seerr = FakeServer.seerr().connect(app, MediaServer.SEERR);
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR);
        library = Review0158Fixture.snapshot();
        Discover.forget();
        ComingRail.News.forget();
        ReflectionHelpers.callStaticMethod(Class.forName(FilesPage.class.getPackage().getName() + ".YourRequests"),
                                           "forget");
    }

    @After
    public void tearDown() throws Exception
    {
        if (screen != null)
        {
            screen.close();
        }
        for (MediaServer server : MediaServer.values())
        {
            server.disconnect(app);
        }
        seerr.close();
        sonarr.close();
    }

    private static String day(int ahead)
    {
        return LocalDate.now().plusDays(ahead).toString();
    }

    private static String moment(int days)
    {
        return Instant.now().plus(days, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static String film(int id, String name, String date, String more)
    {
        return "{'id':" + id + ",'mediaType':'movie','title':'" + name + "','releaseDate':'" + date
            + "','backdropPath':'/p" + id + ".jpg','voteAverage':7.4,'voteCount':" + (id % 97 * 100 + 50)
            + ",'genreIds':[53]" + more + "}";
    }

    private static String show(int id, String name, String date, String more)
    {
        return "{'id':" + id + ",'mediaType':'tv','name':'" + name + "','firstAirDate':'" + date
            + "','backdropPath':'/p" + id + ".jpg','voteAverage':8.1,'voteCount':" + (id % 97 * 100 + 50)
            + ",'genreIds':[18]" + more + "}";
    }

    private static String results(String... titles)
    {
        return "{'results':[" + String.join(",", titles) + "]}";
    }

    /** The screen that opened last. */
    private String opened()
    {
        Intent intent = Shadows.shadowOf(app).getNextStartedActivity();
        return intent == null || intent.getComponent() == null ? "" : intent.getComponent().getClassName();
    }

    private static final String COMING = ",'mediaInfo':{'status':3,'requests':[{'id':21,'status':2,'seasons':["
        + "{'seasonNumber':1}]}],'downloadStatus':[{'size':1000,'sizeLeft':570,'episode':{'seasonNumber':1}}]}";

    // Search.

    private PreviewSearch search() throws Exception
    {
        screen = new PeopleScreen("home", library);
        PreviewSearch search = new PreviewSearch(screen.activity(), 0, null);
        screen.show(search);
        PreviewSearchTestAccess.landing(search, new String[][] {{"Drama", "42", ""}, {"Crime", "31", ""},
            {"Comedy", "15", ""}, {"Thriller", "12", ""}}, new String[][] {{"Mara Ellison", "6", ""},
            {"Avery Lindqvist", "5", ""}, {"Sam Okoro", "5", ""}});
        search.resumed();
        screen.settle();
        return search;
    }

    /** `tv/01`: under the library's own results, what Seerr finds elsewhere; OK opens its page. */
    @Test
    public void whatIsNotInTheLibraryIsFoundToo() throws Exception
    {
        long here = library.movies.get(0).onlineId;
        seerr.says("GET /api/v1/search", results(
            film((int) here, "Iron Will", "2018-02-01", ""), film(201, "Iron Harbour", "2024-05-01", ""),
            show(202, "Rust and Iron", "2021-03-04", COMING),
            "{'id':9,'mediaType':'person','name':'Iron Mike'}",
            film(203, "Iron Saints", day(40), ",'mediaInfo':{'status':3,'requests':[{'id':22,'status':2}]}")));
        PreviewSearch search = search();
        PreviewSearchTestAccess.results(search, "iron", new ArrayList<>(
            Arrays.asList(library.movies.get(0).media, library.movies.get(3).media)), null);
        screen.waitFor(() -> screen.text("Iron Harbour") != null);
        assertNotNull(screen.text("Not in Your Library"));
        assertNotNull("its state", screen.text("Downloading 43%"));
        assertNotNull("and what can be asked for", screen.text("Request"));
        assertNull("one that is here stands with the library's own", screen.text("Iron Will"));
        assertNull("people aren't titles", screen.text("Iron Mike"));
        screen.clickable("Iron Harbour").requestFocus();
        screen.settle();
        screen.picture("requests-search");
        while (!opened().isEmpty())
        {
            screen.settle();
        }
        screen.pressText("Iron Harbour");
        assertEquals(OutsideActivity.class.getName(), opened());
    }

    /** `tv/02`: three rows before anything is typed, and not one of them without Seerr. */
    @Test
    public void searchOpensWithWhatThereIsToDiscover() throws Exception
    {
        seerr.says("GET /api/v1/discover/trending", results(
            show(301, "Harbour Nights", "2025-09-01", ""), film(302, "Low Water", "2025-08-01", ""),
            film(303, "Snowline", "2025-07-01", ",'mediaInfo':{'status':3}"), show(304, "The Terrace", "2024-01-01", "")));
        seerr.says("GET /api/v1/discover/movies", results(film(305, "Glass Garden", "2024-02-01", ""),
                                                          film(306, "Iron Harbour", "2024-05-01", "")));
        seerr.says("GET /api/v1/discover/tv", results(show(307, "Rust and Iron", "2021-03-04", COMING),
                                                      show(308, "Copper Coast", "2022-03-04", "")));
        seerr.says("GET /api/v1/discover/movies/upcoming", results(film(309, "Iron Saints", day(40), ""),
                                                                   film(310, "Paper Crown", day(50), "")));
        seerr.says("GET /api/v1/discover/tv/upcoming", results(show(311, "North Window", day(20), ""),
                                                               show(312, "Salt Road", day(60), "")));
        PreviewSearch search = search();
        screen.waitFor(() -> screen.text("Trending This Week") != null);
        assertNotNull(screen.text("Popular"));
        assertNotNull(screen.text("Coming Soon"));
        View first = search.findViewWithTag("search.discover.tv:301");
        assertNotNull(first);
        first.requestFocus();
        screen.settle();
        screen.picture("requests-landing");
        opened();
        first.performClick();
        assertEquals(OutsideActivity.class.getName(), opened());
        // A person in the library has a page of their own now.
        View person = search.findViewWithTag("search.person.Mara Ellison");
        person.requestFocus();
        screen.settle();
        android.widget.ScrollView panel = ReflectionHelpers.getField(search, "guidancePanel");
        assertTrue("it has scrolled", panel.getScrollY() > 0);
        assertTrue("and the column still has the page's height: " + panel.getHeight(), panel.getHeight() > 800);
        View titles = ((ViewGroup) person.getParent()).getChildAt(2);
        android.graphics.Rect seen = new android.graphics.Rect();
        assertTrue("their name and titles are on the screen", titles.getGlobalVisibleRect(seen));
        assertEquals("in whole", titles.getHeight(), seen.height());
        screen.picture("requests-landing-lower");
        person.performClick();
        assertEquals(PersonActivity.class.getName(), opened());
    }

    @Test
    public void withDiscoverOffSearchIsAsItWas() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(Requests.DISCOVER, false).commit();
        search();
        screen.settle();
        Thread.sleep(200);
        screen.settle();
        assertNull(screen.text("Trending This Week"));
        assertTrue("nothing was asked: " + seerr.asked, seerr.asked.isEmpty());
    }

    // A person.

    private void person(int titles) throws Exception
    {
        List<String> cast = new ArrayList<>();
        for (int i = 0; i < titles; i++)
        {
            int year = 2025 - i;
            String as = ",'character':'Part " + (i + 1) + "'" + (i == 1 ? COMING : "");
            cast.add(i == 1 ? show(401 + i, "North Window", year + "-03-01", as)
                            : film(401 + i, "Made-up Film " + (i + 1), year + "-03-01", as));
        }
        cast.add(film((int) library.movies.get(0).onlineId, "Conclave", "2020-01-01", ",'character':'Ruth'"));
        cast.add(film(499, "Snowline", day(80), ",'character':'Elsa'"));
        cast.add("{'id':77,'mediaType':'tv','name':'Late Talk','genreIds':[10767],'character':'Self'}");
        seerr.says("GET /api/v1/search", "{'results':[{'id':88,'mediaType':'person','name':'Ada Morrow'}]}");
        seerr.says("GET /api/v1/person/88", "{'id':88,'name':'Ada Morrow','birthday':'1984-03-03','knownForDepartment':"
            + "'Acting','biography':'Began on stage before her first film role; best known for North Window, and "
            + "directed her first film, The Salt Road, in 2022. Twice nominated for a made-up award, and once for two "
            + "of them together, which she still talks about.'}");
        seerr.says("GET /api/v1/person/88/combined_credits", "{'cast':[" + String.join(",", cast) + "],'crew':["
            + film(498, "The Salt Road", "2022-05-01", ",'job':'Director'") + "]}");
        PreviewLibraryLoader.cached = library;
        screen = new PeopleScreen(Robolectric.buildActivity(
            PersonActivity.class, PersonActivity.intent(app, 0, "Ada Morrow")).setup().visible());
        screen.waitFor(() -> screen.text("All Titles") != null);
    }

    /** `tv/08`: who they are, what is here, what they are known for, and everything else. */
    @Test
    public void aPersonHasAPageOfTheirOwn() throws Exception
    {
        person(6);
        assertEquals("person.button:library", screen.focused());
        assertNotNull(screen.text("Actor · Director · born 3 March 1984 ("));
        assertNotNull(screen.text("In your library: 1"));
        assertNotNull("a talk show is not a part", screen.text("All 9 titles"));
        assertNotNull(screen.text("2020 · as Ruth"));
        assertNotNull(screen.text("not released yet"));
        screen.picture("requests-person");
        screen.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals("here:movie:" + library.movies.get(0).onlineId, screen.focused());
        screen.press("person.button:list");
        assertEquals("title.row:movie:499", screen.focused());
        screen.picture("requests-person-titles");
        opened();
        screen.press(screen.row("title.row:movie:401"));
        assertEquals(OutsideActivity.class.getName(), opened());
        screen.press("person.button:trending");
        assertTrue("the code for Trakt", screen.dialogShowing());
    }

    /** A long career comes a helping at a time, as the remote nears the end. */
    @Test
    public void aLongCareerComesInHelpings() throws Exception
    {
        person(45);
        ViewGroup list = (ViewGroup) screen.row("title.row:movie:499").getParent();
        assertEquals(20, list.getChildCount());
        list.getChildAt(15).requestFocus();
        screen.settle();
        assertEquals(40, list.getChildCount());
        assertTrue(list.getChildAt(15).isFocused());
        list.getChildAt(36).requestFocus();
        screen.settle();
        assertEquals("all of them", 48, list.getChildCount());
    }

    // Home.

    private void requested() throws Exception
    {
        String by = ",'requestedBy':{'displayName':'Alex'},'createdAt':'" + moment(-8) + "'";
        long here = library.movies.get(0).onlineId;
        seerr.says("GET /api/v1/request", "{'results':["
            + "{'id':21,'status':2,'type':'tv','media':{'tmdbId':307,'status':3,'downloadStatus':[{'size':1000,"
            + "'sizeLeft':570,'episode':{'seasonNumber':1}}]},'seasons':[{'seasonNumber':1},{'seasonNumber':2}]" + by
            + "},{'id':22,'status':1,'type':'movie','media':{'tmdbId':309,'status':2}" + by
            + "},{'id':23,'status':2,'type':'movie','media':{'tmdbId':310,'status':3}" + by
            + "},{'id':24,'status':5,'type':'movie','media':{'tmdbId':" + here + ",'status':5,'mediaAddedAt':'"
            + moment(-3) + "'}" + by + "}]}");
        seerr.says("GET /api/v1/tv/307", show(307, "Rust and Iron", "2021-03-04", ""));
        seerr.says("GET /api/v1/movie/309", film(309, "The Iron Bell", "2024-03-04", ""));
        seerr.says("GET /api/v1/movie/310", film(310, "Iron Saints", day(44), ""));
        seerr.says("GET /api/v1/movie/" + here, film((int) here, "Conclave", "2018-03-04", ""));
        sonarr.says("GET /api/v3/calendar", "[{'seasonNumber':4,'episodeNumber':1,'airDateUtc':'" + moment(3)
            + "','hasFile':false,'series':{'title':'Harbour Lights','tmdbId':320}}]");
    }

    /** `tv/09`: what is on its way, right after Continue Watching; one switch, in both places. */
    @Test
    public void homeSaysWhatIsComing() throws Exception
    {
        requested();
        screen = new PeopleScreen("home", library);
        assertNull("nothing is asked before Home is in front", screen.text("Coming to Your Library"));
        screen.pages.setInFront(true);
        screen.waitFor(() -> screen.text("Coming to Your Library") != null);
        View first = screen.row("coming:tv:307");
        first.requestFocus();
        screen.settle();
        assertNotNull(screen.text("Arriving now · Season 1 · 43%"));
        assertNotNull(screen.text(" · S4 E1 · new season"));
        screen.picture("requests-home");
        opened();
        screen.press("coming:tv:307");
        assertEquals(OutsideActivity.class.getName(), opened());
        List<String> order = new ArrayList<>();
        for (PreviewHomeRows.Row row : new PreviewHomeRows(app).rows)
        {
            order.add(row.id);
        }
        assertEquals(Arrays.asList("continue", "coming", "watchnext"), order.subList(0, 3));
        // Hidden in Customise Home is off in Settings, and the other way round.
        PreviewHomeRows model = new PreviewHomeRows(app);
        model.rows.get(1).visible = false;
        model.save();
        screen.settle();
        assertFalse(PreferenceManager.getDefaultSharedPreferences(app).getBoolean(Requests.COMING, true));
        assertNull(screen.text("Coming to Your Library"));
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(Requests.COMING, true).commit();
        screen.settle();
        assertNotNull(screen.text("Coming to Your Library"));
    }

    /** A Home arranged before the row was made has it after Continue Watching, wherever that stands. */
    @Test
    public void anArrangedHomeGetsTheRowWhereItBelongs() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putString("preview_home_rows41",
            "[{'id':'recent','name':'Recently Added'},{'id':'continue','name':'Continue Watching'},"
                .replace('\'', '"') + "{\"id\":\"watchnext\",\"name\":\"Watch Next\"}]").commit();
        List<String> order = new ArrayList<>();
        for (PreviewHomeRows.Row row : new PreviewHomeRows(app).rows)
        {
            order.add(row.id);
        }
        assertEquals(Arrays.asList("recent", "continue", "coming", "watchnext"), order.subList(0, 4));
    }

    // Files.

    /** `tv/12`: the first row of Your Library opens what was asked for; the remote can take one back. */
    @Test
    public void filesKeepsTheListOfRequests() throws Exception
    {
        requested();
        seerr.says("DELETE /api/v1/request/22", 204, "");
        screen = new PeopleScreen("network", library);
        FilesPage page = Review0157RenderTest.find(screen.activity().getWindow().getDecorView(), FilesPage.class);
        screen.tabs().tab(FilesPage.YOUR_LIBRARY).requestFocus();
        screen.settle();
        screen.waitFor(() -> screen.text("3 on their way · 1 arrived in the last 30 days") != null);
        screen.picture("requests-files-door");
        screen.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals("files.row.first", screen.focused());
        screen.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("Down goes on to the figures", screen.tabs().tab(FilesPage.YOUR_LIBRARY).isFocused());
        screen.press("files.row.first");
        assertNotNull(screen.text("Your Library › Your Requests · 3 on their way · from Seerr"));
        assertNotNull(screen.text("Seasons 1 and 2 · requested "));
        assertNotNull(screen.text("Film · arrived "));
        assertNotNull(screen.text("Waiting for approval"));
        assertNotNull("nothing has come because it is not out", screen.text("Out "));
        assertEquals("files.row.first", screen.focused());
        screen.picture("requests-files");
        screen.remote(KeyEvent.KEYCODE_DPAD_DOWN);
        screen.remote(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("title.row.button", screen.focused());
        screen.picture("requests-files-cancel");
        ((ViewGroup) screen.activity().getWindow().getDecorView()).findFocus().performClick();
        screen.waitFor(() -> seerr.asked.contains("DELETE /api/v1/request/22"));
        assertTrue(page.back());
        screen.settle();
        assertNotNull("Back is Your Library", screen.text("Total Library"));
        assertEquals("files.row.first", screen.focused());
    }

    @Test
    public void withoutSeerrFilesHasNoSuchRow() throws Exception
    {
        MediaServer.SEERR.disconnect(app);
        screen = new PeopleScreen("network", library);
        screen.tabs().tab(FilesPage.YOUR_LIBRARY).requestFocus();
        screen.settle();
        assertNull(screen.text("Your Requests"));
    }
}
