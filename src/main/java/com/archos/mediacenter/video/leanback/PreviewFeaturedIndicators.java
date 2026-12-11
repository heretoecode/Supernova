package com.archos.mediacenter.video.leanback;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import androidx.core.graphics.ColorUtils;

/**
 * The carousel dots under Home's hero (HOME.md; BRIEF_0158_B › Home review): soft white dots, the current one a pill
 * (about 56 px at 1080p) that fills with white over the time to the next hero; the fill pauses while focus is on the
 * hero and starts again from empty after any press. Retargets from the visible pill widths, never flashing new dots.
 */
final class PreviewFeaturedIndicators extends View
{
    static final float PILL_DP = 28f;
    static final float DOT_DP = 5f;
    /** P97 (owner, 4 Dec): the empty pill is a dim track, white at about 35%; white fills it left to right. */
    static final int TRACK = 0x59FFFFFF;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float[] weights = new float[0];
    private int current = -1;
    private ValueAnimator morph;
    /**
     * P8 (owner, 27 Nov: the dot never filled on the Shield): the fill follows the clock in onDraw rather than an
     * animator, so it runs even when the device's animation scale is off (animators then jump straight to the end).
     */
    private boolean filling;
    private float fill;
    private float fillFrom;
    private long fillStart;
    private long fillEnd;
    /** P97: the last interval asked for, so an automatic change starts the new pill filling at once. */
    private long fillMs;

    PreviewFeaturedIndicators(Context context)
    {
        super(context);
        setFocusable(false);
        setTag("hero:indicators");
        setContentDescription("Featured carousel, Left or Right on More to change title");
    }

    void setPosition(int count, int selected)
    {
        if (count < 0)
        {
            throw new IllegalArgumentException("Invalid Featured count");
        }
        if (morph != null)
        {
            morph.cancel();
        }
        // P97 (owner's video, 4 Dec): after an automatic change the new pill starts empty and fills again at once;
        // after a press it stays empty (the 30 s pause), as the press already stopped the fill.
        boolean wasFilling = filling;
        resetFill();
        if (wasFilling && count > 1)
        {
            fillOver(fillMs);
        }
        if (count == 0)
        {
            weights = new float[0];
            current = -1;
            invalidate();
            return;
        }
        int actual = count;
        int position = Math.floorMod(selected, actual);
        int shown = Math.min(8, actual);
        // P97: the pill moves with every change. With more than eight heroes it used to be scaled onto eight dots, so
        // several heroes in a row shared one dot and the pill seemed stuck; it now steps along and wraps round.
        int target = position % shown;
        current = target;
        setContentDescription("Featured title " + (position + 1) + " of " + actual
                              + ", Left or Right on More to change title");
        if (weights.length != shown)
        {
            weights = new float[shown];
            weights[target] = 1;
            invalidate();
            return;
        }
        float[] origin = weights.clone();
        if (morph != null)
        {
            morph.cancel();
        }
        morph = ValueAnimator.ofFloat(0, 1);
        morph.setDuration(200);
        morph.setInterpolator(new DecelerateInterpolator());
        morph.addUpdateListener(value -> {
            float progress = (float) value.getAnimatedValue();
            for (int i = 0; i < weights.length; i++)
            {
                weights[i] = origin[i] + ((i == target ? 1 : 0) - origin[i]) * progress;
            }
            invalidate();
        });
        morph.start();
    }

    /** Fills the current pill from where it is to full over {@code remainingMs} (the time to the next hero). */
    void fillOver(long remainingMs)
    {
        if (fill <= 0f)
        {
            fillMs = Math.max(1, remainingMs);
        }
        fillFrom = fill;
        fillStart = android.os.SystemClock.uptimeMillis();
        fillEnd = fillStart + Math.max(1, remainingMs);
        filling = true;
        postInvalidateOnAnimation();
    }

    /** Step 4 item 7: how full the pill is now (0 to 1), for the Home hero line. */
    float fillNow()
    {
        advanceFill();
        return fill;
    }

    /** P8: where the fill is now, from the clock. */
    private void advanceFill()
    {
        if (!filling)
        {
            return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        float done = Math.min(1f, Math.max(0f, (now - fillStart) / (float) (fillEnd - fillStart)));
        fill = fillFrom + (1f - fillFrom) * done;
        if (done >= 1f)
        {
            filling = false;
        }
    }

    /** Focus on the hero: the fill stops where it is. */
    void pauseFill()
    {
        advanceFill();
        filling = false;
    }

    /** A press, or a new hero: the pill starts empty again. */
    void resetFill()
    {
        pauseFill();
        fill = 0f;
        invalidate();
    }

    /** P97: the dot the pill is on (tests). */
    int currentDot()
    {
        return current;
    }

    float fill()
    {
        advanceFill();
        return fill;
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        advanceFill();
        if (filling)
        {
            postInvalidateOnAnimation();
        }
        if (weights.length == 0)
        {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float gap = 6 * density;
        float total = (weights.length - 1) * (DOT_DP * density + gap) + PILL_DP * density;
        float left = (getWidth() - total) / 2;
        float height = DOT_DP * density;
        float top = (getHeight() - height) / 2;
        float radius = height / 2;
        for (int i = 0; i < weights.length; i++)
        {
            float weight = weights[i];
            float width = (DOT_DP + (PILL_DP - DOT_DP) * weight) * density;
            // Soft white for the rest and for the current pill's empty part; white as it fills (no blue, RULES §6).
            paint.setColor(i == current ? TRACK : ColorUtils.blendARGB(0x66FFFFFF, 0xFFFFFFFF, weight));
            canvas.drawRoundRect(left, top, left + width, top + height, radius, radius, paint);
            if (i == current && fill > 0f)
            {
                paint.setColor(0xFFFFFFFF);
                float filled = Math.max(height, width * fill);
                canvas.drawRoundRect(left, top, left + filled, top + height, radius, radius, paint);
            }
            left += width + gap;
        }
    }

    /**
     * P97 (owner's video, 6 Dec): the hero is redrawn on every change, which takes this view out and puts it back.
     * Pausing the fill here left every new pill empty; the fill now follows the Home clock alone (it pauses on focus,
     * a press, or the clock's own pause), so being re-attached changes nothing.
     */
    @Override
    protected void onDetachedFromWindow()
    {
        if (morph != null)
        {
            morph.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        if (filling)
        {
            postInvalidateOnAnimation();
        }
    }
}
