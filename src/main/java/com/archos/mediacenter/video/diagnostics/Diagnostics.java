package com.archos.mediacenter.video.diagnostics;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.app.ApplicationExitInfo;
import android.app.Instrumentation;
import android.content.Context;
import android.content.ComponentCallbacks2;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.AtomicFile;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import androidx.preference.PreferenceManager;
import com.archos.filecorelibrary.TransportReadObserver;
import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.people.UserSwitch;
import com.google.zxing.WriterException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Bounded structured instrumentation. Never pass user text, headers or credentials here. */
public final class Diagnostics
{
    public static final String LEVEL = "supernova_diagnostic_level";
    private static final AtomicLong DROPPED = new AtomicLong(), WRITE_ERRORS = new AtomicLong(),
                                    SEQUENCE = new AtomicLong();
    private static final DiagnosticFlightRecorder FLIGHT = new DiagnosticFlightRecorder(252 * 1024, 60000);
    private static String activeIncident;
    // Producer-time routing survives delayed writers and later manual/automatic windows.
    private static long captureUntil;
    private static String captureIncident;
    private static DiagnosticFlightRecorder.Capture captureFlight;
    private static final AtomicLong ROUTINE_REJECTED = new AtomicLong(), IMPORTANT_REJECTED = new AtomicLong();
    private static final Map<String, Long> incidentCounts = new HashMap<>();
    private static String incidentId = "";
    private static long storageGeneration;
    private static volatile long freezeUntil, mainAck = SystemClock.elapsedRealtime();
    private static volatile int foreground;
    private static final Set<String> COVERAGE = java.util.Collections.synchronizedSet(new TreeSet<>());
    private static final ScheduledExecutorService HEARTBEAT = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "SupernovaHeartbeat");
        t.setDaemon(true);
        return t;
    });
    private static boolean heartbeatInstalled;
    /** 0.159.1 item 4: one id per run of the app, so the memory trend reads session by session. */
    static final String SESSION = Long.toString(System.currentTimeMillis(), 36);
    public static final String KEY = "supernova_diagnostic_logging";
    static final int LIMIT = 256 * 1024, ROTATIONS = 4;
    /** Step 4 item 9 (owner, 6 Dec: keep the whole week or two): about 100 MB, oldest days dropped first. */
    static final long STORAGE_LIMIT = DiagnosticRetention.CAP;
    private static final AtomicLong RETENTION_PRUNED_BYTES = new AtomicLong();
    private static final Object LOCK = new Object();
    private static final Object EXPORT_LOCK = new Object();
    private static final ThreadPoolExecutor WORK =
        new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(8192),
                               r
                               -> {
                                   Thread t = new Thread(r, "SupernovaDiagnostics");
                                   t.setDaemon(true);
                                   return t;
                               },
                               (task, executor) -> {
                                   DROPPED.incrementAndGet();
                                   ROUTINE_REJECTED.incrementAndGet();
                                   countRejected(task);
                               });
    // Routine focus/artwork traffic cannot occupy the important-event queue.
    private static final ThreadPoolExecutor IMPORTANT =
        new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2048),
                               r
                               -> {
                                   Thread t = new Thread(r, "SupernovaImportantDiagnostics");
                                   t.setDaemon(true);
                                   return t;
                               },
                               (task, executor) -> {
                                   DROPPED.incrementAndGet();
                                   IMPORTANT_REJECTED.incrementAndGet();
                                   countRejected(task);
                               });
    private static final java.util.concurrent.ConcurrentHashMap<String, AtomicLong> DROPPED_TYPES =
        new java.util.concurrent.ConcurrentHashMap<>();

    private static final class NamedTask implements Runnable
    {
        private final String event;
        private final Runnable action;
        NamedTask(String event, Runnable action)
        {
            this.event = event;
            this.action = action;
        }
        @Override public void run()
        {
            action.run();
        }
    }

    private static void countRejected(Runnable task)
    {
        String name = task instanceof NamedTask ? ((NamedTask)task).event : "recorder_internal";
        DROPPED_TYPES.computeIfAbsent(name, ignored -> new AtomicLong()).incrementAndGet();
    }

    private static String droppedTypes()
    {
        Map<String, Long> counts = new TreeMap<>();
        DROPPED_TYPES.forEach((name, count) -> counts.put(name, count.get()));
        return new JSONObject(counts).toString();
    }

    private static volatile Context context;
    private static volatile boolean enabled;
    private static volatile String playback = "";
    private static volatile String appSession = "";
    private static final String PROCESS = UUID.randomUUID().toString();
    private static long focusAt;
    private static volatile String uiScreen = "unknown", uiFocus = "none", uiPage = "unknown", uiCategory = "none",
                                   uiMode = "unknown", uiSort = "unknown", uiFilters = "none";
    private static volatile long uiMedia;
    private static volatile String uiFilterDetails = "{}";
    private static volatile int uiModals;
    private static volatile String uiModalKinds = "none";

    /** Immutable failure-time state; worker queue delays must not change its meaning. */
    static final class UiSnapshot
    {
        final String screen, focus, page, category, mode, sort, filters, filterDetails, modalKinds, playbackSession,
            foregroundSession, operation;
        final long media, utc, elapsed;
        final int modals, foregroundCount;

        UiSnapshot()
        {
            synchronized (Diagnostics.class)
            {
                screen = uiScreen;
                focus = uiFocus;
                page = uiPage;
                category = uiCategory;
                mode = uiMode;
                sort = uiSort;
                filters = uiFilters;
                filterDetails = uiFilterDetails;
                modalKinds = uiModalKinds;
                media = uiMedia;
                utc = System.currentTimeMillis();
                elapsed = SystemClock.elapsedRealtime();
                modals = uiModals;
                foregroundCount = foreground;
                playbackSession = playback;
                foregroundSession = appSession;
                operation = lastOperation;
            }
        }
    }

    private static final Map<Activity, UiSnapshot> ACTIVITY_UI = new java.util.WeakHashMap<>();

    static synchronized void pauseUi(Activity activity)
    {
        ACTIVITY_UI.put(activity, new UiSnapshot());
        // A new activity without a Preview surface must not inherit the old page.
        uiState("unknown", "none", "unknown", "unknown", "none", 0);
        uiFocus = "none";
    }

    static synchronized void resumeUi(Activity activity)
    {
        UiSnapshot saved = ACTIVITY_UI.get(activity);
        if (saved != null && "unknown".equals(uiPage))
        {
            uiPage = saved.page;
            uiCategory = saved.category;
            uiMode = saved.mode;
            uiSort = saved.sort;
            uiFilters = saved.filters;
            uiFilterDetails = saved.filterDetails;
            uiMedia = saved.media;
        }
        uiScreen = activity.getClass().getSimpleName();
        uiFocus = viewId(activity.getCurrentFocus());
    }

    private static long memoryStat(Debug.MemoryInfo memory, String name)
    {
        try
        {
            String value = memory.getMemoryStat(name);
            return value == null ? -1 : Long.parseLong(value);
        }
        catch (RuntimeException unavailable)
        {
            return -1;
        }
    }

    /** Only structural, developer-owned labels belong here; never titles, queries or paths. */
    public static synchronized void uiState(String page, String category, String mode, String sort, String filters,
                                            long media)
    {
        uiPage = uiLabel(page);
        uiCategory = uiLabel(category);
        uiMode = uiLabel(mode);
        uiSort = uiLabel(sort);
        uiFilters = uiLabel(filters);
        uiFilterDetails = "{}";
        uiMedia = Math.max(0, media);
    }

    /** Numeric filter values only; arbitrary genre metadata is represented by count and digest. */
    public static synchronized void libraryState(String page, String mode, String sort, String genres, String years,
                                                 String providers, boolean unmatched)
    {
        uiState(page, "library", mode, sort,
                (genres.isEmpty() ? "" : "genre,") + (years.isEmpty() ? "" : "year,") +
                    (providers.isEmpty() ? "" : "provider,") + (unmatched ? "unmatched" : ""),
                0);
        try
        {
            java.util.Set<String> genreSet = new java.util.TreeSet<>();
            for (String genre : genres.split("\\|"))
                if (!genre.trim().isEmpty())
                    genreSet.add(genre.trim());
            String digest = "none";
            if (!genreSet.isEmpty())
            {
                byte[] hash = MessageDigest.getInstance("SHA-256").digest(
                    TextUtils.join("|", genreSet).getBytes(StandardCharsets.UTF_8));
                StringBuilder value = new StringBuilder();
                for (byte b : hash)
                    value.append(String.format(java.util.Locale.ROOT, "%02x", b));
                digest = value.toString();
            }
            uiFilterDetails = new JSONObject()
                                  .put("genre_count", genreSet.size())
                                  .put("genre_selection_id", digest)
                                  .put("years", numericFilters(years))
                                  .put("provider_ids", numericFilters(providers))
                                  .put("unmatched", unmatched)
                                  .toString();
        }
        catch (Exception unavailable)
        {
            uiFilterDetails = "{}";
        }
    }

    private static JSONArray numericFilters(String values)
    {
        JSONArray result = new JSONArray();
        for (String value : values.split("\\|"))
            if (value.matches("[0-9]{1,9}") && result.length() < 100)
                result.put(Long.parseLong(value));
        return result;
    }

    static String uiLabel(String value)
    {
        return value == null || value.isEmpty()      ? "none"
        : value.matches("[A-Za-z0-9_.:,& -]{1,100}") ? value
                                                     : "unknown";
    }

    public static synchronized void modalDepth(int depth)
    {
        modalState(depth, depth > 0 ? "unknown" : "none");
    }

    public static synchronized void modalState(int depth, String kinds)
    {
        uiModals = Math.max(0, depth);
        uiModalKinds = uiModals == 0 ? "none" : uiLabel(kinds);
    }

    public static void focusedMedia(long id)
    {
        uiMedia = Math.max(0, id);
    }

    public static String artworkSurface()
    {
        return uiPage;
    }

    /** Coarse connectivity only: no SSID, address, interface or network name. */
    public static String connectivity()
    {
        if (context == null)
            return "unknown";
        try
        {
            ConnectivityManager manager = (ConnectivityManager)context.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo active = manager == null ? null : manager.getActiveNetworkInfo();
            return active == null ? "disconnected" : active.isConnected() ? "connected" : "disconnected";
        }
        catch (RuntimeException unavailable)
        {
            return "unknown";
        }
    }

    private static volatile String lastOperation = "startup";
    private static SharedPreferences sessionState;
    private static final Map<Activity, Long> SCREEN_OPENED = new WeakHashMap<>();
    private static final Map<Activity, DiagnosticFrameSampler> FRAME_SAMPLERS = new WeakHashMap<>();
    private static final Map<Activity, ViewTreeObserver.OnGlobalFocusChangeListener> FOCUS = new WeakHashMap<>();

    static SharedPreferences processSessionState(Context c, String processName)
    {
        return c.getSharedPreferences("supernova_diagnostic_session_" + processName.replaceAll("[^a-zA-Z0-9._-]", "_"),
                                      Context.MODE_PRIVATE);
    }

    public static String currentProcessName(Context c)
    {
        if (Build.VERSION.SDK_INT >= 28)
        {
            String name = Application.getProcessName();
            if (name != null && !name.isEmpty())
                return name;
        }
        android.app.ActivityManager manager = (android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null)
        {
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> processes =
                manager.getRunningAppProcesses();
            if (processes != null)
                for (android.app.ActivityManager.RunningAppProcessInfo process : processes)
                    if (process.pid == Process.myPid())
                        return process.processName;
        }
        // Unknown roles must not overwrite another process's crash/clean marker.
        return "unknown_" + Process.myPid();
    }

    public static void install(Application app)
    {
        context = app.getApplicationContext();
        enabled = PreferenceManager.getDefaultSharedPreferences(app).getBoolean(KEY, defaultEnabled());
        placeNumbers = new PlaceNumbers(context);
        installTransportReads();
        ScreenRate.watch(context);
        PreferenceManager.getDefaultSharedPreferences(app).getString(LEVEL, "qa");
        keepMs = keepWeeks(PreferenceManager.getDefaultSharedPreferences(app).getAll().get(KEEP_WEEKS)) * WEEK_MS;
        if (!heartbeatInstalled)
        {
            heartbeatInstalled = true;
            HEARTBEAT.scheduleWithFixedDelay(Diagnostics::heartbeat, 10, 10, TimeUnit.SECONDS);
            HEARTBEAT.scheduleWithFixedDelay(Diagnostics::freezeWatch, 1, FREEZE_TICK_MS, TimeUnit.MILLISECONDS);
            measureConnections(app);
        }
        PreferenceManager.getDefaultSharedPreferences(app).registerOnSharedPreferenceChangeListener(CONFIG);
        for (Map.Entry<String, ?> setting : PreferenceManager.getDefaultSharedPreferences(app).getAll().entrySet())
            if (setting.getValue() != null && !UserSwitch.swapped(setting.getKey()))
                SETTINGS_SEEN.put(setting.getKey(), setting.getValue());
        sessionState = processSessionState(app, currentProcessName(app));
        previousPage = sessionState.getString("last_page", "");
        previousMemoryKb = sessionState.getLong("last_memory_kb", 0);
        if (enabled)
        {
            String previousProcess = sessionState.getString("process", "");
            if (!previousProcess.isEmpty() && !sessionState.getBoolean("clean", true))
                event("previous_session_without_clean_marker", "previous_process", previousProcess, "previous_pid",
                      sessionState.getInt("pid", 0), "previous_operation",
                      sessionState.getString("last_operation", "unknown"), "previous_screen",
                      sessionState.getString("last_screen", "unknown"), "previous_focus",
                      sessionState.getString("last_focus", "unknown"), "last_actions",
                      sessionState.getString("last_actions", ""));
            sessionState.edit()
                .putString("process", PROCESS)
                .putInt("pid", Process.myPid())
                .putBoolean("clean", false)
                .apply();
        }
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try
            {
                if (enabled)
                {
                    System.err.println("Supernova uncaught exception: " + trace(error));
                    String line = crashRecord(thread, error);
                    FLIGHT.add(SystemClock.elapsedRealtime(), line);
                    write(line, playback);
                    writeImportant(line);
                    freeze("uncaught_exception");
                }
            }
            finally
            {
                if (previous != null)
                    previous.uncaughtException(thread, error);
                else
                    com.archos.mediacenter.video.leanback.CrashSafetyNet.endProcess();
            }
        });
        app.registerComponentCallbacks(new ComponentCallbacks2() {
            @Override public void onTrimMemory(int level)
            {
                event("memory_trim", "level", level, "heap_bytes",
                      Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(), "native_heap_bytes",
                      Debug.getNativeHeapAllocatedSize());
            }
            @Override public void onLowMemory()
            {
                event("memory_low");
            }
            @Override public void onConfigurationChanged(Configuration configuration)
            {
            }
        });
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            private void life(Activity a, String state)
            {
                event("lifecycle", "screen", a.getClass().getSimpleName(), "state", state);
            }
            public void onActivityCreated(Activity a, Bundle b)
            {
                SCREEN_OPENED.put(a, SystemClock.elapsedRealtime());
                life(a, "created");
                if (a.getClass().getSimpleName().equals("MainActivityLeanback"))
                {
                    DiagnosticTimings.mainScreenCreated();
                    DiagnosticTimings.watchStartup(a);
                }
                // R38: whichever screen the process opens first starts the start-up watch.
                DiagnosticTimings.firstScreen(a);
                DiagnosticTimings.componentStarted(a, a.getClass().getSimpleName());
                if (a instanceof androidx.fragment.app.FragmentActivity)
                    ((androidx.fragment.app.FragmentActivity) a).getSupportFragmentManager()
                        .registerFragmentLifecycleCallbacks(new androidx.fragment.app.FragmentManager
                                                                .FragmentLifecycleCallbacks() {
                            @Override
                            public void onFragmentStarted(androidx.fragment.app.FragmentManager manager,
                                                          androidx.fragment.app.Fragment fragment)
                            {
                                DiagnosticTimings.componentStarted(fragment, a.getClass().getSimpleName());
                            }
                        }, true);
            }
            public void onActivityStarted(Activity a)
            {
                if (foreground++ == 0)
                {
                    appSession = UUID.randomUUID().toString();
                    event("app_session_begin");
                }
                life(a, "started");
            }
            public void onActivityResumed(Activity a)
            {
                mainAck = SystemClock.elapsedRealtime();
                if (enabled)
                    watchKeys(a);
                resumeUi(a);
                life(a, "resumed");
                Long opened = SCREEN_OPENED.remove(a);
                event("screen_open", "screen", a.getClass().getSimpleName(), "open_ms",
                      opened == null ? -1 : SystemClock.elapsedRealtime() - opened, "measurement",
                      "created_to_resumed");
                DiagnosticFrameSampler previousSampler = FRAME_SAMPLERS.remove(a);
                if (previousSampler != null)
                    previousSampler.close();
                if (enabled)
                    FRAME_SAMPLERS.put(a, new DiagnosticFrameSampler(a.getClass().getSimpleName()));
                if (enabled && sessionState != null)
                    sessionState.edit().putBoolean("clean", false).apply();
                ViewTreeObserver.OnGlobalFocusChangeListener listener = (old, next) ->
                {
                    uiFocus = viewId(next);
                    // R26 (owner, 7 Dec): focus taken from a view that then left the screen logged nothing. Now
                    // it is a focus_lost event naming what took it.
                    if (enabled && old != null && next != null)
                    {
                        View lost = old;
                        String lostId = viewId(old), takenBy = viewId(next), screen = a.getClass().getSimpleName();
                        // P116 (10 Dec report: 8 of 10 were panels opening, 1 was Up into the tabs): a slip is focus
                        // moved with no key press in the last 300 ms, or landing in the top bar or tabs unasked.
                        long sinceKey = SystemClock.uptimeMillis() - lastKeyAt;
                        boolean intoBar = inTopBarOrTabs(next);
                        int key = lastKeyCode;
                        next.post(() -> {
                            if (focusLost(lost.isAttachedToWindow(), lost.isShown()) && slip(sinceKey, intoBar, key))
                                event("focus_lost", "screen", screen, "lost", lostId, "taken_by", takenBy,
                                      "after_key_ms", sinceKey, "into_top_bar", intoBar);
                        });
                    }
                    if (enabled && sessionState != null)
                        sessionState.edit()
                            .putString("last_screen", a.getClass().getSimpleName())
                            .putString("last_focus", uiFocus)
                            .apply();
                    long now = SystemClock.elapsedRealtime();
                    if (!enabled || now - focusAt < 100)
                        return;
                    focusAt = now;
                    event("focus", "screen", a.getClass().getSimpleName(), "from", viewId(old), "to", viewId(next));
                    if (next != null)
                        next.postDelayed(() -> inspectFocusGeometry(next), 250);
                };
                FOCUS.put(a, listener);
                a.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener(listener);
            }
            public void onActivityPaused(Activity a)
            {
                DiagnosticFrameSampler sampler = FRAME_SAMPLERS.remove(a);
                if (sampler != null)
                    sampler.close();
                life(a, "paused");
                if (a.getClass().getSimpleName().equals("PlayerActivity"))
                    ScreenRate.playerLeft();
                pauseUi(a);
                ViewTreeObserver.OnGlobalFocusChangeListener l = FOCUS.remove(a);
                if (l != null)
                    a.getWindow().getDecorView().getViewTreeObserver().removeOnGlobalFocusChangeListener(l);
            }
            public void onActivityStopped(Activity a)
            {
                foreground = Math.max(0, foreground - 1);
                life(a, "stopped");
                if (foreground == 0)
                {
                    // R35 (10 Dec: Android closed the app at 880 MB between two heartbeats): a reading on leaving.
                    memorySample("backgrounded");
                    event("app_session_end");
                    appSession = "";
                    if (enabled && sessionState != null)
                    {
                        event("session_backgrounded");
                        sessionState.edit().putBoolean("clean", true).apply();
                    }
                }
            }
            public void onActivitySaveInstanceState(Activity a, Bundle b)
            {
            }
            public void onActivityDestroyed(Activity a)
            {
                life(a, "destroyed");
                if (enabled && a.isTaskRoot() && a.isFinishing() && sessionState != null)
                {
                    event("session_clean_shutdown");
                    sessionState.edit().putBoolean("clean", true).apply();
                }
            }
        });
        if (enabled)
            HEARTBEAT.execute(Diagnostics::previousExitEvidence);
        event("startup", "default_logging", defaultEnabled(), "version", BuildConfig.VERSION_NAME, "sdk",
              Build.VERSION.SDK_INT);
    }

    private static String viewId(View view)
    {
        if (view == null)
            return "none";
        for (View ancestor = view; ancestor != null;
             ancestor = ancestor.getParent() instanceof View ? (View)ancestor.getParent() : null)
        {
            Object mark = ancestor.getTag(R.id.preview_diagnostic_semantic);
            if ("semantic:private.credential".equals(mark))
                return "semantic:private.credential";
        }
        if (DiagnosticActions.typingKey(view))
            return "semantic:keyboard.key";
        Object semantic = view.getTag(R.id.preview_diagnostic_semantic);
        if (!(semantic instanceof String))
            semantic = view.getTag();
        if (semantic instanceof String && ((String)semantic).matches("semantic:[A-Za-z0-9 _:.-]{1,100}"))
            return (String)semantic;
        if (semantic instanceof String && ((String)semantic).matches("[vs][0-9]+"))
            return "semantic:media." + semantic;
        String id = "generated";
        if (view.getId() != View.NO_ID)
            try
            {
                id = view.getResources().getResourceEntryName(view.getId());
            }
            catch (Resources.NotFoundException ignored)
            {
            }
        // Programmatic TV controls often have no resource ID. Structural child
        // positions distinguish them without recording titles or user-entered text.
        StringBuilder position = new StringBuilder();
        View cursor = view;
        for (int depth = 0; depth < 4 && cursor.getParent() instanceof ViewGroup; depth++)
        {
            ViewGroup parent = (ViewGroup)cursor.getParent();
            position.insert(0, "/" + parent.indexOfChild(cursor));
            cursor = parent;
        }
        return view.getClass().getSimpleName() + ":" + id + position;
    }

    /** The screen on show now, for SlowWork's findings. */
    static String screenNow()
    {
        return uiScreen;
    }

    public static boolean defaultEnabled()
    {
        return true;
    }

    public static boolean enabled()
    {
        return enabled;
    }

    private static final java.util.Map<View, Integer> UI_REBUILDS = new java.util.WeakHashMap<>();

    public static void uiRebuild(View view, String surface, String reason, int before, int after, boolean recreated)
    {
        if (!enabled)
            return;
        int count;
        synchronized (UI_REBUILDS)
        {
            count = UI_REBUILDS.getOrDefault(view, 0) + 1;
            UI_REBUILDS.put(view, count);
        }
        event("ui_rebuild", "surface", uiLabel(surface), "reason", uiLabel(reason), "view_instance",
              System.identityHashCode(view), "rebuild_count", count, "previous_items", Math.max(0, before), "items",
              Math.max(0, after), "adapter_recreated", recreated);
    }

    public static void semantic(View view, String identity)
    {
        if (view != null && identity != null && identity.matches("[A-Za-z0-9_.:-]{1,90}"))
            view.setTag(R.id.preview_diagnostic_semantic, "semantic:" + identity);
    }

    public static String focusEntry(View opener, String flow)
    {
        String token = PROCESS + ":focus:" + SEQUENCE.incrementAndGet();
        event("focus_entry", "operation_id", token, "flow", uiLabel(flow), "opener", viewId(opener), "screen",
              uiScreen);
        return token;
    }

    public static void focusRestored(View requested, View restored, boolean fallback, boolean success)
    {
        focusRestored("", requested, restored, fallback, success);
    }

    public static void focusRestored(String token, View requested, View restored, boolean fallback, boolean success)
    {
        if (!success || fallback)
            slipped("restoration_fallback", requested, restored, "success", success);
        event("focus_restoration", "operation_id", token, "screen", uiScreen, "requested", viewId(requested),
              "restored", viewId(restored), "fallback", fallback, "success", success);
    }

    /**
     * #337: each slip with the page, the row or button the remote left and where it landed, and the last key with how
     * long before, so the report can say "the highlight moved by itself" and from where.
     */
    private static void slipped(String kind, View from, View to, Object... more)
    {
        if (!enabled)
            return;
        List<Object> fields = new ArrayList<>(Arrays.asList(
            "kind", kind, "screen", uiScreen, "page", openPage.isEmpty() ? uiPage : openPage, "target", viewId(to),
            "left", DiagnosticActions.item(from), "landed", DiagnosticActions.item(to), "last_key",
            lastKeyAt < 0 ? "none" : KeyEvent.keyCodeToString(lastKeyCode).replace("KEYCODE_", ""), "after_key_ms",
            lastKeyAt < 0 ? -1 : SystemClock.uptimeMillis() - lastKeyAt));
        fields.addAll(Arrays.asList(more));
        event("focus_anomaly_suspected", fields.toArray());
    }

    /** Something on the screen is moving: the remote was used just now. */
    static boolean moving()
    {
        return SystemClock.uptimeMillis() - lastKeyAt < MOVING_MS;
    }

    /** A scroll or a card growing is over by now. */
    static final long MOVING_MS = 600;

    private static int unhandledNavigation;
    /** How long a focus scroll may take before an item out of sight counts as an off-screen slip (D17). */
    static final long OFFSCREEN_SETTLE_MS = 450;

    public static void navigation(View previous, View next, int key, boolean consumed)
    {
        if (!enabled || key < KeyEvent.KEYCODE_DPAD_UP || key > KeyEvent.KEYCODE_DPAD_CENTER)
            return;
        // Nor the way from key to key: it spells what is typed as well as the keys do.
        if (DiagnosticActions.typingKey(previous) && DiagnosticActions.typingKey(next))
            return;
        event("focus_navigation", "screen", uiScreen, "input", key, "from", viewId(previous), "to", viewId(next),
              "consumed", consumed, "edge_held", previous == next && consumed);
        if (next == null)
        {
            slipped("missing_focus", previous, null, "input", key);
            return;
        }
        // D17 (0.158.9 report): a list scrolls its newly focused item into view just after the key press (Home's
        // hero button from the first row, Settings' rows), so judge "off screen" once that scroll has settled; only
        // an item still out of sight then, and still focused, is a real slip.
        next.postDelayed(() -> {
            if (!enabled || !next.isFocused())
                return;
            Rect bounds = new Rect();
            boolean visible = next.getGlobalVisibleRect(bounds);
            if (!visible || bounds.width() <= 0 || bounds.height() <= 0)
                slipped("offscreen_focus", previous, next);
        }, OFFSCREEN_SETTLE_MS);
        if (previous != next || consumed || key == KeyEvent.KEYCODE_DPAD_CENTER)
        {
            unhandledNavigation = 0;
            return;
        }
        // R273 (19 Dec report): this is asked before Android has moved the focus, so every press Android itself moved
        // was counted as swallowed (Home, 28 times). Looked at again afterwards: a press is swallowed only when there
        // was somewhere to go that way and the focus stayed; the end of a row or list is not a fault.
        int direction = direction(key);
        next.post(() -> {
            if (!enabled || !next.isFocused())
            {
                unhandledNavigation = 0;
                return;
            }
            View beyond = next.focusSearch(direction);
            if (swallowed(next, beyond) && ++unhandledNavigation == 4)
                slipped("repeated_unhandled_navigation", next, next, "input", key);
        });
    }

    /** R273: focus stayed on {@code stayed} although {@code beyond} was there to go to. */
    static boolean swallowed(View stayed, View beyond)
    {
        return beyond != null && beyond != stayed && beyond.isShown() && beyond.isFocusable();
    }

    private static int direction(int key)
    {
        switch (key)
        {
            case KeyEvent.KEYCODE_DPAD_UP:
                return View.FOCUS_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return View.FOCUS_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return View.FOCUS_LEFT;
            default:
                return View.FOCUS_RIGHT;
        }
    }

    static void inspectFocusGeometry(View target)
    {
        if (!enabled || target instanceof PreviewPages || !target.isAttachedToWindow() || !target.hasFocus() ||
            target.getWidth() == 0 || target.getHeight() == 0)
            return;
        Rect visible = new Rect();
        if (!target.getGlobalVisibleRect(visible))
            return;
        // Sample after focus scrolling settles. Small rounding and deliberate card zoom are ignored.
        if (visible.width() < target.getWidth() * .75f || visible.height() < target.getHeight() * .75f)
            slipped("focused_control_clipped", target, target,
                  "visible_width", visible.width(), "visible_height", visible.height(), "control_width",
                  target.getWidth(), "control_height", target.getHeight(), "evidence", "geometry_heuristic");
        View header = target.getRootView().findViewWithTag("semantic:topnav.home");
        if (header != null && !viewId(target).startsWith("semantic:topnav."))
        {
            Rect navigation = new Rect();
            if (header.getGlobalVisibleRect(navigation) && visible.top < navigation.bottom &&
                visible.bottom > navigation.top)
                slipped("navigation_overlap", target, target, "evidence", "geometry_heuristic");
        }
    }

    public static void setEnabled(Context c, boolean value)
    {
        context = c.getApplicationContext();
        PreferenceManager.getDefaultSharedPreferences(c).edit().putBoolean(KEY, value).apply();
        activatePolicy(value);
    }

    /** Re-read durable configuration without inventing a preference for an unselected domain. */
    public static void reloadPolicy(Context c)
    {
        Object saved = PreferenceManager.getDefaultSharedPreferences(c).getAll().get(KEY);
        boolean desired = saved == null ? defaultEnabled() : Boolean.TRUE.equals(saved);
        if (desired != enabled)
        {
            context = c.getApplicationContext();
            activatePolicy(desired);
        }
    }

    private static void activatePolicy(boolean value)
    {
        synchronized (LOCK)
        {
            enabled = value;
        }
        installTransportReads();
        new Handler(Looper.getMainLooper()).post(() -> {
            for (DiagnosticFrameSampler sampler : FRAME_SAMPLERS.values())
                sampler.close();
            FRAME_SAMPLERS.clear();
            if (enabled)
                for (Activity activity : FOCUS.keySet())
                    FRAME_SAMPLERS.put(activity, new DiagnosticFrameSampler(activity.getClass().getSimpleName()));
        });
        mainAck = SystemClock.elapsedRealtime();
        if (!value)
        {
            FLIGHT.clear();
            captureUntil = 0;
            captureIncident = null;
            captureFlight = null;
        }
        if (sessionState != null)
            sessionState.edit()
                .putString("process", PROCESS)
                .putInt("pid", Process.myPid())
                .putBoolean("clean", !value)
                .apply();
        if (value)
            event("logging_enabled", "default", defaultEnabled() ? "on" : "off");
    }

    public static void disable(Context c, boolean deleteSaved)
    {
        setEnabled(c, false);
        if (deleteSaved)
            synchronized (LOCK)
            {
                removeLogs(directory());
                activeIncident = null;
                incidentCounts.clear();
            }
    }

    /** Clear saved evidence while retaining the logging on/off preference. Queued old events are fenced. */
    public static synchronized void clearAll(Context caller) throws IOException
    {
        context = caller.getApplicationContext();
        synchronized (INCIDENT)
        {
            clearFiles(caller);
        }
    }

    private static void clearFiles(Context caller) throws IOException
    {
        synchronized (LOCK)
        {
            storageGeneration++;
            File directory = directory();
            for (File file : DiagnosticArchive.files(directory))
            {
                if (file.exists() && !file.delete())
                    throw new IOException("Diagnostic cleanup unavailable");
            }
            FLIGHT.clear();
            COVERAGE.clear();
            DROPPED_TYPES.clear();
            DROPPED.set(0);
            WRITE_ERRORS.set(0);
            ROUTINE_REJECTED.set(0);
            IMPORTANT_REJECTED.set(0);
            RETENTION_PRUNED_BYTES.set(0);
            incidentCounts.clear();
            activeIncident = null;
            incidentId = "";
            captureUntil = freezeUntil = 0;
            captureIncident = null;
            captureFlight = null;
            caller.getSharedPreferences("supernova_diagnostic_session", Context.MODE_PRIVATE)
                .edit()
                .remove("latest_manual_reference")
                .remove("latest_manual_category")
                .remove("latest_manual_time")
                .apply();
        }
    }

    private static void removeLogs(File file)
    {
        File[] children = file.listFiles();
        if (children != null)
            for (File child : children)
                removeLogs(child);
        file.delete();
    }

    public static void chooseDisable(Context c, Consumer<Boolean> changed)
    {
        PreviewDialog.choose(c, "Turn diagnostic logging off?",
                             new String[] {"Cancel", "Keep saved logs", "Delete saved logs"}, 0, n -> {
                                 if (n == 0)
                                     return;
                                 disable(c, n == 2);
                                 changed.accept(false);
                             });
    }

    public static void beginPlayback(Uri source)
    {
        playback = UUID.randomUUID().toString();
        playedFrom = kindOf(source);
        event("playback_begin", "source", sourceType(source), "place", place(source));
    }

    public static void endPlayback(String reason)
    {
        event("playback_end", "reason", reason);
        playback = "";
    }

    private static volatile String playedFrom = "";

    /** #312: a video of the library is asked for by its number there; this is the file that is opened for it. */
    public static void playbackFile(Uri file)
    {
        String kind = kindOf(file);
        if (kind.isEmpty() || kind.equals(playedFrom))
            return;
        playedFrom = kind;
        event("playback_file", "source", kind, "place", place(file));
    }

    /** What the video now playing comes over: "SFTP", "SMB", "a drive", "the device"; "" when not known. */
    public static String playedFrom()
    {
        return playedFrom;
    }

    private static String kindOf(Uri uri)
    {
        String scheme = uri == null ? "" : sourceType(uri);
        if (scheme.equals("local"))
            return PlaceNumbers.volume(uri.getPath()).isEmpty() ? "the device" : "a drive";
        return PlaceNumbers.kind(scheme);
    }

    /** 0.160.4: the connection or drive, by its number only ("SMB 1", "Drive 2"). */
    private static String place(Uri uri)
    {
        PlaceNumbers numbers = placeNumbers;
        try
        {
            return numbers == null ? "" : numbers.name(uri);
        }
        catch (RuntimeException unavailable)
        {
            return "";
        }
    }

    private static volatile PlaceNumbers placeNumbers;
    private static volatile ConnectionFigures connectionFigures;

    /** 0.161 (#121): the week's figures for Files; films, scans and copies all run in the app's own process. */
    private static void measureConnections(Application app)
    {
        if (!mainProcess(app))
            return;
        ConnectionFigures figures = new ConnectionFigures(app.getNoBackupFilesDir());
        connectionFigures = figures;
        HEARTBEAT.execute(() -> figures.read(System.currentTimeMillis()));
        HEARTBEAT.scheduleWithFixedDelay(() -> figures.save(System.currentTimeMillis()), 20, 20, TimeUnit.SECONDS);
    }

    /** How each connection and drive did over the last 7 days, by its number ("SMB 1"); see {@link #placeOf}. */
    public static Map<String, ConnectionFigures.Did> connectionWeek()
    {
        ConnectionFigures figures = connectionFigures;
        return figures == null ? Collections.emptyMap() : figures.week(System.currentTimeMillis());
    }

    /** The number a connection's or a drive's figures are kept under, or "" when it has none. */
    public static String placeOf(Uri uri)
    {
        return place(uri);
    }
    private static final DriveReads DRIVES = new DriveReads(Diagnostics::event);

    public static String sourceType(Uri uri)
    {
        if (uri == null)
            return "unknown";
        String scheme = uri.getScheme();
        if (scheme == null || "file".equalsIgnoreCase(scheme))
            return "local";
        String lower = scheme.toLowerCase(Locale.ROOT);
        return Arrays
                   .asList("content", "smb", "smbj", "sshj", "sftp", "webdav", "webdavs", "dav", "davs", "http",
                           "https", "ftp", "ftps", "upnp")
                   .contains(lower)
            ? lower
            : "other";
    }

    private static void installTransportReads()
    {
        com.archos.medialib.MetadataRequestDiagnostics.install(enabled ? (event, failure, fields) -> {
            if (failure == null)
                Diagnostics.event(event, fields);
            else
                Diagnostics.error(event, failure, fields);
        } : null);
        // 0.160.6: how each online service answered, counted into one line a minute.
        com.archos.medialib.ServiceCalls.listen(enabled ? RequestMinutes::record : null);
        TransportReadObserver.install(enabled ? protocol -> {
            if (!enabled || com.archos.filecorelibrary.TransportOperationTrace.inOperation())
                return null;
            final String session = playback, id = PROCESS + ":read:" + SEQUENCE.incrementAndGet();
            DiagnosticTransportMetrics metrics =
                new DiagnosticTransportMetrics(id, session, protocol.name(), Diagnostics::event);
            return (boundary, bytes, calls, nanos, elapsed) ->
                metrics.boundary(boundary.name(), bytes, calls, nanos, elapsed);
        } : null);
        com.archos.filecorelibrary.TransportOperationTrace.installPlaces(enabled ? Diagnostics::place : null);
        com.archos.filecorelibrary.TransportOperationTrace.installDrives(enabled ? uri -> {
            String drive = place(uri);
            if (!drive.startsWith("Drive "))
                return null;
            return read -> DRIVES.heard(drive, read, SystemClock.elapsedRealtime());
        } : null);
        com.archos.filecorelibrary.TransportOperationTrace.installFactory(enabled ? protocol -> {
            final String session = playback;
            return observation -> {
                if (enabled)
                    event("transport_read", "schema", 3, "stream_id", PROCESS + ":read:" + observation.id(),
                          "playback_session", session, "source", observation.protocol().name(), "place",
                          observation.place(), "boundary",
                          observation.boundary().name(), "elapsed_ns", observation.elapsedNanos(), "open_ns",
                          observation.openNanos(), "bytes", observation.bytes(), "read_calls", observation.calls(),
                          "read_ns", observation.readNanos(), "http_status", observation.httpStatus(),
                          "explicit_retries", observation.explicitRetries(), "retry_coverage", "EXPLICIT_RECONNECTS",
                          "window_ns", observation.windowNanos(), "window_bytes", observation.windowBytes(),
                          "coverage", "JAVA_STREAM_READS_ONLY", "operation_coverage", "JAVA_EDITOR_OPEN_AND_READ",
                          "failure", observation.failure() == null ? "none" : observation.failure());
            };
        } : null);
    }

    public enum PlaybackOperation
    {
        OPEN,
        SEEK
    }

    public enum PlaybackBoundary
    {
        REQUESTED,
        BACKEND_CREATED,
        PREPARE_SUBMITTED,
        PREPARED,
        FIRST_OUTPUT,
        SEEK_CALLBACK,
        TERMINAL
    }

    public enum MeasurementQuality
    {
        UNKNOWN,
        CALLBACK,
        PROXY,
        NATIVE,
        PRESENTATION
    }

    public enum PlaybackOutcome
    {
        PENDING,
        COMPLETED,
        FAILED,
        CANCELLED,
        SUPERSEDED,
        UNATTRIBUTED
    }

    /** Producer-time identity. No arbitrary text, native timestamps or media address is accepted. */
    public static final class PlaybackAttempt
    {
        public final String id, parent, playbackSession;
        public final PlaybackOperation operation;
        public final long started, target;
        private boolean terminal;

        private PlaybackAttempt(PlaybackOperation operation, PlaybackAttempt parent, long target)
        {
            this.operation = Objects.requireNonNull(operation);
            this.parent = parent == null ? "" : parent.id;
            playbackSession = playback;
            id = PROCESS + ":playback:" + SEQUENCE.incrementAndGet();
            started = SystemClock.elapsedRealtime();
            this.target = Math.max(-1, target);
        }
    }

    public static PlaybackAttempt playbackAttempt(PlaybackOperation operation, PlaybackAttempt parent, long target)
    {
        PlaybackAttempt attempt = new PlaybackAttempt(operation, parent, target);
        playbackBoundary(attempt, PlaybackBoundary.REQUESTED, PlaybackOutcome.PENDING, MeasurementQuality.UNKNOWN, -1,
                         -1);
        return attempt;
    }

    public static void playbackBoundary(PlaybackAttempt attempt, PlaybackBoundary boundary, PlaybackOutcome outcome,
                                        MeasurementQuality quality, long achieved, int backend)
    {
        if (attempt == null || boundary == null || outcome == null || quality == null)
            return;
        synchronized (attempt)
        {
            if (attempt.terminal)
                return;
            if (boundary == PlaybackBoundary.TERMINAL)
                attempt.terminal = true;
            event("playback_attempt", "schema", 1, "attempt_id", attempt.id, "parent_attempt_id", attempt.parent,
                  "playback_session", attempt.playbackSession, "operation", attempt.operation.name(), "boundary",
                  boundary.name(), "outcome", outcome.name(), "measurement_quality", quality.name(), "target_ms",
                  attempt.target, "achieved_ms", Math.max(-1, achieved), "backend", backend, "attempt_elapsed_ms",
                  Math.max(0, SystemClock.elapsedRealtime() - attempt.started));
        }
    }

    public static void unpairedSeekCallback(PlaybackAttempt open, int backend)
    {
        event("seek_callback_unattributed", "schema", 1, "parent_attempt_id", open == null ? "" : open.id,
              "playback_session", open == null ? "" : open.playbackSession, "outcome",
              PlaybackOutcome.UNATTRIBUTED.name(), "measurement_quality", MeasurementQuality.CALLBACK.name(),
              "achieved_ms", -1, "backend", backend);
    }

    private static long lastOperationSavedAt;

    /** P50: save the last operation only when it changed and a second has passed since the last save. Pure. */
    static boolean saveOperation(String previous, String next, long lastSaved, long now)
    {
        return next != null && !next.equals(previous) && (lastSaved == 0 || now - lastSaved >= 1000);
    }

    private static final DiagnosticQuiet QUIET = new DiagnosticQuiet();

    public static synchronized void event(String event, Object... fields)
    {
        if (!enabled || context == null)
            return;
        try
        {
            long now = SystemClock.elapsedRealtime();
            // Step 4 item 6: idle scanner states, artwork that arrived and quiet backup steps, one line a minute.
            String quietLine = QUIET.due(now);
            if (quietLine != null && !event.equals("quiet_minute"))
                event("quiet_minute", "counts", quietLine);
            if (QUIET.fold(event, fields, now))
                return;
            // D15 (0.158.9 report): one action writes one event. The same event with the same fields again within
            // a quarter of a second is the same action heard twice (two listeners), so it is kept once.
            String signature = event + "|" + java.util.Arrays.deepToString(fields);
            if (signature.equals(lastSignature) && now - lastSignatureAt < DUPLICATE_WINDOW_MS)
            {
                DUPLICATES.incrementAndGet();
                return;
            }
            lastSignature = signature;
            lastSignatureAt = now;
            ConnectionFigures measured = connectionFigures;
            if (measured != null)
                measured.heard(event, fields, System.currentTimeMillis(), now);
            String line = record(event, fields), session = playback;
            if (line.isEmpty())
                return;
            DiagnosticSelfReport.heard(event, fields, now);
            if ("INFO".equals(severity(event)))
                lastWorked = safe(event);
            FLIGHT.add(now, line);
            if (COVERAGE.size() < 256)
                COVERAGE.add(event);
            boolean detail =
                event.startsWith("focus") || event.startsWith("artwork_") || event.equals("home_page_render");
            if (!detail && !event.startsWith("checkpoint") && !event.equals("scanner_state"))
            {
                String previous = lastOperation;
                lastOperation = safe(event);
                // P50 (owner approved): recording costs almost nothing on the calling thread. The last operation is
                // saved only when it changes and at most once a second, not on every event.
                if (sessionState != null && saveOperation(previous, lastOperation, lastOperationSavedAt, now))
                {
                    lastOperationSavedAt = now;
                    sessionState.edit().putString("last_operation", lastOperation).apply();
                }
            }
            boolean anomaly = event.contains("error") || event.contains("failed") || event.contains("exception") ||
                              event.equals("manual_problem_marker") || event.equals("main_thread_stall_suspected") ||
                              event.equals("focus_anomaly_suspected") || event.equals("memory_over_limit");
            UiSnapshot failureState = anomaly ? new UiSnapshot() : null;
            if (anomaly && (event.equals("manual_problem_marker") || now >= captureUntil))
            {
                captureFlight = FLIGHT.capture(now);
                captureUntil = now + 60000;
                captureIncident = incidentFile(event.equals("manual_problem_marker"), failureState.utc);
            }
            // Repeated incidents retain the producer-time window without copying its record array again.
            DiagnosticFlightRecorder.Capture retainedCapture = captureFlight;
            DiagnosticFlightRecorder.Capture failureFlight =
                anomaly ? (retainedCapture == null ? FLIGHT.capture(now) : retainedCapture) : null;
            final long generation = storageGeneration;
            final String postTarget = !anomaly && now < captureUntil ? captureIncident : null;
            if (important(event) || anomaly)
                IMPORTANT.execute(new NamedTask(event, () -> {
                    synchronized (INCIDENT)
                    {
                        if (!enabled || generation != storageGeneration)
                            return;
                        writeImportant(line);
                        if (anomaly)
                            freeze(event, failureState, failureFlight);
                    }
                }));
            WORK.execute(new NamedTask(event, () -> {
                synchronized (LOCK)
                {
                    if (!enabled || generation != storageGeneration)
                        return;
                    write(line, session);
                    if (postTarget != null)
                        appendPostFlight(postTarget, line);
                }
            }));
        }
        catch (RuntimeException ignored)
        {
            DROPPED.incrementAndGet();
        }
    }

    static boolean important(String event)
    {
        return event.contains("failed") || event.contains("error") || event.contains("exception") ||
            event.contains("UNCLEAN") || event.equals("manual_problem_marker") ||
            event.equals("main_thread_stall_suspected") || event.equals("focus_anomaly_suspected") ||
            event.startsWith("session_") || event.startsWith("app_session_") || event.equals("startup") ||
            event.equals("playback_begin") || event.equals("playback_end") || event.equals("playback_attempt") ||
            event.equals("seek_callback_unattributed") || event.equals("stream_reconnect") ||
            event.equals("scan_started") || event.equals("scan_complete") || event.equals("scan_partial") ||
            event.equals("incident_capture") || event.equals("memory_over_limit") ||
            event.equals("startup_ready") || event.equals("startup_focus_ready");
    }

    /** D15: repeats of the same event within this window are one action heard twice. */
    static final long DUPLICATE_WINDOW_MS = 250;
    static final java.util.concurrent.atomic.AtomicInteger DUPLICATES = new java.util.concurrent.atomic.AtomicInteger();
    private static String lastSignature = "";
    private static long lastSignatureAt;
    /** The last thing that worked, for a failure whose reason isn't known (item 9). */
    private static volatile String lastWorked = "";

    /**
     * Item 9 (owner, 26 Nov: "record why, not just what"): every failure carries its reason. When a failure was
     * recorded without one, the reason says it isn't known and the record keeps what was attempted, how long it
     * waited (when known) and the last thing that worked.
     */
    static void reason(JSONObject json, String event) throws org.json.JSONException
    {
        if (json.has("reason") && !json.optString("reason").trim().isEmpty())
            return;
        String failure = json.optString("failure_class", "not_supplied");
        String message = json.optString("message", "");
        if (!"not_supplied".equals(failure) && !failure.isEmpty())
        {
            String kind = failure.substring(failure.lastIndexOf('.') + 1);
            json.put("reason", message.isEmpty() || message.equals(event) ? kind : kind + ": " + message);
            return;
        }
        json.put("reason", "not_known");
        json.put("attempted", event);
        if (json.has("duration_ms"))
            json.put("waited_ms", json.opt("duration_ms"));
        json.put("last_worked", lastWorked);
    }

    static String severity(String event)
    {
        if (event.equals("uncaught_exception"))
            return "FATAL";
        if (event.contains("failed") || event.contains("error") || event.contains("exception"))
            return "ERROR";
        if (event.contains("UNCLEAN") || event.equals("main_thread_stall_suspected") ||
            event.equals("focus_anomaly_suspected") || event.equals("scan_partial") || event.contains("retry"))
            return "WARNING";
        return "INFO";
    }

    private static void writeImportant(String line)
    {
        synchronized (LOCK)
        {
            try
            {
                if (!enabled)
                    return;
                File dir = directory();
                if (!dir.isDirectory() && !dir.mkdirs())
                    return;
                SimpleDateFormat day = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
                day.setTimeZone(TimeZone.getTimeZone("UTC"));
                append(dir, "important-" + day.format(new Date()) + ".jsonl", 3, line.getBytes(StandardCharsets.UTF_8));
                long oldest = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000;
                for (File file : DiagnosticArchive.files(dir))
                    if ((file.getName().startsWith("important-") || file.getName().startsWith("incident-")) &&
                        file.lastModified() < oldest && !file.delete())
                        WRITE_ERRORS.incrementAndGet();
            }
            catch (IOException failure)
            {
                WRITE_ERRORS.incrementAndGet();
            }
        }
    }

    /** Keep diagnostics for 1, 2 or 4 weeks (owner, 8 Nov 2026; default 2). */
    public static final String KEEP_WEEKS = "supernova_diagnostic_keep_weeks";
    private static final long WEEK_MS = 7L * 24 * 60 * 60 * 1000;
    private static volatile long keepMs = 2 * WEEK_MS;

    /** "1", "2" or "4"; anything else means the default of two weeks. */
    static int keepWeeks(Object saved)
    {
        String value = saved == null ? "" : saved.toString();
        if (value.equals("1") || value.equals("4"))
            return Integer.parseInt(value);
        return 2;
    }

    private static final SharedPreferences.OnSharedPreferenceChangeListener CONFIG = (prefs, key) ->
    {
        if (LEVEL.equals(key))
            prefs.getString(LEVEL, "qa");
        if (KEEP_WEEKS.equals(key))
            keepMs = keepWeeks(prefs.getAll().get(KEEP_WEEKS)) * WEEK_MS;
        // Another user taking over changes all their settings at once: that is one event (user_switched), not a hundred.
        if (key != null && !key.startsWith("supernova_diagnostic_session") && !UserSwitch.swapped(key))
        {
            event("configuration_changed", "setting", key, "value",
                  DiagnosticRedactor.settingValue(key, prefs.getAll().get(key)));
            settingChanged(prefs, key);
        }
    };
    private static final ThreadLocal<String> OPERATION_PARENT = new ThreadLocal<>();

    public static final class OperationScope implements AutoCloseable
    {
        private final String previous = OPERATION_PARENT.get();

        private OperationScope(String operation)
        {
            OPERATION_PARENT.set(operation);
        }

        @Override public void close()
        {
            if (previous == null)
                OPERATION_PARENT.remove();
            else
                OPERATION_PARENT.set(previous);
        }
    }

    /** Synchronous worker scope only; never propagates into unrelated executor work. */
    public static OperationScope operationScope(String operation)
    {
        return new OperationScope(operation);
    }

    public static String operation(String kind)
    {
        String id = PROCESS + ":" + SEQUENCE.incrementAndGet();
        event("artwork".equals(kind) ? "artwork_operation_begin" : "operation_begin", "operation_id", id, "kind",
              kind, "parent_operation_id", OPERATION_PARENT.get() == null ? "" : OPERATION_PARENT.get());
        return id;
    }

    public static void finishOperation(String id, String kind, long started)
    {
        event("operation_end", "operation_id", id, "kind", kind, "latency_ms", SystemClock.elapsedRealtime() - started);
    }

    private static long lastStall, lastCpu = Process.getElapsedCpuTime();
    private static int trendSamples;
    private static long heapMin = Long.MAX_VALUE, heapMax, heapTotal, nativeMax;

    /**
     * D11 (0.158.8): the 26 Nov report showed freezes of 2 to 4.5 s (Details, the subtitle downloader, the player, the
     * TV show page) but not what the main thread was doing. Every quarter second the main thread is asked to answer;
     * when it has not answered for a second, what it is running is written down once for that freeze (class and
     * method names only, nothing personal), so the next report names the work to move off it.
     */
    static final long FREEZE_TICK_MS = 250;
    static final long FREEZE_REPORT_MS = 1000;
    private static volatile long freezeAck = SystemClock.elapsedRealtime();
    private static volatile boolean freezeAsked, freezeReported;
    private static int freezesThisSession;

    private static void freezeWatch()
    {
        try
        {
            if (!enabled || context == null || foreground <= 0)
            {
                freezeAsked = false;
                return;
            }
            long now = SystemClock.elapsedRealtime();
            if (!freezeAsked)
            {
                freezeAsked = true;
                freezeReported = false;
                freezeAck = now;
                new Handler(Looper.getMainLooper()).post(() -> {
                    freezeAsked = false;
                    if (freezeReported)
                        event("main_thread_freeze_end", "screen", uiScreen, "freeze_ms",
                              SystemClock.elapsedRealtime() - freezeAck);
                });
                return;
            }
            if (!freezeReported && now - freezeAck >= FREEZE_REPORT_MS && freezesThisSession < 200)
            {
                freezeReported = true;
                if (ScreenRate.changing())
                {
                    // #312: the TV is changing its mode for the film; the screen is black and waits for it.
                    event("tv_mode_change_wait", "screen", uiScreen, "waited_ms", now - freezeAck);
                    freezeReported = false;
                    freezeAck = Long.MAX_VALUE;
                    return;
                }
                freezesThisSession++;
                Thread main = Looper.getMainLooper().getThread();
                StackTraceElement[] doing = main.getStackTrace();
                if (systemStop(doing))
                {
                    // R196: Android putting the screen's drawing to sleep as the app leaves; nothing here to fix.
                    freezeReported = false;
                    freezeAck = Long.MAX_VALUE;
                    event("system_drawing_stop", "screen", uiScreen, "page", uiPage);
                    return;
                }
                event("main_thread_freeze", "screen", uiScreen, "page", uiPage, "waited_ms", now - freezeAck,
                      "trace", appFrames(doing));
            }
        }
        catch (RuntimeException ignored)
        {
            // Diagnostics never disturb the app.
        }
    }

    /**
     * R196 (0.158.25's report): the wait is Android's own, stopping or freeing the screen's drawing as the app goes
     * to the background, not work of the app's: the renderer's own call is on top, before any of the app's frames.
     */
    static boolean systemStop(StackTraceElement[] frames)
    {
        for (StackTraceElement frame : frames)
        {
            String name = frame.getClassName();
            if (name.startsWith("com.archos.") || name.startsWith("app.supernova."))
                return false;
            boolean renderer = name.equals("android.graphics.HardwareRenderer")
                || name.equals("android.view.ThreadedRenderer");
            if (renderer && frame.getMethodName().matches("n?[sS]etStopped|n?[dD]estroy.*|n?[pP]ause.*"))
                return true;
        }
        return false;
    }

    /** The frames that tell what is slow: every app frame, and the platform frame each one calls into. */
    static String appFrames(StackTraceElement[] frames)
    {
        StringBuilder out = new StringBuilder();
        int written = 0;
        for (int i = 0; i < frames.length && written < 16; i++)
        {
            String name = frames[i].getClassName();
            boolean ours = name.startsWith("com.archos.") || name.startsWith("app.supernova.");
            boolean callee = i + 1 < frames.length && (frames[i + 1].getClassName().startsWith("com.archos.") ||
                                                       frames[i + 1].getClassName().startsWith("app.supernova."));
            if (!ours && !callee && written > 0)
                continue;
            out.append(name).append('.').append(frames[i].getMethodName()).append(':')
                .append(frames[i].getLineNumber()).append('\n');
            written++;
        }
        return out.toString();
    }

    /** R26: focus counts as lost when the view that had it has left the screen. */
    public static boolean focusLost(boolean attached, boolean shown)
    {
        return !attached || !shown;
    }

    /** P116: when the remote's last key went down (uptime), and which key. */
    private static volatile long lastKeyAt = -1_000_000;
    private static volatile int lastKeyCode;
    /** P116: a focus move this soon after a key press was asked for. */
    static final long KEY_ASKED_MS = 300;
    private static final java.util.Map<Activity, Boolean> KEY_CLOCKS = new java.util.WeakHashMap<>();

    /**
     * P116: a focus move is a slip when no key asked for it (none in the last 300 ms), or when it lands in the top bar
     * or a page's tabs by any key but Up. Pure.
     */
    static boolean slip(long sinceKeyMs, boolean intoTopBarOrTabs, int lastKey)
    {
        if (sinceKeyMs < 0 || sinceKeyMs > KEY_ASKED_MS)
            return true;
        return intoTopBarOrTabs && lastKey != android.view.KeyEvent.KEYCODE_DPAD_UP;
    }

    /** P116: whether this view lies in the top bar's places or a page's tabs. */
    public static boolean inTopBarOrTabs(View view)
    {
        for (Object at = view; at instanceof View; at = ((View) at).getParent())
        {
            String name = at.getClass().getSimpleName();
            if (name.equals("PreviewFocusRail") || name.equals("PageTabs"))
                return true;
        }
        return false;
    }

    /** P116: notes every key press on this screen (the screen's own handling is unchanged). */
    private static void watchKeys(Activity activity)
    {
        android.view.Window window = activity.getWindow();
        if (window == null || KEY_CLOCKS.containsKey(activity))
            return;
        KEY_CLOCKS.put(activity, Boolean.TRUE);
        android.view.Window.Callback original = window.getCallback();
        if (original == null)
            return;
        window.setCallback((android.view.Window.Callback) java.lang.reflect.Proxy.newProxyInstance(
            android.view.Window.Callback.class.getClassLoader(), new Class<?>[] {android.view.Window.Callback.class},
            (proxy, method, arguments) -> {
                android.view.KeyEvent pressed = null;
                String page = pageOn(activity);
                if (method.getName().equals("dispatchKeyEvent") && arguments != null
                    && arguments[0] instanceof android.view.KeyEvent)
                {
                    android.view.KeyEvent key = (android.view.KeyEvent) arguments[0];
                    pressed = key;
                    if (key.getAction() == android.view.KeyEvent.ACTION_DOWN)
                    {
                        lastKeyAt = SystemClock.uptimeMillis();
                        lastKeyCode = key.getKeyCode();
                    }
                    keyAction(activity, key);
                }
                try
                {
                    Object result = method.invoke(original, arguments);
                    // 0.160.6: the press has been handled; the next picture drawn is the screen answering it.
                    if (enabled && pressed != null)
                        RemoteDelay.handled(window.getDecorView(), pressed, page);
                    return result;
                }
                catch (java.lang.reflect.InvocationTargetException thrown)
                {
                    throw thrown.getCause();
                }
            }));
    }

    private static final DiagnosticActions.Presses PRESSES = new DiagnosticActions.Presses();
    private static final DiagnosticMark MARK = new DiagnosticMark();

    /** P121 (1): Menu pressed three times quickly drops a marker: the page, the focused item and the time. */
    private static void markMoment(Activity activity, String screen, View focused)
    {
        long now = System.currentTimeMillis();
        String time = new java.text.SimpleDateFormat("HH:mm:ss", Locale.UK).format(new Date(now));
        event("owner_mark", "screen", screen, "item", DiagnosticActions.item(focused), "local_time", time,
              "utc_offset_minutes", utcOffsetMinutes(now), "last_actions", DiagnosticActions.joined());
        android.widget.Toast.makeText(activity, "Moment marked at " + time, android.widget.Toast.LENGTH_SHORT).show();
    }
    private static final DiagnosticActions.Settings SETTING_CHANGES = new DiagnosticActions.Settings();
    private static final Map<String, Object> SETTINGS_SEEN = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile String openPage = "";
    private static volatile long openPageAt;

    /**
     * Step 4 items 2 and 10: a key press becomes one of the last ten actions (OK and long press when released, Back,
     * Play, Menu), and a run of presses with nowhere to go, or Back pressed again and again, is a frustration signal.
     */
    private static void keyAction(Activity activity, android.view.KeyEvent key)
    {
        try
        {
            if (!enabled || key.getRepeatCount() > 0)
                return;
            View focused = activity.getCurrentFocus();
            String screen = activity.getClass().getSimpleName() + (openPage.isEmpty() ? "" : " › " + openPage);
            int code = key.getKeyCode();
            boolean ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (key.getAction() == android.view.KeyEvent.ACTION_DOWN && MARK.press(code, SystemClock.uptimeMillis()))
                markMoment(activity, screen, focused);
            if (key.getAction() == android.view.KeyEvent.ACTION_DOWN)
            {
                String signal = PRESSES.press(code, focused, SystemClock.uptimeMillis());
                if (signal != null)
                    event("frustration_signal", "kind", signal, "key", android.view.KeyEvent.keyCodeToString(code),
                          "screen", screen, "item", DiagnosticActions.item(focused));
                if (!ok)
                    action(DiagnosticActions.words(code, false, DiagnosticActions.item(focused), screen));
                return;
            }
            if (key.getAction() == android.view.KeyEvent.ACTION_UP && ok)
            {
                boolean longPress = key.getEventTime() - key.getDownTime() >= LONG_PRESS_MS;
                action(DiagnosticActions.words(code, longPress, DiagnosticActions.item(focused), screen));
            }
        }
        catch (RuntimeException ignored)
        {
            WRITE_ERRORS.incrementAndGet();
        }
    }

    static final long LONG_PRESS_MS = 500;

    /** R168: a page used the last key press without moving focus (a scroll, a row's buttons): not a dead key. */
    public static void pressUsed()
    {
        PRESSES.used();
    }

    /** One of the last ten actions, kept across a crash (in the session state, read at the next start). */
    public static void action(String words)
    {
        if (words == null)
            return;
        if (!DiagnosticActions.add(words, System.currentTimeMillis()))
            return;
        event("owner_action", "words", words);
        SharedPreferences state = sessionState;
        if (state != null)
            state.edit().putString("last_actions", DiagnosticActions.joined()).putString("last_page", where()).apply();
    }

    /** 0.160.6: the page a press is made on: Home, Movies … on the main screen, else the screen's own name. */
    private static String pageOn(Activity activity)
    {
        String screen = activity.getClass().getSimpleName();
        if (!screen.equals("MainActivityLeanback"))
            return screen;
        return openPage.isEmpty() ? "home" : openPage;
    }

    /** 0.160.4 item 1: the page on the screen, for a close the app itself never sees. */
    private static String where()
    {
        String page = openPage.isEmpty() ? uiScreen : openPage;
        return playback.isEmpty() ? page : page + ", playing";
    }

    /** R48: a setting put back within a minute counts only when it was changed on a settings page. Pure. */
    static boolean changedBackSignal(DiagnosticActions.Settings changes, boolean onSettingsPage, String key,
                                     Object before, Object after, long now)
    {
        return onSettingsPage && changes.changedBack(key, before, after, now);
    }

    /** R48: true while a settings page is on the screen. */
    private static volatile boolean settingsPageShown;
    /** R52: the page under Settings, given back when Settings closes. */
    private static volatile String underSettings = "";

    /**
     * R48 and R52: Settings is on the screen (or has gone). Only changes made while it shows count as the owner's,
     * and time in Settings is labelled Settings, not "unknown".
     */
    public static void settingsShown(boolean shown)
    {
        long now = SystemClock.uptimeMillis();
        if (shown && !settingsPageShown)
        {
            underSettings = openPage;
            settingsPageShown = true;
            pageOpened(openPage, "Settings", now);
            uiState("settings", "none", "list", "none", "none", 0);
        }
        else if (!shown && settingsPageShown)
        {
            settingsPageShown = false;
            pageOpened("Settings", underSettings, now);
        }
    }

    /** The page Supernova starts on: the reports know it from the first moment, and it is no action of the owner's. */
    public static void startedOn(String page)
    {
        openPage = page;
    }

    /** R52: the page now open ("home", "movies" …, "Settings"). */
    static String openPage()
    {
        return openPage;
    }

    /** A page opened (Home, Movies, TV Shows, own pages, Files tabs): an action, and left within a second, a signal. */
    public static void pageOpened(String from, String to, long uptimeMs)
    {
        if (!enabled)
        {
            // The page open is still known (R52's checks ask for it), with nothing logged.
            openPage = to == null ? "" : to;
            openPageAt = uptimeMs;
            return;
        }
        if (DiagnosticActions.leftQuickly(openPageAt, uptimeMs) && from != null && from.equals(openPage))
            event("frustration_signal", "kind", "page_left_quickly", "screen", from, "item", to,
                  "after_ms", uptimeMs - openPageAt);
        openPage = to == null ? "" : to;
        openPageAt = uptimeMs;
        action("opened " + openPage);
        // P121 (2): smoothness per page: the frame summary is cut where the page changes and names the page.
        for (DiagnosticFrameSampler sampler : FRAME_SAMPLERS.values())
            sampler.page(openPage);
    }

    /** A setting put back to what it was within a minute: a frustration signal. */
    private static void settingChanged(SharedPreferences prefs, String key)
    {
        Object after = prefs.getAll().get(key);
        Object before = SETTINGS_SEEN.get(key);
        if (after == null)
            SETTINGS_SEEN.remove(key);
        else
            SETTINGS_SEEN.put(key, after);
        // Step 4 item 8: the spot-check "settings written while playing" counts these.
        event("setting_written", "key", key, "playing", !playback.isEmpty());
        // R48 (11 Dec report): 90 "changed back" signals, all from the player's own resume-point writes. Only a
        // setting changed by the owner on a settings page counts.
        if (changedBackSignal(SETTING_CHANGES, settingsPageShown, key, before, after, SystemClock.uptimeMillis()))
            event("frustration_signal", "kind", "setting_changed_back", "screen", "Settings", "item", key);
    }

    /** R20: the app's own memory (Java and native) above which an incident is captured. */
    static final long MEMORY_INCIDENT_BYTES = 800L * 1024 * 1024;
    /** One memory incident every ten minutes at most, so a long high stretch is one incident. */
    static final long MEMORY_INCIDENT_GAP_MS = 10L * 60 * 1000;
    private static long lastMemoryIncident = -MEMORY_INCIDENT_GAP_MS;

    static boolean memoryIncidentDue(long heap, long nativeHeap, long now, long last)
    {
        return heap + nativeHeap > MEMORY_INCIDENT_BYTES && now - last >= MEMORY_INCIDENT_GAP_MS;
    }

    /**
     * R35 (owner's report, 10 Dec): Android closed the app in the background at 880 MB, 11 s after the owner left it,
     * between two heartbeat samples, so no memory incident was caught. A reading is also taken when the app goes to the
     * background and after each import or scan; over the limit it is an incident as in the heartbeat.
     */
    public static void memorySample(String why)
    {
        try
        {
            if (!enabled || context == null)
                return;
            Runtime runtime = Runtime.getRuntime();
            long heap = runtime.totalMemory() - runtime.freeMemory();
            long nativeHeap = Debug.getNativeHeapAllocatedSize();
            long now = SystemClock.elapsedRealtime();
            event("memory_sample", "reason", why, "heap_used", heap, "native_heap", nativeHeap, "foreground",
                  foreground);
            if (memoryIncidentDue(heap, nativeHeap, now, lastMemoryIncident))
            {
                lastMemoryIncident = now;
                event("memory_over_limit", "heap_used", heap, "native_heap", nativeHeap, "limit_bytes",
                      MEMORY_INCIDENT_BYTES, "screen", uiScreen, "page", uiPage, "reason", why);
            }
        }
        catch (RuntimeException ignored)
        {
            // Diagnostics never stop the app.
        }
    }

    private static void heartbeat()
    {
        try
        {
            if (!enabled || context == null)
                return;
            long now = SystemClock.elapsedRealtime();
            if (foreground > 0 && now - mainAck > 15000 && now - lastStall > 60000)
            {
                lastStall = now;
                Thread main = Looper.getMainLooper().getThread();
                event("main_thread_stall_suspected", "unresponsive_ms", now - mainAck, "screen", uiScreen, "focus",
                      uiFocus, "trace", stack(main.getStackTrace()), "evidence", "watchdog_heuristic");
            }
            new Handler(Looper.getMainLooper()).post(() -> mainAck = SystemClock.elapsedRealtime());
            selfReport(now);
            Runtime runtime = Runtime.getRuntime();
            long heap = runtime.totalMemory() - runtime.freeMemory(), nativeHeap = Debug.getNativeHeapAllocatedSize(),
                 cpu = Process.getElapsedCpuTime();
            heapMin = Math.min(heapMin, heap);
            heapMax = Math.max(heapMax, heap);
            heapTotal += heap;
            nativeMax = Math.max(nativeMax, nativeHeap);
            trendSamples++;
            // R20 (owner, 6 Dec: froze holding 1.2 GB): memory over 800 MB is an incident, with what ran before it.
            if (memoryIncidentDue(heap, nativeHeap, now, lastMemoryIncident))
            {
                lastMemoryIncident = now;
                event("memory_over_limit", "heap_used", heap, "native_heap", nativeHeap, "limit_bytes",
                      MEMORY_INCIDENT_BYTES, "screen", uiScreen, "page", uiPage);
            }
            event("heartbeat", "foreground", foreground, "heap_used", heap, "heap_max", runtime.maxMemory(),
                  "native_heap", nativeHeap, "cpu_delta_ms", Math.max(0, cpu - lastCpu), "queue_depth",
                  WORK.getQueue().size(), "dropped", DROPPED.get(), "routine_queue_rejected", ROUTINE_REJECTED.get(),
                  "important_queue_rejected", IMPORTANT_REJECTED.get(), "write_errors", WRITE_ERRORS.get(),
                  "retention_pruned_bytes", RETENTION_PRUNED_BYTES.get(), "flight_bytes", FLIGHT.bytes(), "level",
                  "FULL");
            lastCpu = cpu;
            if (trendSamples >= 6)
            {
                DRIVES.write(now);
                RemoteDelay.write();
                heatReading();
                Debug.MemoryInfo memory = new Debug.MemoryInfo();
                Debug.getMemoryInfo(memory);
                if (sessionState != null)
                    sessionState.edit()
                        .putLong("last_memory_kb", memory.getTotalPss())
                        .putString("last_page", foreground > 0 ? where() : "none (in the background)")
                        .apply();
                // Where the memory is, and on which page (0.157: the process reached about 750 MB).
                event("performance_trend", "samples", trendSamples, "heap_min", heapMin, "heap_max", heapMax,
                      "heap_average", heapTotal / trendSamples, "native_max", nativeMax, "pss_kb", memory.getTotalPss(),
                      "java_kb", memoryStat(memory, "summary.java-heap"), "native_kb",
                      memoryStat(memory, "summary.native-heap"), "graphics_kb", memoryStat(memory, "summary.graphics"),
                      "code_kb", memoryStat(memory, "summary.code"), "other_kb",
                      memoryStat(memory, "summary.private-other"), "page", uiPage, "page_mode", uiMode, "screen",
                      uiScreen, "session", SESSION, "foreground",
                      foreground, "gc_count", Debug.getRuntimeStat("art.gc.gc-count"), "classification",
                      "observed_trend_not_leak_diagnosis");
                heapMin = Long.MAX_VALUE;
                heapMax = heapTotal = nativeMax = 0;
                trendSamples = 0;
            }
        }
        catch (RuntimeException ignored)
        {
            WRITE_ERRORS.incrementAndGet();
        }
    }

    /** 0.160.6 item 3: once a minute while something plays or a scan runs. */
    private static void heatReading()
    {
        boolean playing = !playback.isEmpty();
        boolean scanning = com.archos.mediacenter.video.utils.ActiveOperationMonitor.isOperationActive();
        if (!playing && !scanning)
            return;
        String during = playing && scanning ? "playing and a scan" : playing ? "playing" : "a scan";
        event("heat_reading", DiagnosticHeat.reading(context, during));
    }

    /** 0.160.6 item 4: a report by itself after a crash, a freeze or a playback failure, at a quiet moment. */
    private static void selfReport(long now)
    {
        SharedPreferences state = sessionState;
        if (state == null || !mainProcess(context))
            return;
        boolean still = foreground == 0 || SystemClock.uptimeMillis() - lastKeyAt > DiagnosticSelfReport.STILL_MS;
        String trouble = DiagnosticSelfReport.due(now, System.currentTimeMillis(),
                                                  state.getLong(DiagnosticSelfReport.LAST, 0), !playback.isEmpty(),
                                                  still);
        if (!trouble.isEmpty())
            DiagnosticSelfReport.save(context, state, trouble, keepMs);
    }

    private static String stack(StackTraceElement[] frames)
    {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(40, frames.length); i++)
            out.append(frames[i].getClassName())
                .append('.')
                .append(frames[i].getMethodName())
                .append(':')
                .append(frames[i].getLineNumber())
                .append('\n');
        return out.toString();
    }

    static String exitEventName(int reason)
    {
        if (reason == ApplicationExitInfo.REASON_CRASH || reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
            reason == ApplicationExitInfo.REASON_ANR)
            return "previous_session_unclean_exit";
        if (reason == ApplicationExitInfo.REASON_LOW_MEMORY)
            return "android_process_exit_low_memory";
        if (reason == ApplicationExitInfo.REASON_USER_REQUESTED || reason == ApplicationExitInfo.REASON_USER_STOPPED)
            return "android_process_exit_user_stop";
        return "android_process_exit";
    }

    /** What the run before this one saved last, read before this one opens a page. */
    private static String previousPage = "";
    private static long previousMemoryKb;

    private static void previousExitEvidence()
    {
        if (!enabled || Build.VERSION.SDK_INT < 30)
            return;
        try
        {
            android.app.ActivityManager manager =
                (android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            // R52 (11 Dec report): the same exits were logged again at every start. Only the main process reads
            // them, each exit is remembered by its process and time, and the record is written at once.
            if (!context.getPackageName().equals(android.app.Application.getProcessName()))
                return;
            long since = sessionState.getLong("exit_evidence_time", 0), latest = since;
            java.util.Set<String> seen = new java.util.HashSet<>(
                sessionState.getStringSet("exits_logged", java.util.Collections.emptySet()));
            List<ApplicationExitInfo> fresh = new ArrayList<>();
            for (ApplicationExitInfo info : manager.getHistoricalProcessExitReasons(context.getPackageName(), 0, 16))
            {
                if (!DiagnosticExits.firstTime(seen, info.getPid(), info.getTimestamp(), since))
                    continue;
                latest = Math.max(latest, info.getTimestamp());
                fresh.add(info);
            }
            fresh.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
            // 0.160.4 item 1: the page and memory the last run saved belong to the newest close only.
            String lastPage = previousPage;
            long lastMemory = previousMemoryKb;
            // Item 14 (12 Dec: three lines for one exit): the app's processes ending together are one exit, one line.
            for (int first = 0; first < fresh.size();)
            {
                int end = first + 1;
                while (end < fresh.size()
                       && DiagnosticExits.sameExit(fresh.get(first).getTimestamp(), fresh.get(end).getTimestamp()))
                    end++;
                List<ApplicationExitInfo> together = fresh.subList(first, end);
                ApplicationExitInfo info = together.get(0);
                for (ApplicationExitInfo candidate : together)
                    if (context.getPackageName().equals(candidate.getProcessName()))
                        info = candidate;
                StringBuilder others = new StringBuilder();
                for (ApplicationExitInfo other : together)
                    if (other != info)
                        others.append(others.length() == 0 ? "" : ", ").append(other.getProcessName());
                event(exitEventName(info.getReason()), "last_actions", sessionState.getString("last_actions", ""),
                      "last_page", first == 0 ? lastPage : "", "last_memory_kb", first == 0 ? lastMemory : 0,
                      "reason", info.getReason(), "status", info.getStatus(),
                      "importance", info.getImportance(), "pss_kb", info.getPss(), "rss_kb", info.getRss(),
                      "exit_utc_ms", info.getTimestamp(), "exit_pid", info.getPid(), "evidence", "android_os",
                      "description", info.getDescription(), "process_name", info.getProcessName(),
                      "processes", together.size(), "other_processes", others.toString());
                first = end;
                for (ApplicationExitInfo ended : together)
                    anrTrace(ended);
            }
            sessionState.edit()
                .putLong("exit_evidence_time", latest)
                .putStringSet("exits_logged", DiagnosticExits.trimmed(seen))
                .commit();
        }
        catch (RuntimeException unavailable)
        {
            error("android_exit_evidence_unavailable", unavailable);
        }
    }

    /** The bounded method frames of an ANR exit (OS trace streams may contain file paths and account data). */
    @androidx.annotation.RequiresApi(30)
    private static void anrTrace(ApplicationExitInfo ended)
    {
        // OS ANR/native trace streams may contain file paths and account data.
        // Export bounded method frames only.
        if (ended.getReason() == ApplicationExitInfo.REASON_ANR)
            try (java.io.InputStream input = ended.getTraceInputStream())
            {
                if (input != null)
                {
                    BufferedReader reader =
                        new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
                    String line;
                    StringBuilder frames = new StringBuilder();
                    int bytes = 0, count = 0;
                    while ((line = reader.readLine()) != null && bytes < 65536 && count < 40)
                    {
                        bytes += line.length();
                        String trimmed = line.trim();
                        if (trimmed.matches("at [A-Za-z0-9_.$]+\\([^)]*\\)"))
                        {
                            frames.append(trimmed.replaceAll("\\([^)]*\\)", "(location withheld)"))
                                .append('\n');
                            count++;
                        }
                    }
                    event("android_anr_stack", "trace", frames.toString(), "frames", count, "evidence",
                          "android_os");
                }
            }
            catch (java.io.IOException unavailable)
            {
                event("android_exit_trace_unavailable");
            }
    }

    /**
     * P50 (0.159.5): guards the incident being kept. It was the class's own lock, which every event() takes, so the
     * screen waited for these files to be written. Taken before LOCK, never the other way round.
     */
    private static final Object INCIDENT = new Object();

    private static void freeze(String reason)
    {
        freeze(reason, new UiSnapshot(), FLIGHT.capture(SystemClock.elapsedRealtime()));
    }

    private static void freeze(String reason, UiSnapshot state, DiagnosticFlightRecorder.Capture flight)
    {
        synchronized (INCIDENT)
        {
            freezeHeld(reason, state, flight);
        }
    }

    private static void freezeHeld(String reason, UiSnapshot state, DiagnosticFlightRecorder.Capture flight)
    {
        if (context == null)
            return;
        boolean manual = reason.equals("manual_problem_marker");
        if (!manual && state.elapsed < freezeUntil)
        {
            long count = incidentCounts.containsKey(reason) ? incidentCounts.get(reason) + 1 : 1;
            incidentCounts.put(reason, count);
            appendFlight(recordWithContext("incident_repeated", state.playbackSession, state.foregroundSession,
                                           state.operation, "reason", reason, "incident_id", incidentId, "occurrences",
                                           count, "failure_utc_ms", state.utc));
            // Cumulative power-of-two summaries bound noise without dropping the underlying events.
            if ((count & (count - 1)) == 0)
                writeImportant(recordWithContext(
                    "incident_burst_summary", state.playbackSession, state.foregroundSession, state.operation, "reason",
                    reason, "incident_id", incidentId, "occurrences", count, "count_kind", "cumulative"));
            return;
        }
        incidentId = PROCESS + ":incident:" + SEQUENCE.incrementAndGet();
        incidentCounts.clear();
        incidentCounts.put(reason, 1L);
        String incident = incidentContext(reason, state);
        writeImportant(incident);
        String retained = flight.text();
        String snapshot = recordWithContext(
            "flight_snapshot", state.playbackSession, state.foregroundSession, state.operation, "reason", reason,
            "completeness", retained.isEmpty() ? "RECOVERY_DATA_MISSING" : "PARTIAL", "dropped", DROPPED.get(),
            "write_errors", WRITE_ERRORS.get(), "flight_evicted", flight.evicted, "post_window_until_elapsed_ms",
            state.elapsed + 60000, "captured_elapsed_ms", flight.elapsed, "writer_delay_ms",
            Math.max(0, SystemClock.elapsedRealtime() - flight.elapsed));
        synchronized (LOCK)
        {
            try
            {
                if (!enabled)
                    return;
                File dir = directory();
                if (!dir.isDirectory() && !dir.mkdirs())
                {
                    WRITE_ERRORS.incrementAndGet();
                    return;
                }
                activeIncident = incidentFile(manual, state.utc);
                // Append protected copies instead of replacing the previous incident window.
                // Manual windows have a separate daily budget from automatic failures.
                append(dir, activeIncident, 3, (incident + snapshot + retained).getBytes(StandardCharsets.UTF_8));
                AtomicFile file = new AtomicFile(new File(dir, "flight.jsonl"));
                FileOutputStream out = null;
                try
                {
                    out = file.startWrite();
                    out.write((snapshot + retained).getBytes(StandardCharsets.UTF_8));
                    file.finishWrite(out);
                }
                catch (Exception error)
                {
                    if (out != null)
                        file.failWrite(out);
                    WRITE_ERRORS.incrementAndGet();
                }
                freezeUntil = state.elapsed + 60000;
            }
            catch (IOException | RuntimeException error)
            {
                WRITE_ERRORS.incrementAndGet();
            }
        }
    }

    private static String incidentContext(String reason)
    {
        return incidentContext(reason, new UiSnapshot());
    }

    static String incidentContext(String reason, UiSnapshot state)
    {
        long sampledUtc = System.currentTimeMillis(), sampledElapsed = SystemClock.elapsedRealtime();
        long available = -1;
        boolean lowMemory = false;
        try
        {
            ActivityManager manager = (ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            if (manager != null)
            {
                ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
                manager.getMemoryInfo(memory);
                available = memory.availMem;
                lowMemory = memory.lowMemory;
            }
        }
        catch (RuntimeException ignored)
        {
            /* Missing resource data must not prevent incident capture. */
        }
        Runtime runtime = Runtime.getRuntime();
        return recordWithContext(
            "incident_capture", state.playbackSession, state.foregroundSession, state.operation, "reason", reason,
            "incident_id", incidentId, "foreground", state.foregroundCount, "failure_utc_ms", state.utc,
            "resource_sample_utc_ms", sampledUtc, "resource_sample_delay_ms",
            Math.max(0, sampledElapsed - state.elapsed), "screen", state.screen, "page", state.page, "category",
            state.category, "focused_control", state.focus, "view_mode", state.mode, "sort", state.sort,
            "active_filters", state.filters, "filter_state", state.filterDetails, "media_id", state.media,
            "modal_depth", state.modals, "modal_kinds", state.modalKinds, "heap_used",
            runtime.totalMemory() - runtime.freeMemory(), "heap_max", runtime.maxMemory(), "native_heap",
            Debug.getNativeHeapAllocatedSize(), "available_memory", available, "low_memory", lowMemory, "storage_free",
            context.getFilesDir().getUsableSpace(), "thread_count", Thread.activeCount());
    }

    private static String incidentFile(boolean manual, long utc)
    {
        SimpleDateFormat day = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        day.setTimeZone(TimeZone.getTimeZone("UTC"));
        return "incident-" + (manual ? "manual-" : "auto-") + day.format(new Date(utc)) + ".jsonl";
    }

    private static void appendPostFlight(String target, String line)
    {
        synchronized (LOCK)
        {
            try
            {
                File dir = directory();
                if (!dir.isDirectory() && !dir.mkdirs())
                {
                    WRITE_ERRORS.incrementAndGet();
                    return;
                }
                // The protected daily stream is append-only. The latest flight file may be replaced
                // by a delayed pre-failure snapshot, so it is not the post-window authority.
                append(dir, target, 3, line.getBytes(StandardCharsets.UTF_8));
            }
            catch (IOException error)
            {
                WRITE_ERRORS.incrementAndGet();
            }
        }
    }

    private static void appendFlight(String line)
    {
        synchronized (LOCK)
        {
            try
            {
                byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
                append(directory(), "flight.jsonl", 1, bytes);
                if (activeIncident != null)
                    append(directory(), activeIncident, 3, bytes);
            }
            catch (IOException error)
            {
                WRITE_ERRORS.incrementAndGet();
            }
        }
    }

    public static void reportProblem(Context c)
    {
        if (!enabled)
        {
            PreviewDialog.read(c, "Diagnostic logging is off",
                               "Enable Diagnostic Logging in Advanced settings before recording a problem.");
            return;
        }
        String[] categories = {"Playback", "UI", "Network", "Other"};
        // Step 4 item 13: the screen as it was when the owner asked, before the menu covers it.
        String outline = c instanceof Activity && ((Activity) c).getWindow() != null
            ? DiagnosticLooks.outline(((Activity) c).getWindow().getDecorView())
            : "";
        String screen = openPage;
        PreviewDialog.choose(c, "Report a Problem", categories, -1, n -> {
            String id = PROCESS.substring(0, 8) + "-" + SEQUENCE.incrementAndGet();
            long time = System.currentTimeMillis();
            event("manual_problem_marker", "category", categories[n], "marker_id", id, "reported_at", time,
                  "screen", screen, "outline", outline, "last_actions", DiagnosticActions.joined());
            c.getSharedPreferences("supernova_diagnostic_session", Context.MODE_PRIVATE)
                .edit()
                .putString("latest_manual_reference", id)
                .putString("latest_manual_category", categories[n])
                .putLong("latest_manual_time", time)
                .apply();
            showReference(c, "Problem recorded", id, categories[n], time);
        });
    }

    public static void showLatestReference(Context c)
    {
        SharedPreferences saved = c.getSharedPreferences("supernova_diagnostic_session", Context.MODE_PRIVATE);
        String id = saved.getString("latest_manual_reference", "");
        if (id.isEmpty())
        {
            PreviewDialog.read(c, "Latest Reference", "No problem has been recorded yet.");
            return;
        }
        showReference(c, "Latest Reference", id, saved.getString("latest_manual_category", ""),
                      saved.getLong("latest_manual_time", 0));
    }

    private static void showReference(Context c, String title, String id, String category, long time)
    {
        try
        {
            DiagnosticReference.payload(id, category, time);
        }
        catch (IllegalArgumentException invalid)
        {
            PreviewDialog.read(c, title,
                               "The saved reference is unavailable. Record a new problem to create a reference.");
            return;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS 'UTC'", Locale.UK);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        String confirmation = "Reference: " + id + "\nCategory: " + category +
                              "\nTime: " + format.format(new Date(time)) +
                              ("\n\nUse this reference with your screenshot or video. Export Diagnostic Report to "
                               + "preserve the evidence.");
        Bitmap qr = null;
        try
        {
            qr = DiagnosticReference.bitmap(id, category, time, 512);
        }
        catch (WriterException | RuntimeException failure)
        {
            confirmation += "\nQR unavailable; the readable reference remains valid.";
        }
        PreviewDialog.read(c, title, confirmation, qr);
    }

    public static void error(String event, Throwable error, Object... fields)
    {
        Object[] all = java.util.Arrays.copyOf(fields, fields.length + 8);
        all[fields.length] = "failure_class";
        all[fields.length + 1] = error == null ? "not_supplied" : error.getClass().getName();
        all[fields.length + 2] = "message";
        all[fields.length + 3] = error == null ? event : error.getMessage();
        all[fields.length + 4] = "trace";
        all[fields.length + 5] = trace(error);
        all[fields.length + 6] = "trace_origin";
        all[fields.length + 7] = "caught_exception";
        event(event, all);
    }

    /** D19: the longest crash trace kept, so a crash record always fits within LIMIT and is never dropped. */
    static final int CRASH_TRACE_LIMIT = 24 * 1024;

    /**
     * D19 (0.158.12 report: two crashes recorded with reason "not_known", no class, no trace): a crash records its
     * class, message, root cause, the first app frame and the stack, so its reason is always known.
     */
    static String crashRecord(Thread thread, Throwable error)
    {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root)
            root = root.getCause();
        String message = error.getMessage() == null ? "" : error.getMessage();
        String rootMessage = root.getMessage() == null ? "" : root.getMessage();
        String stack = trace(error);
        if (stack.length() > CRASH_TRACE_LIMIT)
            stack = stack.substring(0, CRASH_TRACE_LIMIT) + "\n… (trace shortened)";
        String reason = root.getClass().getSimpleName() + (rootMessage.isEmpty() ? "" : ": " + rootMessage);
        return record("uncaught_exception", "thread", thread == null ? "unknown" : thread.getName(), "failure_class",
                      error.getClass().getName(), "message", message.isEmpty() ? "(no message)" : message,
                      "cause_class", root.getClass().getName(), "cause_message", rootMessage, "top_frame",
                      topFrame(error), "reason", reason, "trace", stack, "last_actions", DiagnosticActions.joined());
    }

    /** The first stack frame in Supernova's own code, else the first frame. */
    static String topFrame(Throwable error)
    {
        StackTraceElement[] frames = error.getStackTrace();
        for (StackTraceElement frame : frames)
            if (frame.getClassName().startsWith("com.archos") || frame.getClassName().startsWith("app.supernova"))
                return frame.toString();
        return frames.length == 0 ? "unknown" : frames[0].toString();
    }

    static String trace(Throwable error)
    {
        return DiagnosticRedactor.trace(error);
    }

    static String safe(String value)
    {
        return DiagnosticRedactor.clean(value);
    }

    /** P50 (0.159.5): each field name is judged once; it was matched against two new patterns for every event. */
    private static final Map<String, Boolean> KEYS = new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean keyAllowed(String key)
    {
        return key.matches("[a-z_]{1,48}") &&
            !key.matches(".*(password|credential|token|secret|header|cookie|path|url|uri|api_key).*");
    }

    private static String record(String event, Object... fields)
    {
        return recordWithContext(event, playback, appSession, lastOperation, fields);
    }

    /** Only captured internal snapshots may supply a deferred event's session context. */
    private static String recordWithContext(String event, String capturedSession, String capturedAppSession,
                                            String capturedOperation, Object... fields)
    {
        try
        {
            JSONObject json = new JSONObject();
            json.put("utc_ms", System.currentTimeMillis());
            json.put("elapsed_ms", SystemClock.elapsedRealtime());
            json.put("severity", severity(event));
            json.put("sequence", SEQUENCE.incrementAndGet());
            json.put("pid", Process.myPid());
            json.put("last_operation", capturedOperation);
            json.put("process", PROCESS);
            json.put("session", capturedSession);
            json.put("app_session", capturedAppSession);
            json.put("event", safe(event));
            // Step 4 item 1: each record carries its version, so a report's summary leaves older versions out.
            json.put("app_version", BuildConfig.VERSION_CODE);
            boolean unknownHost = UnknownHostWords.in(fields);
            for (int i = 0; i + 1 < fields.length; i += 2)
            {
                String key = String.valueOf(fields[i]);
                if (!KEYS.computeIfAbsent(key, Diagnostics::keyAllowed))
                    continue;
                if ("elapsed_ms".equals(key))
                    key = "duration_ms";
                else if (java.util.Arrays
                             .asList("utc_ms", "severity", "sequence", "pid", "last_operation", "process", "session",
                                     "app_session", "event", "app_version")
                             .contains(key))
                    continue;
                Object value = fields[i + 1];
                String said = String.valueOf(value);
                json.put(key, value instanceof Number || value instanceof Boolean ? value
                    : unknownHost ? UnknownHostWords.clean(key, said) : safe(said));
            }
            if ("ERROR".equals(json.optString("severity")) || "FATAL".equals(json.optString("severity")))
            {
                if (!json.has("message"))
                    json.put("message", safe(event));
                if (!json.has("failure_class"))
                    json.put("failure_class", "not_supplied");
                if (!json.has("trace"))
                {
                    json.put("trace", trace(new IllegalStateException("Failure reported at " + event)));
                    json.put("trace_origin", "reporting_call_site");
                }
                reason(json, event);
            }
            if ("heartbeat".equals(event))
                json.put("dropped_by_event_type", droppedTypes());
            String line = json.toString() + "\n";
            // Every destination must be able to retain this record and its newline intact.
            if (line.getBytes(StandardCharsets.UTF_8).length > LIMIT)
            {
                DROPPED.incrementAndGet();
                return "";
            }
            return line;
        }
        catch (Exception ignored)
        {
            DROPPED.incrementAndGet();
            return "";
        }
    }

    private static File directory()
    {
        return new File(context.getFilesDir(), "supernova-diagnostics");
    }

    private static void rotate(File dir, String name, int copies, int incoming) throws IOException
    {
        File active = new File(dir, name);
        if (active.length() + incoming <= LIMIT)
            return;
        File oldest = new File(dir, name + "." + copies);
        // Step 4 item 9: the detailed log's oldest part is kept as dated history, not deleted; the storage cap and
        // the "Keep diagnostics for" setting remove history later, oldest first.
        // R171: one rolling history, a file a day, instead of a file per rotation (221 files by 15 Dec).
        if (oldest.exists() && name.equals("events.jsonl"))
            DiagnosticRetention.joinHistory(dir, oldest);
        if (oldest.exists() && !oldest.delete())
            throw new IOException("rotation unavailable");
        for (int i = copies - 1; i >= 0; i--)
        {
            File from = new File(dir, name + (i == 0 ? "" : "." + i));
            if (from.exists() && !from.renameTo(new File(dir, name + "." + (i + 1))))
                throw new IOException("rotation unavailable");
        }
    }

    private static void append(File dir, String name, int copies, byte[] bytes) throws IOException
    {
        if (bytes.length > LIMIT)
        {
            int start = 0;
            while (start < bytes.length)
            {
                int end = Math.min(bytes.length, start + LIMIT);
                if (end < bytes.length)
                    while (end > start && bytes[end - 1] != '\n')
                        end--;
                if (end == start)
                    throw new IOException("Diagnostic record exceeds retention limit");
                append(dir, name, copies, Arrays.copyOfRange(bytes, start, end));
                start = end;
            }
            return;
        }
        boolean full = trimStorage(dir, STORAGE_LIMIT - bytes.length);
        // R171: at the cap, repeated routine events wait; everything else is still written.
        if (full && DiagnosticRetention.routine(new String(bytes, StandardCharsets.UTF_8)))
        {
            DROPPED.incrementAndGet();
            return;
        }
        rotate(dir, name, copies, bytes.length);
        try (FileOutputStream stream = new FileOutputStream(new File(dir, name), true))
        {
            stream.write(bytes);
        }
    }

    private static final Set<String> THINNED = java.util.Collections.newSetFromMap(
        new java.util.concurrent.ConcurrentHashMap<>());

    /**
     * R171: "Keep diagnostics for" always wins: files older than the chosen weeks go; inside the period nothing is
     * removed, and at the size cap the oldest files are thinned of routine events instead. True while still full.
     */
    private static boolean trimStorage(File dir, long budget)
    {
        List<RetentionSnapshot.Entry> files = RetentionSnapshot.oldestFirst(DiagnosticArchive.files(dir));
        long oldest = System.currentTimeMillis() - keepMs;
        DiagnosticRetention.Result result = DiagnosticRetention.trim(files, budget, oldest, THINNED);
        RETENTION_PRUNED_BYTES.addAndGet(result.removedByAge + result.thinnedBytes);
        return result.full;
    }

    /** Bounded immutable copy; parsing, capability queries and ZIP compression happen after releasing LOCK. */
    private static File exportSnapshot(Context c) throws IOException
    {
        File snapshot = new File(c.getCacheDir(), "supernova-diagnostic-export-" + UUID.randomUUID());
        if (!snapshot.mkdir())
            throw new IOException("Cannot prepare diagnostic snapshot");
        boolean copied = false;
        try
        {
            synchronized (LOCK)
            {
                File dir = directory();
                trimStorage(dir, STORAGE_LIMIT);
                for (File file : DiagnosticArchive.files(dir))
                    try (InputStream input = new FileInputStream(file);
                         OutputStream output = new FileOutputStream(new File(snapshot, file.getName())))
                    {
                        byte[] buffer = new byte[8192];
                        int read, total = 0;
                        int cap = fileCap(file.getName());
                        while (total < cap &&
                               (read = input.read(buffer, 0, Math.min(buffer.length, cap - total))) != -1)
                        {
                            output.write(buffer, 0, read);
                            total += read;
                        }
                    }
            }
            copied = true;
            return snapshot;
        }
        finally
        {
            if (!copied)
                removeLogs(snapshot);
        }
    }

    private static void write(String line, String session)
    {
        if (context == null || line.isEmpty())
            return;
        synchronized (LOCK)
        {
            try
            {
                if (!enabled)
                    return;
                File dir = directory();
                if (!dir.isDirectory() && !dir.mkdirs())
                {
                    WRITE_ERRORS.incrementAndGet();
                    return;
                }
                byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
                append(dir, "events.jsonl", ROTATIONS, bytes);
                if (!session.isEmpty())
                    append(dir, "playback.jsonl", 1, bytes);
            }
            catch (Exception ignored)
            {
                WRITE_ERRORS.incrementAndGet(); /* Instrumentation must not affect playback or storage operations. */
            }
        }
    }

    /** True in the app's main process (helper processes share the receivers but must not log twice). */
    public static boolean mainProcess(Context c)
    {
        if (Build.VERSION.SDK_INT < 28)
            return true;
        String name = android.app.Application.getProcessName();
        return name == null || name.equals(c.getPackageName());
    }

    /** R171: a day's history file is copied whole (up to this), not cut at one stream's size. */
    static final int HISTORY_FILE_LIMIT = DiagnosticRetention.HISTORY_FILE_LIMIT;

    static int fileCap(String name)
    {
        return DiagnosticRetention.fileCap(name, LIMIT);
    }

    /** P121: the clock's offset from UTC in minutes at {@code utcMs} (a number, never a place). */
    static int utcOffsetMinutes(long utcMs)
    {
        return java.util.TimeZone.getDefault().getOffset(utcMs) / 60000;
    }

    /**
     * Called on a worker. Only our bounded, sanitised files and allow-listed device fields are exported. Returns the
     * number of files in the report (R171's report_saved).
     */
    public static int export(Context c, OutputStream destination) throws IOException
    {
        context = c.getApplicationContext();
        int entries = 0;
        // 0.160.6: the running minute's requests and presses belong in this report.
        RequestMinutes.flush();
        RemoteDelay.write();
        synchronized (EXPORT_LOCK)
        {
            File snapshot = exportSnapshot(c);
            try (ZipOutputStream zip = new ZipOutputStream(destination))
            {
                // R171: saves took 15-21 s; the fastest compression keeps a save quick (logs still shrink about 8x).
                zip.setLevel(java.util.zip.Deflater.BEST_SPEED);
                JSONObject info = new JSONObject();
                try
                {
                    info.put("package", c.getPackageName());
                    info.put("version_name", BuildConfig.VERSION_NAME);
                    info.put("version_code", BuildConfig.VERSION_CODE);
                    info.put("source_commit", BuildConfig.PREVIEW_GIT_SHA);
                    info.put("build_utc", BuildConfig.PREVIEW_BUILD_UTC);
                    info.put("manufacturer", safe(Build.MANUFACTURER));
                    info.put("model", safe(Build.MODEL));
                    info.put("android_release", safe(Build.VERSION.RELEASE));
                    info.put("sdk", Build.VERSION.SDK_INT);
                    info.put("abis", Arrays.toString(Build.SUPPORTED_ABIS));
                    info.put("logging_enabled", enabled);
                    long now = System.currentTimeMillis();
                    info.put("utc_ms", now);
                    info.put("utc_offset_minutes", utcOffsetMinutes(now));
                }
                catch (JSONException failure)
                {
                    throw new IOException(failure);
                }
                entry(zip, "build-device.json", info.toString(2).getBytes(StandardCharsets.UTF_8));
                StringBuilder decoders = new StringBuilder();
                try
                {
                    for (MediaCodecInfo codec : new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos())
                        if (!codec.isEncoder())
                            decoders.append(safe(codec.getName()))
                                .append(" ")
                                .append(Arrays.toString(codec.getSupportedTypes()))
                                .append('\n');
                }
                catch (RuntimeException failure)
                {
                    decoders.append("Capability enumeration unavailable: ").append(failure.getClass().getSimpleName());
                }
                entry(zip, "decoders.txt", decoders.toString().getBytes(StandardCharsets.UTF_8));
                entry(zip, "README.txt",
                      ("Supernova opt-in diagnostic report\nStructured UTC and monotonic timestamps; process and "
                       + "playback session IDs.\nLogging defaults to " + (defaultEnabled() ? "on" : "off") +
                       (". Disabling stops new events, not export of existing bounded logs.\nException messages and "
                        + "stack traces are retained after credential/location redaction. "
                        + "Secret setting values and credentials are excluded.\nRoutine streams "
                        + "are size-bounded. Important events use a separate queue and up to seven-day, daily "
                        + "size-bounded retention; all recorder-owned files share a 32 MiB cap. Oldest files may be "
                        + "removed sooner. Copies are deduplicated by process/sequence in the summaries.\nNo native "
                        + "decoder A/V clock precision or physical Shield playback success is implied.\n"))
                          .getBytes(StandardCharsets.UTF_8));
                entry(zip, "summary.txt", summary(snapshot).getBytes(StandardCharsets.UTF_8));
                entry(zip, "manifest.json",
                      DiagnosticArchive.manifest(snapshot).toString(2).getBytes(StandardCharsets.UTF_8));
                String coverage;
                synchronized (COVERAGE)
                {
                    coverage = COVERAGE.toString();
                }
                entry(zip, "coverage.txt",
                      ("Completeness: PARTIAL\nObserved event types: " + coverage +
                       ("\nNative decoder and every direct network transport are not fully observable. No "
                        + "app-quality score.\nDropped: ") +
                       DROPPED.get() + "; write errors: " + WRITE_ERRORS.get() + "; queued: " + WORK.getQueue().size() +
                       "; retention-pruned bytes: " + RETENTION_PRUNED_BYTES.get() + "\n")
                          .getBytes(StandardCharsets.UTF_8));
                entries = 6;
                for (File file : DiagnosticArchive.files(snapshot))
                {
                    String name = file.getName();
                    zip.putNextEntry(new ZipEntry(name));
                    entries++;
                    try (InputStream in = new FileInputStream(file))
                    {
                        byte[] buffer = new byte[8192];
                        int read, total = 0;
                        int cap = fileCap(name);
                        while (total < cap &&
                               (read = in.read(buffer, 0, Math.min(buffer.length, cap - total))) != -1)
                        {
                            zip.write(buffer, 0, read);
                            total += read;
                        }
                    }
                    zip.closeEntry();
                }
            }
            catch (JSONException failure)
            {
                throw new IOException(failure);
            }
            finally
            {
                removeLogs(snapshot);
            }
        }
        return entries;
    }

    private static String summary(File snapshot)
    {
        Map<String, Integer> counts = new TreeMap<>();
        Set<String> sessions = new HashSet<>();
        ArrayDeque<String> timeline = new ArrayDeque<>();
        Map<String, Long> retainedDrops = new HashMap<>();
        long first = Long.MAX_VALUE, last = 0;
        List<JSONObject> retainedRecords = DiagnosticArchive.records(snapshot);
        for (JSONObject record : retainedRecords)
        {
            long time = record.optLong("utc_ms");
            if (time > 0)
            {
                first = Math.min(first, time);
                last = Math.max(last, time);
            }
            String process = record.optString("process");
            retainedDrops.put(process, Math.max(retainedDrops.getOrDefault(process, 0L), record.optLong("dropped")));
            String event = record.optString("event");
            counts.put(event, counts.getOrDefault(event, 0) + 1);
            String id = record.optString("session");
            if (!id.isEmpty())
                sessions.add(id);
            if (important(event) || event.equals("seek_complete"))
            {
                timeline.add(record.optLong("utc_ms") + " " + safe(event) + " session=" + id + " operation=" +
                             safe(record.optString("operation_id")) + " outcome=" + safe(record.optString("reason")) +
                             " reference=" + safe(record.optString("marker_id")));
                while (timeline.size() > 80)
                    timeline.removeFirst();
            }
        }
        long droppedTotal = 0;
        for (long value : retainedDrops.values())
            droppedTotal += value;
        String retained =
            "Retained evidence interval (UTC ms): " + (first == Long.MAX_VALUE ? 0 : first) + " to " + last +
            " (not a complete session duration)\nLaunches retained: " + counts.getOrDefault("startup", 0) +
            "; clean shutdowns: " + counts.getOrDefault("session_clean_shutdown", 0) +
            "; OS-confirmed crash/ANR/native exits: " + counts.getOrDefault("previous_session_unclean_exit", 0) +
            "\nManual reports: " + counts.getOrDefault("manual_problem_marker", 0) +
            "; incident captures: " + counts.getOrDefault("incident_capture", 0) +
            "\nDropped events (sum of retained per-process maxima): " + droppedTotal + "\n";
        String linked = "";
        try
        {
            linked = DiagnosticArchive.linkedSummary(snapshot);
        }
        catch (JSONException incomplete)
        {
            linked = "\nLinked summary unavailable; raw evidence retained.\n";
        }
        long lastReport = sessionState == null ? 0 : sessionState.getLong(LAST_REPORT, 0);
        long start = DiagnosticReportWindow.start(lastReport, first == Long.MAX_VALUE ? 0 : first);
        List<JSONObject> window = DiagnosticReportWindow.window(retainedRecords, start, BuildConfig.VERSION_CODE);
        List<JSONObject> period = DiagnosticReportWindow.period(retainedRecords, start);
        JSONObject digest = DiagnosticSinceLast.withEarlier(
            DiagnosticSinceLast.digest(window, BuildConfig.VERSION_NAME, System.currentTimeMillis()), period,
            BuildConfig.VERSION_CODE);
        if (sessionState != null)
            sessionState.edit().putString(NEXT_DIGEST, digest.toString()).apply();
        String top = DiagnosticReportWindow.header(BuildConfig.VERSION_NAME, start, last,
                                                   first == Long.MAX_VALUE ? 0 : first, keepMs / WEEK_MS)
            + DiagnosticTopThree.build(window)
            + DiagnosticSinceLast.compare(lastDigest(), digest)
            + DiagnosticTimeline.all(window) + DiagnosticReportWindow.crashes(window) + DiagnosticCloses.all(window)
            + DiagnosticSlips.all(window) + DiagnosticReportWindow.frustration(window)
            + DiagnosticFindings.all(window, period)
            + DiagnosticPlays.all(period, BuildConfig.VERSION_CODE, DiagnosticReportWindow.versions(retainedRecords))
            + DiagnosticPlaces.connections(period) + DiagnosticPlaces.drives(period, driveStates()) + OnlineServices.report(window)
            + DiagnosticHeat.report(window) + DiagnosticFeatures.all(window)
            + ConnectionFigures.report(connectionWeek());
        return top + DiagnosticHealthSummary.build(window)
            + "\nHistory: everything kept, older versions included\n" + linked +
            "Supernova diagnostic summary\nCompleteness: PARTIAL (native/direct transport coverage is incomplete)\n" +
            retained + "Current logger dropped: " + DROPPED.get() + "; write errors: " + WRITE_ERRORS.get() +
            "\nBuild: " + BuildConfig.VERSION_NAME + "\nSource: " + BuildConfig.PREVIEW_GIT_SHA +
            "\nPlayback sessions retained: " + sessions.size() + "\nEvent counts: " + counts +
            "\nRecent significant events (UTC milliseconds):\n" + TextUtils.join("\n", timeline) +
            ("\nUnclean exits require OS crash/ANR/native-crash evidence. Missing clean markers are recorded "
             + "separately. ") +
            "Native A/V drift and decoder dropped-frame counters are unavailable in the current Java bridge.\n"
            + "Dropped by event type in this process: " + droppedTypes() + "\n" +
            DiagnosticExpandedSummary.build(retainedRecords);
    }

    /** When the last report was saved: the next report's summary starts there (step 4 item 1). */
    static final String LAST_REPORT = "last_report_utc";

    /** 0.160.4 item 2: the last saved report's few numbers, and this one's until it is saved. */
    static final String LAST_DIGEST = "last_report_digest";
    static final String NEXT_DIGEST = "next_report_digest";

    private static JSONObject lastDigest()
    {
        String kept = sessionState == null ? "" : sessionState.getString(LAST_DIGEST, "");
        try
        {
            return kept.isEmpty() ? null : new JSONObject(kept);
        }
        catch (JSONException unreadable)
        {
            return null;
        }
    }

    private static Map<String, String> driveStates()
    {
        PlaceNumbers numbers = placeNumbers;
        try
        {
            return numbers == null ? new TreeMap<>() : numbers.drives(context);
        }
        catch (RuntimeException unavailable)
        {
            return new TreeMap<>();
        }
    }

    /** A report was saved: the next one covers what happens from now, and is compared with this one. */
    public static void reportSaved()
    {
        SharedPreferences state = sessionState;
        if (state != null)
            state.edit()
                .putLong(LAST_REPORT, System.currentTimeMillis())
                .putString(LAST_DIGEST, state.getString(NEXT_DIGEST, ""))
                .apply();
    }

    private static void entry(ZipOutputStream zip, String name, byte[] bytes) throws IOException
    {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
    }

    private Diagnostics()
    {
    }
}
