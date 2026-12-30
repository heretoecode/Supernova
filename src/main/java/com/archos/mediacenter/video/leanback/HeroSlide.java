package com.archos.mediacenter.video.leanback;

/**
 * P128 (owner, 11 Dec; mock-up `hero-slide/01`, approved a little slower): the hero changes like a row, not by a
 * cross-fade. The whole card (picture, edge, logo, facts and More) moves: the next one comes in from the right as the
 * current one leaves to the left (Left on the remote: the other way), over about 600 ms, easing out, with a sliver of
 * the next hero showing at the right edge during the move only. The dots glide with it. "Remove animations" makes it
 * an instant change (the caller skips the slide).
 */
public final class HeroSlide
{
    public static final int DURATION_MS = 600;
    /** #299: while Right or Left is held, one hero follows another at this even pace, never stopping between them. */
    static final int HELD_MS = 200;
    /** The gap between the two cards while they move, at 1080p (the sliver of the next hero shows past it). */
    public static final int GAP_1080P = 24;

    private HeroSlide()
    {
    }

    /** How far along the move is at time t (0–1): easing out, like the Home rows' scroll. */
    public static float progress(float t)
    {
        float k = Math.max(0f, Math.min(1f, t));
        return 1 - (1 - k) * (1 - k);
    }

    /** The incoming card's offset at time t: from one card's step away (on the side it comes from) to 0. */
    public static int incoming(float t, int step, int direction)
    {
        return Math.round(step * Integer.signum(direction) * (1 - progress(t)));
    }

    /** The outgoing card's offset: always one step behind the incoming card, so the two move together. */
    public static int outgoing(float t, int step, int direction)
    {
        return incoming(t, step, direction) - step * Integer.signum(direction);
    }
}
