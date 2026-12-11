package com.archos.mediacenter.video.player;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * The player's round glass button (P117, RULES §19, player-buttons/tv/01 option 3): white at 16% with a thin white
 * line at 25% on its edge; focused, solid white, lifted for a soft shadow. Only pause / play and Settings use it.
 */
public final class GlassCircle extends Drawable {
    /** 60 px at 1080p. */
    public static final float SIZE_DP = 30f;
    public static final int REST_FILL = Color.argb(41, 255, 255, 255);
    public static final int REST_EDGE = Color.argb(64, 255, 255, 255);
    public static final int FOCUSED_FILL = Color.WHITE;
    /** The soft shadow under the focused button: the view's elevation over the round outline. */
    public static final float FOCUSED_LIFT_DP = 4f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float line;
    private boolean focused;

    public GlassCircle(float density) {
        line = Math.max(1f, density / 2f);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(line);
        fill.setStyle(Paint.Style.FILL);
    }

    public boolean focused() {
        return focused;
    }

    public int fillColour() {
        return focused ? FOCUSED_FILL : REST_FILL;
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean now = false;
        for (int s : state) {
            if (s == android.R.attr.state_focused || s == android.R.attr.state_pressed)
                now = true;
        }
        if (now == focused)
            return false;
        focused = now;
        invalidateSelf();
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float cx = b.exactCenterX();
        float cy = b.exactCenterY();
        float r = Math.min(b.width(), b.height()) / 2f;
        fill.setColor(fillColour());
        canvas.drawCircle(cx, cy, r, fill);
        if (!focused) {
            edge.setColor(REST_EDGE);
            canvas.drawCircle(cx, cy, r - line / 2f, edge);
        }
    }

    @Override
    public void getOutline(Outline outline) {
        outline.setOval(getBounds());
    }

    /** Puts the glass circle behind a button group and lifts it while focused (the soft shadow). */
    public static void apply(android.view.View group) {
        float density = group.getResources().getDisplayMetrics().density;
        group.setBackground(new GlassCircle(density));
        group.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        group.setClipToOutline(false);
        if (group.getTag(com.archos.mediacenter.video.R.id.pause) != null)
            return;
        group.setTag(com.archos.mediacenter.video.R.id.pause, Boolean.TRUE);
        group.getViewTreeObserver().addOnGlobalFocusChangeListener((was, now) -> {
            boolean inside = now != null && (now == group || now.getParent() == group);
            group.setTranslationZ(inside ? FOCUSED_LIFT_DP * density : 0f);
        });
    }

    @Override
    public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        fill.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
