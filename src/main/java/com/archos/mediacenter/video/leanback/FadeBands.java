package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ScrollView;

/**
 * P53, R260, R268 (owner, 30 Nov and 19 Dec; RULES §16): the one fade of every list that scrolls. A band the full
 * width of the list, 84 px tall at 1080p: at the foot while there is more below, at the top once there is something
 * above. **The list's own words and rows grow transparent towards its edge; nothing is painted over what is behind
 * them**, so the speckle of a page (or a panel's charcoal) runs unbroken behind the band. The middle of the band is
 * empty and holds the arrow, which therefore never sits on a word; a focused row stops clear of the band.
 * Pages keep their small margin arrows (ScrollArrows).
 */
public final class FadeBands extends Drawable
{
    /** 84 px at 1080p. */
    public static final int BAND_DP = 42;
    /** P80: the chevron's half-width as a share of the band's height (about 9 px at 1080p). */
    public static final float CHEVRON_SHARE = 0.11f;
    /** R260: from the list's edge to this share of the band nothing of the list shows; the arrow is at half. */
    static final float EMPTY_SHARE = 0.62f;
    /** A list in a short window keeps at least half of it clear of the bands. */
    private static final int WINDOW_SHARE = 4;
    /** How far sideways a focused card may grow past the list and still be drawn. */
    private static final int SIDE_ROOM_DP = 40;
    private static final int STEPS = 6;
    private static final Paint ERASE = new Paint();

    /** A list that fades its own content (R268): {@link List}. */
    public interface Fading
    {
        /** Pixels of the list above its window. */
        int above();

        /** Pixels of the list below its window. */
        int below();
    }

    /** A vertical list with the fade bands: use it wherever a panel, pop-up or page column scrolls. */
    public static class List extends ScrollView implements Fading
    {
        public List(Context context)
        {
            super(context);
            attach(this);
        }

        @Override
        public int above()
        {
            return Math.max(0, getScrollY());
        }

        @Override
        public int below()
        {
            if (getChildCount() == 0)
            {
                return 0;
            }
            int content = getChildAt(0).getHeight() + getPaddingTop() + getPaddingBottom();
            return Math.max(0, content - getHeight() - getScrollY());
        }

        @Override
        protected void dispatchDraw(Canvas canvas)
        {
            drawFaded(this, canvas, super::dispatchDraw);
        }

        /** A row that takes focus stops clear of the bands (the scroll view asks for this much room). */
        @Override
        public int getVerticalFadingEdgeLength()
        {
            return bandHeight(this);
        }
    }

    private final View scroll;
    private final Chevron arrow;
    private int alpha = 255;

    /** P80 (0.158.21): a small chevron, not a big filled triangle; about 9 px either side of its middle at 1080p. */
    public static final class Chevron
    {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float size;

        public Chevron(Context context)
        {
            float density = context.getResources().getDisplayMetrics().density;
            size = BAND_DP * density * CHEVRON_SHARE;
            paint.setColor(0xFFFFFFFF);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.5f, 1.5f * density));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        public void draw(Canvas canvas, float centreX, float centreY, boolean up)
        {
            draw(canvas, centreX, centreY, size, up);
        }

        private void draw(Canvas canvas, float centreX, float centreY, float half, boolean up)
        {
            float lean = up ? -half / 2 : half / 2;
            Path path = new Path();
            path.moveTo(centreX - half, centreY - lean);
            path.lineTo(centreX, centreY + lean);
            path.lineTo(centreX + half, centreY - lean);
            canvas.drawPath(path, paint);
        }
    }

    /** The arrows alone, for a list that draws them itself. */
    FadeBands(View scroll)
    {
        this.scroll = scroll;
        arrow = new Chevron(scroll.getContext());
    }

    /** Gives a scrolling list its arrows (and no scroll bar); the list itself fades (see {@link Fading}). */
    public static <T extends View & Fading> void attach(T scroll)
    {
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(false);
        scroll.setForeground(new FadeBands(scroll));
    }

    static int bandHeight(View scroll)
    {
        int band = Math.round(BAND_DP * scroll.getResources().getDisplayMetrics().density);
        return scroll.getHeight() <= 0 ? band : Math.min(band, scroll.getHeight() / WINDOW_SHARE);
    }

    /** How strongly a band shows (pure): it grows with the first band's height of scrolling, so nothing pops. */
    static float strength(int hidden, int band)
    {
        return hidden <= 0 || band <= 0 ? 0f : Math.min(1f, hidden / (float) band);
    }

    /** How much of the list is gone at {@code share} of the band from the list's edge (pure): 1 gone, 0 untouched. */
    static float gone(float share)
    {
        float t = Math.max(0f, Math.min(1f, (share - EMPTY_SHARE) / (1f - EMPTY_SHARE)));
        return 1f - t * t * (3f - 2f * t);
    }

    /** Draws a list's children with its bands faded out of them (R268: into a layer, so nothing behind changes). */
    static <T extends View & Fading> void drawFaded(T scroll, Canvas canvas, java.util.function.Consumer<Canvas> draw)
    {
        int band = bandHeight(scroll);
        float top = strength(scroll.above(), band);
        float foot = strength(scroll.below(), band);
        if (top == 0f && foot == 0f)
        {
            draw.accept(canvas);
            return;
        }
        float left = scroll.getScrollX();
        float edge = scroll.getScrollY();
        float room = SIDE_ROOM_DP * scroll.getResources().getDisplayMetrics().density;
        float right = left + scroll.getWidth();
        float end = edge + scroll.getHeight();
        int layer = canvas.saveLayer(left - room, edge, right + room, end, null);
        draw.accept(canvas);
        if (top > 0f)
        {
            erase(canvas, left - room, edge, right + room, edge + band, top, true);
        }
        if (foot > 0f)
        {
            erase(canvas, left - room, end - band, right + room, end, foot, false);
        }
        canvas.restoreToCount(layer);
    }

    private static void erase(Canvas canvas, float left, float top, float right, float bottom, float strength,
                              boolean up)
    {
        int[] colours = new int[STEPS + 2];
        float[] stops = new float[STEPS + 2];
        colours[0] = Math.round(255 * strength) << 24;
        for (int i = 0; i <= STEPS; i++)
        {
            stops[i + 1] = EMPTY_SHARE + (1f - EMPTY_SHARE) * i / STEPS;
            colours[i + 1] = Math.round(255 * strength * gone(stops[i + 1])) << 24;
        }
        ERASE.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        ERASE.setShader(new LinearGradient(0, up ? top : bottom, 0, up ? bottom : top, colours, stops,
                                           Shader.TileMode.CLAMP));
        canvas.drawRect(left, top, right, bottom, ERASE);
    }

    @Override
    public void draw(Canvas canvas)
    {
        Fading list = (Fading) scroll;
        int band = bandHeight(scroll);
        canvas.save();
        // The foreground is drawn with the content; keep the arrows on the visible window.
        canvas.translate(scroll.getScrollX(), scroll.getScrollY());
        drawArrow(canvas, band / 2f, band, strength(list.above(), band), true);
        drawArrow(canvas, scroll.getHeight() - band / 2f, band, strength(list.below(), band), false);
        canvas.restore();
    }

    private void drawArrow(Canvas canvas, float centreY, int band, float strength, boolean up)
    {
        if (strength <= 0f)
        {
            return;
        }
        arrow.paint.setAlpha(Math.round(alpha * strength));
        arrow.draw(canvas, scroll.getWidth() / 2f, centreY, band * CHEVRON_SHARE, up);
    }

    @Override
    public void setAlpha(int alpha)
    {
        this.alpha = alpha;
    }

    @Override
    public void setColorFilter(ColorFilter filter)
    {
        arrow.paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
