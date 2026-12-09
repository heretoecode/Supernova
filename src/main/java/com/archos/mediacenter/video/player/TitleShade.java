package com.archos.mediacenter.video.player;

import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Shader;

/**
 * P93 (owner, 4 Dec; PLAYER.md › Title block readability): the heroes' readability rule turned to the player's
 * top-left corner. A dark shade, about 60 % black at the corner (P110), gone by about 55 % of the width and a little
 * below the details line (on Preparing playback, past "Preparing playback…"); drawn behind the title block on the
 * controls and on Preparing playback alike.
 */
final class TitleShade
{
    /** About 60 % black at the corner (P110, owner, approved 6 Dec; was 45 %). */
    static final int CORNER_ALPHA = 0x99;
    /** P110: the shade holds its strength further down before it fades (it used to fade from 45 % of its height). */
    static final float FADE_FROM = 0.7f;
    /** Gone by about 55 % of the width. */
    static final float WIDTH = 0.55f;

    private final Paint paint = new Paint();

    /** Draws the shade from the top-left corner down to {@code bottom} (where it has faded out), at {@code alpha}. */
    void draw(Canvas canvas, int width, int bottom, float alpha)
    {
        if (width <= 0 || bottom <= 0 || alpha <= 0f)
            return;
        float right = width * WIDTH;
        Shader across = new LinearGradient(0, 0, right, 0, CORNER_ALPHA << 24, 0, Shader.TileMode.CLAMP);
        Shader down =
            new LinearGradient(0, bottom * FADE_FROM, 0, bottom, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
        paint.setShader(new ComposeShader(across, down, PorterDuff.Mode.DST_IN));
        paint.setAlpha(Math.round(255 * Math.min(1f, alpha)));
        canvas.drawRect(0, 0, right, bottom, paint);
    }
}
