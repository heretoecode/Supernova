package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Native importer evidence, independent of which Preview page is attached. */
final class PreviewLocalScanState
{
    private static String summary = "";
    private static final Map<String, State> active = new LinkedHashMap<>();
    private static final LinkedHashSet<String> ended = new LinkedHashSet<>();

    private static final class State
    {
        final String operation = Diagnostics.operation("local_import");
        final long started = SystemClock.elapsedRealtime();
        long lastProgress = started;
    }

    /** R35: which storages and folders the import reads, and why (no file names; at most 400 characters). */
    static String scope(Intent intent)
    {
        String words = intent.getStringExtra("scope");
        if (words == null)
            return "";
        words = words.replaceAll("[\\p{Cntrl}]", "");
        return words.length() > 400 ? words.substring(0, 400) : words;
    }

    private static final List<String> ENDS = Arrays.asList("complete", "partial", "failed", "cancelled");
    /** Each phase in its turn. */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "LocalScanState");
        thread.setDaemon(true);
        return thread;
    });

    /** #333: as a scan ends the library's own files are counted, which the screen's thread waited for. */
    static void heard(Context context, Intent intent)
    {
        Context app = context.getApplicationContext();
        WORKER.execute(() -> accept(app, intent, ENDS.contains(intent.getStringExtra("phase")) ? localFiles(app) : -1));
    }

    /** {@code held} is how many local files the library holds, once the scan has ended; -1 when not known. */
    static synchronized void accept(Context context, Intent intent, long held)
    {
        // R167 (15 Dec report): the scan's helper process hears the same broadcast; only the app's own process
        // writes the scan's lines, so each start, finish and tally is logged once.
        if (!Diagnostics.mainProcess(context))
            return;
        String id = intent.getStringExtra("batch_id"), phase = intent.getStringExtra("phase"),
               mode = intent.getStringExtra("mode");
        if (id == null || !id.matches("[A-Za-z0-9-]{1,100}") || !Arrays.asList("full", "incremental").contains(mode) ||
            !Arrays
                 .asList("requested", "queued", "started", "scope", "indexing", "reconciled", "metadata_queued",
                         "metadata_failed", "metadata_skipped", "complete", "partial", "failed", "cancelled")
                 .contains(phase) ||
            ended.contains(id))
            return;
        State state = active.get(id);
        if (state == null)
        {
            if (active.size() >= 32)
            {
                String oldest = active.keySet().iterator().next();
                State stale = active.remove(oldest);
                Diagnostics.event("scan_trace_evicted", "operation_id", stale.operation, "batch_id", oldest);
            }
            state = new State();
            active.put(id, state);
        }
        state.lastProgress = SystemClock.elapsedRealtime();
        long checked = Math.max(0, intent.getLongExtra("checked", 0)),
             added = Math.max(0, intent.getLongExtra("added", 0)),
             updated = Math.max(0, intent.getLongExtra("updated", 0)),
             elapsed = Math.max(0, intent.getLongExtra("elapsed_ms", 0));
        boolean known = intent.getBooleanExtra("counts_known", false);
        String trigger = intent.getStringExtra("trigger");
        if (!com.archos.mediaprovider.video.PreviewLocalImportTrace.TRIGGERS.contains(trigger))
            trigger = "native_import";
        // R167: the import walks every local file but counts only those it had to read again ("checked 0" for a
        // 42 s scan). Its finish also says how many local files the library holds, the files it compared.
        Diagnostics.event("scan_" + phase, "operation_id", state.operation, "batch_id", id, "domain", "local_import",
                          "local_files_compared", held,
                          "trigger", trigger, "mode", mode, "source_kind", "local", "stage",
                          intent.getStringExtra("failure_stage"), "failure_class",
                          intent.getStringExtra("failure_class"), "failure_message",
                          intent.getStringExtra("failure_message"), "failure_trace",
                          intent.getStringExtra("failure_trace"), "count_kind", "technical_rows_checked", "checked",
                          checked, "new", added, "updated", updated, "counts_known", known, "elapsed_ms", elapsed,
                          "scope", scope(intent));
        if (phase.equals("scope"))
            return;
        summary = "Local library · " + phase.replace('_', ' ') + "\n" + checked + " media rows checked" +
                  (known ? " · " + added + " new · " + updated + " updated" : " · new/updated counts unavailable") +
                  " · " + elapsed / 1000 + " seconds";
        if (ENDS.contains(phase))
        {
            LibraryScanRecord.record(context, "local", phase);
            // R35: a memory reading after each import.
            Diagnostics.memorySample("after_local_import");
            PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString("preview_local_scan_result", summary)
                .apply();
            Diagnostics.finishOperation(state.operation, "local_import", state.started);
            active.remove(id);
            ended.add(id);
            if (ended.size() > 64)
                ended.remove(ended.iterator().next());
        }
    }

    /** How many local (on-device storage) files the library holds; -1 when it can't be read. */
    static long localFiles(Context context)
    {
        try (android.database.Cursor rows = context.getContentResolver().query(
                 com.archos.mediaprovider.video.VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {android.provider.BaseColumns._ID},
                 com.archos.mediaprovider.video.VideoStore.MediaColumns.DATA + " LIKE '/storage/%' OR "
                     + com.archos.mediaprovider.video.VideoStore.MediaColumns.DATA + " LIKE '/mnt/%'",
                 null, null))
        {
            return rows == null ? -1 : rows.getCount();
        }
        catch (RuntimeException unavailable)
        {
            return -1;
        }
    }

    static synchronized String status(Context context)
    {
        if (!active.isEmpty())
        {
            long latest = 0;
            for (State state : active.values())
                latest = Math.max(latest, state.lastProgress);
            long idle = (SystemClock.elapsedRealtime() - latest) / 1000;
            if (idle >= 30)
                return summary + "\nWaiting For Native Importer · Last Progress " + idle + " Seconds Ago";
        }
        return summary.isEmpty()
            ? PreferenceManager.getDefaultSharedPreferences(context).getString("preview_local_scan_result", "")
            : summary;
    }

    private PreviewLocalScanState()
    {
    }
}
