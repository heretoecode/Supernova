package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Rows that run on below the screen (#320; RULES §7, mock-up `tab-grey-box/02`): the page scrolls by whole rows, the
 * next row's heading is always whole, and the tops of its cards peek in under a soft fade with a small down arrow. A
 * tab without rows ({@link #rows} null) scrolls as any page does.
 */
final class WholeRows extends ScrollView
{
    /** The fade over the foot, 150 px at 1080p, and how much of the page is gone along it from its top. */
    private static final int FADE_DP = 75;
    private static final float[] FADE_AT = {0f, .35f, .92f, 1f};
    private static final int[] FADE = {0, 0x8C000000, 0xFF000000, 0xFF000000};
    /** The arrow's middle from the foot, and its half width. */
    private static final int ARROW_UP_DP = 18;
    private static final float ARROW_DP = 5f;

    private final Predicate<View> heading;
    private final Paint erase = new Paint();
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearLayout rows;

    WholeRows(Context context, Predicate<View> heading)
    {
        super(context);
        this.heading = heading;
        setClipChildren(false);
        setClipToPadding(false);
        setFillViewport(true);
        setSmoothScrollingEnabled(false);
        setFocusable(false);
        setVerticalScrollBarEnabled(false);
        erase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        arrow.setColor(0x99FFFFFF);
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeWidth(px(1.5f));
        arrow.setStrokeCap(Paint.Cap.ROUND);
        arrow.setStrokeJoin(Paint.Join.ROUND);
    }

    private float px(float dp)
    {
        return dp * getResources().getDisplayMetrics().density;
    }

    /** The open tab's column of headings and rows; null for a tab that isn't made of rows. */
    void rows(LinearLayout column)
    {
        rows = column;
        requestLayout();
        invalidate();
    }

    /** One row with its heading: where the heading starts and ends and where the cards end, in the column. */
    static final class Row
    {
        final int top;
        final int headingEnd;
        final int end;

        Row(int top, int headingEnd, int end)
        {
            this.top = top;
            this.headingEnd = headingEnd;
            this.end = end;
        }
    }

    /** From measured heights, so it is right before the column is laid out too. */
    private List<Row> list()
    {
        List<Row> list = new ArrayList<>();
        int at = 0;
        int top = -1;
        int headingEnd = 0;
        for (int i = 0; rows != null && i < rows.getChildCount(); i++)
        {
            View child = rows.getChildAt(i);
            if (child.getVisibility() == GONE)
            {
                continue;
            }
            MarginLayoutParams margins = (MarginLayoutParams) child.getLayoutParams();
            at += margins.topMargin;
            int end = at + child.getMeasuredHeight();
            if (heading.test(child))
            {
                top = at;
                headingEnd = end;
            }
            else if (top >= 0)
            {
                list.add(new Row(top, headingEnd, end - child.getPaddingBottom()));
                top = -1;
            }
            else if (!list.isEmpty())
            {
                // A line under the cards belongs to their row (#364).
                Row row = list.remove(list.size() - 1);
                list.add(new Row(row.top, row.headingEnd, end - child.getPaddingBottom()));
            }
            at = end + margins.bottomMargin;
        }
        return list;
    }

    /**
     * Which row stands at the top with the remote on this one: the row there now while the remote's row and the next
     * heading show whole, else the first that shows them, or the remote's own. Pure.
     */
    static int first(List<Row> rows, int remote, int now, int height)
    {
        if (now <= remote && shows(rows, now, remote, height))
        {
            return now;
        }
        for (int top = now < remote ? now + 1 : 0; now <= remote && top < remote; top++)
        {
            if (shows(rows, top, remote, height))
            {
                return top;
            }
        }
        return remote;
    }

    private static boolean shows(List<Row> rows, int top, int remote, int height)
    {
        int end = remote + 1 < rows.size() ? rows.get(remote + 1).headingEnd : rows.get(remote).end;
        // The first row's own distance from the line above stays, whichever row stands there.
        return end - rows.get(top).top + rows.get(0).top <= height;
    }

    private int window()
    {
        return getHeight() - getPaddingTop() - getPaddingBottom() - above();
    }

    /** What sits above the column inside the page: the same whichever row is at the top. */
    private int above()
    {
        if (rows == null || getChildCount() == 0)
        {
            return 0;
        }
        Rect at = new Rect(0, 0, 0, 0);
        ((ViewGroup) getChildAt(0)).offsetDescendantRectToMyCoords(rows, at);
        return at.top + rows.getPaddingTop();
    }

    private int rowAt(List<Row> list, int y)
    {
        int found = 0;
        for (int i = 0; i < list.size(); i++)
        {
            found = list.get(i).top <= y ? i : found;
        }
        return found;
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect)
    {
        List<Row> list = list();
        if (list.isEmpty())
        {
            return super.computeScrollDeltaToGetChildRectOnScreen(rect);
        }
        int remote = rowAt(list, rect.centerY() - getPaddingTop() - above());
        int now = rowAt(list, getScrollY() + list.get(0).top);
        int top = list.get(first(list, remote, now, window())).top - list.get(0).top;
        return top - getScrollY();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b)
    {
        super.onLayout(changed, l, t, r, b);
        // The last rows too can stand at the top: room below them, or the page would stop part way through a row.
        List<Row> list = list();
        int last = 0;
        for (int i = 1; i < list.size(); i++)
        {
            last = first(list, i, last, window());
        }
        View page = getChildAt(0);
        int needed = last == 0 ? 0 : list.get(last).top - list.get(0).top + getHeight() - getPaddingTop()
            - getPaddingBottom();
        if (page != null && page.getMinimumHeight() != needed)
        {
            page.setMinimumHeight(needed);
            page.measure(MeasureSpec.makeMeasureSpec(page.getWidth(), MeasureSpec.EXACTLY),
                         MeasureSpec.makeMeasureSpec(Math.max(needed, page.getHeight()), MeasureSpec.EXACTLY));
            page.layout(page.getLeft(), page.getTop(), page.getRight(), page.getTop() + page.getMeasuredHeight());
        }
    }

    /** True while a row, or a part of one, is below the screen. */
    boolean moreBelow()
    {
        List<Row> list = list();
        return !list.isEmpty()
            && list.get(list.size() - 1).end + above() + getPaddingTop() - getScrollY() > getHeight();
    }

    @Override
    protected void dispatchDraw(Canvas canvas)
    {
        int saved = canvas.save();
        // Clipped above and below only: a grown card or its ring may reach past the sides (D6, RULES §1).
        int side = getResources().getDisplayMetrics().widthPixels;
        int top = getScrollY();
        int foot = top + getHeight();
        canvas.clipRect(-side, top, getWidth() + side, foot);
        if (!moreBelow())
        {
            super.dispatchDraw(canvas);
            canvas.restoreToCount(saved);
            return;
        }
        float from = foot - px(FADE_DP);
        canvas.saveLayer(-side, top, getWidth() + side, foot, null);
        super.dispatchDraw(canvas);
        erase.setShader(new LinearGradient(0, from, 0, foot, FADE, FADE_AT, Shader.TileMode.CLAMP));
        canvas.drawRect(-side, from, getWidth() + side, foot, erase);
        canvas.restoreToCount(saved);
        float size = px(ARROW_DP);
        float x = getWidth() / 2f;
        float y = foot - px(ARROW_UP_DP);
        Path path = new Path();
        path.moveTo(x - size, y - size / 2);
        path.lineTo(x, y + size / 2);
        path.lineTo(x + size, y - size / 2);
        canvas.drawPath(path, arrow);
    }
}
