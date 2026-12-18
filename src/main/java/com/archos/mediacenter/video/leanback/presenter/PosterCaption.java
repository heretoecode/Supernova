package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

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

    /**
     * Cut-off titles (owner, 17 Dec 2026; 0.159.2 item 13): the diagnostics found four Movies titles ending in "…". A
     * title too long for its caption first comes down in size, from 24 px to 20 px at 1080p (lines two and three's
     * size), and only ends in "…" if it still doesn't fit. The box keeps its height.
     */
    @Override
    protected void onMeasure(int widthSpec, int heightSpec)
    {
        if (getChildCount() > 0 && getChildAt(0) instanceof TextView
            && MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED)
        {
            TextView title = (TextView) getChildAt(0);
            int room = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight()
                       - title.getPaddingLeft() - title.getPaddingRight();
            float largest = sp(TITLE_SP);
            float size = fitSize(title.getPaint(), title.getText(), largest, sp(LINE_SP), room);
            if (Math.abs(title.getTextSize() - size) > .01f)
                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private float sp(float value)
    {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }

    /** The largest size, from largest down to smallest in half pixels, at which the words fit the room. */
    static float fitSize(TextPaint paint, CharSequence words, float largest, float smallest, int room)
    {
        if (words == null || words.length() == 0 || room <= 0)
            return largest;
        TextPaint measure = new TextPaint(paint);
        String text = words.toString();
        for (float size = largest; size > smallest; size -= .5f)
        {
            measure.setTextSize(size);
            if (measure.measureText(text) <= room)
                return size;
        }
        return smallest;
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
