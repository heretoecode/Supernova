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
    /** R174: the height at the foot (px) the shade leaves alone: a poster's caption panel stays flat to the line. */
    private int shadeFreeFootPx;
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect shadedBounds = new Rect();
    private int shadedFoot = -1;
    private android.graphics.Path shadeClip;
    private android.graphics.Path shadeFrame;

    public ArtworkEdge(Context context, float radiusDp, boolean focused)
    {
        this.density = context.getResources().getDisplayMetrics().density;
        this.fadePx = Math.max(4f, FADE_PX_1080P * context.getResources().getDisplayMetrics().widthPixels / 1920f);
        this.radiusDp = radiusDp;
        this.focused = focused;
        paint.setStyle(Paint.Style.STROKE);
    }

    /** R174: the shade covers the artwork only; the last {@code footPx} (a caption panel) are left flat. */
    public ArtworkEdge shadeAbove(int footPx)
    {
        shadeFreeFootPx = Math.max(0, footPx);
        return this;
    }

    /**
     * P29 + R174 (RULES §14): the soft inner shade, 35 % black at the line easing to nothing about 24 px in. Drawn as
     * one blurred frame clipped to the artwork, so the fade is smooth with no visible steps (the 1 px rings it was
     * made of showed as bands on the TV).
     */
    private void drawShade(Canvas canvas, Rect bounds, float radius)
    {
        int bottom = bounds.bottom - shadeFreeFootPx;
        if (bottom - bounds.top <= 0)
            return;
        if (!bounds.equals(shadedBounds) || shadedFoot != shadeFreeFootPx)
            shapeShade(bounds, bottom, radius);
        shadePaint.setAlpha(Math.min(255, 2 * FADE_START_ALPHA * alpha / 255));
        int saved = canvas.save();
        canvas.clipPath(shadeClip);
        canvas.drawPath(shadeFrame, shadePaint);
        canvas.restoreToCount(saved);
    }

    /** R271: the shade's shapes are kept until the artwork's size changes; its blur is one for every edge. */
    private void shapeShade(Rect bounds, int bottom, float radius)
    {
        RectF area = new RectF(bounds.left, bounds.top, bounds.right, bottom);
        float lower = shadeFreeFootPx > 0 ? 0 : radius;
        android.graphics.Path clip = roundRect(area, radius, lower);
        android.graphics.Path frame = new android.graphics.Path();
        frame.setFillType(android.graphics.Path.FillType.EVEN_ODD);
        float out = fadePx * 2;
        frame.addRect(area.left - out, area.top - out, area.right + out, area.bottom + out,
                      android.graphics.Path.Direction.CW);
        frame.addPath(roundRect(area, radius, lower));
        if (shadeFreeFootPx > 0)
        {
            // The caption's side of the artwork has no shade: the frame is open along the foot.
            frame.addRect(area.left, area.bottom, area.right, area.bottom + out, android.graphics.Path.Direction.CW);
        }
        shadePaint.setStyle(Paint.Style.FILL);
        shadePaint.setColor(0xFF000000);
        // A blur halves the darkness at the edge it softens: twice the start darkness gives 35 % at the line.
        shadePaint.setMaskFilter(blur(fadePx));
        shadeClip = clip;
        shadeFrame = frame;
        shadedBounds.set(bounds);
        shadedFoot = shadeFreeFootPx;
    }

    private static android.graphics.BlurMaskFilter sharedBlur;
    private static float sharedBlurPx;

    private static synchronized android.graphics.BlurMaskFilter blur(float fade)
    {
        if (sharedBlur == null || sharedBlurPx != fade)
        {
            sharedBlur = new android.graphics.BlurMaskFilter(fade / 2f, android.graphics.BlurMaskFilter.Blur.NORMAL);
            sharedBlurPx = fade;
        }
        return sharedBlur;
    }

    /** A rectangle with {@code top} radius on its upper corners and {@code bottom} radius on its lower ones. */
    private static android.graphics.Path roundRect(RectF area, float top, float bottom)
    {
        android.graphics.Path path = new android.graphics.Path();
        float[] radii = {top, top, top, top, bottom, bottom, bottom, bottom};
        path.addRoundRect(area, radii, android.graphics.Path.Direction.CW);
        return path;
    }

    /** Whether this edge is the focused ring (tests). */
    public boolean focused()
    {
        return focused;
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
            drawShade(canvas, bounds, radius);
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
