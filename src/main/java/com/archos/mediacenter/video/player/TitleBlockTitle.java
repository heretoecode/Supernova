package com.archos.mediacenter.video.player;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;

import androidx.appcompat.widget.AppCompatTextView;

import com.archos.mediacenter.video.leanback.OfficialTitleArtwork;

/**
 * R217 (owner, 18 Dec 2026; RULES §19): the title of the player's and Preparing playback's title block. Its top is
 * level with the top of the clock; the logo (or the name in the house style) is drawn from the top, and the view is
 * only as tall as what it shows, so the episode and details lines follow 24 px (at 1080p) below it. The logo keeps
 * the size its full box gives it (the box's height is the view's largest height).
 */
public class TitleBlockTitle extends AppCompatTextView
{
    private int box;

    public TitleBlockTitle(Context context)
    {
        this(context, null);
    }

    public TitleBlockTitle(Context context, AttributeSet attrs)
    {
        super(context, attrs);
        setGravity(Gravity.TOP | Gravity.START);
        setIncludeFontPadding(false);
    }

    /** The full box's height in pixels: the logo's size comes from it, and the view never grows past it. */
    public void setBox(int height)
    {
        box = height;
        OfficialTitleArtwork.fitFromTop(this, height);
        requestLayout();
    }

    public int box()
    {
        return box;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec)
    {
        int limit = box > 0 ? MeasureSpec.makeMeasureSpec(box, MeasureSpec.AT_MOST) : heightSpec;
        super.onMeasure(widthSpec, limit);
        int logo = OfficialTitleArtwork.logoHeight(this, getMeasuredWidth());
        if (logo > 0)
            setMeasuredDimension(getMeasuredWidth(), Math.min(logo, box));
    }

    @Override
    public void setForeground(android.graphics.drawable.Drawable foreground)
    {
        super.setForeground(foreground);
        requestLayout();
    }
}
