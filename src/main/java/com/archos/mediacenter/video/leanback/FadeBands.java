package com.archos.mediacenter.video.leanback;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * P53 (owner, 30 Nov; RULES §16): in a menu, panel or pop-up list that scrolls, a fade band the full width of the
 * list, about 84 px at 1080p, fading from the list into dark, with an arrow in its middle: at the foot while there is
 * more below, at the top once there is something above. Pages keep their small margin arrows (ScrollArrows).
 * Drawn as the scrolling view's foreground, so the list itself is untouched.
 */
public final class FadeBands extends Drawable
{
    /** 84 px at 1080p. */
    public static final int BAND_DP = 42;
    /** Panels and pop-ups fade into their own charcoal. */
    private static final int DARK = 0xFF16181C;
    /** R176: a list on a page fades into the page's black. */
    public static final int PAGE = 0xFF000000;
    /** P80: the chevron's half-width as a share of the band's height (about 9 px at 1080p). */
    public static final float CHEVRON_SHARE = 0.11f;

    private final View scroll;
    private final Paint band = new Paint();
    private final Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float bandHeight;
    private final int colour;
    private int alpha = 255;

    private FadeBands(View scroll, int colour)
    {
        this.scroll = scroll;
        this.colour = colour;
        bandHeight = BAND_DP * scroll.getResources().getDisplayMetrics().density;
        arrow.setColor(0xFFFFFFFF);
        // P80 (0.158.21): a small chevron, not a big filled triangle.
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeWidth(Math.max(1.5f, 1.5f * scroll.getResources().getDisplayMetrics().density));
        arrow.setStrokeCap(Paint.Cap.ROUND);
        arrow.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Gives a scrolling menu or panel its fade bands (and no scroll bar). */
    public static void attach(View scroll)
    {
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(false);
        scroll.setForeground(new FadeBands(scroll, DARK));
    }

    /** R176: a list straight on a page fades into the page's black, not a panel's charcoal. */
    public static void attachOnPage(View scroll)
    {
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(false);
        scroll.setForeground(new FadeBands(scroll, PAGE));
    }

    /** Which bands show (pure, for tests): {top, foot}. */
    public static boolean[] bands(boolean above, boolean below)
    {
        return new boolean[] {above, below};
    }

    @Override
    public void draw(Canvas canvas)
    {
        boolean[] show = bands(scroll.canScrollVertically(-1), scroll.canScrollVertically(1));
        if (!show[0] && !show[1])
            return;
        int width = scroll.getWidth();
        int height = scroll.getHeight();
        canvas.save();
        // The foreground is drawn with the content; keep the bands on the visible window.
        canvas.translate(scroll.getScrollX(), scroll.getScrollY());
        if (show[0])
            drawBand(canvas, width, 0, true);
        if (show[1])
            drawBand(canvas, width, height - bandHeight, false);
        canvas.restore();
    }

    private void drawBand(Canvas canvas, int width, float top, boolean up)
    {
        int clear = colour & 0x00FFFFFF;
        int dark = (colour & 0x00FFFFFF) | (Math.round(alpha * 0.96f) << 24);
        band.setShader(new LinearGradient(0, top, 0, top + bandHeight,
                                          up ? dark : clear, up ? clear : dark, Shader.TileMode.CLAMP));
        canvas.drawRect(0, top, width, top + bandHeight, band);
        float size = bandHeight * CHEVRON_SHARE;
        float centreX = width / 2f;
        float centreY = top + bandHeight / 2f;
        Path path = new Path();
        float lean = up ? -size / 2 : size / 2;
        path.moveTo(centreX - size, centreY - lean);
        path.lineTo(centreX, centreY + lean);
        path.lineTo(centreX + size, centreY - lean);
        arrow.setAlpha(alpha);
        canvas.drawPath(path, arrow);
    }

    @Override
    public void setAlpha(int alpha)
    {
        this.alpha = alpha;
    }

    @Override
    public void setColorFilter(ColorFilter filter)
    {
        arrow.setColorFilter(filter);
    }

    @Override
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
