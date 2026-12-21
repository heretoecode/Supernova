package com.archos.mediacenter.video.diagnostics;

import android.app.Activity;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The diagnostics upgrade (BRIEF_0158_B › Diagnostics upgrade; owner, 20 Nov 2026): start-up time, page switches
 * inside the top bar and the NOVA pieces that still run, so 0.159's clean-out has real "before" numbers.
 */
public final class DiagnosticTimings
{
    private static boolean startupReported;
    private static volatile long warmStartAt;
    private static final Set<String> LEGACY_SEEN = Collections.synchronizedSet(new HashSet<>());

    private DiagnosticTimings()
    {
    }

    /** A warm start: the process was already running when the main screen was created again. */
    static void mainScreenCreated()
    {
        if (startupReported)
            warmStartAt = SystemClock.uptimeMillis();
    }

    /** R38: the start-up check runs this long after the main screen opens, if Home has not reported by then. */
    static final long STARTUP_CHECK_MS = 30_000;
    /** R38: how far Home's start-up got, named by MainFragment, so a missing report says where it stopped. */
    private static volatile String homeStep = "main screen not created";
    private static volatile long windowFirstFrame;

    /** R38: MainFragment names each start-up step it passes. */
    public static void homeStep(String step)
    {
        if (!startupReported && step != null)
            homeStep = step;
    }

    /**
     * R38 (owner's report, 10 Dec: no startup_ready or startup_focus_ready since 7 Dec, on three cold starts). The
     * main screen's first window frame is noted, and 30 s later, if Home never reported, the start-up is logged from
     * that frame with the step Home stopped at, so a start-up is never missing from the report.
     */
    static void watchStartup(Activity activity)
    {
        if (startupReported || activity == null || activity.getWindow() == null)
            return;
        if (activity.getClass().getSimpleName().equals("MainActivityLeanback"))
            homeStep = "main screen created";
        View decor = activity.getWindow().getDecorView();
        ViewTreeObserver.OnPreDrawListener[] holder = {null};
        holder[0] = () -> {
            decor.getViewTreeObserver().removeOnPreDrawListener(holder[0]);
            if (windowFirstFrame == 0)
                windowFirstFrame = SystemClock.uptimeMillis();
            return true;
        };
        decor.getViewTreeObserver().addOnPreDrawListener(holder[0]);
        // R38 (narrowed, 10 Dec): a delay posted on the window is lost if that window closes first; the main
        // thread's own queue always runs it.
        if (checkPosted)
            return;
        checkPosted = true;
        new android.os.Handler(android.os.Looper.getMainLooper())
            .postDelayed(DiagnosticTimings::startupCheck, STARTUP_CHECK_MS);
    }

    /** R38: a process already running this long before its first screen was started by something else. */
    static final long ALREADY_RUNNING_MS = 5_000;
    private static volatile String firstScreen = "";
    private static boolean checkPosted;
    private static volatile long firstScreenAt;

    /**
     * R38 (narrowed by the owner, 10 Dec: start-ups were still missing at 09:58, 10:07, 10:09 and 10:29). Every cold
     * start is logged whatever started the process: Home, the player or Details opened from the TV's home screen, or
     * a process a scan or the system had already started. The first screen of the process starts the watch, and a
     * process that was already running is timed from that screen, not from when the process began.
     */
    static void firstScreen(Activity activity)
    {
        if (activity == null || !firstScreen.isEmpty())
            return;
        firstScreen = activity.getClass().getSimpleName();
        firstScreenAt = SystemClock.uptimeMillis();
        watchStartup(activity);
    }

    /** R38: "launch" when the process began for this start, "already_running" when something else began it. */
    static String process(long processStart)
    {
        if (processStart <= 0 || firstScreenAt <= 0)
            return "unknown";
        return firstScreenAt - processStart > ALREADY_RUNNING_MS ? "already_running" : "launch";
    }

    /** R38: where a cold start is timed from: the process start, or the first screen if the process was running. */
    static long coldStart(long processStart)
    {
        return "already_running".equals(process(processStart)) ? firstScreenAt : processStart;
    }

    /** R38: Home has not reported by now: log the start-up from the window's first frame, naming where Home is. */
    static void startupCheck()
    {
        if (startupReported)
            return;
        startupReported = true;
        long processStart = android.os.Build.VERSION.SDK_INT >= 24 ? android.os.Process.getStartUptimeMillis() : 0;
        long from = coldStart(processStart);
        long frame = windowFirstFrame == 0 || from <= 0 ? -1 : windowFirstFrame - from;
        Diagnostics.event("startup_ready", "start", "cold", "first_frame_ms", frame, "measured_from",
                          "window_first_frame", "home_reached", homeStep, "first_screen", firstScreen, "process",
                          process(processStart));
    }

    /** Home is drawn (the start-up surface goes): launch to first frame, then to the first usable focus. */
    public static void homeReady(View page)
    {
        long now = SystemClock.uptimeMillis();
        boolean cold = !startupReported;
        if (cold)
            homeStep = "home drawn";
        long processStart = android.os.Build.VERSION.SDK_INT >= 24 ? android.os.Process.getStartUptimeMillis() : 0;
        long started = cold ? coldStart(processStart) : warmStartAt;
        String process = cold ? process(processStart) : "warm";
        startupReported = true;
        if (started <= 0 && !cold)
            return;
        if (started <= 0)
        {
            // R38: never silent: a start whose beginning isn't known is still logged.
            Diagnostics.event("startup_ready", "start", cold ? "cold" : "warm", "first_frame_ms", -1,
                              "measured_from", "unknown start", "first_screen", firstScreen, "process", process);
            return;
        }
        Diagnostics.event("startup_ready", "start", cold ? "cold" : "warm", "first_frame_ms", now - started,
                          "first_screen", firstScreen, "process", process);
        if (page == null)
            return;
        View focused = page.findFocus();
        if (focused != null)
        {
            Diagnostics.event("startup_focus_ready", "start", cold ? "cold" : "warm", "first_focus_ms", now - started);
            return;
        }
        ViewTreeObserver.OnGlobalFocusChangeListener[] holder = {null};
        holder[0] = (from, to) -> {
            if (to == null)
                return;
            page.getViewTreeObserver().removeOnGlobalFocusChangeListener(holder[0]);
            Diagnostics.event("startup_focus_ready", "start", cold ? "cold" : "warm", "first_focus_ms",
                              SystemClock.uptimeMillis() - started);
        };
        page.getViewTreeObserver().addOnGlobalFocusChangeListener(holder[0]);
    }

    /** Home, Movies, TV Shows and own pages share one screen: each switch is timed to the page drawn. */
    public static void pageSwitch(View page, String from, String to)
    {
        if (page == null)
            return;
        long started = SystemClock.uptimeMillis();
        Diagnostics.pageOpened(from, to, started);
        ViewTreeObserver.OnPreDrawListener[] holder = {null};
        holder[0] = () -> {
            page.getViewTreeObserver().removeOnPreDrawListener(holder[0]);
            page.post(() -> Diagnostics.event("page_switch", "from", from, "to", to, "drawn_ms",
                                              SystemClock.uptimeMillis() - started));
            // Step 4 item 11: the page's looks measured once it has settled.
            DiagnosticLooks.checkLater(page, to);
            return true;
        };
        page.getViewTreeObserver().addOnPreDrawListener(holder[0]);
        page.invalidate();
    }

    /** G6: the limit for a Files tab switch, key press to the new tab drawn. */
    public static final long FILES_TAB_LIMIT_MS = 400;

    /**
     * G6 (owner, 4 Dec 2026; BRIEF_0158_D §3): each Files tab switch (This Device, Connections, Library Care, Your
     * Library) is timed from the key press to the new tab drawn, with what was running in the background then, so a
     * slow tab can be told apart from a busy Shield. {@code keyAt} is the press (elapsed realtime), or 0 if none.
     */
    public static void filesTabSwitch(View page, String from, String to, long keyAt)
    {
        if (page == null || !Diagnostics.enabled())
            return;
        long now = SystemClock.elapsedRealtime();
        long started = keyAt > 0 && now - keyAt < 2000 ? keyAt : now;
        ViewTreeObserver.OnPreDrawListener[] holder = {null};
        holder[0] = () -> {
            page.getViewTreeObserver().removeOnPreDrawListener(holder[0]);
            long drawn = SystemClock.elapsedRealtime() - started;
            String background = busy(threads());
            String held = heldBy(drawn, background, lastMainWork);
            page.post(() -> Diagnostics.event("files_tab_switch", "from", from, "to", to, "drawn_ms", drawn,
                                              "background", background, "held_by", held));
            return true;
        };
        page.getViewTreeObserver().addOnPreDrawListener(holder[0]);
        page.invalidate();
    }

    /** G6 (0.158.20): what the main thread was last doing on a Files tab (e.g. "match check"), for a slow switch. */
    private static volatile String lastMainWork = "";

    /** G6: a page names its main-thread work as it starts it; a slow tab switch then names it as the hold-up. */
    public static void mainWork(String what)
    {
        lastMainWork = what == null ? "" : what;
    }

    /**
     * G6 (0.158.20): what held a slow tab switch. Under the limit: "none". Over it with background work running: that
     * work. Over it with nothing in the background: the main thread, and what it was doing if known. Pure.
     */
    static String heldBy(long drawnMs, String background, String mainWork)
    {
        if (drawnMs < FILES_TAB_LIMIT_MS)
            return "none";
        if (background != null && !"none".equals(background))
            return "background: " + background;
        return mainWork == null || mainWork.isEmpty() ? "main thread" : "main thread: " + mainWork;
    }

    private static Thread[] threads()
    {
        ThreadGroup root = Thread.currentThread().getThreadGroup();
        while (root != null && root.getParent() != null)
            root = root.getParent();
        if (root == null)
            return new Thread[0];
        Thread[] all = new Thread[root.activeCount() + 16];
        int count = root.enumerate(all, true);
        return java.util.Arrays.copyOf(all, count);
    }

    /** Supernova's own workers that were busy (running, not waiting for work), by name; "none" if none. Pure. */
    static String busy(Thread[] threads)
    {
        java.util.TreeSet<String> names = new java.util.TreeSet<>();
        for (Thread thread : threads)
        {
            if (thread == null || thread == Thread.currentThread())
                continue;
            String name = thread.getName();
            // G6 (0.158.20): the diagnostics thread is the recorder itself, never the work being waited on.
            if (name.startsWith("SupernovaDiagnostics"))
                continue;
            boolean ours = name.startsWith("Supernova") || name.startsWith("MediaScanner")
                || name.contains("Scrap") || name.startsWith("Preview");
            Thread.State state = thread.getState();
            if (ours && (state == Thread.State.RUNNABLE || state == Thread.State.BLOCKED))
                names.add(name.replaceAll("[-#]?\\d+$", ""));
        }
        return names.isEmpty() ? "none" : String.join(", ", names);
    }

    /**
     * A NOVA screen or piece that still starts (activities and fragments outside Supernova's own pages), once per
     * process with the page it ran on, so the clean-out works from a list.
     */
    public static void componentStarted(Object component, String page)
    {
        if (component == null)
            return;
        String name = component.getClass().getName();
        if (!legacy(name) || !LEGACY_SEEN.add(name + "@" + page))
            return;
        Diagnostics.event("legacy_component_started", "component", component.getClass().getSimpleName(), "kind",
                          component instanceof Activity ? "activity" : "fragment", "page", page);
    }

    /** NOVA's own classes: in com.archos but not one of Supernova's pages, panels or hosts. */
    public static boolean legacy(String className)
    {
        if (!className.startsWith("com.archos."))
            return false;
        String simple = className.substring(className.lastIndexOf('.') + 1);
        if (simple.startsWith("Preview") || simple.startsWith("Supernova") || simple.startsWith("Foundation")
            || simple.startsWith("FixMatch") || simple.equals("MainFragment"))
            return false;
        for (String ours : new String[] {".leanback.files.", ".leanback.settings.Settings", ".leanback.search.",
                                         ".diagnostics.", ".streaming."})
            if (className.contains(ours))
                return false;
        return true;
    }
}
