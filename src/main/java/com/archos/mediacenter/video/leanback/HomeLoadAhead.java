package com.archos.mediacenter.video.leanback;

import java.util.ArrayList;
import java.util.List;

/**
 * R72 (owner, 11 Dec: Home's artwork still arrived late while scrolling, down the page and along a row): Home rows get
 * R24's cure. Card-sized copies (CardPosters), the pictures of the next cards along a row loaded ahead in both
 * directions, the next row down laid out before it scrolls in, all kept in memory; a fade only when genuinely late.
 */
public final class HomeLoadAhead
{
    /** Cards loaded ahead to the right of the one drawn (about one screen's worth of row cards). */
    public static final int AHEAD = 5;
    /** Cards loaded ahead to the left (going back along a row). */
    public static final int BEHIND = 2;
    /** One Home row with its heading, about 200 dp: laid out above and below the screen. */
    public static final int ROW_DP = 200;

    private HomeLoadAhead()
    {
    }

    /** The positions to load when the card at {@code position} is drawn: the next ones first, then the ones behind. */
    public static List<Integer> along(int position, int count)
    {
        List<Integer> wanted = new ArrayList<>();
        for (int p = position + 1; p <= position + AHEAD && p < count; p++)
            wanted.add(p);
        for (int p = position - 1; p >= position - BEHIND && p >= 0; p--)
            wanted.add(p);
        return wanted;
    }
}
