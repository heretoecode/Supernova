package com.archos.mediacenter.video.metadata;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.backup.CanonicalMatchExecutor;
import com.archos.mediacenter.video.utils.backup.CanonicalMatchMaterial;
import com.archos.mediacenter.video.utils.backup.MediaMatchInventory;
import com.archos.mediacenter.video.utils.backup.MediaMatchManualChanges;
import com.archos.mediacenter.video.utils.backup.PortableMediaMatches;
import com.archos.mediaprovider.video.VideoOpenHelper;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.OwnedCanonicalBatch;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** Worker-only explicit matching API. Provider material is prepared before an owned native transaction begins. */
public final class FixMatchRepository
{
    public interface Transport
    {
        JSONObject request(String path, Map<String, String> parameters) throws Exception;

        default JSONArray trakt(String path) throws Exception
        {
            return new JSONArray();
        }
    }

    public static final class Candidate
    {
        public final long id;
        public final String title;
        public final String year;
        public final String kind;
        public final String poster;
        public final boolean currentMatch;
        public final int matchScore;
        public final boolean bestMatch;

        Candidate(JSONObject row, String kind, String currentKind, long currentId) throws Exception
        {
            this(row, kind, currentKind, currentId, 0, false);
        }

        Candidate(JSONObject row, String kind, String currentKind, long currentId, int score, boolean best)
            throws Exception
        {
            matchScore = score;
            bestMatch = best;
            id = row.getLong("id");
            if (id <= 0 || id > Integer.MAX_VALUE)
                throw new IOException("Invalid match identity");
            this.kind = kind;
            title = row.getString("tv".equals(kind) ? "name" : "title");
            String date = row.optString("tv".equals(kind) ? "first_air_date" : "release_date");
            year = date.matches("[0-9]{4}.*") ? date.substring(0, 4) : "";
            String path = row.optString("poster_path");
            poster = path.startsWith("/") ? "https://image.tmdb.org/t/p/w342" + path : "";
            currentMatch = kind.equals(currentKind) && id == currentId;
        }
    }

    private final Context context;
    private final Transport transport;
    private final CanonicalMatchMaterial.Resolver resolver;

    public FixMatchRepository(Context context)
    {
        this(context,
             new Transport() {
                 @Override public JSONObject request(String path, Map<String, String> parameters) throws Exception
                 {
                     return StreamingRepository.matchSearch(context, path, parameters);
                 }

                 @Override public JSONArray trakt(String path) throws Exception
                 {
                     return StreamingRepository.traktDiscovery(context, path,
                                                               StreamingRepository.readOnlyNetworkClient());
                 }
             },
             CanonicalMatchMaterial.PROVIDER);
    }

    public FixMatchRepository(Context context, Transport transport, CanonicalMatchMaterial.Resolver resolver)
    {
        this.context = context.getApplicationContext();
        this.transport = transport;
        this.resolver = resolver;
    }

    /** Scope is movie/tv/all. Numeric TMDB IDs use scope; explicit tmdb:movie:123 or tmdb:tv:123 removes ambiguity. */
    public List<Candidate> search(String query, String scope, String currentKind, long currentId) throws Exception
    {
        if (!List.of("movie", "tv", "all").contains(scope))
            throw new IOException("Invalid match kind");
        String input = query == null ? "" : query.trim();
        if (input.isEmpty())
            return Collections.emptyList();
        if (input.length() > 240)
            throw new IOException("Match query too long");
        return search(input, scope, currentKind, currentId, () -> false);
    }

    /** Worker-only; cancellation returns no candidates. Existing apply() remains the only mutation. */
    public List<Candidate> search(String query, String scope, String currentKind, long currentId,
                                   BooleanSupplier cancelled) throws Exception
    {
        long started = android.os.SystemClock.elapsedRealtime();
        List<ForgivingMatchSearch.Hit> hits = ForgivingMatchSearch.search(query, scope,
            new ForgivingMatchSearch.Gateway() {
                @Override public JSONObject tmdb(String path, Map<String, String> parameters) throws Exception
                {
                    return transport.request(path, parameters);
                }

                @Override public JSONArray trakt(String path) throws Exception
                {
                    return transport.trakt(path);
                }
            }, cancelled);
        List<Candidate> result = new ArrayList<>();
        for (ForgivingMatchSearch.Hit hit : hits)
        {
            Candidate candidate = new Candidate(hit.row(), hit.kind(), currentKind, currentId,
                                                  hit.score(), hit.bestMatch());
            result.add(candidate);
        }
        // P121 (R110): each Fix match search: what was searched, how many came back and how long it took.
        com.archos.mediacenter.video.diagnostics.Diagnostics.event("fix_match_search", "query", query, "scope", scope,
            "results", result.size(), "ms", android.os.SystemClock.elapsedRealtime() - started, "cancelled",
            cancelled.getAsBoolean());
        return List.copyOf(result);
    }

    /** TV candidates require the file's known season/episode. This API never guesses episode numbers. */
    public void apply(long videoId, Candidate candidate, int season, int episode, BooleanSupplier cancelled)
        throws Exception
    {
        long started = android.os.SystemClock.elapsedRealtime();
        try
        {
            String before = title(videoId);
            int refreshed = applyMatch(videoId, candidate, season, episode, cancelled);
            // Whose the title is, and its tags, go with it to its new name (USERS_TAGS.md).
            People.of(context).renamed(before, title(videoId));
            // P121 (R110): the match chosen, "saved", and what was refreshed.
            com.archos.mediacenter.video.diagnostics.Diagnostics.event("fix_match_saved", "kind", candidate.kind,
                "tmdb_id", candidate.id, "best_match", candidate.bestMatch, "was_current", candidate.currentMatch,
                "season", season, "episode", episode, "records_refreshed", refreshed, "ms",
                android.os.SystemClock.elapsedRealtime() - started);
        }
        catch (Exception failure)
        {
            com.archos.mediacenter.video.diagnostics.Diagnostics.event("fix_match_not_saved", "kind",
                candidate == null ? "" : candidate.kind, "why", failure.getClass().getSimpleName(), "ms",
                android.os.SystemClock.elapsedRealtime() - started);
            throw failure;
        }
    }

    private String title(long videoId)
    {
        VideoDbInfo info = VideoDbInfo.fromId(context.getContentResolver(), videoId);
        return info == null ? null : Titles.of(info);
    }

    private int applyMatch(long videoId, Candidate candidate, int season, int episode, BooleanSupplier cancelled)
        throws Exception
    {
        if (com.archos.mediaprovider.video.PersonalVideoActions.isPersonal(context, videoId))
            throw new IOException("Personal video is excluded from matching");
        if (candidate == null || videoId <= 0)
            throw new IOException("Missing match target");
        if ("tv".equals(candidate.kind) && (season < 0 || episode < 1))
            throw new IOException("Episode numbers required");
        PortableMediaMatches.Match match = new PortableMediaMatches.Match(
            "movie".equals(candidate.kind) ? "tmdb:movie:" + candidate.id
                                             : "tmdb:tv:" + candidate.id + ":" + season + ":" + episode,
            null);
        MediaMatchInventory.Owner owner = MediaMatchInventory.capture(context).owners.get(videoId);
        if (owner == null)
            throw new IOException("File no longer indexed");
        Uri file;
        try (SQLiteDatabase read = SQLiteDatabase.openDatabase(VideoOpenHelper.getDatabaseFile(context).getPath(), null,
                                                               SQLiteDatabase.OPEN_READONLY);
             Cursor row =
                 read.query("files", new String[] {"_data"}, "_id=?", new String[] {"" + videoId}, null, null, null))
        {
            if (!row.moveToFirst() || row.isNull(0))
                throw new IOException("File location unavailable");
            file = Uri.parse(row.getString(0)); // Preserve the database's exact raw local path for the ownership guard.
        }
        List<OwnedCanonicalBatch> batches =
            new CanonicalMatchMaterial.Preparation(context).prepare(owner, match, file, resolver);
        if (cancelled.getAsBoolean())
            throw new java.io.InterruptedIOException("Match cancelled");
        MediaMatchManualChanges.mark(context, videoId);
        try (VideoOpenHelper helper = new VideoOpenHelper(context))
        {
            SQLiteDatabase database = helper.getWritableDatabase();
            database.beginTransaction();
            try
            {
                try (Cursor allowed = database.query("files", new String[] {"_id"}, "_id=? AND " +
                    com.archos.mediaprovider.video.PersonalVideoActions.VISIBLE,
                    new String[] {"" + videoId}, null, null, null))
                {
                    if (!allowed.moveToFirst())
                        throw new IOException("Personal video or stale file is excluded from matching");
                }
                Map<String, Object> before = userState(database, videoId);
                for (OwnedCanonicalBatch batch : batches)
                {
                    CanonicalMatchExecutor.apply(context, database, batch, cancelled);
                }
                if (!before.equals(userState(database, videoId)))
                    throw new IOException("Match operation changed playback state");
                if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted())
                    throw new java.io.InterruptedIOException("Match cancelled before commit");
                database.setTransactionSuccessful();
            }
            finally
            {
                database.endTransaction();
            }
        }
        WrongMatches.production(context).applied(videoId);
        com.archos.mediaprovider.video.LibraryHealthEvidence.clear(context, file.toString(),
            com.archos.mediaprovider.video.LibraryHealthEvidence.Kind.NOT_MATCHED);
        PreviewLibraryLoader.invalidateHistoryCache(context);
        context.getContentResolver().notifyChange(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, null);
        return batches.size();
    }

    private static Map<String, Object> userState(SQLiteDatabase database, long id) throws IOException
    {
        Map<String, Object> state = new LinkedHashMap<>();
        try (Cursor row = database.query("files",
                                         new String[] {"bookmark", "Archos_bookmark", "Archos_lastTimePlayed",
                                                       "Archos_traktSeen", "Archos_hiddenByUser"},
                                         "_id=?", new String[] {"" + id}, null, null, null))
        {
            if (!row.moveToFirst())
                throw new IOException("Match target disappeared");
            for (int i = 0; i < row.getColumnCount(); i++)
            {
                state.put(row.getColumnName(i), row.isNull(i) ? null : row.getLong(i));
            }
        }
        return state;
    }
}
