package com.archos.mediacenter.video.player;

import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Shader;
import android.view.View;

/**
 * #403 (R474): the clock's own corner of the title block's shade (P93, P110). White on a bright sky it had a contrast
 * of 2.6 to 1. As dark as the title's corner for the whole length of the clock, then gone, softly, to the left and
 * below.
 */
final class ClockShade
{
    /** How far past the clock the shade takes to go, in dp. */
    private static final int ACROSS_DP = 170;
    private static final int DOWN_DP = 44;
    /** The room left around the clock before the shade starts to go. */
    private static final int ROUND_DP = 8;

    private final Paint paint = new Paint();

    void draw(Canvas canvas, int width, View clock)
    {
        if (clock == null || clock.getVisibility() != View.VISIBLE || clock.getWidth() == 0 || clock.getAlpha() <= 0f)
        {
            return;
        }
        float density = clock.getResources().getDisplayMetrics().density;
        float whole = clock.getLeft() - ROUND_DP * density;
        float left = whole - ACROSS_DP * density;
        float full = clock.getBottom() + ROUND_DP * density;
        float bottom = full + DOWN_DP * density;
        int dark = TitleShade.CORNER_ALPHA << 24;
        int half = TitleShade.CORNER_ALPHA * 2 / 5 << 24;
        Shader across = new LinearGradient(left, 0, whole, 0, new int[] {0, half, dark}, new float[] {0f, 0.5f, 1f},
                                           Shader.TileMode.CLAMP);
        Shader down = new LinearGradient(0, full, 0, bottom, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
        paint.setShader(new ComposeShader(across, down, PorterDuff.Mode.DST_IN));
        paint.setAlpha(Math.round(255 * Math.min(1f, clock.getAlpha())));
        canvas.drawRect(Math.max(0f, left), 0, width, bottom, paint);
    }
}
