package com.archos.mediacenter.video.leanback;

import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.utils.backup.BackupNames;
import com.archos.mediacenter.video.utils.backup.PortableTitleReferences;
import java.util.*;
import org.json.*;

/** Positive Home definition schema. Watch Next membership is independently owned and never exported here. */
public final class HomeIntentCodec {
    public static final String PENDING = "supernova_restore_pending_home_v2";

    private static void label(String value, int max) throws JSONException {
        if (value.length() > max || value.trim().isEmpty() || value.contains("://") || value.trim().startsWith("/")
            || value.trim().startsWith("\\") || value.matches("(?is)\\s*(?:[a-z]:|file:|content:)[/\\\\].*")
            || value.matches("(?is).*(?:password|token|secret|authorization|cookie)\\s*[:=].*"))
            throw new JSONException("Home label needs privacy review before backup");
    }

    /** True when a label can go in a backup as it is; a list's name on Trakt can be anything at all. */
    static boolean allowed(String value, int max) {
        try {
            label(value, max);
            return true;
        } catch (JSONException refused) {
            return false;
        }
    }

    /** A Trakt list row's own fields (TRAKT_ROW.md): the list, by its public number, name and line. */
    private static void putList(JSONObject item, PreviewHomeRows.Row row) throws JSONException {
        item.put("list", row.list)
            .put("listName", allowed(row.listName, 200) ? row.listName : "")
            .put("listLine", allowed(row.listLine, 200) ? row.listLine : "")
            .put("yours", row.yours);
    }

    private static int list(JSONObject row) throws JSONException {
        if (!row.getString("id").startsWith("trakt:"))
            return 0;
        Object list = row.get("list");
        if (!(list instanceof Integer || list instanceof Long) || ((Number) list).longValue() <= 0
            || !(row.get("yours") instanceof Boolean))
            throw new JSONException("Invalid Trakt list");
        for (String key : new String[] {
            "listName", "listLine"
        })
            if (!row.getString(key).isEmpty())
                label(row.getString(key), 200);
        return 4;
    }

    private static boolean known(String id) {
        return Arrays.asList(PreviewHomeRows.SYSTEM).contains(id) || id.matches("(?:custom|trakt):[a-zA-Z0-9-]{1,80}")
            || id.matches("page:[1-4]");
    }

    private static JSONArray refs(Set<String> keys, PortableTitleReferences identities) throws JSONException {
        JSONArray result = new JSONArray();
        Set<String> distinct = new LinkedHashSet<>();
        for (String key : keys)
            distinct.add(identities.reference(key));
        for (String ref : distinct)
            result.put(ref);
        return result;
    }

    public static JSONObject export(Context context, Snapshot snapshot) throws JSONException {
        PreviewHomeRows home = new PreviewHomeRows(context);
        PortableTitleReferences ids = new PortableTitleReferences(context, snapshot);
        JSONArray rows = new JSONArray();
        for (PreviewHomeRows.Row row : home.rows) {
            JSONObject item = new JSONObject()
                                  .put("id", row.id)
                                  .put("name", BackupNames.plain(row.name, row.custom() || row.trakt() ? 40 : 100,
                                                                 "Row"))
                                  .put("visible", row.visible)
                                  .put("dynamic", row.dynamic)
                                  .put("movies", row.movies)
                                  .put("tv", row.tv)
                                  .put("genres", row.genreRule)
                                  .put("sort", row.sort)
                                  .put("icon", row.icon)
                                  .put("matchAll", row.matchAll)
                                  .put("yearFrom", row.yearFrom)
                                  .put("yearTo", row.yearTo)
                                  .put("rating", row.rating)
                                  .put("descending", row.descending)
                                  .put("maximum", row.maximum);
            if (row.trakt())
                putList(item, row);
            item.put("members", row.id.equals("watchnext") ? new JSONArray() : refs(row.members, ids));
            item.put("calculated", row.id.equals("watchnext") ? new JSONArray() : refs(row.calculated, ids));
            rows.put(item);
        }
        String saved =
            PreferenceManager.getDefaultSharedPreferences(context).getString(PENDING, null);
        if (saved != null) {
            JSONObject pending = new JSONObject(saved);
            validatePending(pending);
            JSONArray unresolved = pending.getJSONArray("rows");
            for (int i = 0; i < unresolved.length(); i++) {
                JSONObject entry = unresolved.getJSONObject(i);
                for (int n = 0; n < rows.length(); n++) {
                    JSONObject row = rows.getJSONObject(n);
                    if (!row.getString("id").equals(entry.getString("id")) || row.getString("id").equals("watchnext"))
                        continue;
                    for (String key : new String[] {
                        "members", "calculated"
                    }) {
                        LinkedHashSet<String> values = new LinkedHashSet<>();
                        JSONArray existing = row.getJSONArray(key), extra = entry.getJSONArray(key);
                        for (int k = 0; k < existing.length(); k++)
                            values.add(existing.getString(k));
                        for (int k = 0; k < extra.length(); k++)
                            values.add(extra.getString(k));
                        row.put(key, new JSONArray(values));
                    }
                }
            }
        }
        JSONObject payload = new JSONObject().put("schema", 1).put("rows", rows);
        validate(payload);
        return payload;
    }

    private static void validatePending(JSONObject pending) throws JSONException {
        if (pending.length() != 2
            || !(pending.get("schema") instanceof Integer || pending.get("schema") instanceof Long)
            || pending.getLong("schema") != 1)
            throw new JSONException("Unsupported pending Home schema");
        JSONArray rows = pending.getJSONArray("rows");
        if (rows.length() > 200)
            throw new JSONException("Too many pending Home rows");
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String id = row.getString("id");
            if (row.length() != 3 || !ids.add(id)
                || !known(id))
                throw new JSONException("Invalid pending Home row");
            for (String key : new String[] {
                "members", "calculated"
            }) {
                JSONArray refs = row.getJSONArray(key);
                if (refs.length() > 100000)
                    throw new JSONException("Too many pending memberships");
                for (int n = 0; n < refs.length(); n++)
                    PortableTitleReferences.validate(refs.getString(n));
            }
        }
    }

    /** R295: a row's Years and Minimum rating, which backups made before 0.160.5 don't have. How many are here. */
    private static int filters(JSONObject row) throws JSONException {
        int here = 0;
        for (String key : new String[] {
            "yearFrom", "yearTo"
        })
            if (row.has(key)) {
                here++;
                Object year = row.get(key);
                if (!(year instanceof Integer || year instanceof Long) || ((Number) year).longValue() < 0
                    || ((Number) year).longValue() > 9999)
                    throw new JSONException("Invalid Home row years");
            }
        if (row.has("rating")) {
            here++;
            if (!(row.get("rating") instanceof Number) || !(row.getDouble("rating") >= 0)
                || !(row.getDouble("rating") <= 10))
                throw new JSONException("Invalid Home row rating");
        }
        return here;
    }

    public static void validate(JSONObject payload) throws JSONException {
        if (payload.length() != 2
            || !(payload.get("schema") instanceof Integer || payload.get("schema") instanceof Long)
            || payload.getLong("schema") != 1)
            throw new JSONException("Unsupported Home intent schema");
        JSONArray rows = payload.getJSONArray("rows");
        if (rows.length() > 200)
            throw new JSONException("Too many Home rows");
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String id = row.getString("id");
            if (row.length() != 14 + filters(row) + list(row) || !ids.add(id)
                || !known(id))
                throw new JSONException("Invalid Home row identity");
            label(row.getString("name"), id.startsWith("custom:") || id.startsWith("trakt:") ? 40 : 100);
            for (String key : new String[] {
                "visible", "dynamic", "movies", "tv", "matchAll", "descending"
            })
                if (!(row.get(key) instanceof Boolean))
                    throw new JSONException("Invalid Home row Boolean");
            if (!row.getBoolean("movies") && !row.getBoolean("tv"))
                throw new JSONException("Empty Home media types");
            if (!Arrays.asList("added", "title", "year").contains(row.getString("sort")))
                throw new JSONException("Unsupported Home sort");
            Object maximumValue = row.get("maximum");
            if (!(maximumValue instanceof Integer || maximumValue instanceof Long)
                || ((Number) maximumValue).longValue() < 0 || ((Number) maximumValue).longValue() > 30)
                throw new JSONException("Invalid Home maximum type or range");
            int maximum = row.getInt("maximum");
            if (maximum < 0 || maximum > 30
                || (id.startsWith("custom:") || id.startsWith("trakt:")) && !Arrays.asList(5, 10, 15, 20, 25, 30).contains(maximum))
                throw new JSONException("Invalid Home maximum");
            String genres = row.getString("genres"), icon = row.getString("icon");
            if (!genres.isEmpty())
                label(genres, 2048);
            if (!icon.isEmpty())
                label(icon, 80);
            for (String key : new String[] {
                "members", "calculated"
            }) {
                JSONArray refs = row.getJSONArray(key);
                if (refs.length() > 100000 || id.equals("watchnext") && refs.length() > 0)
                    throw new JSONException("Watch Next membership belongs to its own category");
                Set<String> unique = new HashSet<>();
                for (int n = 0; n < refs.length(); n++) {
                    String ref = refs.getString(n);
                    PortableTitleReferences.validate(ref);
                    if (!unique.add(ref))
                        throw new JSONException("Duplicate Home title reference");
                }
            }
        }
    }

    public static final class Prepared {
        public final String rows, pending;
        public final int unresolved;

        private Prepared(String rows, String pending, int unresolved) {
            this.rows = rows;
            this.pending = pending;
            this.unresolved = unresolved;
        }
    }

    /** Returns staged values only. Selected Home intent cannot clear unselected Watch Next or media state. */
    public static Prepared prepare(Context destination, JSONObject payload, Snapshot snapshot) throws JSONException {
        validate(payload);
        Map<String, String> available = PortableTitleReferences.available(snapshot);
        PreviewHomeRows existing = new PreviewHomeRows(destination);
        Set<String> watchNext = new LinkedHashSet<>();
        for (PreviewHomeRows.Row row : existing.rows)
            if (row.id.equals("watchnext"))
                watchNext.addAll(row.members);
        JSONArray rows = new JSONArray(), pendingRows = new JSONArray();
        int unresolved = 0;
        JSONArray definitions = payload.getJSONArray("rows");
        for (int i = 0; i < definitions.length(); i++) {
            JSONObject source = definitions.getJSONObject(i), row = new JSONObject(source.toString()),
                       pending = new JSONObject().put("id", source.getString("id"));
            for (String key : new String[] {
                "members", "calculated"
            }) {
                JSONArray resolved = new JSONArray(), unknown = new JSONArray(), refs = source.getJSONArray(key);
                for (int n = 0; n < refs.length(); n++) {
                    String ref = refs.getString(n), local = available.get(ref);
                    if (local == null) {
                        unknown.put(ref);
                        unresolved++;
                    } else
                        resolved.put(local);
                }
                if (source.getString("id").equals("watchnext") && key.equals("members"))
                    resolved = new JSONArray(watchNext);
                row.put(key, resolved);
                pending.put(key, unknown);
            }
            rows.put(row);
            if (pending.getJSONArray("members").length() + pending.getJSONArray("calculated").length() > 0)
                pendingRows.put(pending);
        }
        // Omitted built-in rows and present-empty definitions still cannot erase independently owned queue state.
        boolean queuePresent = false;
        for (int i = 0; i < rows.length(); i++)
            if (rows.getJSONObject(i).getString("id").equals("watchnext"))
                queuePresent = true;
        if (!queuePresent && !watchNext.isEmpty())
            rows.put(new JSONObject()
                    .put("id", "watchnext")
                    .put("name", "Watch Next")
                    .put("members", new JSONArray(watchNext)));
        return new Prepared(
            rows.toString(), new JSONObject().put("schema", 1).put("rows", pendingRows).toString(), unresolved);
    }

    private HomeIntentCodec() {
    }
}
