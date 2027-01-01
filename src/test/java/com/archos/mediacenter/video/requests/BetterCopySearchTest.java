package com.archos.mediacenter.video.requests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.requests.BetterCopy.Arriving;

import org.json.JSONArray;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.Instant;

/** #366: what is asked of Radarr and Sonarr for a better copy, and what their answers mean. */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28)
public final class BetterCopySearchTest
{
    private static final long ASKED_AT = Instant.parse("2026-12-30T10:00:00Z").toEpochMilli();

    private Application app;
    private FakeServer radarr;
    private FakeServer sonarr;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        radarr = FakeServer.arr("Radarr").connect(app, MediaServer.RADARR).says("POST /api/v3/command", 201, "{}");
        sonarr = FakeServer.arr("Sonarr").connect(app, MediaServer.SONARR).says("POST /api/v3/command", 201, "{}")
            .says("GET /api/v3/series", "[{'id':4,'title':'Copper Coast','tmdbId':700}]");
    }

    @After
    public void close() throws Exception
    {
        MediaServer.RADARR.disconnect(app);
        MediaServer.SONARR.disconnect(app);
        radarr.close();
        sonarr.close();
    }

    @Test
    public void aSeasonIsSearchedForAsOne()
    {
        sonarr.says("GET /api/v3/episodefile", "[{'seasonNumber':1,'qualityCutoffNotMet':true},"
            + "{'seasonNumber':2,'qualityCutoffNotMet':false}]");
        BetterCopy.Asked asked = BetterCopy.season(app, 700, "Copper Coast", 2010, 1);
        assertNull(asked.problem());
        assertEquals(4, asked.id());
        assertEquals("{\"name\":\"SeasonSearch\",\"seriesId\":4,\"seasonNumber\":1}",
                     sonarr.bodies.get(sonarr.bodies.size() - 1));
        assertEquals("These copies are as good as Sonarr has been told to get",
                     BetterCopy.season(app, 700, "Copper Coast", 2010, 2).problem());
    }

    @Test
    public void whatRadarrCannotDoIsSaidPlainly()
    {
        radarr.says("GET /api/v3/movie", "[]");
        assertEquals("Radarr doesn't look after Glass Garden", BetterCopy.film(app, 201, "Glass Garden", 2019).problem());
        radarr.says("GET /api/v3/movie", "[{'id':9,'tmdbId':201,'movieFile':{'qualityCutoffNotMet':false}}]");
        assertEquals("This copy is as good as Radarr has been told to get",
                     BetterCopy.film(app, 201, "Glass Garden", 2019).problem());
        assertFalse(radarr.asked.contains("POST /api/v3/command"));
    }

    private static JSONArray json(String text) throws Exception
    {
        return new JSONArray(text);
    }

    @Test
    public void aSeasonsEpisodesAreCountedTogether() throws Exception
    {
        String queue = "[{'size':100,'sizeleft':0,'seasonNumber':1,'quality':{'quality':{'resolution':1080}}},"
            + "{'size':300,'sizeleft':200,'episode':{'seasonNumber':1}},"
            + "{'size':900,'sizeleft':900,'episode':{'seasonNumber':2}}]";
        assertEquals(new Arriving(50, "1080p"), BetterCopy.arriving(json(queue), 1));
        assertEquals(-1, BetterCopy.arriving(json(queue), 3).percent());
        assertEquals("4K", BetterCopy.arriving(json("[{'size':9,'sizeleft':9,'quality':{'quality':{'resolution':2160}}}]"),
                                               -1).quality());
    }

    @Test
    public void itIsThereOnceItsFileIsNewerThanTheSearch() throws Exception
    {
        radarr.says("GET /api/v3/queue/details", "[]")
            .says("GET /api/v3/movie/9", "{'id':9,'movieFile':{'dateAdded':'2026-12-30T09:59:00Z'}}");
        assertEquals(-1, BetterCopy.arriving(app, 9, -1, ASKED_AT).percent());
        radarr.says("GET /api/v3/movie/9", "{'id':9,'movieFile':{'dateAdded':'2026-12-30T10:20:00Z'}}");
        assertEquals(Arriving.HERE, BetterCopy.arriving(app, 9, -1, ASKED_AT).percent());
        assertTrue(BetterCopy.came(json("[{'seasonNumber':2,'dateAdded':'2026-12-30T11:00:00Z'}]"), 2, ASKED_AT));
        assertFalse(BetterCopy.came(json("[{'seasonNumber':2,'dateAdded':'2026-12-30T11:00:00Z'}]"), 1, ASKED_AT));
        radarr.says("GET /api/v3/queue/details", 500, "{}");
        assertNull("nobody answered", BetterCopy.arriving(app, 9, -1, ASKED_AT));
    }
}
