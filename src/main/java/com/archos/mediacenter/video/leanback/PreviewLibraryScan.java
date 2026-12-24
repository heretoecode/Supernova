package com.archos.mediacenter.video.leanback;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.DateUtils;
import androidx.preference.PreferenceManager;
import com.archos.mediaprovider.video.LoaderUtils;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.NetworkScannerReceiver;
import com.archos.mediaprovider.video.NetworkScannerServiceVideo;
import com.archos.mediaprovider.video.ScanRest;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoStoreImportService;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.ImportState;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.utils.OwnBroadcasts;
import com.archos.mediascraper.AutoScrapeService;
import com.archos.mediacenter.video.scanning.LibraryScanController;
import com.archos.mediacenter.video.scanning.ScanProgress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/** One manual/foreground scheduler entry, with lifecycle independent of any particular page. */
public final class PreviewLibraryScan
{
    private static long requestedAt;
    private static boolean installed;
    private static boolean selectionScanPending;
    private static boolean operationEnded = true;
    private static String operation = "", phase = "", trigger = "unknown", sourceLocation = "", sourceId = "";
    private static long checked, added, updated, completed;
    private static int sourcesTotal = -1;
    private static String metadataOutcome = "unknown";
    private static final PreviewScanProgress progress = new PreviewScanProgress();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static synchronized void install(Context context)
    {
        LibraryScanController.install(context);
        if (installed)
            return;
        installed = true;
        Context app = context.getApplicationContext();
        com.archos.mediascraper.ScanMetadataHandoff.install(app);
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent intent)
            {
                if ((c.getPackageName() + ".LOCAL_IMPORT_LIFECYCLE").equals(intent.getAction()))
                {
                    PreviewLocalScanState.accept(c, intent);
                    return;
                }
                String next = intent.getStringExtra("phase"), batch = intent.getStringExtra("batch_id"),
                       source = intent.getStringExtra("source_id");
                if (!Arrays
                         .asList("queued", "started", "reconciled", "partial", "complete", "failed", "coalesced",
                                 "not_started", "metadata_queued", "metadata_skipped", "metadata_failed",
                                 "batch_complete", "batch_failed")
                         .contains(next) ||
                    batch == null || !batch.matches("[A-Za-z0-9-]{1,100}") || source == null ||
                    !source.matches("[a-f0-9]{24}"))
                    return;
                synchronized (PreviewLibraryScan.class)
                {
                    boolean fresh = progress.accept(batch, source, next, count(intent, "checked"),
                                                    count(intent, "added"), count(intent, "updated"));
                    if (fresh)
                    {
                        sourcesTotal = -1;
                        metadataOutcome = "unknown";
                    }
                    int total = intent.getIntExtra("sources_total", -1);
                    if (total >= 0)
                        sourcesTotal = total;
                    if (next.startsWith("metadata_"))
                        metadataOutcome = next;
                    if (operation.isEmpty() || fresh && !phase.equals("queued") ||
                        operationEnded && (next.equals("queued") || next.equals("started")))
                    {
                        finishOperation("superseded");
                        operation = Diagnostics.operation("library_scan");
                        operationEnded = false;
                        requestedAt = SystemClock.elapsedRealtime();
                        trigger = "native_scheduler";
                    }
                    sourceId = source;
                    String location = intent.getStringExtra("source_location");
                    sourceLocation = location == null ? "" : location.replaceAll("[\\p{Cntrl}]", "");
                    if (sourceLocation.length() > 180)
                        sourceLocation = sourceLocation.substring(0, 177) + "…";
                    phase = next;
                    checked = progress.total(0);
                    added = progress.total(1);
                    updated = progress.total(2);
                    completed = progress.total(3);
                    // R195: a scan stopped part-way (the app went to the background, the connection was closed
                    // under it) is cancelled, not failed, and raises no incident; it resumes at the next scan.
                    boolean stopped = ScanStopped.interrupted(intent.getStringExtra("failure_class"),
                                                              intent.getStringExtra("failure_message"),
                                                              intent.getStringExtra("failure_trace"));
                    String logged = stopped && next.endsWith("failed") ? next.replace("failed", "cancelled") : next;
                    Diagnostics.event(
                        "scan_" + logged, "operation_id", operation, "batch_id", batch, "trigger", trigger, "source_id",
                        source, "place", place(intent), "source_kind", intent.getStringExtra("source_kind"), "stage",
                        intent.getStringExtra("failure_stage"), "failure_class", intent.getStringExtra("failure_class"),
                        "failure_message", intent.getStringExtra("failure_message"), "failure_trace",
                        intent.getStringExtra("failure_trace"), "checked", checked, "new", added, "updated", updated,
                        "sources_completed", completed, "sources_total", sourcesTotal, "source_count_known",
                        sourcesTotal >= 0, "sources_failed", progress.total(4), "metadata_outcome", metadataOutcome,
                        "elapsed_ms", SystemClock.elapsedRealtime() - requestedAt);
                    if (next.equals("complete") || next.equals("failed") || next.startsWith("batch_"))
                        PreferenceManager.getDefaultSharedPreferences(c)
                            .edit()
                            .putString(
                                "preview_scan_result",
                                (stopped ? "Stopped, resumes next scan"
                                 : progress.total(4) > 0 || next.equals("batch_failed") ? "Partial / failed sources"
                                                                                      : phase) +
                                    " · " + checked + " checked · " + added + " new · " + updated + " updated" +
                                    (metadataOutcome.equals("metadata_failed") ? " · Metadata could not be queued"
                                                                               : ""))
                            .putLong("preview_scan_result_time", System.currentTimeMillis())
                            .apply();
                    if (added + updated > 0)
                    {
                        HomeScreen.scanned(c);
                    }
                    if (next.startsWith("batch_"))
                    {
                        // R35: a memory reading after each network scan batch.
                        Diagnostics.memorySample("after_network_scan");
                        LibraryScanRecord.record(
                            c, "network",
                            progress.total(4) > 0 || metadataOutcome.equals("metadata_failed") ? "partial" : next);
                        finishOperation(next);
                    }
                }
            }
        };
        // R167 / item 14: every process of the app heard each scan broadcast and wrote it, so each scan's start,
        // finish and tally were in the report twice. Only the main process listens and records.
        if (!Diagnostics.mainProcess(app))
            return;
        IntentFilter filter = new IntentFilter(app.getPackageName() + ".SCAN_LIFECYCLE");
        filter.addAction(app.getPackageName() + ".LOCAL_IMPORT_LIFECYCLE");
        OwnBroadcasts.listen(app, receiver, filter);
    }

    public static synchronized void request(Context context)
    {
        install(context);
        Context app = context.getApplicationContext();
        if (active() || progress().stopping)
            return;
        if (!SupernovaLibraryPolicy.configured(app))
            return;
        LinkedHashSet<String> roots = new LinkedHashSet<>();
        for (String root : PreferenceManager.getDefaultSharedPreferences(app).getStringSet("supernova_library_roots",
                                                                                           Collections.emptySet()))
        {
            Uri uri = Uri.parse(root);
            if ("file".equals(uri.getScheme()) && uri.getPath() != null)
                roots.add(uri.getPath());
        }
        if (!roots.isEmpty())
            readFolders(app, roots);
        requestNetwork(app);
    }

    /**
     * 0.160.3: Android looks through the folders again, then the importer goes through them. Android says nothing
     * when it already knew every file (a folder that was there long before it was added), and the importer, which
     * only listened for Android's changes, left such a folder empty until the next start.
     */
    static void readFolders(Context app, Set<String> folders)
    {
        AtomicInteger left = new AtomicInteger(folders.size());
        MediaScannerConnection.scanFile(app, folders.toArray(new String[0]), null, (path, uri) -> {
            if (left.decrementAndGet() > 0)
                return;
            Intent read = new Intent(app, VideoStoreImportService.class);
            read.setAction(ArchosMediaIntent.ACTION_VIDEO_SCANNER_STORAGE_PERMISSION_GRANTED);
            try
            {
                app.startService(read);
            }
            catch (IllegalStateException closed)
            {
                // The app left the screen meanwhile; the next start goes through every folder anyway.
                Diagnostics.event("local_import_waits", "reason", "the app left the screen");
            }
        });
    }

    public static synchronized void requestNetwork(Context context)
    {
        requestNetwork(context, "manual");
    }

    public static synchronized void requestNetwork(Context context, String requestedTrigger)
    {
        install(context);
        if (!SupernovaLibraryPolicy.configured(context) || progress().stopping)
            return;
        String origin = Arrays.asList("manual", "startup", "resume", "scheduled").contains(requestedTrigger)
                            ? requestedTrigger
                            : "unknown";
        // Do not confuse metadata/import activity with an active network traversal.
        boolean busy = active();
        if (busy)
        {
            Diagnostics.event("scan_request_coalesced", "operation_id", operation, "trigger", origin);
            return;
        }
        if (!"manual".equals(origin) && ScanRest.holdsAutomatic(context.getApplicationContext()))
        {
            // R412: it would be turned away anyway, and would only look like a scan for the next 15 seconds.
            return;
        }
        finishOperation("superseded");
        requestedAt = SystemClock.elapsedRealtime();
        operation = Diagnostics.operation("library_scan");
        operationEnded = false;
        phase = "queued";
        LibraryScanController.requested(operation);
        trigger = origin;
        checked = added = updated = completed = 0;
        progress.clear();
        sourceLocation = sourceId = "";
        sourcesTotal = -1;
        metadataOutcome = "unknown";
        Diagnostics.event("scan_requested", "operation_id", operation, "trigger", trigger, "scheduler",
                          "indexed_sources");
        // P96 (0.158.20): start, return and timer scans rest six hours (ScanRest); Scan library always scans.
        NetworkAutoRefresh.forceRescan(context.getApplicationContext(), !"manual".equals(origin));
        Diagnostics.event("scan_queued", "operation_id", operation, "trigger", trigger, "phase", "scheduler_request",
                          "source_count_known", false);
        final String request = operation;
        MAIN.postDelayed(() -> {
            synchronized (PreviewLibraryScan.class)
            {
                if (request.equals(operation) && phase.equals("queued"))
                {
                    phase = "not_started";
                    LibraryScanController.notStarted(request, NetworkAutoRefresh.getLastError(context) < 0);
                    Diagnostics.event("scan_not_started", "operation_id", operation, "scheduler_error",
                                      NetworkAutoRefresh.getLastError(context));
                    finishOperation("not_started");
                }
            }
        }, 15000);
    }

    /**
     * R412: a scan asked for but not begun counts too. It may have read the list of folders already, and
     * {@link #request} turns a second one away: a folder added then was not looked in until the next scan.
     */
    private static boolean underWay()
    {
        return active() || progress().stopping;
    }

    public static synchronized void requestAfterChanges(Context c)
    {
        Context app = c.getApplicationContext();
        if (!underWay())
        {
            request(app);
            return;
        }
        if (selectionScanPending)
            return;
        selectionScanPending = true;
        MAIN.postDelayed(new Runnable() {
            @Override public void run()
            {
                synchronized (PreviewLibraryScan.class)
                {
                    if (!selectionScanPending)
                        return;
                    if (underWay())
                    {
                        MAIN.postDelayed(this, 500);
                        return;
                    }
                    selectionScanPending = false;
                    request(app);
                }
            }
        }, 500);
    }

    public static synchronized void cancelPendingSelectionScan()
    {
        selectionScanPending = false;
    }

    /** Memory-only tile data. No preference, database, filesystem or network access. */
    public static ScanProgress progress()
    {
        return LibraryScanController.progress();
    }

    /** Asynchronous cancellation; use progress().running/stopping until workers have unwound. */
    public static synchronized void stop()
    {
        selectionScanPending = false;
        if (phase.equals("queued"))
        {
            phase = "cancelled";
            finishOperation("cancelled");
        }
        LibraryScanController.stop();
    }

    public static void stop(Context context)
    {
        install(context);
        stop();
    }

    private static void finishOperation(String reason)
    {
        if (operationEnded || operation.isEmpty())
            return;
        operationEnded = true;
        Diagnostics.event("scan_operation_terminal", "operation_id", operation, "reason", reason);
        Diagnostics.finishOperation(operation, "library_scan", requestedAt);
    }

    public static synchronized boolean active()
    {
        return !operationEnded && phase.equals("queued") || NetworkScannerServiceVideo.isScannerAlive() ||
            AutoScrapeService.getNetworkScanCount() > 0;
    }

    public static boolean building()
    {
        return ImportState.VIDEO.isInitialImport() || ImportState.VIDEO.isRegularImport() ||
            NetworkScannerReceiver.isScannerWorking() || LoaderUtils.getScrapeInProgress();
    }

    public static String libraryStatus(Context c)
    {
        String nativeState = PreviewLocalScanState.status(c);
        String live = formatLibraryStatus(
            status(c), ImportState.VIDEO.isInitialImport() || ImportState.VIDEO.isRegularImport(),
            ImportState.VIDEO.getNumberOfFilesRemainingToImport(), LoaderUtils.getScrapeInProgress(),
            AutoScrapeService.getNumberOfFilesRemainingToProcess());
        return nativeState.isEmpty() ? live : nativeState + "\n" + live;
    }

    static String formatLibraryStatus(String network, boolean importing, long importRemaining, boolean identifying,
                                      long metadataRemaining)
    {
        List<String> stages = new ArrayList<>();
        if (importing)
            stages.add("Importing local library" +
                       (importRemaining >= 0 ? " · " + importRemaining + " remaining" : " · progress unavailable"));
        if (identifying)
            stages.add("Identifying library titles" +
                       (metadataRemaining >= 0 ? " · " + metadataRemaining + " remaining" : " · progress unavailable"));
        if (network != null && !network.isEmpty())
            stages.add(network);
        return TextUtils.join("\n", stages);
    }

    public static synchronized String status(Context c)
    {
        if (NetworkScannerServiceVideo.isScannerAlive() || sourcesTotal >= 0 && completed < sourcesTotal)
            return "Scanning indexed sources · " + phase + (sourceLocation.isEmpty() ? "" : "\n" + sourceLocation) +
                "\n" +
                (phase.equals("started")
                     ? progress.liveChecked(sourceId, NetworkScannerServiceVideo.getFilesFoundCount())
                     : checked) +
                " checked · " + added + " new · " + updated + " updated\n" + completed +
                (sourcesTotal >= 0 ? " / " + sourcesTotal : "") + " sources completed · " +
                Math.max(0, (SystemClock.elapsedRealtime() - requestedAt) / 1000) + " seconds";
        if (phase.equals("queued"))
            return "Scan requested · waiting for the scanner";
        if (phase.equals("not_started"))
            return "The requested scan has not started. Check the source selection and connectivity.";
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        String result = prefs.getString("preview_scan_result", "");
        return result.isEmpty() ? PreviewNetworkScanning.lastResult(c) : result;
    }

    public static synchronized String overview(Context c)
    {
        long last = PreferenceManager.getDefaultSharedPreferences(c).getLong("preview_scan_result_time", 0);
        String ago =
            last == 0
                ? "Not yet completed"
                : DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                      .toString();
        boolean busy = NetworkScannerServiceVideo.isScannerAlive();
        return "Scan Overview\n\nStatus: " +
            (busy                                                     ? "Scanning"
             : phase.equals("queued")                                 ? "Requested"
             : phase.equals("failed") || phase.equals("batch_failed") ? "Source problems"
                                                                      : "Idle") +
            "\nCurrent source: " + (sourceLocation.isEmpty() ? "—" : sourceLocation) + "\nFiles checked: " +
            (busy && phase.equals("started")
                 ? progress.liveChecked(sourceId, NetworkScannerServiceVideo.getFilesFoundCount())
                 : checked) +
            "\nNew files: " + added + "\nUpdated files: " + updated + "\nSources completed: " + completed +
            (sourcesTotal >= 0 ? " / " + sourcesTotal : "") + "\nSource problems: " + progress.total(4) +
            "\nLast completed: " + ago + "\n\n" + libraryStatus(c);
    }

    private PreviewLibraryScan()
    {
    }

    /** Scan events carry their counts as whole numbers of either width. */
    /** 0.161 (#121): the scanned connection's number in the report ("SMB 1"), so its scans can be counted. */
    private static String place(Intent intent)
    {
        String kind = intent.getStringExtra("source_kind");
        String location = intent.getStringExtra("source_location");
        if (kind == null || location == null || !kind.matches("[a-z][a-z0-9]*"))
            return "";
        int folder = location.indexOf('/');
        String host = folder < 0 ? location : location.substring(0, folder);
        int port = intent.getIntExtra("source_port", -1);
        return host.isEmpty() ? "" : Diagnostics.placeOf(Uri.parse(kind + "://" + host + (port < 0 ? "" : ":" + port)));
    }

    private static int count(Intent intent, String name)
    {
        Object value = intent.getExtras() == null ? null : intent.getExtras().get(name);
        if (!(value instanceof Number))
            return 0;
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, ((Number) value).longValue()));
    }
}
