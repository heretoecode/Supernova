package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/**
 * R175 (owner, 13 Dec; RULES §14, Drive "M"/"N"): a library poster's caption panel holds three lines spread evenly:
 * the same margin above the title as below the last line (about 12 px at 1080p), and line two exactly halfway, baseline
 * to baseline, between the title and line three. The box keeps its height. With fewer than three lines showing, the
 * lines sit centred as before.
 */
final class PosterCaption extends LinearLayout
{
    /** Title 24 px at 1080p (was 22); lines two and three 20 px (were 18). */
    static final float TITLE_SP = 12f;
    static final float LINE_SP = 10f;
    /** About 12 px at 1080p above the title and below the last line. */
    static final int MARGIN_DP = 6;

    PosterCaption(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b)
    {
        super.onLayout(changed, l, t, r, b);
        if (getChildCount() < 3)
            return;
        View title = getChildAt(0);
        View second = getChildAt(1);
        View third = getChildAt(2);
        if (title.getVisibility() != VISIBLE || second.getVisibility() != VISIBLE || third.getVisibility() != VISIBLE)
            return;
        int margin = Math.round(MARGIN_DP * getResources().getDisplayMetrics().density);
        int height = b - t;
        int titleTop = margin;
        int titleBaseline = titleTop + title.getBaseline();
        int thirdTop = height - margin - third.getMeasuredHeight();
        int thirdBaseline = thirdTop + third.getBaseline();
        int secondBaseline = (titleBaseline + thirdBaseline) / 2;
        int secondTop = secondBaseline - second.getBaseline();
        place(title, titleTop);
        place(second, secondTop);
        place(third, thirdTop);
    }

    private static void place(View line, int top)
    {
        line.layout(line.getLeft(), top, line.getRight(), top + line.getMeasuredHeight());
    }
}
