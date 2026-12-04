package com.archos.mediacenter.video.streaming;

import android.app.Application;
import android.content.Context;
import android.net.Uri;
import android.os.SystemClock;
import android.util.Base64;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewMetadataCache;
import java.io.IOException;
import java.lang.reflect.Method;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;
import org.robolectric.util.ReflectionHelpers;

/** Checks streaming metadata validation, scoped availability, safe links and provider selection. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class StreamingRepositoryTest {
    @Test
    public void episodeExternalIdsUseEpisodeIdentityRatherThanSeriesIdentity() throws Exception {
        StreamingRepository.validateMetadataResponse(
            "tv/42/season/1/episode/2/external_ids", new JSONObject("{id:765432,imdb_id:null,tvdb_id:123}"));
        for (String body : new String[] {
            "{id:0,tvdb_id:123}", "{id:765432}", "{success:false,id:765432,tvdb_id:123}"
        })
            try {
                StreamingRepository.validateMetadataResponse(
                    "tv/42/season/1/episode/2/external_ids", new JSONObject(body));
                fail("Invalid episode payload accepted");
            } catch (IOException expected) {
            }
        try {
            StreamingRepository.validateMetadataResponse(
                "tv/42/external_ids", new JSONObject("{id:765432,tvdb_id:123}"));
            fail("Wrong series ID accepted");
        } catch (IOException expected) {
        }
    }

    /** D7 (0.158.8): a show known by its TVDB id is found once on TMDB; a genuine 404 is not asked again all day. */
    @Test
    public void aTvdbShowIdIsCorrectedOnceAndAGenuine404IsKeptForADay() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        StreamingRepository.prefs(app).edit().clear().putBoolean(StreamingRepository.ENABLED, true).commit();
        List<String> asked = new ArrayList<>();
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
            .addInterceptor(chain -> {
                String path = chain.request().url().encodedPath();
                asked.add(path);
                int code = 200;
                String body;
                if (path.endsWith("/3/find/81189"))
                    body = "{\"movie_results\":[],\"tv_results\":[{\"id\":1396}]}";
                else if (path.endsWith("/3/find/555"))
                    body = "{\"movie_results\":[],\"tv_results\":[]}";
                else if (path.endsWith("/3/tv/1396/watch/providers"))
                    body = "{\"id\":1396,\"results\":{\"GB\":{}}}";
                else {
                    code = 404;
                    body = "{\"success\":false}";
                }
                return new okhttp3.Response.Builder()
                    .request(chain.request())
                    .protocol(okhttp3.Protocol.HTTP_1_1)
                    .code(code)
                    .message("fixture")
                    .body(okhttp3.ResponseBody.create(okhttp3.MediaType.parse("application/json"), body))
                    .build();
            })
            .build();
        StreamingAnswers.clear(app);
        assertNotNull(StreamingRepository.load(app, "tv", 81189, "GB", -1, client));
        assertTrue(asked.contains("/3/tv/1396/watch/providers"));
        asked.clear();
        assertNotNull(StreamingRepository.load(app, "tv", 555, "GB", -1, client));
        assertNotNull(StreamingRepository.load(app, "tv", 555, "GB", -1, client));
        int providerCalls = 0;
        for (String path : asked)
            if (path.endsWith("/3/tv/555/watch/providers"))
                providerCalls++;
        assertEquals("a genuine 404 is asked once, then kept as no providers", 1, providerCalls);
    }

    @Test
    public void metadataTransportReportsSafeServiceStatusBoundsAndParent() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        com.archos.mediacenter.video.diagnostics.RequestMinutes.reset();
        try {
            for (int code : new int[] {
                200, 404
            }) {
                okhttp3.OkHttpClient client =
                    new okhttp3.OkHttpClient.Builder()
                        .addInterceptor(chain
                            -> new okhttp3.Response.Builder()
                                .request(chain.request())
                                .protocol(okhttp3.Protocol.HTTP_1_1)
                                .code(code)
                                .message("private-response")
                                .body(okhttp3.ResponseBody.create(
                                    okhttp3.MediaType.parse("text/plain"), "private-response-body"))
                                .build())
                        .build();
                try {
                    StreamingRepository.get(
                        "https://api.themoviedb.org/3/movie/42?api_key=private-secret", 4, "fixture-parent", client);
                    fail("Bound/error response accepted");
                } catch (IOException expected) {
                }
            }
            Object recorder = ReflectionHelpers.getStaticField(
                Diagnostics.class, "FLIGHT");
            Method snapshot = recorder.getClass().getDeclaredMethod("snapshot", long.class);
            snapshot.setAccessible(true);
            String evidence = (String) snapshot.invoke(recorder, SystemClock.elapsedRealtime());
            assertFalse(evidence.contains("private"));
            assertFalse(evidence.contains("api_key"));
            assertFalse(evidence.contains("/movie/42"));
            // G2 (0.158.19): no event per request; one line a minute with the count, slowest and failures.
            assertFalse(evidence.contains("metadata_network_outcome"));
            com.archos.mediacenter.video.diagnostics.RequestMinutes.flush();
            evidence = (String) snapshot.invoke(recorder, SystemClock.elapsedRealtime());
            int summaries = 0;
            for (String line : evidence.split("\n")) {
                if (line.isEmpty())
                    continue;
                JSONObject event = new JSONObject(line);
                if (!"metadata_requests_summary".equals(event.optString("event")))
                    continue;
                summaries++;
                assertEquals(2, event.getInt("requests"));
                assertEquals("tmdb=2", event.getString("services"));
                assertEquals(1, event.getInt("failures"));
                assertEquals(1, event.getInt("not_found"));
                assertTrue(event.getLong("slowest_ms") >= 0);
            }
            assertEquals(1, summaries);
        } finally {
            Diagnostics.setEnabled(app, false);
        }
    }

    @Test
    public void providerRedirectRejectsUnsafeTargetAndDoesNotLogPrivateQuery() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        Diagnostics.setEnabled(app, true);
        try {
            okhttp3.OkHttpClient fake = new okhttp3.OkHttpClient.Builder()
                                            .addInterceptor(chain
                                                -> new okhttp3.Response.Builder()
                                                    .request(chain.request())
                                                    .protocol(okhttp3.Protocol.HTTP_1_1)
                                                    .code(302)
                                                    .message("Found")
                                                    .header("Location", "http://localhost/private")
                                                    .body(okhttp3.ResponseBody.create(null, new byte[0]))
                                                    .build())
                                            .build();
            String original = "https://click.justwatch.com/fixture?token=fixture-private-query";
            assertEquals(original, StreamingRepository.resolveTitleUrl(original, fake));
            Object recorder = ReflectionHelpers.getStaticField(
                Diagnostics.class, "FLIGHT");
            Method snapshot = recorder.getClass().getDeclaredMethod("snapshot", long.class);
            snapshot.setAccessible(true);
            String evidence = (String) snapshot.invoke(recorder, SystemClock.elapsedRealtime());
            assertFalse(evidence.contains("fixture-private-query"));
            assertFalse(evidence.contains("localhost"));
            int failures = 0;
            for (String line : evidence.split("\n")) {
                if (line.isEmpty())
                    continue;
                JSONObject row = new JSONObject(line);
                if ("title_redirect".equals(row.optString("operation_type"))) {
                    failures++;
                    assertEquals("unsafe_redirect", row.getString("outcome"));
                    assertEquals(302, row.getInt("status"));
                }
            }
            assertEquals(1, failures);
        } finally {
            Diagnostics.setEnabled(app, false);
        }
    }

    @Test
    public void persistedAvailabilityDistinguishesUnknownEmptyAndStale() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        // Where to Watch is off until the owner turns it on; this test is about the stored answers.
        StreamingRepository.prefs(context).edit().putBoolean(StreamingRepository.ENABLED, true).commit();
        StreamingAnswers.clear(context);
        assertNull(StreamingRepository.cachedAvailability(context, "tv", 987, "IE", 1));
        StreamingAnswers.putAnswer(context, "tv:987:IE:1", java.util.Collections.emptySet(), "{results:{IE:{}}}",
                                   System.currentTimeMillis());
        assertNotNull(StreamingRepository.cachedAvailability(context, "tv", 987, "IE", 1));
        assertTrue(StreamingRepository.cachedAvailability(context, "tv", 987, "IE", 1).offers.isEmpty());
        assertNull(StreamingRepository.cachedAvailability(context, "tv", 987, "US", 1));
        // R4: answers are kept for three days now, not six hours.
        StreamingAnswers.putAnswer(context, "tv:987:IE:1", java.util.Collections.emptySet(), "{results:{IE:{}}}",
                                   System.currentTimeMillis() - 4 * 24 * 60 * 60 * 1000L);
        assertNull(StreamingRepository.cachedAvailability(context, "tv", 987, "IE", 1));
    }

    @Test
    public void seriesAndSeasonOffersDoNotProveExactEpisodeAvailability() {
        for (String path : new String[] {
            "/tv/42/watch", "/tv/42/season/1/watch", "/tv/43/season/1/episode/2/watch",
                 "/tv/42/season/1/episode/3/watch"
        })
            assertFalse(StreamingRepository.exactEpisodeAvailability(
                new StreamingRepository.Availability(
                    java.util.Collections.emptyList(), "https://www.themoviedb.org" + path),
                42, 1, 2));
        assertTrue(StreamingRepository.exactEpisodeAvailability(
            new StreamingRepository.Availability(
                java.util.Collections.emptyList(), "https://www.themoviedb.org/tv/42/season/1/episode/2/watch"),
            42, 1, 2));
        assertFalse(StreamingRepository.exactEpisodeAvailability(
            new StreamingRepository.Availability(
                java.util.Collections.emptyList(), "https://untrusted.example/tv/42/season/1/episode/2/watch"),
            42, 1, 2));
    }

    @Test
    public void extraDurationRequiresMatchingPublishedVideoIdentity() {
        String identity = "<meta itemprop='videoId' content='abcdefghijk'>";
        assertEquals(135,
            StreamingRepository.parseExtraDuration(
                identity + "<meta content='PT2M15S' itemprop='duration'>", "abcdefghijk"));
        assertEquals(3661,
            StreamingRepository.parseExtraDuration(
                identity + "<meta itemprop=\"duration\" content=\"PT1H1M1S\">", "abcdefghijk"));
        assertEquals(0,
            StreamingRepository.parseExtraDuration(
                identity + "<meta itemprop='duration' content='PT2M15S'>", "differentid"));
        assertEquals(
            0, StreamingRepository.parseExtraDuration("<meta itemprop='duration' content='PT2M15S'>", "abcdefghijk"));
        for (String invalid : new String[] {
            "PT", "PT0S", "PT999H", "P1D", "unknown", "-1"
        })
            assertEquals(0,
                StreamingRepository.parseExtraDuration(
                    identity + "<meta itemprop='duration' content='" + invalid + "'>", "abcdefghijk"));
    }

    @Test
    public void successfulTransportStillRequiresSemanticMetadata() throws Exception {
        for (String[] invalid : new String[][] {
            {
            "movie/42", "{success:false,status_code:7}"
        }, {
            "movie/42", "{id:43}"
        },
                 {
                     "tv/42/season/1", "{season_number:2,episodes:[]}"
                 }, {
                     "movie/42/credits", "{id:42,cast:[]}"
                 },
                 {
                     "movie/42/videos", "{id:42}"
                 }, {
                     "movie/42/watch/providers", "{results:[]}"
                 }
        }) {
            try {
                StreamingRepository.validateMetadataResponse(invalid[0], new JSONObject(invalid[1]));
                fail("Invalid package accepted: " + invalid[0]);
            } catch (IOException expected) {
            }
        }
        StreamingRepository.validateMetadataResponse("movie/42", new JSONObject("{id:42}"));
        StreamingRepository.validateMetadataResponse("tv/42/season/1", new JSONObject("{season_number:1,episodes:[]}"));
        StreamingRepository.validateMetadataResponse("movie/42/videos", new JSONObject("{id:42,results:[]}"));
        StreamingRepository.validateMetadataResponse(
            "movie/42/recommendations", new JSONObject("{page:1,results:[],total_pages:0,total_results:0}"));
        StreamingRepository.validateMetadataResponse(
            "tv/42/recommendations", new JSONObject("{page:1,results:[],total_pages:0,total_results:0}"));
        StreamingRepository.validateMetadataResponse("movie/42/watch/providers", new JSONObject("{results:{}}"));
        StreamingRepository.validateMetadataResponse("watch/providers/tv", new JSONObject("{results:[]}"));
    }

    @Test
    public void rejectedMetadataCannotBecomeAFreshCachedPackage() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        long id = System.nanoTime();
        try {
            PreviewMetadataCache.load(
                context, "movie", id, "recommendations", () -> {
                    JSONObject payload = new JSONObject("{page:1}");
                    StreamingRepository.validateMetadataResponse("movie/" + id + "/recommendations", payload);
                    return payload;
                });
            fail("Incomplete recommendations must reach the retry path");
        } catch (IOException expected) {
        }
        assertFalse(
            PreviewMetadataCache.fresh(context, "movie", id, "recommendations"));
        assertNull(
            PreviewMetadataCache.read(context, "movie", id, "recommendations"));
    }

    @Test
    public void detailsReviewsDoNotCacheAResponseForTheWrongRequestedPage() throws Exception {
        okhttp3.OkHttpClient client =
            ReflectionHelpers.getStaticField(StreamingRepository.class, "HTTP");
        List<okhttp3.Interceptor> previous = client.interceptors();
        long id = 987654321;
        try {
            ReflectionHelpers.setField(
                client, "interceptors", List.<okhttp3.Interceptor>of(chain -> {
                    assertEquals("2", chain.request().url().queryParameter("page"));
                    return new okhttp3.Response.Builder()
                        .request(chain.request())
                        .protocol(okhttp3.Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(okhttp3.ResponseBody.create(okhttp3.MediaType.parse("application/json"),
                            "{id:987654321,page:1,total_pages:3,results:[]}"))
                        .build();
                }));
            Context app = RuntimeEnvironment.getApplication();
            try {
                StreamingRepository.reviews(app, "movie", id, 2);
                fail("Mismatched response accepted");
            } catch (IOException expected) {
            }
            assertNull(
                PreviewMetadataCache.read(app, "movie", id, "reviews/page_2"));
        } finally {
            ReflectionHelpers.setField(client, "interceptors", previous);
        }
    }

    @Test
    public void detailsReviewsValidateIdentityAndPaginationBeforeCaching() throws Exception {
        for (String kind : new String[] {
            "movie", "tv"
        }) {
            StreamingRepository.validateMetadataResponse(
                kind + "/42/reviews", new JSONObject("{id:42,page:1,total_pages:0,results:[]}"));
            for (String body :
                new String[] {
                    "{id:43,page:1,total_pages:1,results:[]}", "{id:42,page:0,total_pages:1,results:[]}",
                    "{id:42,page:1,total_pages:1}", "{id:42,page:1,total_pages:-1,results:[]}"
                }) {
                try {
                    StreamingRepository.validateMetadataResponse(kind + "/42/reviews", new JSONObject(body));
                    fail("Invalid reviews accepted");
                } catch (IOException expected) {
                }
            }
        }
        for (int page : new int[] {
            0, 6
        })
            try {
                StreamingRepository.reviews(RuntimeEnvironment.getApplication(), "movie", 42, page);
                fail("Unbounded review page");
            } catch (IOException expected) {
            }
        try {
            StreamingRepository.reviews(RuntimeEnvironment.getApplication(), "episode", 42, 1);
            fail("Unsupported review scope");
        } catch (IOException expected) {
        }
    }

    @Test
    public void emptyOptionalListsRemainValidMetadata() throws Exception {
        for (String section : new String[] {
            "videos", "release_dates", "content_ratings"
        })
            StreamingRepository.validateMetadataResponse("movie/42/" + section, new JSONObject("{id:42,results:[]}"));
        StreamingRepository.validateMetadataResponse("movie/42/credits", new JSONObject("{id:42,cast:[],crew:[]}"));
        StreamingRepository.validateMetadataResponse(
            "movie/42/images", new JSONObject("{id:42,logos:[],backdrops:[],posters:[]}"));
        StreamingRepository.validateMetadataResponse("tv/42/season/1/watch/providers", new JSONObject("{results:{}}"));
    }

    private static String provider(int id, String name) {
        return "{\"provider_id\":" + id + ",\"provider_name\":\"" + name + "\"}";
    }

    @Test
    public void excludesTransactionsAndWrongCountryAndDeduplicates() throws Exception {
        JSONObject root = new JSONObject("{\"results\":{\"IE\":{\"flatrate\":[" + provider(8, "Netflix") + "],\"ads\":["
            + provider(8, "Netflix") + "," + provider(9, "Free service") + "],\"rent\":[" + provider(10, "Rental")
            + "],\"buy\":[" + provider(11, "Shop") + "]},\"GB\":{\"flatrate\":[" + provider(12, "UK only") + "]}}}");
        StreamingRepository.Availability result = StreamingRepository.parseAvailability(root, "IE");
        assertEquals(2, result.offers.size());
        assertEquals(8, result.offers.get(0).provider.id);
        assertEquals(9, result.offers.get(1).provider.id);
        assertTrue(StreamingRepository.parseAvailability(root, "FR").offers.isEmpty());
    }

    @Test
    public void onlySelectedServicesAndPreferredAvailableProviderFirst() throws Exception {
        StreamingRepository.Availability result = StreamingRepository.parseAvailability(
            new JSONObject("{\"results\":{\"IE\":{\"flatrate\":[" + provider(8, "Netflix") + "," + provider(9, "Amazon")
                + "," + provider(10, "Other") + "]}}}"),
            "IE");
        List<StreamingRepository.Offer> offers =
            StreamingRepository.filter(result, new HashSet<>(Arrays.asList("8", "9")), "8");
        assertEquals(2, offers.size());
        assertEquals(8, offers.get(0).provider.id);
        assertTrue(StreamingRepository.filter(result, Collections.emptySet(), "8").isEmpty());
        assertEquals(
            9, StreamingRepository.filter(result, new HashSet<>(Arrays.asList("8", "9")), "999").get(0).provider.id);
    }

    private String link(int provider, String type, String country, String target) throws Exception {
        String context =
            "{\"data\":[{\"schema\":\"iglu:com.justwatch/clickout_context/jsonschema/1-3-2\",\"data\":{\"providerId\":"
            + provider + ",\"monetizationType\":\"" + type + "\"}}]}";
        return "<a href=\""
            + Uri.parse("https://click.justwatch.com/a")
                  .buildUpon()
                  .appendQueryParameter("cx",
                      Base64.encodeToString(context.getBytes(StandardCharsets.UTF_8), Base64.URL_SAFE | Base64.NO_WRAP))
                  .appendQueryParameter("r", target)
                  .appendQueryParameter("uct_country", country)
                  .build()
                  .toString()
                  .replace("&", "&amp;")
            + "\">Watch</a>";
    }

    @Test
    public void extractsExactHttpsTitleLinkAndDecodesHtmlAmpersands() throws Exception {
        String url = "https://www.netflix.com/title/12345?source=tv&lang=en";
        Map<Integer, String> result = StreamingRepository.parseWatchLinks(link(8, "flatrate", "ie", url), "IE");
        assertEquals(url, result.get(8));
    }

    @Test
    public void rejectsRentalLinksEvenForSelectedSubscriptionProvider() throws Exception {
        String html = link(8, "rent", "ie", "https://www.netflix.com/title/123")
            + link(9, "buy", "ie", "https://example.com/movie")
            + link(10, "flatrate", "gb", "https://example.com/movie") + link(11, "free", "ie", "javascript:alert(1)")
            + link(12, "ads", "ie", "https://127.0.0.1/internal")
            + "<a href=\"https://click.justwatch.com/a?cx=broken&r=bad\">Broken</a>";
        assertTrue(StreamingRepository.parseWatchLinks(html, "IE").isEmpty());
    }

    @Test
    public void restrictsEnrichmentToExactTmdbTitleAndType() {
        assertTrue(
            StreamingRepository.isTmdbWatchUrl("https://www.themoviedb.org/movie/550/watch?locale=IE", "movie", 550));
        assertTrue(StreamingRepository.isTmdbWatchUrl("https://www.themoviedb.org/tv/123-example/watch", "tv", 123));
        assertFalse(StreamingRepository.isTmdbWatchUrl("https://www.themoviedb.org/movie/550/watch", "tv", 550));
        assertFalse(StreamingRepository.isTmdbWatchUrl("https://www.themoviedb.org/movie/5500/watch", "movie", 550));
        assertFalse(StreamingRepository.isTmdbWatchUrl("https://evil.example/movie/550/watch", "movie", 550));
    }

    @Test
    public void reconcilesDifferentTmdbAndJustWatchProviderIds() throws Exception {
        String html = link(2706, "flatrate", "ie", "https://www.disneyplus.com/movies/test/abc");
        // Add the provider name to the same explicit clickout context as live TMDb pages.
        Uri u = Uri.parse(html.substring(html.indexOf("https://"), html.indexOf("\">")).replace("&amp;", "&"));
        JSONObject cx = new JSONObject(
            new String(Base64.decode(u.getQueryParameter("cx"), Base64.URL_SAFE), StandardCharsets.UTF_8));
        cx.getJSONArray("data").getJSONObject(0).getJSONObject("data").put("provider", "Disney Plus");
        String named = u.buildUpon()
                           .clearQuery()
                           .appendQueryParameter("cx",
                               Base64.encodeToString(
                                   cx.toString().getBytes(StandardCharsets.UTF_8), Base64.URL_SAFE | Base64.NO_WRAP))
                           .appendQueryParameter("r", "https://www.disneyplus.com/movies/test/abc")
                           .appendQueryParameter("uct_country", "ie")
                           .build()
                           .toString();
        Map<Integer, String> result =
            StreamingRepository.parseWatchLinks(named, "IE", Collections.singletonMap("Disney Plus", 337));
        assertTrue(result.containsKey(337));
        assertFalse(result.containsKey(2706));
    }

    @Test
    public void rejectsUnsafeTargets() {
        for (String url : Arrays.asList("file:///data/data/test", "intent://app", "http://example.com",
                 "https://user:pass@example.com", "https://192.168.1.1"))
            assertFalse(url, StreamingRepository.safeWebUrl(url));
        assertTrue(StreamingRepository.safeWebUrl("https://www.disneyplus.com/movies/title/abc"));
    }
}
