package com.archos.mediacenter.video.leanback;

/** R24 (0.158.22): how far ahead of a drawn poster the library grid loads posters. */
public final class LibraryLoadAhead
{
    private LibraryLoadAhead()
    {
    }

    /**
     * The last position to load when the poster at {@code position} is drawn: the rest of its row and the next
     * {@code rows} rows.
     */
    public static int end(int position, int columns, int rows)
    {
        int across = Math.max(1, columns);
        return position + across * (Math.max(0, rows) + 1);
    }
}
