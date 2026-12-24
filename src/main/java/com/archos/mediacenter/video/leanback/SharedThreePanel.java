package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Text and row styling the older rows share. */
public final class SharedThreePanel {
    private SharedThreePanel() {}

    public static TextView text(Context context, String value, int size) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(Color.WHITE);
        text.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        text.setLineSpacing(dp(context, 3), 1);
        return text;
    }

    /** Permanent inset control surface; row actions retain their separate focus-only outline. */
    public static void rowSeparator(View row) {
        Drawable line = new Drawable() {
            private final Paint paint = new Paint();
            @Override
            public void draw(Canvas canvas) {
                paint.setColor(0x337f8996);
                paint.setStrokeWidth(dp(row.getContext(), 1));
                canvas.drawLine(dp(row.getContext(), 8), getBounds().bottom - 1,
                                getBounds().right - dp(row.getContext(), 8), getBounds().bottom - 1, paint);
            }
            @Override
            public void setAlpha(int alpha) {
            }
            @Override
            public void setColorFilter(ColorFilter filter) {
            }
            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
        Drawable existing = row.getForeground();
        row.setForeground(existing == null ? line
                                           : new LayerDrawable(
                                                 new Drawable[] {existing, line}));
    }

    /** Row focus from the shared style: white outline, no fill change. */
    public static StateListDrawable accentFocus(Context context) {
        return SupernovaStyle.rowFocus(context);
    }

    public static int dp(Context context, int value) {
        return PreviewDialog.dp(context, value);
    }
}
