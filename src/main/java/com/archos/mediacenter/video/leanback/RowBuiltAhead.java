package com.archos.mediacenter.video.leanback;

/**
 * R96 (owner, 11 Dec; recording `214702`): holding Down on a library page moved in steps and stopped dead three times
 * for about half a second, each time with focus at the last row built ("edge held"), and repeats that arrived while
 * the grid moved were swallowed. Now two rows are built below the screen at all times, a repeat waits only when the
 * row it moves to is genuinely not built, and a waiting press is kept, never dropped.
 */
final class RowBuiltAhead
{
    /** Rows laid out below the screen while a library page scrolls. */
    static final int ROWS = 2;

    private RowBuiltAhead()
    {
    }

    /**
     * Whether a held repeat must wait: only when focus is on a poster, there is a row to move to, and that row is not
     * built yet (or the grid is part-way through a layout).
     */
    static boolean mustWait(boolean onPoster, boolean rowExists, boolean rowBuilt, boolean layingOut)
    {
        if (!onPoster || !rowExists)
        {
            return false;
        }
        return layingOut || !rowBuilt;
    }
}
