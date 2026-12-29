package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.os.Looper;
import android.util.AtomicFile;
import android.util.LruCache;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * Persisted read-only enrichment packages. A failed refresh never erases usable cached metadata. R270 (0.159.5): a
 * package once read stays in memory, so Home and Details don't read and parse its file again each time they draw.
 * What {@link #read} returns is shared: never change it.
 */
public final class PreviewMetadataCache {
    private static final long STALE_AFTER = 7L * 24 * 60 * 60 * 1000;
    static final String FOLDER = "preview-metadata";
    private static final int LARGEST = 3 * 1024 * 1024;
    /** Files up to 2 MB in all are kept in memory; one file above 512 KB is read each time, as before. */
    private static final int MEMORY = 2 * 1024 * 1024;
    private static final int LARGEST_IN_MEMORY = 512 * 1024;
    private static final int SMALLEST_IN_MEMORY = 256;
    private static final Object[] LOCKS = new Object[64];
    private static final Object[] FETCH_LOCKS = new Object[64];

    static {
        for (int i = 0; i < LOCKS.length; i++) {
            LOCKS[i] = new Object();
            FETCH_LOCKS[i] = new Object();
        }
    }

    /** What a file held when it was last read or written; {@code envelope} is null when there was no usable file. */
    private static final class Kept {
        final JSONObject envelope;
        final long modified;
        final long length;

        Kept(JSONObject envelope, File file) {
            this.envelope = envelope;
            modified = file.lastModified();
            length = file.length();
        }

        boolean still(File file) {
            return file.lastModified() == modified && file.length() == length;
        }
    }

    private static final LruCache<String, Kept> KEPT = new LruCache<String, Kept>(MEMORY) {
        @Override
        protected int sizeOf(String path, Kept kept) {
            return Math.max(SMALLEST_IN_MEMORY, (int) kept.length);
        }
    };

    private static volatile WeakReference<Context> directoryOf = new WeakReference<>(null);
    private static volatile File directory;

    /** Asking Android for the app's folder checks storage every time, so the answer is kept. */
    private static File directory(Context c) {
        Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
        File known = directory;
        if (known != null && directoryOf.get() == app)
            return known;
        File found = new File(app.getFilesDir(), FOLDER);
        directoryOf = new WeakReference<>(null);
        directory = found;
        directoryOf = new WeakReference<>(app);
        return found;
    }

    private static File file(Context c, String kind, long id, String section) {
        String name = kind + "_" + id + "_" + section.replace('/', '_') + "_" + Locale.getDefault().toLanguageTag();
        return new File(directory(c), name + ".json");
    }

    private static Object lock(Object[] locks, File file) {
        return locks[(file.getName().hashCode() & Integer.MAX_VALUE) % locks.length];
    }

    /** Worker only: the folder is known before a page asks {@link #ready}. */
    public static void prepare(Context c) {
        directory(c);
    }

    /** True when {@link #read} answers from memory, so the screen's own thread may ask. */
    public static boolean ready(Context c, String kind, long id, String section) {
        // Even asking where the folder is waits for the disk the first time (0.4 s, #333).
        if (directory == null)
            return false;
        return KEPT.get(file(c, kind, id, section).getPath()) != null;
    }

    public static JSONObject read(Context c, String kind, long id, String section) {
        File file = file(c, kind, id, section);
        Kept kept = KEPT.get(file.getPath());
        // The screen's own thread takes what is in memory as it is; a worker checks the file hasn't changed.
        if (kept != null && (Looper.myLooper() == Looper.getMainLooper() || kept.still(file)))
            return kept.envelope;
        synchronized (lock(LOCKS, file)) {
            JSONObject found = readLocked(file);
            keep(file, found);
            return found;
        }
    }

    private static void keep(File file, JSONObject envelope) {
        Kept kept = new Kept(envelope, file);
        if (kept.length <= LARGEST_IN_MEMORY)
            KEPT.put(file.getPath(), kept);
        else
            KEPT.remove(file.getPath());
    }

    private static JSONObject readLocked(File file) {
        if (!file.isFile() || file.length() > LARGEST)
            return null;
        try (InputStream input = new AtomicFile(file).openRead();
             ByteArrayOutputStream output = new ByteArrayOutputStream((int) file.length() + 1)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > LARGEST)
                    return null;
                output.write(buffer, 0, count);
            }
            return new JSONObject(output.toString("UTF-8"));
        } catch (Exception unavailable) {
            return null;
        }
    }

    public static JSONObject load(Context c, String kind, long id, String section, Callable<JSONObject> fetch)
        throws Exception {
        // Network coalescing must never hold the disk-read lock used by the UI.
        synchronized (lock(FETCH_LOCKS, file(c, kind, id, section))) {
            return loadLocked(c, kind, id, section, fetch);
        }
    }

    private static JSONObject loadLocked(Context c, String kind, long id, String section, Callable<JSONObject> fetch)
        throws Exception {
        JSONObject cached = read(c, kind, id, section);
        if (cached != null && System.currentTimeMillis() - cached.optLong("fetched_at") < STALE_AFTER)
            return cached.getJSONObject("data");
        try {
            JSONObject data = fetch.call();
            clearNotFound(kind, id, section);
            JSONObject envelope = new JSONObject()
                .put("fetched_at", System.currentTimeMillis())
                .put("complete", true)
                .put("data", data);
            write(file(c, kind, id, section), envelope);
            return data;
        } catch (Exception unavailable) {
            if (notFoundAnswer(unavailable))
                NOT_FOUND.put(key(kind, id, section), System.currentTimeMillis());
            if (cached != null && cached.has("data"))
                return cached.getJSONObject("data");
            throw unavailable;
        }
    }

    private static void write(File target, JSONObject envelope) {
        synchronized (lock(LOCKS, target)) {
            target.getParentFile().mkdirs();
            AtomicFile atomic = new AtomicFile(target);
            FileOutputStream output = null;
            try {
                output = atomic.startWrite();
                output.write(envelope.toString().getBytes(StandardCharsets.UTF_8));
                atomic.finishWrite(output);
                keep(target, envelope);
            } catch (IOException failure) {
                if (output != null)
                    atomic.failWrite(output);
                KEPT.remove(target.getPath());
            }
        }
    }

    /**
     * D20 (0.158.12 report: one show refreshed and failed 33 times in five days): a stale copy is still shown when
     * TMDB answers 404, but the 404 is remembered so the enrichment queue can tell "TMDB no longer has this title"
     * from an ordinary stale refresh. Kept in memory: after a restart the next attempt finds it again.
     */
    private static final java.util.concurrent.ConcurrentHashMap<String, Long> NOT_FOUND =
        new java.util.concurrent.ConcurrentHashMap<>();

    private static String key(String kind, long id, String section) {
        return kind + ":" + id + ":" + section;
    }

    private static boolean notFoundAnswer(Exception failure) {
        return failure instanceof com.archos.mediacenter.video.streaming.StreamingRepository.StatusException
            && ((com.archos.mediacenter.video.streaming.StreamingRepository.StatusException)failure).status == 404;
    }

    /** True when TMDB's last answer for this section was 404 (even if a stale copy was returned). */
    public static boolean notFound(String kind, long id, String section) {
        return NOT_FOUND.containsKey(key(kind, id, section));
    }

    /** A successful answer clears the remembered 404. */
    static void clearNotFound(String kind, long id, String section) {
        NOT_FOUND.remove(key(kind, id, section));
    }

    /** Enrichment completion must not mistake a stale fallback for a successful refresh. */
    public static boolean fresh(Context c, String kind, long id, String section) {
        JSONObject cached = read(c, kind, id, section);
        return cached != null && cached.optBoolean("complete") && cached.optJSONObject("data") != null
            && System.currentTimeMillis() - cached.optLong("fetched_at") < STALE_AFTER;
    }

    private PreviewMetadataCache() {
    }
}
