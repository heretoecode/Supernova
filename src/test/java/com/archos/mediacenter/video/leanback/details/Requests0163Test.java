package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** #364: Details with Seerr connected: a title outside the library, a show with gaps, a collection. Made-up titles. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class Requests0163Test
{
    private static final String SHOW = "{'id':77,'name':'Rust and Iron','firstAirDate':'2021-03-04','seasons':["
        + "{'seasonNumber':1,'episodeCount':4,'airDate':'2021-03-04'},{'seasonNumber':2,'episodeCount':8,"
        + "'airDate':'2023-03-04'},{'seasonNumber':3,'episodeCount':6,'airDate':'2025-03-04'}]";
    private Application app;
    private FakeServer seerr;
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewMoviePage page;
    private TopNavigation shell;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException missing)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        seerr = FakeServer.seerr().connect(app, MediaServer.SEERR);
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        host.windowFocusChanged(true);
        page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, action -> {
        });
        shell = new TopNavigation(host.get(), page, i -> {
        }, page::atTop);
        host.get().setContentView(shell);
    }

    @After
    public void tearDown() throws Exception
    {
        host.pause().stop().destroy();
        for (MediaServer server : MediaServer.values())
        {
            server.disconnect(app);
        }
        seerr.close();
        PreviewAsyncFixtures.drain();
    }

    private void layout()
    {
        for (int i = 0; i < 3; i++)
        {
            shell.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            shell.layout(0, 0, 1920, 1080);
            ShadowLooper.idleMainLooper(60, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    private static void until(BooleanSupplier done) throws Exception
    {
        for (int i = 0; i < 400 && !done.getAsBoolean(); i++)
        {
            ShadowLooper.idleMainLooper();
            Thread.sleep(10);
        }
        ShadowLooper.idleMainLooper();
        assertTrue("it never came", done.getAsBoolean());
    }

    private JSONObject film() throws Exception
    {
        return new JSONObject("{'id':55,'title':'Iron Harbour','release_date':'2024-05-01','runtime':118,"
            + "'vote_average':7.4,'vote_count':2100,'genres':[{'name':'Thriller'},{'name':'Crime'}],'overview':"
            + "'A harbour master finds a cargo that is not on any list, and a town that would rather she had not.'}");
    }

    private void outside(JSONObject details, String kind, int id)
    {
        page.outside();
        page.bindRemote(details, kind, id);
        page.focusInFirstFrame();
        layout();
        ShadowLooper.idleMainLooper();
    }

    private TextView text(String tag)
    {
        return page.findViewWithTag(tag);
    }

    private static View inDialog(String tag)
    {
        Dialog dialog = ShadowDialog.getLatestDialog();
        return dialog == null ? null : dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    /** Frames `03` and `05`, a film: asked for at once, and its Undo takes it back. */
    @Test
    public void aFilmIsAskedForInOnePress() throws Exception
    {
        seerr.says("GET /api/v1/movie/55", "{'id':55,'title':'Iron Harbour','releaseDate':'2024-05-01'}");
        seerr.says("POST /api/v1/request", 201, "{'id':13,'status':2}");
        seerr.says("DELETE /api/v1/request/13", 204, "");
        outside(film(), "movie", 55);
        until(() -> seerr.asked.contains("GET /api/v1/movie/55"));
        assertEquals("Request", text("outside.request").getText().toString());
        assertEquals("Not in your library", text("outside.pill").getText().toString());
        until(() -> ReflectionHelpers.callInstanceMethod(
            ReflectionHelpers.getField(page, "requests"), "title") != null);
        assertTrue("the remote is on Request", text("outside.request").isFocused());
        layout();
        PreviewPagesTest.capture(shell, "requests-film-outside");
        seerr.says("GET /api/v1/movie/55", "{'id':55,'title':'Iron Harbour','releaseDate':'2024-05-01','mediaInfo':"
            + "{'status':3,'requests':[{'id':13,'status':2}]}}");
        text("outside.request").performClick();
        until(() -> inDialog("undo.notice") != null);
        assertTrue(seerr.bodies.contains("{\"mediaType\":\"movie\",\"mediaId\":55}"));
        until(() -> text("outside.pill").getText().toString().equals("Requested"));
        assertEquals("Requested", text("outside.request").getText().toString());
        inDialog("undo.notice.undo").performClick();
        until(() -> seerr.asked.contains("DELETE /api/v1/request/13"));
    }

    /** "Ask before requesting" is one more OK, and Cancel asks for nothing. */
    @Test
    public void itAsksFirstWhereThatIsChosen() throws Exception
    {
        MediaServer.SEERR.askFirst(app, true);
        seerr.says("GET /api/v1/movie/55", "{'id':55,'title':'Iron Harbour','releaseDate':'2024-05-01'}");
        outside(film(), "movie", 55);
        until(() -> ReflectionHelpers.callInstanceMethod(
            ReflectionHelpers.getField(page, "requests"), "title") != null);
        text("outside.request").performClick();
        View cancel = inDialog("semantic:dialog.action.1");
        assertNotNull(cancel);
        cancel.performClick();
        ShadowLooper.idleMainLooper();
        assertFalse(seerr.asked.contains("POST /api/v1/request"));
        MediaServer.SEERR.askFirst(app, false);
    }

    /** Frames `04` and `05`, a show: its seasons are chosen first, the ones that are out ticked. */
    @Test
    public void aShowsSeasonsAreChosenFirst() throws Exception
    {
        seerr.says("GET /api/v1/tv/77", SHOW + "}");
        seerr.says("POST /api/v1/request", 201, "{'id':14,'status':2}");
        JSONObject show = new JSONObject("{'id':77,'name':'Rust and Iron','first_air_date':'2021-03-04',"
            + "'number_of_seasons':3,'genres':[{'name':'Drama'}],'overview':'Two brothers inherit a failing shipyard,"
            + " and the debts that came with it.'}");
        outside(show, "tv", 77);
        until(() -> ReflectionHelpers.callInstanceMethod(
            ReflectionHelpers.getField(page, "requests"), "title") != null);
        text("outside.request").performClick();
        ShadowLooper.idleMainLooper();
        TextView send = (TextView) inDialog("request.foot.0");
        assertEquals("Request 3 seasons", send.getText().toString());
        inDialog("request.season.3").performClick();
        assertEquals("Request 2 seasons", send.getText().toString());
        inDialog("request.season.2").requestFocus();
        picture(shell, "requests-seasons");
        seerr.says("GET /api/v1/tv/77", SHOW + ",'mediaInfo':{'status':3,'requests':[{'id':14,'status':2,'seasons':["
            + "{'seasonNumber':1},{'seasonNumber':2}]}],'downloadStatus':[{'size':1000,'sizeLeft':570,"
            + "'timeLeft':'00:18:10','episode':{'seasonNumber':1}}]}}");
        send.performClick();
        until(() -> inDialog("undo.notice") != null);
        assertTrue(seerr.bodies.contains("{\"mediaType\":\"tv\",\"mediaId\":77,\"seasons\":[1,2]}"));
        until(() -> text("outside.request").getText().toString().equals("Season 1 · 43% · about 20 min"));
        assertEquals("Downloading · 43%", text("outside.pill").getText().toString());
        layout();
        PreviewPagesTest.capture(shell, "requests-show-asked");
    }

    private static Episode episode(int season, int number)
    {
        int id = season * 100 + number;
        return new Episode(id, id, season, number, "Episode " + number, 0, 0, "", "Synopsis", "Rust and Iron",
                           "/made-up/" + id, null, null, 0, 52 * 60_000, 0, 0, false, false, false, false, 0, 0, 1920,
                           1080, null, null, null, null, 0, 1, 1000);
    }

    private static JSONArray episodes(int count, String month) throws Exception
    {
        JSONArray all = new JSONArray();
        for (int i = 1; i <= count; i++)
        {
            all.put(new JSONObject().put("episode_number", i).put("name", "Episode " + i)
                        .put("air_date", month + "-" + (10 + i)));
        }
        return all;
    }

    private void enrich(PreviewDetailsData.Result with)
    {
        ReflectionHelpers.callInstanceMethod(page, "applyEnrichment",
            ClassParameter.from(PreviewDetailsData.Result.class, with),
            ClassParameter.from(int.class, (Integer) ReflectionHelpers.getField(page, "enrichmentGeneration")));
    }

    /** Frame `06`: what a season lacks is there in grey, with one line that asks for it. */
    @Test
    public void aShowsGapsCanBeAskedFor() throws Exception
    {
        seerr.says("GET /api/v1/tv/77", SHOW + ",'mediaInfo':{'tvdbId':900,'seasons':[{'seasonNumber':1,'status':5},"
            + "{'seasonNumber':2,'status':4}]}}");
        seerr.says("POST /api/v1/request", 202, "{'message':'No seasons available to request'}");
        FakeServer sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR);
        sonarr.says("GET /api/v3/series", "[{'id':5,'title':'Rust and Iron','tvdbId':900}]");
        sonarr.says("GET /api/v3/episode", "[{'id':501,'seasonNumber':2,'episodeNumber':3,'hasFile':true},"
            + "{'id':502,'seasonNumber':2,'episodeNumber':4,'hasFile':false},"
            + "{'id':503,'seasonNumber':3,'episodeNumber':4,'hasFile':false}]");
        sonarr.says("PUT /api/v3/episode/monitor", 202, "[]");
        sonarr.says("POST /api/v3/command", 201, "{'id':1}");
        Tvshow show = new Tvshow(7, "Rust and Iron", null, 2, 7, 0, null);
        page.bindShow(show, () -> {
        });
        Map<Integer, List<Episode>> here = new TreeMap<>();
        for (int i = 1; i <= 4; i++)
        {
            here.computeIfAbsent(1, none -> new ArrayList<>()).add(episode(1, i));
        }
        for (int i = 1; i <= 3; i++)
        {
            here.computeIfAbsent(2, none -> new ArrayList<>()).add(episode(2, i));
        }
        page.setSeasons(here);
        PageRequests requests = ReflectionHelpers.getField(page, "requests");
        requests.of("tv", 77, false);
        until(() -> requests.title() != null);
        assertNull("nothing is said before TMDB has listed the episodes", page.findViewWithTag("gap:2"));
        PreviewDetailsData.Result listed = new PreviewDetailsData.Result();
        listed.details = new JSONObject("{'id':77,'name':'Rust and Iron'}");
        listed.episodes.put(1, episodes(4, "2021-03"));
        listed.episodes.put(2, episodes(8, "2023-03"));
        listed.episodes.put(3, episodes(6, "2025-03"));
        enrich(listed);
        layout();
        ShadowLooper.idleMainLooper();
        GapRow rest = page.findViewWithTag("gap:2");
        assertNotNull(rest);
        assertEquals("Request the rest of Season 2, Episodes 4–8 · Seerr asks Sonarr for what's missing, Request",
                     rest.getContentDescription().toString());
        assertEquals("Request Season 3, 6 episodes · 2025, Request",
                     page.findViewWithTag("gap:3").getContentDescription().toString());
        assertNull("Season 1 is all here", page.findViewWithTag("gap:1"));
        page.findViewWithTag("section:Episodes").requestFocus();
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("Down from Season 2's cards is its line", rest.isFocused());
        layout();
        PreviewPagesTest.capture(shell, "requests-gaps");
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        layout();
        assertFalse(rest.isFocused());
        key(KeyEvent.KEYCODE_DPAD_UP);
        assertTrue("and Up comes back to it", rest.isFocused());
        rest.performClick();
        until(() -> sonarr.asked.contains("POST /api/v3/command"));
        assertTrue(sonarr.bodies.contains("{\"name\":\"EpisodeSearch\",\"episodeIds\":[502]}"));
        sonarr.close();
    }

    private void key(int code)
    {
        shell.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        shell.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        layout();
        ShadowLooper.idleMainLooper();
    }

    /** Frame `07`: the rest of a film's story, here or not. */
    @Test
    public void aFilmsCollectionSaysWhatIsMissing() throws Exception
    {
        seerr.says("GET /api/v1/collection/9", "{'id':9,'parts':[{'id':72,'title':'Iron Coast II','releaseDate':"
            + "'2021-02-01'},{'id':71,'title':'Iron Coast','releaseDate':'2019-02-01'},{'id':73,'title':"
            + "'Iron Coast: Tides','releaseDate':'2023-02-01'},{'id':74,'title':'Iron Coast: Final','releaseDate':"
            + "'2026-02-01','mediaInfo':{'status':3}}]}");
        outside(film(), "movie", 71);
        PreviewDetailsData.Result listed = new PreviewDetailsData.Result();
        listed.details = new JSONObject("{'id':71,'title':'Iron Coast','belongs_to_collection':{'id':9,"
            + "'name':'The Iron Coast Collection'}}");
        enrich(listed);
        until(() -> page.findViewWithTag("title:movie:74") != null);
        ShadowLooper.idleMainLooper();
        page.findViewWithTag("section:More Like This").requestFocus();
        layout();
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(page.findViewWithTag("title:movie:71").isFocused());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(page.findViewWithTag("title:movie:73").isFocused());
        PreviewPagesTest.capture(shell, "requests-collection");
        assertTrue(words(page).contains("The Iron Coast Collection · 0 of 4 in your library"));
    }

    /** With the panel that is open over it. */
    private static void picture(View page, String name) throws Exception
    {
        PreviewPagesTest.captureDialog(page, name);
    }

    private static String words(View view)
    {
        StringBuilder all = new StringBuilder();
        if (view instanceof TextView)
        {
            all.append(((TextView) view).getText()).append('\n');
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            all.append(words(((ViewGroup) view).getChildAt(i)));
        }
        return all.toString();
    }

    /** Without Seerr the page is as it was. */
    @Test
    public void withoutSeerrNothingIsAdded() throws Exception
    {
        MediaServer.SEERR.disconnect(app);
        seerr.asked.clear();
        Tvshow show = new Tvshow(7, "Rust and Iron", null, 2, 7, 0, null);
        page.bindShow(show, () -> {
        });
        PageRequests requests = ReflectionHelpers.getField(page, "requests");
        requests.of("tv", 77, false);
        ShadowLooper.idleMainLooper();
        Thread.sleep(100);
        ShadowLooper.idleMainLooper();
        assertEquals(List.of(), seerr.asked);
        assertNull(requests.title());
    }
}
