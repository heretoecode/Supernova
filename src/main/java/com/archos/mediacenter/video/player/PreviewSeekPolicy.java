package com.archos.mediacenter.video.player;

/**
 * Remote-key increments only. No decoder, playback-state or network responsibilities. The first presses go as far as
 * is chosen (#367, F3); held, they go further, never less far.
 */
final class PreviewSeekPolicy {
    private int direction, presses;
    private long last = -1;
    int next(int way, long now, int step) {
        if (way != 1 && way != -1)
            throw new IllegalArgumentException("Invalid seek direction");
        if (direction != way || last < 0 || now < last || now - last >= 1250)
            presses = 0;
        direction = way;
        last = now;
        presses = Math.min(10, presses + 1);
        int held = presses <= 3 ? step : presses <= 6 ? 30000 : presses <= 9 ? 60000 : 120000;
        return Math.max(step, held) * way;
    }
    void reset() {
        direction = presses = 0;
        last = -1;
    }
    static int position(int current, int delta, int duration) {
        return (int) Math.max(0, Math.min(Math.max(0, (long) duration - 2000), (long) current + delta));
    }
}
