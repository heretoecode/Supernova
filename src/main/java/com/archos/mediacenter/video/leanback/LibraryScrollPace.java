package com.archos.mediacenter.video.leanback;

import android.animation.TimeInterpolator;

/**
 * R41 (owner, 10 Dec): holding Down on a library grid moved it "in steps": each row was its own short scroll that
 * started fast and braked to almost nothing (a decelerating 180 ms glide), then the next row started from rest.
 * While Up or Down is held the grid now moves at an even speed that carries on from row to row: each row's scroll is
 * linear and lasts as long as the gap between the last two rows, so one ends as the next begins. When the key is let
 * go the last row eases out. A single press keeps the eased glide.
 */
final class LibraryScrollPace {
    /** The eased glide of a single press (unchanged from 0.158.24). */
    static final int SINGLE_PRESS_MS = 180;
    /** Shortest and longest even step while a key is held (a held key on the Shield repeats about every 50 ms). */
    static final int HELD_MIN_MS = 60;
    static final int HELD_MAX_MS = 260;
    /** A repeat older than this means the key was let go without an up event reaching the page. */
    static final long HELD_TIMEOUT_MS = 400;

    private static final TimeInterpolator LINEAR = input -> input;
    private static final TimeInterpolator EASE_OUT = input -> 1f - (1f - input) * (1f - input);

    private boolean held;
    private long lastRepeatAt = -1;
    private long lastMoveAt = -1;

    /** Feeds every Up / Down key event the page sees. */
    void key(boolean down, int repeatCount, long now) {
        if (!down) {
            held = false;
            lastRepeatAt = -1;
            return;
        }
        held = repeatCount > 0;
        lastRepeatAt = held ? now : -1;
    }

    /** True while Up or Down is held (repeats keep arriving). */
    boolean held(long now) {
        return held && lastRepeatAt >= 0 && now - lastRepeatAt <= HELD_TIMEOUT_MS;
    }

    /** How long the next row's scroll lasts, measured from the gap between this row and the last. */
    int durationMs(long now) {
        boolean holding = held(now);
        long since = lastMoveAt >= 0 ? now - lastMoveAt : holding ? HELD_MAX_MS : SINGLE_PRESS_MS;
        lastMoveAt = now;
        if (!holding)
            return SINGLE_PRESS_MS;
        return (int)Math.max(HELD_MIN_MS, Math.min(HELD_MAX_MS, since));
    }

    /** Even while held, eased for a single press and for the last row. */
    TimeInterpolator interpolator(long now) {
        return held(now) ? LINEAR : EASE_OUT;
    }
}
