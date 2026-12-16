package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * The one line under every tab row and toolbar (R180, owner 14 Dec 2026; RULES §4; Drive "2026-12-14 Line under tabs
 * - lifted pen" 2): white at 60% and 2.5 px in the middle, thinning and dimming smoothly to about 13% and just over
 * 1 px at both margins, still visible to the very end (softened over the last few pixels). Library, Details, the
 * player, Files and Settings all draw it with this piece.
 */
public final class LiftedPenLine extends Drawable
{
    /** The middle: 60% white. */
    static final float MIDDLE_ALPHA = 0.60f;
    /** Both margins: about 13% white. */
    static final float END_ALPHA = 0.13f;
    /** The line's full height: 2.5 px at 1080p. */
    public static final float HEIGHT_DP = 1.25f;
    /** At the margins the pen is just over 1 px of the 2.5 (1.1 / 2.5). */
    static final float END_THICKNESS = 0.44f;
    /** The last few pixels soften, but never to nothing. */
    static final float SOFT_DP = 2f;
    static final float SOFT_FLOOR = 0.45f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int alpha = 255;

    public LiftedPenLine()
    {
        paint.setStyle(Paint.Style.FILL);
    }

    /** The line's height in pixels on this screen (3 px at 1080p). */
    public static int height(Context context)
    {
        return Math.max(2, (int) Math.ceil(HEIGHT_DP * context.getResources().getDisplayMetrics().density));
    }

    /** A view drawing the line, tagged so tests can find it on every page. */
    public static View view(Context context, String tag)
    {
        View line = new View(context);
        line.setTag(tag);
        line.setBackground(new LiftedPenLine());
        return line;
    }

    /** How far towards the pen's lift, eased: 0 in the middle, 1 at either margin. */
    static float lift(float share)
    {
        float t = Math.abs(share * 2f - 1f);
        return t * t * (3f - 2f * t);
    }

    /** Brightness (0..1 of white) at a share of the width, 0 = left margin, 0.5 = middle, 1 = right margin. */
    public static float alphaAt(float share)
    {
        return MIDDLE_ALPHA + (END_ALPHA - MIDDLE_ALPHA) * lift(share);
    }

    /** Thickness as a share of the full 2.5 px at a share of the width. */
    public static float thicknessAt(float share)
    {
        return 1f + (END_THICKNESS - 1f) * lift(share);
    }

    @Override
    public void draw(Canvas canvas)
    {
        Rect b = getBounds();
        int width = b.width();
        if (width <= 0 || b.height() <= 0)
        {
            return;
        }
        float middle = b.exactCenterY();
        float full = b.height();
        // The softening runs over about the last 4 px at 1080p, scaled with the line's height.
        float soft = Math.max(1f, full * SOFT_DP / HEIGHT_DP / 1.25f);
        for (int x = 0; x < width; x++)
        {
            float share = (x + 0.5f) / width;
            float fromEnd = Math.min(x + 0.5f, width - x - 0.5f);
            float ease = fromEnd >= soft ? 1f : SOFT_FLOOR + (1f - SOFT_FLOOR) * fromEnd / soft;
            float a = alphaAt(share) * ease * alpha / 255f;
            float half = full * thicknessAt(share) / 2f;
            paint.setColor(Math.round(a * 255f) << 24 | 0xFFFFFF);
            canvas.drawRect(b.left + x, middle - half, b.left + x + 1, middle + half, paint);
        }
    }

    @Override
    public void setAlpha(int alpha)
    {
        this.alpha = alpha;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter)
    {
        paint.setColorFilter(filter);
    }

    @Override
    public int getOpacity()
    {
        return PixelFormat.TRANSLUCENT;
    }
}
