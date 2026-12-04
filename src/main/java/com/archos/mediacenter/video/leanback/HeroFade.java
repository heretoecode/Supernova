package com.archos.mediacenter.video.leanback;

/**
 * P28 (owner, 27 Nov; Claude's recommendation): changing hero cross-fades the two pictures over 600 ms on an
 * ease-in-out curve, the old one staying over the new until the new is fully in; the old words fade out over the first
 * half and the new ones in over the second, so words never overlap; the carousel dot moves at the midpoint.
 */
public final class HeroFade
{
    public static final int DURATION_MS = 600;

    private HeroFade()
    {
    }

    /** The old picture's opacity (0–255) at time t (0–1): ease-in-out from full to none. */
    public static int oldPicture(float t)
    {
        return Math.round(255 * (1 - ease(clamp(t))));
    }

    /** The old words' opacity (0–255): gone by the midpoint. */
    public static int oldWords(float t)
    {
        float k = clamp(t);
        return k >= .5f ? 0 : Math.round(255 * (1 - ease(k * 2)));
    }

    /** The new words' opacity (0–1): nothing until the midpoint, then in. */
    public static float newWords(float t)
    {
        float k = clamp(t);
        return k <= .5f ? 0f : ease((k - .5f) * 2);
    }

    /** Whether the carousel dot has moved to the new hero by time t. */
    public static boolean dotMoved(float t)
    {
        return clamp(t) >= .5f;
    }

    static float ease(float t)
    {
        return (float)((1 - Math.cos(Math.PI * t)) / 2);
    }

    private static float clamp(float t)
    {
        return Math.max(0f, Math.min(1f, t));
    }
}
