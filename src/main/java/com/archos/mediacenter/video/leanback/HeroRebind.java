package com.archos.mediacenter.video.leanback;

/**
 * R241 (owner, 18 Dec: the hero's slide asks for 600 ms but moved in about 170 ms and stopped dead): the same hero
 * bound again while it slides (its logo arriving, a refresh of the page) ended the slide at once. Such a rebind now
 * waits for the slide's end and is done then; a real change (a new hero) still goes ahead straight away.
 */
final class HeroRebind
{
    private boolean pending;

    /**
     * True when the rebind must wait: the hero is sliding and this is not a new change. The waiting rebind is
     * remembered and handed back by {@link #release()} when the slide ends.
     */
    boolean hold(boolean sliding, boolean changing)
    {
        if (!sliding || changing)
            return false;
        pending = true;
        return true;
    }

    /** At the slide's end: true when a rebind was waiting (the caller binds the hero again); forgets it. */
    boolean release()
    {
        boolean was = pending;
        pending = false;
        return was;
    }
}
