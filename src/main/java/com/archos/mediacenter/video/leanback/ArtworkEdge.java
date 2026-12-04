package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * The artwork edge (owner, 7 and 12 Nov 2026; RULES §14): at rest one thin white line exactly on the edge (about 60%)
 * with a soft inner shade just inside it, so the edge shows on light and dark artwork; focused, a solid thick white
 * ring. Every piece of artwork has it all the time.
 */
public final class ArtworkEdge extends Drawable
{
    /** RULES §14 (owner, 19 Nov, judged on the TV): the line at rest is solid white (was 60%). */
    static final int REST_LINE_ALPHA = 255;
    static final int SHADE_ALPHA = 64;
    /** P29 (owner, 27 Nov): the inner shade fades from 35 % black at the line to nothing about 24 px in at 1080p. */
    static final int FADE_START_ALPHA = 89;
    static final float FADE_PX_1080P = 24f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;
    private final float fadePx;
    private final float radiusDp;
    private final boolean focused;
    private int alpha = 255;

    public ArtworkEdge(Context context, float radiusDp, boolean focused)
    {
        this.density = context.getResources().getDisplayMetrics().density;
        this.fadePx = Math.max(4f, FADE_PX_1080P * context.getResources().getDisplayMetrics().widthPixels / 1920f);
        this.radiusDp = radiusDp;
        this.focused = focused;
        paint.setStyle(Paint.Style.STROKE);
    }

    /** Line width in dp: hairline at rest, thick when focused. */
    static float lineDp(boolean focused)
    {
        // 1 px at rest and a 4 px ring when focused, at 1080p (owner, 19 Nov); dp is half a 1080p pixel.
        return focused ? 2f : 0.5f;
    }

    @Override
    public void draw(Canvas canvas)
    {
        Rect bounds = getBounds();
        float radius = radiusDp * density;
        float line = Math.max(1f, lineDp(focused) * density);
        if (!focused)
        {
            // P29: a soft inner shade with no inner edge: 1 px steps whose darkness eases out to nothing.
            paint.setStrokeWidth(1.5f);
            paint.setColor(0xFF000000);
            int steps = Math.round(fadePx);
            for (int i = 0; i < steps; i++)
            {
                float left = 1f - i / (float) steps;
                int shade = Math.round(FADE_START_ALPHA * left * left * alpha / 255f);
                if (shade <= 0)
                    break;
                float inset = i + 0.5f;
                RectF ring = new RectF(bounds.left + inset, bounds.top + inset, bounds.right - inset,
                                       bounds.bottom - inset);
                if (ring.width() <= 0 || ring.height() <= 0)
                    break;
                paint.setAlpha(shade);
                float corner = Math.max(0, radius - inset);
                canvas.drawRoundRect(ring, corner, corner, paint);
            }
        }
        RectF edge = new RectF(bounds.left + line / 2, bounds.top + line / 2,
                               bounds.right - line / 2, bounds.bottom - line / 2);
        paint.setStrokeWidth(line);
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha((focused ? 255 : REST_LINE_ALPHA) * alpha / 255);
        canvas.drawRoundRect(edge, radius, radius, paint);
    }

    @Override
    public void setAlpha(int value)
    {
        alpha = value;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter)
    {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
