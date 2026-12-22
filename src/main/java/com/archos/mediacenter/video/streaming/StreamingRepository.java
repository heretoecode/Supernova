// Copyright 2026. Licensed under the Apache License, Version 2.0.
package com.archos.mediacenter.video.streaming;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import android.util.Base64;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewMetadataCache;
import com.archos.mediacenter.video.people.Viewer;
import com.archos.medialib.R;
import com.archos.medialib.ServiceCalls;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/** Country-specific availability. No rental/purchase offers are exposed to the UI. */
public final class StreamingRepository
{
    /** Where to Watch can open the chosen service (on since 0.15x; owner confirmed 5 Nov 2026). */
    public static final boolean LINKS_AVAILABLE = true;
    public static final String ENABLED = "streaming_enabled";
    public static final String COUNTRY = "streaming_country";
    public static final String PROVIDERS = "streaming_providers_";
    public static final String PREFERRED = "streaming_preferred_";
    public static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
                                                 .connectTimeout(8, TimeUnit.SECONDS)
                                                 .readTimeout(12, TimeUnit.SECONDS)
                                                 .callTimeout(20, TimeUnit.SECONDS)
                                                 .build();

    /** Shared trust/transport configuration; authentication belongs to each API request, never this client. */
    public static OkHttpClient readOnlyNetworkClient()
    {
        return HTTP;
    }

    private static final long TTL = StreamingAnswers.KEEP_MS;
    private static final Map<String, Cached> CACHE = new LinkedHashMap<String, Cached>(32, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Cached> e)
        {
            return size() > 80;
        }
    };

    private static class Cached
    {
        final long at;
        final Availability value;

        Cached(Availability value)
        {
            this(value, System.currentTimeMillis());
        }

        Cached(Availability value, long at)
        {
            this.value = value;
            this.at = at;
        }
    }

    public static final class Provider
    {
        public final int id;
        public final String name;
        public final String logo;

        public Provider(int id, String name)
        {
            this(id, name, "");
        }

        public Provider(int id, String name, String logo)
        {
            this.id = id;
            this.name = name;
            this.logo = logo;
        }
    }

    public static final class Offer
    {
        public final Provider provider;
        public final String type;
        public String url = "";

        Offer(Provider provider, String type)
        {
            this.provider = provider;
            this.type = type;
        }
    }

    public static final class Availability
    {
        public final List<Offer> offers;
        public final String watchUrl;

        Availability(List<Offer> offers, String watchUrl)
        {
            this.offers = offers;
            this.watchUrl = watchUrl;
        }
    }

    public static SharedPreferences prefs(Context c)
    {
        return PreferenceManager.getDefaultSharedPreferences(c);
    }

    /** Where to watch is on, and it isn't Guest who is watching: Guest is local only (USERS_TAGS.md). */
    public static boolean enabled(Context context)
    {
        return prefs(context).getBoolean(ENABLED, false) && !Viewer.guest(context);
    }

    private static Availability noAvailability()
    {
        return new Availability(Collections.emptyList(), "");
    }

    /** Used only when neither the owner nor the device names a country. */
    static final String FALLBACK_COUNTRY = "US";

    public static String country(Context c)
    {
        String country = prefs(c).getString(COUNTRY, null);
        if (country != null && country.matches("[A-Z]{2}"))
        {
            return country;
        }
        return defaultCountry(prefs(c).getAll().keySet(), Locale.getDefault().getCountry());
    }

    /**
     * Where to Watch region when none was chosen (0.157: from the device). Services already saved under exactly one
     * country keep that country, so nobody's choices vanish when the default changes.
     */
    static String defaultCountry(Set<String> savedKeys, String deviceCountry)
    {
        Set<String> saved = new HashSet<>();
        for (String key : savedKeys)
        {
            if (key.startsWith(PROVIDERS) && key.length() == PROVIDERS.length() + 2)
            {
                saved.add(key.substring(PROVIDERS.length()));
            }
        }
        if (saved.size() == 1)
        {
            String only = saved.iterator().next();
            if (only.matches("[A-Z]{2}"))
            {
                return only;
            }
        }
        String device = deviceCountry == null ? "" : deviceCountry.toUpperCase(Locale.ROOT);
        return device.matches("[A-Z]{2}") ? device : FALLBACK_COUNTRY;
    }

    public static Set<String> selected(Context c)
    {
        return new HashSet<>(prefs(c).getStringSet(PROVIDERS + country(c), Collections.emptySet()));
    }

    public static String preferred(Context c)
    {
        return prefs(c).getString(PREFERRED + country(c), "");
    }

    public static boolean allowedType(String type)
    {
        return "flatrate".equals(type) || "free".equals(type) || "ads".equals(type);
    }

    /** Narrow read-only metadata gateway using the existing TMDb client and credentials. */
    public static JSONObject metadata(Context context, String kind, long id, String section) throws Exception
    {
        if (!(kind.equals("movie") || kind.equals("tv")) || id <= 0 ||
            !(Arrays
                  .asList("", "videos", "recommendations", "similar", "credits", "images", "external_ids",
                          "release_dates", "content_ratings", "alternative_titles", "keywords")
                  .contains(section) ||
              kind.equals("tv") && (section.matches("season/[0-9]{1,4}") ||
                                    section.matches("season/[0-9]{1,4}/episode/[0-9]{1,4}/external_ids"))))
            throw new IOException("Invalid metadata request");
        JSONObject result = PreviewMetadataCache.load(
            context, kind, id, section,
            () -> api(context, kind + "/" + id + (section.isEmpty() ? "" : "/" + section), null));
        if ("release_dates".equals(section) || "content_ratings".equals(section))
            com.archos.mediacenter.video.metadata.AgeCertificates.remember(context, kind, id, result);
        return result;
    }

    /**
     * A TMDB collection (the films of one story: sequels and prequels), read-only through the same client and cache
     * (Search: "Stream more from the world of …"). Never "similar" titles.
     */
    public static JSONObject collection(Context context, long id) throws Exception
    {
        if (id <= 0)
            throw new IOException("Invalid collection request");
        return PreviewMetadataCache.load(context, "collection", id, "", () -> api(context, "collection/" + id, null));
    }

    /** TMDB user reviews, existing application API access only. Bounded pages; no account flow. */
    public static JSONObject reviews(Context context, String kind, long id, int page) throws Exception
    {
        if (!Arrays.asList("movie", "tv").contains(kind) || id <= 0 || page < 1 || page > 5)
            throw new IOException("Invalid review request");
        return PreviewMetadataCache.load(context, kind, id, "reviews/page_" + page, () -> {
            JSONObject result = api(context, kind + "/" + id + "/reviews", null, page);
            if (result.optInt("page", 0) != page)
                throw new IOException("Mismatched review page");
            return result;
        });
    }

    private static JSONObject api(Context context, String path, String country) throws Exception
    {
        return api(context, path, country, 0);
    }

    private static JSONObject api(Context context, String path, String country, int page) throws Exception
    {
        return api(context, path, country, page, Collections.emptyMap());
    }

    /** Exact TMDB title/ID discovery for the explicit Fix match operation. */
    public static JSONObject matchSearch(Context context, String path, Map<String, String> parameters) throws Exception
    {
        return matchSearch(context, path, parameters, HTTP);
    }

    /** Same validated search path, with caller-owned deadlines and cancellation on its HTTP calls. */
    public static JSONObject matchSearch(Context context, String path, Map<String, String> parameters,
                                         OkHttpClient client) throws Exception
    {
        if (!path.matches("(?:search/(?:movie|tv)|(?:movie|tv)/[1-9][0-9]{0,9}|" +
                          "find/(?:tt[0-9]{7,10}|[1-9][0-9]{0,9}))") ||
            !Set.of("query", "external_source").containsAll(parameters.keySet()))
        {
            throw new IOException("Invalid match search");
        }
        return api(context, path, null, 0, parameters, client);
    }

    /** Worker-only library-gated discovery gateway. No arbitrary URLs or user credentials. */
    public static JSONObject libraryDiscovery(Context context, String path, Map<String, String> parameters,
                                               OkHttpClient client) throws Exception
    {
        if (!path.matches("(?:search/tv|(?:movie|tv)/[1-9][0-9]{0,9}(?:/credits)?|" +
                          "collection/[1-9][0-9]{0,9}|person/[1-9][0-9]{0,9}/combined_credits)") ||
            !Set.of("query").containsAll(parameters.keySet()))
            throw new IOException("Invalid library discovery request");
        return api(context, path, null, 0, parameters, client);
    }

    /** Public Trakt title discovery only: no account token, arbitrary URL or personal history. Worker-only. */
    public static JSONArray traktDiscovery(Context context, String path, OkHttpClient client) throws Exception
    {
        if (!path.matches("(?:search/(?:trakt|tmdb)/[1-9][0-9]{0,9}|" +
                          "(?:movies|shows)/[a-z0-9]+(?:-[a-z0-9]+)*(?:/related)?)"))
            throw new IOException("Invalid related-title request");
        String body = traktText(context, path, client).trim();
        if (body.startsWith("["))
            return new JSONArray(body);
        return new JSONArray().put(new JSONObject().put(path.startsWith("movies/") ? "movie" : "show",
                                                        new JSONObject(body)));
    }

    /**
     * Trakt's public lists (TRAKT_ROW.md): the trending and popular ones, a search among them, one list and its films
     * and shows. No account token and nothing about the library goes with it. Worker-only.
     */
    public static String traktText(Context context, String path) throws Exception
    {
        if (!path.matches("lists/(?:trending|popular)\\?page=1&limit=[0-9]{1,3}"
                          + "|search/list\\?query=[A-Za-z0-9%+*._-]{1,900}&page=1&limit=[0-9]{1,3}"
                          + "|lists/[A-Za-z0-9_-]{1,120}"
                          + "|users/[A-Za-z0-9_.-]{1,60}/lists/[A-Za-z0-9_-]{1,120}"
                          + "|lists/[1-9][0-9]{0,11}/items/movie,show\\?page=[0-9]{1,2}&limit=[0-9]{1,3}"))
            throw new IOException("Invalid list request");
        return traktText(context, path, readOnlyNetworkClient());
    }

    private static String traktText(Context context, String path, OkHttpClient client) throws Exception
    {
        Request request = new Request.Builder().url("https://api.trakt.tv/" + path)
            .header("trakt-api-version", "2")
            .header("trakt-api-key", context.getString(R.string.trakt_api_key)).build();
        // A redirect must never carry the application credential to another origin.
        try (Response response = client.newBuilder().addInterceptor(ServiceCalls.watch()).followRedirects(false)
                 .followSslRedirects(false).build().newCall(request).execute())
        {
            if (!response.isSuccessful() || response.body() == null)
                throw new IOException("Trakt answered " + response.code());
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (InputStream input = response.body().byteStream())
            {
                byte[] chunk = new byte[8192];
                int count;
                while ((count = input.read(chunk)) != -1)
                {
                    if (Thread.currentThread().isInterrupted() || buffer.size() + count > 2 * 1024 * 1024)
                        throw new IOException("Trakt's answer was stopped");
                    buffer.write(chunk, 0, count);
                }
            }
            return buffer.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static JSONObject api(Context context, String path, String country, int page,
                                  Map<String, String> parameters) throws Exception
    {
        return api(context, path, country, page, parameters, HTTP);
    }

    private static JSONObject api(Context context, String path, String country, int page,
                                  Map<String, String> parameters, OkHttpClient client) throws Exception
    {
        Uri.Builder url = Uri.parse("https://api.themoviedb.org/3/" + path)
                              .buildUpon()
                              .appendQueryParameter("api_key", context.getString(R.string.tmdb_api_key))
                              .appendQueryParameter("language", Locale.getDefault().toLanguageTag());
        if (page > 0)
            url.appendQueryParameter("page", String.valueOf(page));
        if (country != null)
            url.appendQueryParameter("watch_region", country);
        for (Map.Entry<String, String> parameter : parameters.entrySet())
        {
            url.appendQueryParameter(parameter.getKey(), parameter.getValue());
        }
        // G2: no events per request; RequestMinutes writes one line a minute.
        long[] responseFacts = new long[] {0, 0};
        String body = get(url.build().toString(), 2 * 1024 * 1024, "metadata_request", client, responseFacts);
        return parseMetadata(path, body, responseFacts[0], responseFacts[1], "metadata_request");
    }

    static JSONObject parseMetadata(String path, String body, long status, long bytes, String operation)
        throws IOException
    {
        try
        {
            JSONObject value = new JSONObject(body);
            validateMetadataResponse(path, value);
            return value;
        }
        catch (JSONException | IOException invalid)
        {
            Diagnostics.error("metadata_semantic_failed", invalid, "operation_id", operation, "endpoint_category",
                              endpointCategory(path), "http_status", status, "body_bytes", bytes, "first_parse_error",
                              invalid.getMessage(), "suspicious_small_body", bytes <= 24, "failure_category",
                              invalid instanceof JSONException ? "invalid_json" : "invalid_payload");
            throw new IOException("Invalid metadata response", invalid);
        }
    }

    /** A 200 transport response is not proof that a usable metadata package was returned. */
    static void validateMetadataResponse(String path, JSONObject value) throws IOException
    {
        if (value.has("success") && !value.optBoolean("success", false))
            throw new IOException("Service rejected metadata request");
        if (path.startsWith("search/"))
        {
            if (value.optJSONArray("results") == null)
                throw new IOException("Missing match results");
            return;
        }
        if (path.startsWith("find/"))
        {
            if (value.optJSONArray("movie_results") == null || value.optJSONArray("tv_results") == null)
                throw new IOException("Missing identifier match results");
            return;
        }
        if (path.startsWith("watch/providers/"))
        {
            if (value.optJSONArray("results") == null)
                throw new IOException("Missing provider catalogue");
            return;
        }
        if (path.endsWith("/watch/providers"))
        {
            if (value.optJSONObject("results") == null)
                throw new IOException("Missing availability regions");
            return;
        }
        String[] parts = path.split("/");
        if (parts.length < 2 || !parts[1].matches("[0-9]+"))
            throw new IOException("Invalid metadata identity");
        if (parts.length == 4 && "season".equals(parts[2]))
        {
            if (value.optInt("season_number", -1) != Integer.parseInt(parts[3]) ||
                value.optJSONArray("episodes") == null)
                throw new IOException("Invalid season package");
            return;
        }
        // Episode external IDs identify the episode, not the show in the URL.
        if (parts.length == 7 && "tv".equals(parts[0]) && "season".equals(parts[2]) && "episode".equals(parts[4]) &&
            "external_ids".equals(parts[6]))
        {
            if (!parts[3].matches("[0-9]{1,4}") || !parts[5].matches("[0-9]{1,4}") || value.optLong("id", 0) <= 0 ||
                !(value.has("imdb_id") || value.has("tvdb_id") || value.has("wikidata_id")))
                throw new IOException("Invalid episode external IDs");
            return;
        }
        String section = parts.length == 2 ? "" : parts[2];
        // Recommendation pages carry result IDs, not a top-level source-title ID.
        if ("reviews".equals(section))
        {
            if (value.optLong("id", -1) != Long.parseLong(parts[1]) || value.optJSONArray("results") == null ||
                value.optInt("page", 0) < 1 || value.optInt("total_pages", -1) < 0)
                throw new IOException("Invalid review page");
            return;
        }
        if ("recommendations".equals(section) || "similar".equals(section))
        {
            if (value.optJSONArray("results") == null)
                throw new IOException("Missing recommendations");
            return;
        }
        if (value.optLong("id", -1) != Long.parseLong(parts[1]))
            throw new IOException("Mismatched metadata identity");
        if (Arrays.asList("videos", "release_dates", "content_ratings").contains(section) &&
            value.optJSONArray("results") == null)
            throw new IOException("Missing metadata results");
        if ("alternative_titles".equals(section) && value.optJSONArray("titles") == null &&
            value.optJSONArray("results") == null)
            throw new IOException("Missing alternative titles");
        if ("credits".equals(section) && (value.optJSONArray("cast") == null || value.optJSONArray("crew") == null))
            throw new IOException("Missing credit lists");
        if ("images".equals(section) && value.optJSONArray("logos") == null &&
            value.optJSONArray("backdrops") == null && value.optJSONArray("posters") == null)
            throw new IOException("Missing artwork lists");
    }

    private static String get(String url, int limit) throws IOException
    {
        return get(url, limit, "");
    }

    private static String get(String url, int limit, String parentOperation) throws IOException
    {
        return get(url, limit, parentOperation, HTTP);
    }

    static String get(String url, int limit, String parentOperation, OkHttpClient client) throws IOException
    {
        return get(url, limit, parentOperation, client, new long[] {0, 0});
    }

    /** A request stopped from our side: the thread was interrupted or the call was cancelled as the page closed. */
    public static boolean cancelled(IOException error)
    {
        if (error instanceof java.io.InterruptedIOException && !(error instanceof java.net.SocketTimeoutException))
        {
            return true;
        }
        if (Thread.currentThread().isInterrupted())
        {
            return true;
        }
        String message = error.getMessage();
        return message != null && (message.equalsIgnoreCase("Canceled") || message.equalsIgnoreCase("Cancelled"));
    }

    static String endpointCategory(String path)
    {
        String clean =
            path == null ? "unknown" : path.replaceFirst("^/(?:[0-9]+/)?", "").replaceAll("tt[0-9]+|[0-9]+", "id");
        return clean.matches("[A-Za-z_/-]{1,160}") ? clean : "other";
    }

    /** 0.160.6: whose answer it is; where to watch is JustWatch's list, asked through TMDB. */
    private static String service(String url)
    {
        okhttp3.HttpUrl address = okhttp3.HttpUrl.parse(url);
        return address == null ? "other" : ServiceCalls.service(address);
    }

    private static ServiceCalls.Outcome outcome(String how)
    {
        switch (how)
        {
            case "transport_complete":
                return ServiceCalls.Outcome.ANSWERED;
            case "offline":
                return ServiceCalls.Outcome.OFFLINE;
            case "cancelled":
                return ServiceCalls.Outcome.CANCELLED;
            default:
                return ServiceCalls.Outcome.FAILED;
        }
    }

    private static String get(String url, int limit, String parentOperation, OkHttpClient client, long[] facts)
        throws IOException
    {
        if (Thread.currentThread().isInterrupted())
            throw new IOException("Cancelled");
        long started = SystemClock.elapsedRealtime();
        String operation = parentOperation == null || parentOperation.isEmpty() ? "metadata_network" : parentOperation;
        String service = "www.youtube.com".equals(Uri.parse(url).getHost()) ? "youtube" : service(url);
        int status = 0;
        String outcome = "transport_failure";
        try (Response response =
                 client.newCall(new Request.Builder().url(url).header("User-Agent", "NOVA-Mark/2 (Android TV)").build())
                     .execute())
        {
            status = response.code();
            facts[0] = status;
            if (!response.isSuccessful() || response.body() == null)
            {
                outcome = response.isSuccessful() ? "missing_body" : "http_error";
                throw new StatusException(response.code());
            }
            // Bound both API and HTML responses rather than loading an unlimited body.
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            InputStream input = response.body().byteStream();
            byte[] chunk = new byte[8192];
            int count;
            while ((count = input.read(chunk)) != -1)
            {
                if (Thread.currentThread().isInterrupted())
                {
                    outcome = "cancelled";
                    throw new IOException("Cancelled");
                }
                facts[1] += count;
                if (buffer.size() + count > limit)
                {
                    outcome = "response_too_large";
                    throw new IOException("Response too large");
                }
                buffer.write(chunk, 0, count);
            }
            byte[] data = buffer.toByteArray();
            if (data.length > limit)
                throw new IOException("Response too large");
            outcome = "transport_complete";
            return new String(data, StandardCharsets.UTF_8);
        }
        catch (IOException error)
        {
            if (error instanceof java.net.UnknownHostException)
            {
                // D22: offline is not an error per request; the queue waits for the network to come back.
                outcome = "offline";
                Diagnostics.event("metadata_network_offline", "operation_id", operation, "service", service,
                                  "connectivity", Diagnostics.connectivity());
                throw error;
            }
            // R112 (owner, 12 Dec): a request stopped because the page was left is "cancelled", never a fault.
            if (cancelled(error))
            {
                outcome = "cancelled";
                Diagnostics.event("metadata_request_cancelled", "operation_id", operation, "service", service);
            }
            // G2: a 404 ("not on TMDB") or a cancel is counted in the minute's line; a real failure keeps its event.
            boolean notOnTmdb = error instanceof StatusException && ((StatusException) error).status == 404;
            if (!notOnTmdb && !"cancelled".equals(outcome))
                Diagnostics.error("metadata_network_failed", error, "operation_id", operation, "service", service,
                                  "endpoint_category", endpointCategory(Uri.parse(url).getPath()), "status", status,
                                  "body_bytes", facts[1], "step", "fetching", "reason",
                                  error.getClass().getSimpleName());
            throw error;
        }
        finally
        {
            com.archos.mediacenter.video.diagnostics.RequestMinutes.record(
                service, status, SystemClock.elapsedRealtime() - started, outcome(outcome));
        }
    }

    public static List<Provider> providers(Context context, String country) throws Exception
    {
        if (country == null || !country.matches("[A-Z]{2}"))
            throw new IOException("Invalid provider country");
        installProviderRefresh(context);
        return ProviderCatalogueCache.load(prefs(context), country, System.currentTimeMillis(),
                                           () -> fetchProviders(context, country));
    }

    public static long providersLastUpdated(Context context, String country)
    {
        return ProviderCatalogueCache.lastUpdated(prefs(context), country);
    }

    private static final java.util.concurrent.ScheduledExecutorService PROVIDER_REFRESH =
        Executors.newSingleThreadScheduledExecutor();
    private static boolean providerRefreshInstalled;
    private static SharedPreferences.OnSharedPreferenceChangeListener providerCountryChanged;

    public static synchronized void installProviderRefresh(Context context)
    {
        if (providerRefreshInstalled)
            return;
        providerRefreshInstalled = true;
        Context app = context.getApplicationContext();
        SharedPreferences settings = prefs(app);
        providerCountryChanged = (preferences, key) ->
        {
            if (COUNTRY.equals(key))
            {
                String region = country(app);
                preferences.edit().putBoolean(ProviderCatalogueCache.refreshKey(region), true).apply();
                IO.execute(() -> refreshProviders(app));
            }
        };
        settings.registerOnSharedPreferenceChangeListener(providerCountryChanged);
        PROVIDER_REFRESH.scheduleWithFixedDelay(() -> refreshProviders(app), 0, 24, TimeUnit.HOURS);
    }

    private static void refreshProviders(Context context)
    {
        try
        {
            providers(context, country(context));
        }
        catch (Exception unavailable)
        {
            Diagnostics.error("provider_catalogue_refresh_failed", unavailable);
        }
    }

    private static List<Provider> fetchProviders(Context context, String country) throws Exception
    {
        Map<Integer, Provider> result = new HashMap<>();
        Map<Integer, Integer> ranks = new HashMap<>();
        for (String kind : new String[] {"movie", "tv"})
        {
            JSONArray entries = api(context, "watch/providers/" + kind, country).getJSONArray("results");
            for (int i = 0; i < entries.length(); i++)
            {
                JSONObject p = entries.getJSONObject(i);
                int id = p.getInt("provider_id");
                JSONObject priorities = p.optJSONObject("display_priorities");
                int rank = priorities == null ? p.optInt("display_priority", 10000) : priorities.optInt(country, 10000);
                ranks.merge(id, rank, Math::min);
                result.put(id, new Provider(id, p.getString("provider_name"), p.optString("logo_path")));
            }
        }
        List<Provider> sorted = new ArrayList<>(result.values());
        sorted.sort(Comparator.comparingInt((Provider p) -> ranks.getOrDefault(p.id, 10000))
                        .thenComparing(p -> p.name.toLowerCase(Locale.ROOT)));
        return sorted;
    }

    public static Availability load(Context context, String kind, long id, String country) throws Exception
    {
        return load(context, kind, id, country, -1);
    }

    public static Availability load(Context context, String kind, long id, String country, int season) throws Exception
    {
        return load(context, kind, id, country, season, HTTP);
    }

    /** Worker-only availability with caller-owned transport cancellation; the master switch still applies. */
    public static Availability load(Context context, String kind, long id, String country, int season,
                                    OkHttpClient client) throws Exception
    {
        if (!enabled(context))
            return noAvailability();
        if (!("movie".equals(kind) || "tv".equals(kind)) || id <= 0)
            throw new IOException("Missing title ID");
        String key = kind + ":" + id + ":" + country + ":" + season;
        synchronized (CACHE)
        {
            Cached c = CACHE.get(key);
            if (c != null && System.currentTimeMillis() - c.at < TTL)
                return c.value;
        }
        Availability persisted = cachedAvailability(context, kind, id, country, season);
        if (persisted != null)
        {
            synchronized (CACHE)
            {
                StreamingAnswers.Answer stored = StreamingAnswers.answer(context, key);
                CACHE.put(key, new Cached(persisted, stored == null ? 0 : stored.at()));
            }
            return persisted;
        }
        long corrected = "tv".equals(kind) ? StreamingAnswers.corrected(context, id) : -1;
        if (corrected > 0 && corrected != id)
            return load(context, kind, corrected, country, season, client);
        if (knownMissing(context, key))
            return noAvailability();
        JSONObject response;
        try
        {
            response = availabilityRequest(context,
                kind + "/" + id + (season >= 0 && "tv".equals(kind) ? "/season/" + season : "") + "/watch/providers",
                client);
        }
        catch (StatusException failure)
        {
            return notFound(context, kind, id, country, season, client, key, failure);
        }
        if (!enabled(context))
            return noAvailability();
        Availability availability = parseAvailability(response, country);
        synchronized (CACHE)
        {
            CACHE.put(key, new Cached(availability));
        }
        Set<String> knownProviders = new HashSet<>();
        for (Offer offer : availability.offers)
            knownProviders.add(Integer.toString(offer.provider.id));
        JSONObject answered = response.getJSONObject("results").optJSONObject(country);
        String snapshot = new JSONObject()
            .put("results", new JSONObject().put(country, answered == null ? new JSONObject() : answered))
            .toString();
        // R4: one batched write to the answers' own store, never settings.
        StreamingAnswers.putAnswer(context, key, knownProviders, snapshot, System.currentTimeMillis());
        return availability;
    }

    /** D7 (0.158.8): an HTTP answer that was not a success, with its status, so a 404 can be told apart. */
    public static final class StatusException extends IOException
    {
        public final int status;

        StatusException(int status)
        {
            // D16 (0.158.9 report): never "Availability service unavailable" for a 404; say what the answer was.
            super(status == 404 ? "TMDB doesn't have this (404)" : "TMDB answered " + status);
            this.status = status;
        }
    }

    static final long MISSING_TTL = StreamingAnswers.MISSING_MS;

    /**
     * D7 (0.158.8): where to watch for a show TMDB does not know by this id (43 × 404 in the 26 Nov diagnostics).
     * Shows matched long ago, or from an .nfo, can carry a TVDB id; TMDB is asked once which show that is, and the
     * answer is kept. A genuine 404 is kept as "no providers" for a day instead of being asked again on every view.
     */
    private static Availability notFound(Context context, String kind, long id, String country, int season,
                                         OkHttpClient client, String key, StatusException failure) throws Exception
    {
        if (failure.status != 404)
            throw failure;
        if ("tv".equals(kind) && StreamingAnswers.corrected(context, id) < 0)
        {
            long tmdb = tmdbForTvdb(context, id, client);
            StreamingAnswers.putCorrected(context, id, tmdb > 0 ? tmdb : 0);
            if (tmdb > 0 && tmdb != id)
            {
                Diagnostics.event("provider_metadata_id_corrected", "media_kind", kind);
                return load(context, kind, tmdb, country, season, client);
            }
        }
        StreamingAnswers.putMissing(context, key, System.currentTimeMillis());
        Diagnostics.event("provider_metadata_not_found", "media_kind", kind, "season", season);
        Availability none = noAvailability();
        synchronized (CACHE)
        {
            CACHE.put(key, new Cached(none));
        }
        return none;
    }

    private static long tmdbForTvdb(Context context, long tvdb, OkHttpClient client)
    {
        try
        {
            JSONObject found = api(context, "find/" + tvdb, null, 0,
                                   Collections.singletonMap("external_source", "tvdb_id"), client);
            JSONArray shows = found.optJSONArray("tv_results");
            return shows == null || shows.length() == 0 ? -1 : shows.getJSONObject(0).optLong("id", -1);
        }
        catch (Exception unavailable)
        {
            return -1;
        }
    }

    static boolean knownMissing(Context context, String key)
    {
        return StreamingAnswers.missing(context, key);
    }

    private static JSONObject availabilityRequest(Context context, String path, OkHttpClient base) throws Exception
    {
        java.util.concurrent.atomic.AtomicReference<okhttp3.Call> active =
            new java.util.concurrent.atomic.AtomicReference<>();
        SharedPreferences.OnSharedPreferenceChangeListener listener = (preferences, key) -> {
            if (ENABLED.equals(key) && !enabled(context) && active.get() != null)
                active.get().cancel();
        };
        SharedPreferences preferences = prefs(context);
        preferences.registerOnSharedPreferenceChangeListener(listener);
        try
        {
            OkHttpClient.Builder builder = base.newBuilder();
            builder.interceptors().add(0, chain -> {
                active.set(chain.call());
                if (!enabled(context))
                    chain.call().cancel();
                return chain.proceed(chain.request());
            });
            return api(context, path, null, 0, Collections.emptyMap(), builder.build());
        }
        finally
        {
            preferences.unregisterOnSharedPreferenceChangeListener(listener);
        }
    }

    /** Disk-only availability; null means unknown/stale, not known unavailable. */
    public static Availability cachedAvailability(Context context, String kind, long id, String country, int season)
    {
        if (!enabled(context))
            return noAvailability();
        String key = kind + ":" + id + ":" + country + ":" + season;
        StreamingAnswers.Answer stored = StreamingAnswers.answer(context, key);
        if (stored == null)
            return null;
        try
        {
            String value = stored.snapshot();
            if (value.isEmpty())
                return null;
            JSONObject payload = new JSONObject(value);
            if (payload.optJSONObject("results") == null)
                return null;
            return parseAvailability(payload, country);
        }
        catch (Exception invalid)
        {
            return null;
        }
    }

    /** Only fresh, successfully returned availability is eligible; unknown is not a match. */
    public static boolean knownOn(Context context, String kind, long id, String provider)
    {
        if (!enabled(context))
            return false;
        String key = kind + ":" + id + ":" + country(context) + ":-1";
        if (id <= 0)
            return false;
        StreamingAnswers.Answer stored = StreamingAnswers.answer(context, key);
        return stored != null && stored.providers().contains(provider);
    }

    public static List<Provider> selectedCatalogue(Context context)
    {
        installProviderRefresh(context);
        List<Provider> result = new ArrayList<>();
        if (Viewer.guest(context))
        {
            return result;
        }
        Set<String> selected = selected(context);
        try
        {
            JSONArray rows = new JSONArray(prefs(context).getString("streaming_catalogue_" + country(context), "[]"));
            for (int i = 0; i < rows.length(); i++)
            {
                JSONObject p = rows.getJSONObject(i);
                if (selected.remove(Integer.toString(p.getInt("id"))))
                    result.add(new Provider(p.getInt("id"), p.getString("name"), p.optString("logo")));
            }
        }
        catch (Exception ignored)
        {
        }
        for (String id : selected)
            try
            {
                result.add(new Provider(Integer.parseInt(id), "Saved provider " + id));
            }
            catch (NumberFormatException ignored)
            {
            }
        result.sort(Comparator.comparing(p -> p.name.toLowerCase(Locale.ROOT)));
        return result;
    }

    /** Title-link enrichment happens on selection; availability is displayed immediately. */
    public static String titleLink(Context context, String kind, long id, String country, Availability availability,
                                   int providerId)
    {
        if (!enabled(context))
            return "";
        if (!availability.offers.isEmpty() && isTmdbWatchUrl(availability.watchUrl, kind, id))
        {
            try
            {
                // The documented TMDb watch page contains the actual JustWatch title links.
                // This enrichment is optional: a changed page must never break local playback.
                String url = Uri.parse(availability.watchUrl)
                                 .buildUpon()
                                 .clearQuery()
                                 .appendQueryParameter("locale", country)
                                 .build()
                                 .toString();
                Map<String, Integer> providerIds = new HashMap<>();
                for (Offer offer : availability.offers)
                    providerIds.put(offer.provider.name, offer.provider.id);
                Map<Integer, String> links = parseWatchLinks(get(url, 2 * 1024 * 1024), country, providerIds);
                return links.getOrDefault(providerId, "");
            }
            catch (Exception ignored)
            {
                /* use the explicitly labelled watch-page fallback */
            }
        }

        return "";
    }

    public static void invalidate()
    {
        synchronized (CACHE)
        {
            CACHE.clear();
        }
    }

    /** Read only public duration metadata for an already authorised YouTube Extra. */
    public static long extraDuration(String key) throws IOException
    {
        if (key == null || !key.matches("[A-Za-z0-9_-]{11}"))
            throw new IOException("Invalid Extra identity");
        return parseExtraDuration(get("https://www.youtube.com/watch?v=" + key, 2 * 1024 * 1024), key);
    }

    static long parseExtraDuration(String html, String key)
    {
        if (html == null || key == null || !key.matches("[A-Za-z0-9_-]{11}"))
            return 0;
        String identity = "", duration = "";
        Matcher tags = Pattern.compile("<meta\\s[^>]{0,4096}>", Pattern.CASE_INSENSITIVE).matcher(html);
        Pattern attrs = Pattern.compile("([A-Za-z]+)\\s*=\\s*([\"'])(.*?)\\2");
        while (tags.find())
        {
            Map<String, String> values = new HashMap<>();
            Matcher fields = attrs.matcher(tags.group());
            while (fields.find())
                values.put(fields.group(1).toLowerCase(Locale.ROOT), fields.group(3));
            if ("videoId".equals(values.get("itemprop")))
                identity = values.getOrDefault("content", "");
            if ("duration".equals(values.get("itemprop")))
                duration = values.getOrDefault("content", "");
        }
        if (!key.equals(identity))
            return 0;
        Matcher iso = Pattern.compile("PT(?:(\\d{1,3})H)?(?:(\\d{1,5})M)?(?:(\\d{1,7})S)?").matcher(duration);
        if (!iso.matches())
            return 0;
        long seconds = (iso.group(1) == null ? 0 : Long.parseLong(iso.group(1)) * 3600) +
                       (iso.group(2) == null ? 0 : Long.parseLong(iso.group(2)) * 60) +
                       (iso.group(3) == null ? 0 : Long.parseLong(iso.group(3)));
        return seconds > 0 && seconds <= 86400 ? seconds : 0;
    }

    static boolean isTmdbWatchUrl(String url, String kind, long id)
    {
        if (url == null)
            return false;
        Uri u = Uri.parse(url);
        if (!"https".equals(u.getScheme()) || !"www.themoviedb.org".equals(u.getHost()))
            return false;
        List<String> path = u.getPathSegments();
        return (path.size() == 3 ||
                "tv".equals(kind) && path.size() == 5 && "season".equals(path.get(2)) &&
                    path.get(3).matches("[0-9]{1,4}") ||
                "tv".equals(kind) && path.size() == 7 && "season".equals(path.get(2)) &&
                    path.get(3).matches("[0-9]{1,4}") && "episode".equals(path.get(4)) &&
                    path.get(5).matches("[0-9]{1,4}")) &&
            kind.equals(path.get(0)) && (path.get(1).equals(Long.toString(id)) || path.get(1).startsWith(id + "-")) &&
            "watch".equals(path.get(path.size() - 1));
    }

    /** An API-supplied season/series offer cannot establish availability for an exact episode. */
    public static boolean exactEpisodeAvailability(Availability availability, long showId, int season, int episode)
    {
        if (availability == null || !isTmdbWatchUrl(availability.watchUrl, "tv", showId))
            return false;
        List<String> path = Uri.parse(availability.watchUrl).getPathSegments();
        return path.size() == 7 && Integer.toString(season).equals(path.get(3)) &&
            Integer.toString(episode).equals(path.get(5));
    }

    public static String episodeLink(Context c, long showId, int season, int episode, Availability availability,
                                     int provider)
    {
        if (!enabled(c) || !exactEpisodeAvailability(availability, showId, season, episode))
            return "";
        String link = titleLink(c, "tv", showId, country(c), availability, provider);
        return safeWebUrl(link) ? resolveTitleUrl(link) : availability.watchUrl;
    }

    public static Availability parseAvailability(JSONObject root, String country) throws Exception
    {
        JSONObject regions = root.optJSONObject("results");
        JSONObject region = regions == null ? null : regions.optJSONObject(country);
        if (region == null)
            return new Availability(Collections.emptyList(), "");
        Map<Integer, Offer> offers = new LinkedHashMap<>();
        for (String type : new String[] {"flatrate", "free", "ads"})
        {
            JSONArray entries = region.optJSONArray(type);
            if (entries == null)
                continue;
            for (int i = 0; i < entries.length(); i++)
            {
                JSONObject p = entries.optJSONObject(i);
                if (p == null || p.optInt("provider_id") <= 0 || p.optString("provider_name").isEmpty())
                    continue;
                int id = p.getInt("provider_id");
                if (!offers.containsKey(id))
                    offers.put(
                        id, new Offer(new Provider(id, p.getString("provider_name"), p.optString("logo_path")), type));
            }
        }
        return new Availability(new ArrayList<>(offers.values()), region.optString("link"));
    }

    public static List<Offer> filter(Availability availability, Set<String> selected, String preferred)
    {
        List<Offer> result = new ArrayList<>();
        for (Offer o : availability.offers)
            if (selected.contains(Integer.toString(o.provider.id)))
                result.add(o);
        result.sort(Comparator.comparingInt((Offer o) -> Integer.toString(o.provider.id).equals(preferred) ? 0 : 1)
                        .thenComparing(o -> o.provider.name));
        return result;
    }

    private static final Pattern WATCH_LINK = Pattern.compile("https://click\\.justwatch\\.com/[^\\s\"'<>]+");

    /** Extract only country-matched, non-transactional links with explicit provider IDs. */
    public static Map<Integer, String> parseWatchLinks(String html, String country)
    {
        return parseWatchLinks(html, country, Collections.emptyMap());
    }

    static Map<Integer, String> parseWatchLinks(String html, String country, Map<String, Integer> providerIds)
    {
        Map<Integer, String> links = new HashMap<>();
        Matcher matcher = WATCH_LINK.matcher(html);
        while (matcher.find())
        {
            try
            {
                Uri link = Uri.parse(matcher.group().replace("&amp;", "&"));
                if (!country.equalsIgnoreCase(link.getQueryParameter("uct_country")))
                    continue;
                String target = link.getQueryParameter("r");
                if (!safeWebUrl(target))
                    continue;
                String encoded = link.getQueryParameter("cx");
                if (encoded == null || encoded.length() > 16000)
                    continue;
                JSONObject context =
                    new JSONObject(new String(Base64.decode(encoded, Base64.URL_SAFE), StandardCharsets.UTF_8));
                JSONArray data = context.getJSONArray("data");
                for (int i = 0; i < data.length(); i++)
                {
                    JSONObject item = data.getJSONObject(i);
                    if (!item.optString("schema").contains("/clickout_context/"))
                        continue;
                    JSONObject offer = item.getJSONObject("data");
                    if (allowedType(offer.optString("monetizationType")) && offer.optInt("providerId") > 0)
                    {
                        // TMDb and JustWatch can assign different IDs to the same named provider.
                        String providerName = offer.optString("provider");
                        if (!providerIds.isEmpty() && !providerIds.containsKey(providerName))
                            continue;
                        int providerId = providerIds.getOrDefault(providerName, offer.getInt("providerId"));
                        links.putIfAbsent(providerId, target);
                    }
                }
            }
            catch (Exception ignored)
            {
                /* malformed individual offer: ignore it */
            }
        }
        return links;
    }

    /** Resolve an affiliate redirect only when the viewer selects the offer. */
    public static String resolveTitleUrl(String url)
    {
        return resolveTitleUrl(url, HTTP);
    }

    static String resolveTitleUrl(String url, OkHttpClient client)
    {
        if (!safeWebUrl(url))
            return "";
        String host = Uri.parse(url).getHost();
        // Only known link redirectors need expansion; normal provider links are left intact.
        if (host == null ||
            !(host.endsWith(".bn5x.net") || host.endsWith(".pxf.io") || host.equals("click.justwatch.com")))
            return url;
        OkHttpClient redirects = client.newBuilder().addInterceptor(ServiceCalls.watch()).followRedirects(false)
                                     .followSslRedirects(false).build();
        String operation = Diagnostics.operation("provider_redirect");
        long started = SystemClock.elapsedRealtime();
        String current = url;
        try
        {
            for (int i = 0; i < 5; i++)
            {
                long requestStarted = SystemClock.elapsedRealtime();
                int status = 0;
                String outcome = "transport_failed";
                try (Response response = redirects.newCall(new Request.Builder().url(current).head().build()).execute())
                {
                    status = response.code();
                    String location = response.header("Location");
                    if (response.code() < 300 || response.code() >= 400 || location == null)
                    {
                        outcome = response.isSuccessful() ? "resolved" : "unresolved_http";
                        return current;
                    }
                    okhttp3.HttpUrl next = response.request().url().resolve(location);
                    if (next == null || !safeWebUrl(next.toString()))
                    {
                        outcome = "unsafe_redirect";
                        return url;
                    }
                    current = next.toString();
                    outcome = "redirect";
                }
                catch (Exception e)
                {
                    return url;
                }
                finally
                {
                    Diagnostics.event("resolved".equals(outcome) || "redirect".equals(outcome)
                                          ? "provider_request_complete"
                                          : "provider_request_failed",
                                      "operation_id", operation, "provider", "provider_link", "operation_type",
                                      "title_redirect", "status", status, "outcome", outcome, "redirect_index", i,
                                      "duration_ms", SystemClock.elapsedRealtime() - requestStarted, "retry_number", 0,
                                      "connectivity", Diagnostics.connectivity());
                }
            }
            return current;
        }
        finally
        {
            Diagnostics.finishOperation(operation, "provider_redirect", started);
        }
    }

    public static boolean safeWebUrl(String url)
    {
        if (url == null || url.length() > 12000)
            return false;
        Uri u = Uri.parse(url);
        String host = u.getHost();
        return "https".equals(u.getScheme()) && host != null && host.contains(".") && u.getUserInfo() == null &&
            !host.equals("localhost") && !host.matches("[0-9.]+") && !host.endsWith(".local");
    }

    private StreamingRepository()
    {
    }
}
