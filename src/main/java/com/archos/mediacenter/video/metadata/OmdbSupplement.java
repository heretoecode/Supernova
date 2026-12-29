package com.archos.mediacenter.video.metadata;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

/** Exact-ID supplementary ratings only. Production access is deliberately denied pending entitlement. */
public final class OmdbSupplement
{
    /** A future binding must use an authorised per-user encrypted key or approved backend, never an APK secret. */
    public interface Access
    {
        boolean permitted();
        /** Must atomically enforce the account's remaining daily budget; false means no request. */
        boolean acquireRequest();
        String apiKey();
    }
    public interface Transport
    {
        JSONObject get(HttpUrl url) throws Exception;
    }

    public static final class Ratings
    {
        public static final Ratings EMPTY = new Ratings("", "", "", "", "");
        public final String imdb, rottenTomatoes, metacritic, awards, imdbVotes, tomatoReviews, metacriticReviews;

        private Ratings(String imdb, String rt, String mc, String awards, String votes)
        {
            this(imdb, rt, mc, awards, votes, "", "");
        }

        private Ratings(String imdb, String rt, String mc, String awards, String votes, String rtCount, String mcCount)
        {
            this.imdb = imdb;
            rottenTomatoes = rt;
            metacritic = mc;
            this.awards = awards;
            imdbVotes = votes;
            tomatoReviews = rtCount;
            metacriticReviews = mcCount;
        }

        /** Counts supplied by an authorised provider adapter, never derived from another score. */
        public Ratings withReviewCounts(String rt, String mc)
        {
            return new Ratings(imdb, rottenTomatoes, metacritic, awards, imdbVotes, count(rt), count(mc));
        }

        public boolean hasData(int row)
        {
            return !value(row).isEmpty() || row == 0 && !imdbVotes.isEmpty() || row == 1 && !tomatoReviews.isEmpty() ||
                row == 2 && !metacriticReviews.isEmpty();
        }

        public String countsSignature()
        {
            return imdbVotes + "|" + tomatoReviews + "|" + metacriticReviews;
        }

        public String value(int row)
        {
            return row == 0 ? imdb : row == 1 ? rottenTomatoes : row == 2 ? metacritic : awards;
        }
    }

    private static final Access DENIED = new Access() {
        @Override public boolean permitted()
        {
            return false;
        }
        @Override public boolean acquireRequest()
        {
            return false;
        }
        @Override public String apiKey()
        {
            return "";
        }
    };
    /** Kept for callers without a Context: always denied. App code uses {@link #production(android.content.Context)}. */
    public static final OmdbSupplement PRODUCTION = new OmdbSupplement(DENIED, new HttpsTransport());

    /** Settings key holding the owner's own OMDb API key (entered on the device, never bundled in the APK). */
    public static final String PREF_API_KEY = "omdb_api_key";
    /** Stay safely under OMDb's free tier of 1,000 requests per day. */
    static final int DAILY_BUDGET = 900;
    private static final String PREF_BUDGET_DAY = "omdb_budget_day", PREF_BUDGET_USED = "omdb_budget_used";
    private static final Transport SHARED_TRANSPORT = new HttpsTransport();

    /**
     * Owner decision 2 Nov 2026: Reception shows IMDb, Rotten Tomatoes, Metacritic and awards via
     * OMDb using the owner's own key, typed once into Settings. Enabled only when a key is present.
     */
    public static OmdbSupplement production(Context context)
    {
        return new OmdbSupplement(
            new UserKeyAccess(PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())),
            SHARED_TRANSPORT);
    }

    /** Per-device key from Settings, with a persisted per-day request budget. */
    static final class UserKeyAccess implements Access
    {
        private final SharedPreferences prefs;

        UserKeyAccess(SharedPreferences prefs)
        {
            this.prefs = prefs;
        }

        @Override public boolean permitted()
        {
            return validKey(apiKey());
        }

        @Override public String apiKey()
        {
            String key = prefs.getString(PREF_API_KEY, "");
            return key == null ? "" : key.trim();
        }

        @Override public boolean acquireRequest()
        {
            synchronized (UserKeyAccess.class)
            {
                // java.time is unavailable on API 23; use the legacy formatter in UTC.
                SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                day.setTimeZone(TimeZone.getTimeZone("UTC"));
                String today = day.format(new Date());
                int used = today.equals(prefs.getString(PREF_BUDGET_DAY, "")) ? prefs.getInt(PREF_BUDGET_USED, 0) : 0;
                if (used >= DAILY_BUDGET)
                    return false;
                return prefs.edit().putString(PREF_BUDGET_DAY, today).putInt(PREF_BUDGET_USED, used + 1).commit();
            }
        }
    }

    static boolean validKey(String key)
    {
        return key != null && key.matches("[A-Za-z0-9]{8,64}");
    }

    /** Settings validation that catches remote-control typos; blank (ratings off) is allowed. Null means OK. */
    public static String keyProblem(String value)
    {
        String key = value == null ? "" : value.trim();
        return key.isEmpty() || validKey(key) ? null
                                              : "That doesn't look like an OMDb key. It's the short code of letters "
                                                    + "and numbers in the omdbapi.com activation email.";
    }

    private final Access access;
    private final Transport transport;

    public OmdbSupplement(Access access, Transport transport)
    {
        this.access = access;
        this.transport = transport;
    }

    public boolean enabled()
    {
        return access.permitted();
    }

    /** Disk-only supplement delivery for Details' initial cached result. */
    public static Ratings cached(Context context, String kind, long titleId)
    {
        JSONObject data = new OmdbRatingsCache(context, kind, titleId).cached();
        return data == null ? Ratings.EMPTY : parse(data, data.optString("imdbID"), omdbKind(kind));
    }

    /** R270: true when {@link #rated} and {@link #cached} answer from memory, so the screen's own thread may ask. */
    public static boolean ready(Context context, String kind, long titleId)
    {
        return OmdbRatingsCache.prepared() && new OmdbRatingsCache(context, kind, titleId).ready();
    }

    /** Worker only: the folder is known before a page asks {@link #ready}. */
    public static void prepare(Context context)
    {
        OmdbRatingsCache.prepare(context);
    }

    /**
     * P126: OMDb's "Rated" (a US rating) from the kept answer, or null. Only kept when the owner has entered an OMDb
     * key, so without one this is always null.
     */
    public static String rated(Context context, String kind, long titleId)
    {
        if (context == null || titleId <= 0 || !("movie".equals(kind) || "tv".equals(kind)))
        {
            return null;
        }
        JSONObject data = new OmdbRatingsCache(context, kind, titleId).cached();
        String value = data == null ? "" : data.optString("Rated").trim();
        if (value.isEmpty() || "N/A".equalsIgnoreCase(value))
        {
            return null;
        }
        return value;
    }

    private static String omdbKind(String kind)
    {
        return "tv".equals(kind) ? "series" : kind;
    }

    /** Run on the Details worker; failed refreshes keep the previous values and still observe the weekly limit. */
    public Ratings loadCached(Context context, String kind, long titleId, Callable<String> imdbId)
    {
        if (!enabled())
        {
            return cached(context, kind, titleId);
        }
        JSONObject data = new OmdbRatingsCache(context, kind, titleId)
                              .load(System.currentTimeMillis(), () -> request(imdbId.call(), omdbKind(kind)));
        return data == null ? Ratings.EMPTY : parse(data, data.optString("imdbID"), omdbKind(kind));
    }

    /** Exact-ID lookup; the persisted weekly policy is exposed by loadCached. */
    public Ratings load(String imdbId, String kind)
    {
        try
        {
            return parse(request(imdbId, kind), imdbId, kind);
        }
        catch (Exception unavailable)
        {
            return Ratings.EMPTY;
        }
    }

    private JSONObject request(String imdbId, String kind) throws Exception
    {
        if (!access.permitted() || imdbId == null || !imdbId.matches("tt[0-9]{7,10}") ||
            !("movie".equals(kind) || "series".equals(kind) || "episode".equals(kind)))
        {
            throw new IOException("Supplement access or identity unavailable");
        }
        String key = access.apiKey();
        if (key == null || !key.matches("[A-Za-z0-9]{8,64}") || !access.acquireRequest())
        {
            throw new IOException("Supplement request budget unavailable");
        }
        HttpUrl url = HttpUrl.parse("https://www.omdbapi.com/")
                          .newBuilder()
                          .addQueryParameter("apikey", key)
                          .addQueryParameter("i", imdbId)
                          .addQueryParameter("type", kind)
                          .addQueryParameter("r", "json")
                          .build();
        JSONObject data = transport.get(url);
        if (data == null || !"True".equalsIgnoreCase(data.optString("Response")) ||
            !imdbId.equals(data.optString("imdbID")) || !kind.equals(data.optString("Type")))
        {
            throw new IOException("Supplement returned no matching title");
        }
        return data;
    }

    public static Ratings parse(JSONObject data, String imdbId, String kind)
    {
        if (data == null || !"True".equalsIgnoreCase(data.optString("Response")) ||
            !imdbId.equals(data.optString("imdbID")) || !kind.equals(data.optString("Type")))
            return Ratings.EMPTY;
        String imdb = score(data.optString("imdbRating"), 10, "/10"), rt = "",
               mc = score(data.optString("Metascore"), 100, "/100");
        JSONArray rows = data.optJSONArray("Ratings");
        if (rows != null)
            for (int n = 0; n < Math.min(rows.length(), 12); n++)
            {
                JSONObject row = rows.optJSONObject(n);
                if (row == null)
                    continue;
                String source = row.optString("Source"), value = row.optString("Value");
                if ("Internet Movie Database".equals(source) && value.endsWith("/10"))
                    imdb = score(value.substring(0, value.length() - 3), 10, "/10");
                else if ("Rotten Tomatoes".equals(source) && value.endsWith("%"))
                    rt = score(value.substring(0, value.length() - 1), 100, "%");
                else if ("Metacritic".equals(source) && value.endsWith("/100"))
                    mc = score(value.substring(0, value.length() - 4), 100, "/100");
            }
        String votes = clean(data.optString("imdbVotes"), 32);
        if (!votes.matches("[0-9]{1,12}|[0-9]{1,3}(,[0-9]{3}){1,3}"))
            votes = "";
        return new Ratings(imdb, rt, mc, awardText(data.optString("Awards")), votes,
                           count(data.optString("tomatoReviews")), "");
    }

    /** Preserve genuine provider line breaks in award details. */
    private static String awardText(String value)
    {
        if (value == null)
            return "";
        value = value.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (value.isEmpty() || value.equalsIgnoreCase("N/A") || value.equalsIgnoreCase("null"))
            return "";
        value = value.replaceAll("[\\p{Cntrl}&&[^\\n]]", " ");
        return value.substring(0, Math.min(512, value.length()));
    }

    private static String count(String value)
    {
        String clean = clean(value, 32);
        return clean.matches("[0-9]{1,12}|[0-9]{1,3}(,[0-9]{3}){1,3}") ? clean : "";
    }

    private static String score(String text, int maximum, String suffix)
    {
        try
        {
            if (!text.matches("[0-9]{1,3}(\\.[0-9]{1,2})?"))
                return "";
            double value = Double.parseDouble(text);
            return value >= 0 && value <= maximum ? text + suffix : "";
        }
        catch (Exception invalid)
        {
            return "";
        }
    }

    private static String clean(String value, int limit)
    {
        if (value == null)
            return "";
        value = value.trim();
        return value.isEmpty() || value.equalsIgnoreCase("N/A") || value.equalsIgnoreCase("null")
            ? ""
            : value.replaceAll("[\\p{Cntrl}]", " ").substring(0, Math.min(limit, value.length()));
    }

    private static final class HttpsTransport implements Transport
    {
        private final OkHttpClient http = new OkHttpClient.Builder()
                                              .addInterceptor(com.archos.medialib.ServiceCalls.watch())
                                              .connectTimeout(5, TimeUnit.SECONDS)
                                              .readTimeout(8, TimeUnit.SECONDS)
                                              .callTimeout(10, TimeUnit.SECONDS)
                                              .followRedirects(false)
                                              .followSslRedirects(false)
                                              .build();

        public JSONObject get(HttpUrl url) throws Exception
        {
            long started = android.os.SystemClock.elapsedRealtime();
            int status = 0;
            long bodyBytes = -1;
            String outcome = "failure";
            try (
                Response response =
                    http.newCall(new Request.Builder().url(url).header("Accept", "application/json").build()).execute())
            {
                status = response.code();
                if (!response.isSuccessful() || response.body() == null || response.body().contentLength() > 65536)
                    throw new IOException("Supplement unavailable");
                try (InputStream in = response.body().byteStream();
                     ByteArrayOutputStream out = new ByteArrayOutputStream())
                {
                    byte[] buffer = new byte[4096];
                    int length;
                    while ((length = in.read(buffer)) != -1)
                    {
                        if (out.size() + length > 65536)
                            throw new IOException("Supplement too large");
                        out.write(buffer, 0, length);
                    }
                    bodyBytes = out.size();
                    JSONObject result = new JSONObject(out.toString("UTF-8"));
                    outcome = "success";
                    return result;
                }
            }
            catch (Exception failure)
            {
                com.archos.mediacenter.video.diagnostics.Diagnostics.error(
                    "metadata_request_failed", failure, "service", "omdb", "endpoint_category", "ratings", "status",
                    status, "body_bytes", bodyBytes);
                throw failure;
            }
            finally
            {
                com.archos.mediacenter.video.diagnostics.Diagnostics.event(
                    "metadata_request_result",
                    com.archos.mediacenter.video.diagnostics.DiagnosticHttpEvent.result(
                        "omdb", "ratings", status, bodyBytes, android.os.SystemClock.elapsedRealtime() - started,
                        "network", outcome));
            }
        }
    }
}
