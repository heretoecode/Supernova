package com.archos.mediacenter.video.diagnostics;

import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Step 4 items 2 and 10 (owner, 6 Dec 2026): the last ten things the owner did, in plain words ("opened TV Shows",
 * "long press on Blue Planet", "OK on Delete all episode files"), kept with every crash; and the frustration signals:
 * the same key pressed again and again with nowhere to go, Back pressed several times quickly, a page left within a
 * second of opening, a setting changed back within a minute.
 */
public final class DiagnosticActions
{
    static final int KEPT = 10;
    /** Presses of one key, with focus never moving, that count as "nowhere to go". */
    static final int NOWHERE_PRESSES = 4;
    static final long NOWHERE_WINDOW_MS = 2500;
    static final int BACK_PRESSES = 3;
    static final long BACK_WINDOW_MS = 1500;
    static final long PAGE_LEFT_MS = 1000;
    static final long CHANGED_BACK_MS = 60_000;

    private static final ArrayDeque<String> LAST = new ArrayDeque<>();

    private DiagnosticActions()
    {
    }

    /** Adds one action, with the local time, keeping the last ten. */
    public static synchronized void add(String words, long utcMs)
    {
        if (words == null || words.trim().isEmpty())
            return;
        String time = new SimpleDateFormat("HH:mm:ss", Locale.UK).format(new Date(utcMs));
        LAST.addLast(time + " " + DiagnosticRedactor.clean(words.trim()));
        while (LAST.size() > KEPT)
            LAST.removeFirst();
    }

    public static synchronized List<String> last()
    {
        return new ArrayList<>(LAST);
    }

    /** The last ten actions on one line, oldest first, for a crash record. */
    public static synchronized String joined()
    {
        return String.join("; ", LAST);
    }

    static synchronized void restore(String saved)
    {
        LAST.clear();
        if (saved == null || saved.isEmpty())
            return;
        for (String part : saved.split("; "))
            if (!part.isEmpty() && LAST.size() < KEPT)
                LAST.addLast(part);
    }

    static synchronized void clear()
    {
        LAST.clear();
    }

    /**
     * The words for a key press worth keeping (OK, a long press, Back, Play, Menu), or null for moves along the
     * screen. Pure, for tests.
     */
    static String words(int keyCode, boolean longPress, String item, String screen)
    {
        String where = item == null || item.isEmpty() ? "" : " on " + item;
        String on = screen == null || screen.isEmpty() ? "" : " (" + screen + ")";
        switch (keyCode)
        {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                return (longPress ? "long press" : "OK") + where + on;
            case KeyEvent.KEYCODE_BACK:
                return "Back" + on;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
                return "Play/Pause" + where + on;
            case KeyEvent.KEYCODE_MENU:
                return "Menu" + where + on;
            default:
                return null;
        }
    }

    /** What the focused item says: its words, else its description; at most 60 characters. */
    static String item(View focused)
    {
        if (focused == null)
            return "";
        CharSequence words = focused instanceof TextView ? ((TextView) focused).getText() : null;
        if (words == null || words.length() == 0)
            words = focused.getContentDescription();
        if (words == null || words.length() == 0)
            words = firstText(focused);
        String text = words == null ? "" : words.toString().replace('\n', ' ').trim();
        return text.length() > 60 ? text.substring(0, 59) + "…" : text;
    }

    private static CharSequence firstText(View view)
    {
        if (view instanceof TextView && ((TextView) view).getText().length() > 0)
            return ((TextView) view).getText();
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                CharSequence found = firstText(group.getChildAt(i));
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    /** Counts presses of one key while focus stays on the same item, and Back presses close together. */
    static final class Presses
    {
        private int key = -1;
        private Object focus;
        private long firstAt;
        private int count;
        private long backFirstAt;
        private int backCount;

        /**
         * One key press; returns "key_nowhere" or "back_repeated" when it completes a frustration signal (once per
         * run of presses), else null. Pure, for tests.
         */
        String press(int keyCode, Object focused, long now)
        {
            if (keyCode == KeyEvent.KEYCODE_BACK)
            {
                if (now - backFirstAt > BACK_WINDOW_MS)
                {
                    backFirstAt = now;
                    backCount = 0;
                }
                backCount++;
                key = -1;
                return backCount == BACK_PRESSES ? "back_repeated" : null;
            }
            boolean same = keyCode == key && focused == focus && now - firstAt <= NOWHERE_WINDOW_MS;
            if (!same)
            {
                key = keyCode;
                focus = focused;
                firstAt = now;
                count = 0;
            }
            count++;
            return count == NOWHERE_PRESSES && isMove(keyCode) ? "key_nowhere" : null;
        }

        /**
         * R168: the press did something without moving focus (scrolled a read-only page, moved between a row's
         * buttons), so the run of presses starts again: it is not "nowhere to go".
         */
        void used()
        {
            key = -1;
            count = 0;
        }

        private static boolean isMove(int keyCode)
        {
            return keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                || keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT;
        }
    }

    /** A page left within a second of opening. Pure, for tests. */
    static boolean leftQuickly(long openedAt, long leftAt)
    {
        return openedAt > 0 && leftAt - openedAt >= 0 && leftAt - openedAt < PAGE_LEFT_MS;
    }

    /** Remembers each setting's change, to see one put back within a minute. */
    static final class Settings
    {
        private final java.util.Map<String, Object[]> changes = new java.util.HashMap<>();

        /**
         * A setting changed from {@code before} to {@code after}; true when it goes back to the value it had before
         * a change made under a minute ago. Pure, for tests.
         */
        boolean changedBack(String key, Object before, Object after, long now)
        {
            Object[] earlier = changes.get(key);
            changes.put(key, new Object[] {before, after, now});
            return earlier != null && now - (Long) earlier[2] < CHANGED_BACK_MS
                && java.util.Objects.equals(earlier[0], after) && java.util.Objects.equals(earlier[1], before);
        }
    }
}
