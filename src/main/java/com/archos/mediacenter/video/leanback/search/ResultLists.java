package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/**
 * Shares Search's right-hand side between In your library and Stream more from … (SEARCH.md, R153; #309, #310), in whole
 * rows: half each while both have plenty; a library with fewer matches is only as tall as they are, and the
 * streaming list moves up under it and takes the rest. Alone, either has it all.
 */
final class ResultLists extends LinearLayout
{
    /** From the last row's arrow gap to the next heading: 64 px with it at 1080p. */
    static final int APART_DP = 16;

    private LinearLayout library;
    private LinearLayout streaming;
    private WholeRowList libraryRows;
    private WholeRowList streamingRows;

    ResultLists(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
    }

    void hold(LinearLayout above, WholeRowList aboveRows, LinearLayout below, WholeRowList belowRows)
    {
        library = above;
        libraryRows = aboveRows;
        streaming = below;
        streamingRows = belowRows;
        addView(library, new LayoutParams(-1, -2));
        addView(streaming, new LayoutParams(-1, -2));
    }

    /** The library's rows out of those there is room for, with so many matches. Pure. */
    static int libraryShare(int room, int matches, boolean streams)
    {
        return Math.min(matches, streams ? (room + 1) / 2 : room);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec)
    {
        int width = MeasureSpec.getSize(widthSpec);
        int left = MeasureSpec.getSize(heightSpec);
        boolean both = library.getVisibility() == VISIBLE && streaming.getVisibility() == VISIBLE;
        ((LayoutParams) streaming.getLayoutParams()).topMargin =
            both ? Math.round(APART_DP * getResources().getDisplayMetrics().density) : 0;
        for (LinearLayout part : new LinearLayout[] {library, streaming})
        {
            if (part.getVisibility() == VISIBLE)
            {
                left -= rest(part, width) + WholeRowList.heightOf(getContext(), 0)
                    + ((LayoutParams) part.getLayoutParams()).topMargin;
            }
        }
        int row = WholeRowList.heightOf(getContext(), 1) - WholeRowList.heightOf(getContext(), 0);
        int room = Math.max(1, left / row);
        int matches = libraryRows.getAdapter() == null ? 0 : libraryRows.getAdapter().getItemCount();
        int above = library.getVisibility() == VISIBLE
            ? libraryShare(room, matches, streaming.getVisibility() == VISIBLE) : 0;
        libraryRows.getLayoutParams().height = WholeRowList.heightOf(getContext(), Math.max(1, above));
        streamingRows.getLayoutParams().height = WholeRowList.heightOf(getContext(), Math.max(1, room - above));
        super.onMeasure(widthSpec, heightSpec);
    }

    /** What a part holds besides its list: the heading. */
    private int rest(LinearLayout part, int width)
    {
        View heading = part.getChildAt(0);
        LayoutParams margins = (LayoutParams) heading.getLayoutParams();
        measureChildWithMargins(part, MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), 0,
                                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), 0);
        return heading.getMeasuredHeight() + margins.topMargin + margins.bottomMargin;
    }
}
