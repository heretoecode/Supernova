package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.requests.FakeServer;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.Requests;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * #365 (ARR_SPACE_NIGHT.md, `ideas-v1/tv/05`): what deleting tells Radarr and Sonarr, and when: made-up files on a
 * made-up server, over a real library, with a made-up Radarr and Sonarr.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class RemovingTold0163Test
{
    private static final String FILM = "Films/Glass Garden.mkv";
    private static final String TV = "TV/Copper Coast ";

    private Application app;
    private ServedFolder server;
    private FakeServer radarr;
    private FakeServer sonarr;
    private PeopleScreen page;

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
        RealLibrary.folders(server.at("Films"), server.at("TV"));
        radarr = FakeServer.arr("Radarr").connect(app, MediaServer.RADARR)
            .says("GET /api/v3/movie", "[{'id':9,'title':'Glass Garden','tmdbId':101,'monitored':true}]")
            .says("PUT /api/v3/movie/editor", 202, "[]");
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR)
            .says("GET /api/v3/series", "[{'id':4,'title':'Copper Coast','tmdbId':700}]")
            .says("GET /api/v3/episode", "[{'id':40,'seasonNumber':1,'episodeNumber':1},"
                + "{'id':41,'seasonNumber':1,'episodeNumber':2},{'id':42,'seasonNumber':2,'episodeNumber':1}]")
            .says("PUT /api/v3/episode/monitor", 202, "[]").says("PUT /api/v3/series/editor", 202, "[]");
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        radarr.close();
        sonarr.close();
        server.close();
        Departures.clearForTest();
    }

    private void movies(Video... films)
    {
        List<Entry> files = new ArrayList<>();
        for (Video film : films)
        {
            Entry file = new Entry(film, System.currentTimeMillis() / 1000, 0, "Drama");
            file.measured = true;
            files.add(file);
        }
        page = new PeopleScreen("movies", PreviewLibraryLoader.build(files, new ArrayList<>()));
        PageInFront.arrived((FragmentActivity) page.activity());
    }

    private void asked() throws Exception
    {
        page.waitFor(() -> page.find("delete.warning") != null);
        page.settle();
    }

    private void deleteFilm() throws Exception
    {
        View card = poster();
        assertTrue(card.requestFocus());
        page.settle();
        assertTrue(card.performLongClick());
        page.settle();
        page.pressText("Delete file");
        asked();
    }

    private View poster()
    {
        return Review0158Fixture.byDescription(page.pages, "Glass Garden");
    }

    private String told()
    {
        View notice = page.activity().findViewById(android.R.id.content).findViewWithTag("preview-notice");
        return notice == null ? null : ((TextView) notice).getText().toString();
    }

    private void tell(String what)
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putString(Requests.TELL, what).commit();
    }

    @Test
    public void undoLeavesTheFilmWhereItWasAndNobodyHearsOfIt() throws Exception
    {
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        deleteFilm();
        assertEquals("delete.keep", page.focused());
        assertEquals("Tell Radarr to stop looking for it, On",
                     page.row("delete.cleanup.server").getContentDescription().toString());
        page.picture("space-i05-remove-question");
        page.focus("Delete file");
        assertEquals("You have 6 seconds to undo it.", ((TextView) page.row("delete.undone")).getText().toString());
        page.press("delete.confirm");
        assertNull("its poster goes at once", poster());
        assertNotNull(page.text("Radarr will be told to stop looking for it"));
        page.picture("space-i05-undo");
        assertTrue("its file is still there", server.has(FILM));
        page.press("undo.notice.undo");
        assertNotNull("its poster is back", poster());
        page.pass(8000);
        assertTrue(server.has(FILM));
        assertEquals(List.of(), radarr.asked);
    }

    @Test
    public void onceTheNoticeHasGoneTheFilmDoesAndThenRadarrHears() throws Exception
    {
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        deleteFilm();
        page.press("delete.confirm");
        assertEquals(List.of(), radarr.asked);
        page.press("undo.notice.understood");
        page.waitFor(() -> radarr.asked.size() == 2);
        assertFalse(server.has(FILM));
        assertEquals("{\"movieIds\":[9],\"monitored\":false}", radarr.bodies.get(1));
        page.waitFor(() -> "Deleted".equals(told()));
    }

    @Test
    public void withTheSwitchOffOrNothingToTellRadarrHearsNothing() throws Exception
    {
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        tell(Requests.TELL_NOTHING);
        deleteFilm();
        assertNull("it isn't even asked", page.find("delete.cleanup.server"));
        page.press("delete.keep");
        tell(Requests.TELL_ASK);
        deleteFilm();
        assertEquals("Tell Radarr to stop looking for it, Off",
                     page.row("delete.cleanup.server").getContentDescription().toString());
        page.press("delete.confirm");
        assertNull(page.text("Radarr will be told to stop looking for it"));
        page.press("undo.notice.understood");
        page.waitFor(() -> "Deleted".equals(told()));
        assertFalse(server.has(FILM));
        assertEquals(List.of(), radarr.asked);
    }

    @Test
    public void whenRadarrDoesNotAnswerTheFilmHasGoneAndTheNoticeSaysSo() throws Exception
    {
        radarr.says("GET /api/v3/movie", 500, "{}");
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        deleteFilm();
        page.press("delete.confirm");
        page.press("undo.notice.understood");
        page.waitFor(() -> told() != null && told().startsWith("Radarr wasn't told, so it may fetch it again"));
        assertFalse(server.has(FILM));
    }

    private Video episode(int season, int number) throws Exception
    {
        return RealLibrary.episode(server.add(TV + "S0" + season + "E0" + number + ".mkv"), "Copper Coast", 700,
                                   season, number);
    }

    /** One watched season of two: Sonarr goes on with the other. */
    @Test
    public void sonarrHearsOfTheEpisodesOfASeasonAndOfTheShowWhenItIsWhole() throws Exception
    {
        Video first = episode(1, 1);
        episode(1, 2);
        episode(2, 1);
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        long show = RealLibrary.show(first.getFileUri().toString());
        Deletion.ofSeasons(page.activity(), show, Set.of(1), "Copper Coast, Season 1");
        asked();
        assertEquals("Tell Sonarr to stop looking for them, On",
                     page.row("delete.cleanup.server").getContentDescription().toString());
        page.press("delete.confirm");
        page.press("undo.notice.understood");
        page.waitFor(() -> sonarr.asked.size() == 3);
        assertEquals("{\"episodeIds\":[40,41],\"monitored\":false}", sonarr.bodies.get(2));
        page.waitFor(() -> "Deleted".equals(told()));
        assertEquals(List.of("Copper Coast S02E01.mkv"), server.in("TV"));

        sonarr.asked.clear();
        sonarr.bodies.clear();
        Tvshow rest = new Tvshow(show, "Copper Coast", null, 1, 1, 0, first.getFileUri().toString());
        Deletion.of(page.activity(), rest, "Copper Coast");
        asked();
        page.press("delete.confirm");
        page.press("undo.notice.understood");
        page.waitFor(() -> sonarr.asked.size() == 4);
        assertEquals("{\"seriesIds\":[4],\"monitored\":false}", sonarr.bodies.get(3));
        page.waitFor(() -> server.in("TV").isEmpty());
    }

    /** Without either server everything is as it was: no switch, no Undo, at once. */
    @Test
    public void withoutTheServersNothingHasChanged() throws Exception
    {
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        movies(RealLibrary.film(server.add(FILM), "Glass Garden", 101));
        deleteFilm();
        assertNull(page.find("delete.cleanup.server"));
        assertEquals("This can't be undone.", ((TextView) page.row("delete.undone")).getText().toString());
        page.press("delete.confirm");
        assertNull(page.find("undo.notice.undo"));
        page.waitFor(() -> "Deleted".equals(told()));
        assertFalse(server.has(FILM));
    }
}
