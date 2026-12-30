package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * 0.160.6 item 2 (owner, 22 Dec 2026): how long the screen takes to change after a press on the remote, per page. The
 * clock starts when the remote's press reached the TV (so a press that waited its turn counts the wait) and stops when
 * the next picture of the page has been drawn. OK counts from its release, which is when it acts. A press that changes
 * nothing on the screen is not counted. One line a minute for each page, never one for each press.
 */
final class RemoteDelay
{
    /** A press answered later than this is felt as a lag. */
    static final long LIMIT_MS = 100;
    /** Nothing drawn for this long after a press: the press changed nothing here. */
    static final long NOTHING_MS = 2_000;
    /** The report's limit: at most this share of a page's presses may lag. */
    static final double SLOW_LIMIT_PERCENT = 5.0;
    /** Fewer presses than this say too little to judge a page by. */
    static final int ENOUGH = 20;

    /** One page's presses: in one minute, or added up over a report. */
    static final class Page
    {
        int presses;
        int slow;
        long totalMs;
        /** #312: by the rate the TV drew at; the slowest limit there was. */
        long limitMs = LIMIT_MS;
        long slowestMs;
        String slowestKey = "";

        void add(long ms, String key)
        {
            long limit = ScreenRate.answerMs(ScreenRate.hz());
            limitMs = Math.max(limitMs, limit);
            presses++;
            totalMs += ms;
            if (ms > limit)
                slow++;
            if (ms >= slowestMs)
            {
                slowestMs = ms;
                slowestKey = key;
            }
        }

        /** Another minute of this page, from its line in the log. */
        void add(JSONObject minute)
        {
            presses += minute.optInt("presses");
            slow += minute.optInt("slow");
            totalMs += minute.optLong("total_ms");
            limitMs = Math.max(limitMs, minute.optLong("limit_ms"));
            if (minute.optLong("slowest_ms") < slowestMs)
                return;
            slowestMs = minute.optLong("slowest_ms");
            slowestKey = minute.optString("slowest_key");
        }

        double slowPercent()
        {
            return presses == 0 ? 0 : 100.0 * slow / presses;
        }

        /** How many times over the limit; a page with only a few presses is not judged. */
        double timesOver()
        {
            return presses < ENOUGH ? 0 : slowPercent() / SLOW_LIMIT_PERCENT;
        }

        String line(String page)
        {
            return String.format(Locale.ROOT, "Remote to screen on %s: %d ms on average, slowest %d ms (%s), %.1f %% of "
                                 + "%d presses over %d ms (limit %.1f %%)", page, presses == 0 ? 0 : totalMs / presses,
                                 slowestMs, slowestKey, slowPercent(), presses, limitMs, SLOW_LIMIT_PERCENT)
                + (presses < ENOUGH ? ", too few to judge" : "");
        }
    }

    private static Map<String, Page> pages = new TreeMap<>();
    /** The press still waiting for its picture. */
    private static Waiting waiting;

    private RemoteDelay()
    {
    }

    /**
     * Waits for the first picture drawn after a press. When the press closed its page, that page is not kept in memory
     * for the sake of a picture it will never draw.
     */
    private static final class Waiting implements ViewTreeObserver.OnPreDrawListener
    {
        private final WeakReference<View> root;
        private final long pressed;
        private final String page;
        private final String key;

        Waiting(View root, long pressed, String page, String key)
        {
            this.root = new WeakReference<>(root);
            this.pressed = pressed;
            this.page = page;
            this.key = key;
        }

        void start(View on)
        {
            on.getViewTreeObserver().addOnPreDrawListener(this);
        }

        void stop()
        {
            View on = root.get();
            if (on != null)
                on.getViewTreeObserver().removeOnPreDrawListener(this);
        }

        @Override
        public boolean onPreDraw()
        {
            stop();
            if (waiting == this)
                waiting = null;
            View on = root.get();
            // Runs as soon as this picture is drawn, ahead of anything else queued.
            if (on != null && on.getHandler() != null)
                on.getHandler().postAtFrontOfQueue(this::answered);
            return true;
        }

        private void answered()
        {
            long took = SystemClock.uptimeMillis() - pressed;
            add(page, took, key);
            // #338: a slow one is written with what Supernova was busy with.
            if (took > ScreenRate.answerMs(ScreenRate.hz()) && took <= NOTHING_MS)
                Diagnostics.event("slow_press", "page", page, "key", key, "ms", took, "busy", Busy.since(pressed));
        }
    }

    /** The page still waited for, if it is still there. */
    static View waitedFor()
    {
        return waiting == null ? null : waiting.root.get();
    }

    /** A press the page has just handled, on the main thread. */
    static void handled(View root, KeyEvent key, String page)
    {
        if (root == null || key.getRepeatCount() > 0 || !counts(key.getAction(), key.getKeyCode()))
            return;
        if (waiting != null)
            waiting.stop();
        waiting = new Waiting(root, key.getEventTime(), page,
                              KeyEvent.keyCodeToString(key.getKeyCode()).replace("KEYCODE_", ""));
        waiting.start(root);
    }

    /** OK acts when it is let go; every other key when it goes down. Pure. */
    static boolean counts(int action, int code)
    {
        boolean ok = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
            || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
        return action == (ok ? KeyEvent.ACTION_UP : KeyEvent.ACTION_DOWN);
    }

    static synchronized void add(String page, long ms, String key)
    {
        if (ms < 0 || ms > NOTHING_MS)
            return;
        pages.computeIfAbsent(page == null || page.isEmpty() ? "unknown" : page, k -> new Page()).add(ms, key);
    }

    /** The minute's figures, one set of fields for each page with a press; the next minute starts empty. */
    static synchronized List<Object[]> take()
    {
        List<Object[]> lines = new ArrayList<>();
        for (Map.Entry<String, Page> page : pages.entrySet())
        {
            Page seen = page.getValue();
            lines.add(new Object[] {"page", page.getKey(), "presses", seen.presses, "slow", seen.slow, "total_ms",
                                    seen.totalMs, "limit_ms", seen.limitMs, "slowest_ms", seen.slowestMs, "slowest_key", seen.slowestKey});
        }
        pages = new TreeMap<>();
        return lines;
    }

    static void write()
    {
        for (Object[] line : take())
            Diagnostics.event("remote_to_screen", line);
    }
}
