package com.archos.mediacenter.video.metadata;

import android.content.Context;
import android.util.AtomicFile;
import android.util.LruCache;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import org.json.JSONException;
import org.json.JSONObject;

/** Language-independent per-title supplement, persisted alongside the Details enrichment packages. */
final class OmdbRatingsCache
{
    static final long WEEK_MS = 7L * 24 * 60 * 60 * 1000;
    /** One request at a time, and one per title. Held while asking OMDb, so never taken to read. */
    private static final Object FETCH_LOCK = new Object();
    /** Held only while a file is read or written. */
    private static final Object FILE_LOCK = new Object();
    /** R270 (0.159.5): what each title's file holds, by its path, once read. Shared: never changed. */
    private static final LruCache<String, JSONObject> KEPT = new LruCache<>(400);
    private static volatile WeakReference<Context> directoryOf = new WeakReference<>(null);
    private static volatile File directory;
    private final AtomicFile file;

    OmdbRatingsCache(Context context, String kind, long id)
    {
        if (!("movie".equals(kind) || "tv".equals(kind)) || id <= 0)
        {
            throw new IllegalArgumentException("Exact title identity required");
        }
        file = new AtomicFile(new File(directory(context), kind + "_" + id + "_omdb.json"));
    }

    /** Asking Android for the app's folder checks storage every time, so the answer is kept. */
    private static File directory(Context context)
    {
        Context app = context.getApplicationContext() == null ? context : context.getApplicationContext();
        File known = directory;
        if (known != null && directoryOf.get() == app)
        {
            return known;
        }
        File found = new File(app.getFilesDir(), "preview-metadata");
        directoryOf = new WeakReference<>(null);
        directory = found;
        directoryOf = new WeakReference<>(app);
        return found;
    }

    static void prepare(Context context)
    {
        directory(context);
    }

    /** Asking where the folder is waits for the disk the first time (0.4 s, #333): never on the screen's thread. */
    static boolean prepared()
    {
        return directory != null;
    }

    private String key()
    {
        return file.getBaseFile().getPath();
    }

    /** True when {@link #cached} answers from memory, so the screen's own thread may ask. */
    boolean ready()
    {
        return KEPT.get(key()) != null;
    }

    private JSONObject read()
    {
        JSONObject kept = KEPT.get(key());
        if (kept != null)
        {
            return kept;
        }
        synchronized (FILE_LOCK)
        {
            JSONObject found = readFile();
            KEPT.put(key(), found);
            return found;
        }
    }

    private JSONObject readFile()
    {
        try
        {
            if (file.getBaseFile().length() > 131072)
            {
                return new JSONObject();
            }
            return new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
        }
        catch (Exception unavailable)
        {
            return new JSONObject();
        }
    }

    private void write(JSONObject state) throws IOException
    {
        synchronized (FILE_LOCK)
        {
            writeFile(state);
            KEPT.put(key(), state);
        }
    }

    private void writeFile(JSONObject state) throws IOException
    {
        FileOutputStream output = file.startWrite();
        try
        {
            output.write(state.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(output);
        }
        catch (IOException failure)
        {
            file.failWrite(output);
            throw failure;
        }
    }

    JSONObject cached()
    {
        return read().optJSONObject("data");
    }

    JSONObject load(long now, Callable<JSONObject> fetch)
    {
        synchronized (FETCH_LOCK)
        {
            JSONObject state = read();
            JSONObject previous = state.optJSONObject("data");
            long attempted = state.optLong("attempted_at", -1);
            // A backwards clock must not cause repeated requests either.
            if (attempted >= 0 && now - attempted < WEEK_MS)
            {
                return previous;
            }
            try
            {
                // Reserve durably before spending a request, including offline failures.
                write(state(previous, now, state.optLong("updated_at", -1)));
                JSONObject fresh = fetch.call();
                write(state(fresh, now, now));
                return fresh;
            }
            catch (Exception unavailable)
            {
                return previous;
            }
        }
    }

    private static JSONObject state(JSONObject data, long attempted, long updated) throws JSONException
    {
        JSONObject state = new JSONObject().put("attempted_at", attempted);
        if (data != null)
        {
            state.put("data", data);
        }
        if (updated >= 0)
        {
            state.put("updated_at", updated);
        }
        return state;
    }
}
