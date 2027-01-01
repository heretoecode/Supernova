package com.archos.mediacenter.video.requests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.json.JSONArray;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

/** #365: what Radarr and Sonarr are told once a title has gone, and what they report of their disk. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class StopLookingTest
{
    private static final String SHOWS = "[{'id':4,'title':'Copper Coast','year':2011,'tmdbId':700,'monitored':true,"
        + "'statistics':{'sizeOnDisk':41000000000}},{'id':5,'title':'North Window','year':2019}]";
    private static final String EPISODES = "[{'id':40,'seasonNumber':1,'episodeNumber':1,'monitored':true},"
        + "{'id':41,'seasonNumber':1,'episodeNumber':2,'monitored':true},"
        + "{'id':42,'seasonNumber':2,'episodeNumber':1,'monitored':true}]";

    private Application app;
    private FakeServer radarr;
    private FakeServer sonarr;

    @Before
    public void servers() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        radarr = FakeServer.arr("Radarr").connect(app, MediaServer.RADARR);
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR);
    }

    @After
    public void close() throws Exception
    {
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        radarr.close();
        sonarr.close();
    }

    private void nothingIsDeleted()
    {
        for (FakeServer server : List.of(radarr, sonarr))
        {
            assertFalse(server.asked.toString(), server.asked.stream().anyMatch(one -> one.startsWith("DELETE")));
        }
    }

    @Test
    public void radarrStopsLookingForAFilmAndKeepsEverythingElse()
    {
        radarr.says("GET /api/v3/movie", "[{'id':9,'title':'Glass Garden','tmdbId':101,'monitored':true}]")
            .says("PUT /api/v3/movie/editor", 202, "[]");
        assertNull(StopLooking.film(app, 101, "Glass Garden", 2001));
        assertEquals("GET /api/v3/movie?tmdbId=101", radarr.asked.get(0));
        assertEquals("PUT /api/v3/movie/editor", radarr.asked.get(1));
        assertEquals("{\"movieIds\":[9],\"monitored\":false}", radarr.bodies.get(1));
        nothingIsDeleted();
    }

    @Test
    public void aFilmRadarrNeverHadIsNoTroubleAndAServerThatIsDownIs()
    {
        radarr.says("GET /api/v3/movie", "[]");
        assertNull(StopLooking.film(app, 101, "Glass Garden", 2001));
        assertEquals(1, radarr.asked.size());
        radarr.says("GET /api/v3/movie", 500, "{}");
        assertTrue(StopLooking.film(app, 101, "Glass Garden", 2001).length() > 0);
    }

    @Test
    public void sonarrHearsOfTheEpisodesThatWentAndOfTheShowOnlyWhenAllOfItDid()
    {
        sonarr.says("GET /api/v3/series", SHOWS).says("GET /api/v3/episode", EPISODES)
            .says("PUT /api/v3/episode/monitor", 202, "[]").says("PUT /api/v3/series/editor", 202, "[]");
        List<StopLooking.Episode> first = List.of(new StopLooking.Episode(1, 1), new StopLooking.Episode(1, 2));
        assertNull(StopLooking.show(app, 700, "Copper Coast", 2011, first, false));
        assertEquals("GET /api/v3/episode?seriesId=4", sonarr.asked.get(1));
        assertEquals("{\"episodeIds\":[40,41],\"monitored\":false}", sonarr.bodies.get(2));
        assertEquals("the rest goes on being fetched", 3, sonarr.asked.size());

        assertNull(StopLooking.show(app, 700, "Copper Coast", 2011, first, true));
        assertEquals("PUT /api/v3/series/editor", sonarr.asked.get(6));
        assertEquals("{\"seriesIds\":[4],\"monitored\":false}", sonarr.bodies.get(6));
        nothingIsDeleted();
    }

    /** An older Sonarr knows no TMDB numbers. */
    @Test
    public void aShowIsFoundByItsNameAndYearWhereItsNumberIsNotKnown()
    {
        JSONArray shows = new ServerAnswer(200, SHOWS.replace('\'', '"'), null, null).list();
        assertEquals(5, StopLooking.named(shows, 800, "North window", 2019).optInt("id"));
        assertNull("another of that name", StopLooking.named(shows, 800, "North Window", 1975));
        assertNull("it has another number", StopLooking.named(shows, 800, "Copper Coast", 2011));
    }

    @Test
    public void theDiskTheyShareIsCountedOnce()
    {
        String disks = "[{'path':'/','freeSpace':5000000000,'totalSpace':60000000000},"
            + "{'path':'/media','freeSpace':580000000000,'totalSpace':2000000000000}]";
        radarr.says("GET /api/v3/rootfolder", "[{'path':'/media/films'}]").says("GET /api/v3/diskspace", disks)
            .says("GET /api/v3/movie", "[{'id':9,'tmdbId':101,'sizeOnDisk':58200000000},{'id':8,'tmdbId':102}]");
        sonarr.says("GET /api/v3/rootfolder", "[{'path':'/media/tv'}]").says("GET /api/v3/diskspace", disks)
            .says("GET /api/v3/series", SHOWS);
        ServerSpace space = ServerSpace.read(app);
        assertEquals(2_000_000_000_000L, space.total);
        assertEquals(1_420_000_000_000L, space.used());
        assertEquals("Radarr and Sonarr report it", space.said);
        assertTrue(space.holds(true, 101));
        assertFalse("nothing of it there", space.holds(true, 102));
        assertTrue(space.holds(false, 700));
        assertFalse(space.holds(true, 700));

        MediaServer.SONARR.disconnect(app);
        assertEquals("Radarr reports it", ServerSpace.read(app).said);
        MediaServer.RADARR.disconnect(app);
        assertNull(ServerSpace.read(app));
    }

    @Test
    public void onlyTheirVeryOwnFileIsTheirs()
    {
        radarr.says("GET /api/v3/movie", "[{'id':9,'tmdbId':101,'movieFile':{'relativePath':'Glass Garden.mkv',"
            + "'path':'/media/films/Glass Garden (2001)/Glass Garden.mkv','size':2100000000}}]");
        HeldFiles held = HeldFiles.film(app, 101);
        assertTrue(held.has("Glass Garden.mkv", 2_100_000_000L));
        assertFalse("another size", held.has("Glass Garden.mkv", 2_100_000_001L));
        assertFalse("an unknown size", held.has("Glass Garden.mkv", 0));
        assertFalse(held.has("Glass Garden 2.mkv", 2_100_000_000L));
        assertFalse("another film was answered", HeldFiles.film(app, 102).has("Glass Garden.mkv", 2_100_000_000L));
        assertFalse(HeldFiles.film(app, 0).has("Glass Garden.mkv", 2_100_000_000L));
    }
}
