package com.archos.mediacenter.video.data;

/** 0.160.3 item 6: how much artwork the app keeps decoded in memory. */
public final class ArtworkMemory
{
    private static final int MB = 1024 * 1024;
    /** One picture in eight parts of the app's own limit goes to artwork. */
    static final int SHARE = 8;
    /** The fewest that hold the hero, both its neighbours and the rows on screen (a hero is 6 MB, a card 0.2 MB). */
    static final int LEAST = 24 * MB;
    /** R24: a library page's posters. More than this is never looked at again before it is thrown away. */
    static final int MOST = 64 * MB;

    private ArtworkMemory()
    {
    }

    /** The cap for this device: a share of the memory Android allows the app, within the two limits above. */
    public static int cacheBytes(long appMemory)
    {
        long share = appMemory / SHARE;
        return (int) Math.max(LEAST, Math.min(MOST, share));
    }

    /**
     * Whether the hero this many places ahead of the one on screen is kept decoded: only the next and the previous
     * one, which a press of the remote can show at once. Eight kept heroes took 48 MB of the 64.
     */
    public static boolean keepsHero(int ahead, int heroes)
    {
        int away = Math.min(ahead, Math.max(0, heroes - ahead));
        return away <= 1;
    }
}
