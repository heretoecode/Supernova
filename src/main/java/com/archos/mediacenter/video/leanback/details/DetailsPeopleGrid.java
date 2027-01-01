package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Cast or crew on the Details tab (B2, approved 17 Nov 2026, files-review-0157-1/06): one row of seven portrait
 * cards, 2:3 like TMDB's photos, the name and role under each; Cast and Crew side by side. Focus stops only where a person's page can be read (#364).
 */
final class DetailsPeopleGrid extends LinearLayout {
    static final int COLUMNS = 7;

    DetailsPeopleGrid(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setFocusable(false);
        setDescendantFocusability(open(c) ? FOCUS_AFTER_DESCENDANTS : FOCUS_BLOCK_DESCENDANTS);
    }

    /** Seerr is what reads a person's page (DISCOVER_REQUEST.md, `tv/08`): without it a face is only a face. */
    static boolean open(Context c) {
        return com.archos.mediacenter.video.requests.MediaServer.SEERR.connected(c);
    }

    /** The face {@code step} along from this one, on into Crew and back into Cast; null at either end. */
    static View beside(View face, int step) {
        ViewGroup grid = (ViewGroup) face.getParent();
        int place = grid.indexOfChild(face) + step;
        if (place >= 0 && place < Math.min(COLUMNS, grid.getChildCount()))
            return grid.getChildAt(place);
        List<DetailsPeopleGrid> grids = new ArrayList<>();
        collect(grid.getRootView(), grids);
        int next = grids.indexOf(grid) + step;
        if (next < 0 || next >= grids.size())
            return null;
        ViewGroup other = grids.get(next);
        return other.getChildAt(step > 0 ? 0 : Math.min(COLUMNS, other.getChildCount()) - 1);
    }

    /** The first face under here; null when nobody is shown. */
    static View first(View root) {
        List<DetailsPeopleGrid> grids = new ArrayList<>();
        collect(root, grids);
        return grids.isEmpty() ? null : grids.get(0).getChildAt(0);
    }

    private static void collect(View view, List<DetailsPeopleGrid> grids) {
        if (view instanceof DetailsPeopleGrid && view.isShown() && ((ViewGroup) view).getChildCount() > 0)
            grids.add((DetailsPeopleGrid) view);
        else if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                collect(((ViewGroup) view).getChildAt(i), grids);
    }

    /** The space between two cards. */
    int gap() {
        return Math.round(8 * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int cell = Math.max(1, (width - gap() * (COLUMNS - 1)) / COLUMNS);
        int tallest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            // Seven each (D18): the rest stay out of the row.
            child.setVisibility(i < COLUMNS ? VISIBLE : GONE);
            if (i >= COLUMNS)
                continue;
            if (child instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) child;
                if (group.getChildCount() > 0 && group.getChildAt(0) instanceof ImageView) {
                    ViewGroup.LayoutParams portrait = group.getChildAt(0).getLayoutParams();
                    portrait.width = cell;
                    portrait.height = Math.round(cell * 1.5f);
                }
                for (int n = 1; n < group.getChildCount(); n++)
                    if (group.getChildAt(n) instanceof TextView)
                        group.getChildAt(n).getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
            child.measure(MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY),
                          MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            tallest = Math.max(tallest, child.getMeasuredHeight());
        }
        setMeasuredDimension(width, resolveSize(tallest, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int cell = Math.max(1, (getWidth() - gap() * (COLUMNS - 1)) / COLUMNS);
        for (int i = 0; i < Math.min(COLUMNS, getChildCount()); i++) {
            View child = getChildAt(i);
            int left = i * (cell + gap());
            child.layout(left, 0, left + cell, child.getMeasuredHeight());
        }
    }
}
