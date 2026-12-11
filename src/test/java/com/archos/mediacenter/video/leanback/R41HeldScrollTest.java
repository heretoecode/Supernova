package com.archos.mediacenter.video.leanback;

import android.animation.TimeInterpolator;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * R41 (owner, 10 Dec; video of TV Shows with Down held): each row was its own eased scroll braking to a near stop,
 * a stop-start judder. With Down held the grid now moves at an even speed between rows: sampled at 60 fps, no frame
 * moves less than a third of the average, except while the last row eases out. One press keeps the eased glide.
 */
public class R41HeldScrollTest {
    private static final int ROW = 380;
    private static final double FRAME = 1000.0 / 60.0;

    /** The scroll offset at each frame of nine rows reached with Down held (a row every 220 ms), then let go. */
    private static List<Double> heldDown(LibraryScrollPace pace, int rows, long rowGapMs) {
        List<long[]> starts = new ArrayList<>();
        List<TimeInterpolator> curves = new ArrayList<>();
        long now = 1_000;
        pace.key(true, 0, now);
        for (int row = 0; row < rows; row++) {
            pace.key(true, row + 1, now);
            int duration = pace.durationMs(now);
            starts.add(new long[] {now, duration});
            curves.add(pace.interpolator(now));
            now += rowGapMs;
        }
        List<Double> offsets = new ArrayList<>();
        long end = starts.get(starts.size() - 1)[0] + starts.get(starts.size() - 1)[1];
        for (double t = 1_000; t <= end + FRAME; t += FRAME) {
            double offset = 0;
            for (int row = 0; row < starts.size(); row++) {
                long start = starts.get(row)[0];
                long duration = starts.get(row)[1];
                long next = row + 1 < starts.size() ? starts.get(row + 1)[0] : Long.MAX_VALUE;
                double until = Math.min(t, next);
                float done = (float)Math.max(0, Math.min(1, (until - start) / duration));
                // A row cut short by the next one leaves its remainder to it, as smoothScrollBy's stop-and-restart.
                double moved = ROW * curves.get(row).getInterpolation(done);
                offset += t >= next ? ROW : moved;
            }
            offsets.add(offset);
        }
        return offsets;
    }

    @Test
    public void heldDownMovesAtAnEvenSpeedBetweenRows() {
        LibraryScrollPace pace = new LibraryScrollPace();
        List<Double> offsets = heldDown(pace, 9, 220);
        List<Double> moves = new ArrayList<>();
        for (int i = 1; i < offsets.size(); i++)
            moves.add(offsets.get(i) - offsets.get(i - 1));
        int lastRowFrames = (int)Math.ceil(220 / FRAME) + 1;
        int checked = moves.size() - lastRowFrames;
        double total = 0;
        for (int i = 0; i < checked; i++)
            total += moves.get(i);
        double average = total / checked;
        for (int i = 1; i < checked; i++)
            assertTrue("frame " + i + " moved " + moves.get(i) + " px against an average of " + average,
                       moves.get(i) >= average / 3);
    }

    @Test
    public void onePressKeepsTheEasedGlide() {
        LibraryScrollPace pace = new LibraryScrollPace();
        pace.key(true, 0, 5_000);
        assertFalse(pace.held(5_000));
        assertEquals(LibraryScrollPace.SINGLE_PRESS_MS, pace.durationMs(5_000));
        TimeInterpolator ease = pace.interpolator(5_000);
        assertTrue("fast at the start", ease.getInterpolation(0.25f) > 0.4f);
        assertTrue("eases out at the end", ease.getInterpolation(0.9f) > 0.98f);
    }

    @Test
    public void lettingGoEasesTheLastRow() {
        LibraryScrollPace pace = new LibraryScrollPace();
        pace.key(true, 0, 1_000);
        pace.key(true, 3, 1_100);
        assertTrue(pace.held(1_100));
        assertEquals(0.5f, pace.interpolator(1_100).getInterpolation(0.5f), 0.001f);
        pace.key(false, 0, 1_150);
        assertFalse(pace.held(1_150));
        assertNotEquals(0.5f, pace.interpolator(1_150).getInterpolation(0.5f), 0.01f);
        pace.key(true, 4, 2_000);
        assertFalse("a held key whose repeats stopped counts as let go", pace.held(2_500));
    }
}
