package com.archos.mediacenter.video.requests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** #364: what Seerr says of a title, in the one pill's words; asking for it, and taking that back. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public final class SeerrTest
{
    private static final LocalDate TODAY = LocalDate.now();
    private Application app;
    private FakeServer seerr;

    @Before
    public void setUp() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        seerr = FakeServer.seerr();
        seerr.connect(app, MediaServer.SEERR);
    }

    @After
    public void tearDown() throws Exception
    {
        for (MediaServer server : MediaServer.values())
        {
            server.disconnect(app);
        }
        seerr.close();
    }

    private static String pill(String media, LocalDate released) throws Exception
    {
        JSONObject info = media == null ? null : new JSONObject(media.replace('\'', '"'));
        return TitleState.of(info, String.valueOf(released), TODAY).words();
    }

    @Test
    public void onePillSaysWhereATitleStands() throws Exception
    {
        LocalDate past = TODAY.minusYears(1);
        LocalDate soon = TODAY.plusDays(40);
        assertEquals("Request", pill(null, past));
        assertEquals("Request", pill("{'status':1}", past));
        assertEquals(TitleState.out(soon), pill(null, soon));
        assertEquals("Waiting for approval", pill("{'status':2}", past));
        assertEquals("Requested", pill("{'status':3}", past));
        assertEquals("Requested", pill("{'status':4,'requests':[{'status':2}]}", past));
        assertEquals("Arrived", pill("{'status':5}", past));
        assertEquals("Downloading · 43%", pill("{'status':3,'downloadStatus':[{'size':1000,'sizeLeft':640,"
            + "'timeLeft':'00:18:40'},{'size':1000,'sizeLeft':500,'timeLeft':'00:02:00'}]}", past));
        TitleState coming = TitleState.of(new JSONObject("{\"downloadStatus\":[{\"size\":10,\"sizeLeft\":5,"
            + "\"timeLeft\":\"00:18:40\"}]}"), "", TODAY);
        assertEquals("about 20 min", coming.left());
        assertEquals(26 * 60 + 4, TitleState.minutes("1.02:03:04"));
        assertTrue(coming.onItsWay());
    }

    @Test
    public void aShowIsAskedForByItsSeasonsAndTakenBack()
    {
        seerr.says("GET /api/v1/tv/77", "{'id':77,'name':'Rust and Iron','firstAirDate':'2021-03-04','seasons':["
            + "{'seasonNumber':0,'episodeCount':3},{'seasonNumber':1,'episodeCount':8,'airDate':'2021-03-04'},"
            + "{'seasonNumber':2,'episodeCount':8,'airDate':'2023-03-04'}],'mediaInfo':{'status':3,'requests':["
            + "{'id':12,'status':2,'seasons':[{'seasonNumber':1,'status':2}]}]}}");
        seerr.says("POST /api/v1/request", 201, "{'id':13,'status':2}");
        seerr.says("DELETE /api/v1/request/13", 204, "");
        SeerrTitle show = Seerr.title(app, SeerrTitle.SHOW, 77);
        assertEquals(2, show.seasons.size());
        assertEquals("Requested", show.season(1).words());
        assertTrue(show.season(2).free());
        assertEquals(Arrays.asList(12), show.requests);
        Seerr.Sent sent = Seerr.request(app, SeerrTitle.SHOW, 77, Arrays.asList(2));
        assertEquals(13, sent.request);
        assertEquals("{\"mediaType\":\"tv\",\"mediaId\":77,\"seasons\":[2]}", seerr.bodies.get(1));
        assertNull(Seerr.cancel(app, Arrays.asList(13)));
        assertEquals("DELETE /api/v1/request/13", seerr.asked.get(2));
    }

    @Test
    public void aRefusalSaysWhyInPlainWords()
    {
        seerr.says("POST /api/v1/request", 403, "{'message':'Movie Quota exceeded.'}");
        assertEquals("Seerr says: Movie Quota exceeded.", Seerr.request(app, SeerrTitle.FILM, 5, null).problem);
        seerr.says("POST /api/v1/request", 409, "{'message':'Request for this media already exists.'}");
        assertEquals("It has been requested already", Seerr.request(app, SeerrTitle.FILM, 5, null).problem);
        seerr.says("POST /api/v1/request", 202, "{'message':'No seasons available to request'}");
        assertFalse(Seerr.request(app, SeerrTitle.SHOW, 5, Arrays.asList(1)).good());
        MediaServer.SEERR.requestAs(app, 2, "Robin");
        seerr.says("DELETE /api/v1/request/9", 403, "{'status':403,'error':'You do not have permission'}");
        assertEquals("Seerr doesn't let that user do this", Seerr.cancel(app, Arrays.asList(9)));
    }

    /** Two requests of one show are one title; what came long ago, or was declined, isn't listed. */
    @Test
    public void everythingAskedForIsListedOnceATitle()
    {
        String now = java.time.Instant.now().minusSeconds(60).toString();
        seerr.says("GET /api/v1/request", "{'results':["
            + "{'id':31,'status':2,'type':'tv','createdAt':'2026-12-22T10:00:00.000Z','requestedBy':{'displayName':'Alex'},"
            + "'seasons':[{'seasonNumber':2}],'media':{'tmdbId':77,'status':3,'downloadStatus':[{'size':100,"
            + "'sizeLeft':57,'episode':{'seasonNumber':1}}]}},"
            + "{'id':30,'status':2,'type':'tv','createdAt':'2026-12-20T10:00:00.000Z','seasons':[{'seasonNumber':1}],"
            + "'media':{'tmdbId':77,'status':3}},"
            + "{'id':29,'status':5,'type':'movie','createdAt':'2026-12-01T10:00:00.000Z',"
            + "'media':{'tmdbId':8,'status':5,'mediaAddedAt':'" + now + "'}},"
            + "{'id':28,'status':5,'type':'movie','media':{'tmdbId':9,'status':5,"
            + "'mediaAddedAt':'2020-01-01T00:00:00.000Z'}},"
            + "{'id':27,'status':3,'type':'movie','media':{'tmdbId':10,'status':1}}]}");
        seerr.says("GET /api/v1/tv/77", "{'id':77,'name':'Rust and Iron'}");
        seerr.says("GET /api/v1/movie/8", "{'id':8,'title':'Tidelands'}");
        List<RequestedTitles.Asked> all = RequestedTitles.all(app);
        assertEquals(2, all.size());
        assertEquals("Seasons 1 and 2 · requested 22 Dec by Alex", all.get(0).line());
        assertEquals("Downloading · 43%", all.get(0).title.state.words());
        assertEquals(Arrays.asList(31, 30), all.get(0).requests);
        assertTrue(all.get(1).line().startsWith("Film · arrived "));
        assertEquals("Arriving now · Season 1 · 43%", Coming.requested(all.get(0)).line);
        assertNull(Coming.requested(all.get(1)));
    }

    @Test
    public void theCalendarSpeaksOfDaysAndASeriesOnce() throws Exception
    {
        LocalDateTime noon = LocalDate.of(2027, 1, 4).atTime(12, 0);
        assertEquals("Tonight", Coming.day(noon.plusHours(9), noon));
        assertEquals("Tomorrow", Coming.day(noon.plusDays(1), noon));
        assertEquals("Friday", Coming.day(noon.plusDays(4), noon));
        assertEquals("14 Jan", Coming.day(noon.plusDays(10), noon));
        String series = "'series':{'title':'Harbour Lights','tmdbId':55,'images':[{'coverType':'fanart',"
            + "'remoteUrl':'https://artworks.example/a.jpg'}]}";
        JSONArray calendar = new JSONArray(("[{'seasonNumber':4,'episodeNumber':2,'airDateUtc':'2027-01-08T12:00:00Z',"
            + series + "},{'seasonNumber':4,'episodeNumber':1,'airDateUtc':'2027-01-08T11:00:00Z'," + series
            + "},{'seasonNumber':3,'episodeNumber':9,'hasFile':true,'airDateUtc':'2027-01-05T11:00:00Z'," + series
            + "}]").replace('\'', '"'));
        Map<String, Coming> found = new LinkedHashMap<>();
        Coming.add(found, calendar, true, noon);
        assertEquals(1, found.size());
        Coming one = found.get("tv:55");
        assertTrue(one.line, one.line.startsWith("Friday · S4 E"));
        assertEquals("https://artworks.example/a.jpg", one.artwork);
    }

    @Test
    public void seasonsReadAsPeopleSayThem()
    {
        assertEquals("Season 2", RequestedTitles.seasonsWords(Arrays.asList(2)));
        assertEquals("Seasons 1 and 2", RequestedTitles.seasonsWords(Arrays.asList(1, 2)));
        assertEquals("Seasons 1–3", RequestedTitles.seasonsWords(Arrays.asList(1, 2, 3)));
        assertEquals("Seasons 1, 3 and 4", RequestedTitles.seasonsWords(Arrays.asList(1, 3, 4)));
    }
}
