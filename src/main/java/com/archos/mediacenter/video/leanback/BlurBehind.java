package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * R123 (owner, 114258 / 115147; DETAILS.md): a pop-up over a page blurs the page behind it, not only dims it. The
 * Shield runs Android 11, where windows can't blur what is behind them, so the page is drawn small, softened and
 * dimmed, and laid over itself while the pop-up is open; it goes when the pop-up closes.
 */
public final class BlurBehind
{
    /** The page is drawn at 1/16 of its size, which softens it like a wide blur when drawn back up. */
    static final int SHRINK = 16;
    /** How dark the softened page is (the pop-up stays the brightest thing on screen). */
    static final int DIM = 0x8C000000;
    static final String TAG = "blur.behind";

    private BlurBehind()
    {
    }

    /** Lays the softened page under {@code dialog} and takes it away when the dialog closes. */
    public static void under(Dialog dialog)
    {
        Activity activity = activity(dialog.getContext());
        if (activity == null || activity.getWindow() == null)
        {
            return;
        }
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        Bitmap soft = soften(decor);
        if (soft == null)
        {
            return;
        }
        ImageView veil = new ImageView(activity);
        veil.setTag(TAG);
        veil.setScaleType(ImageView.ScaleType.FIT_XY);
        veil.setImageBitmap(soft);
        veil.setColorFilter(DIM, android.graphics.PorterDuff.Mode.SRC_ATOP);
        veil.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        decor.addView(veil, new FrameLayout.LayoutParams(-1, -1));
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setDimAmount(0f);
        }
        // Leaves with the dialog's window, so a caller's own dismiss listener never keeps the veil on the page.
        if (window == null)
        {
            dialog.setOnDismissListener(gone -> decor.removeView(veil));
            return;
        }
        window.getDecorView().addOnAttachStateChangeListener(new View.OnAttachStateChangeListener()
        {
            @Override
            public void onViewAttachedToWindow(View view)
            {
            }

            @Override
            public void onViewDetachedFromWindow(View view)
            {
                view.removeOnAttachStateChangeListener(this);
                decor.removeView(veil);
            }
        });
    }

    /** The page drawn small and drawn down once more, so it reads as blurred when stretched back. */
    static Bitmap soften(View page)
    {
        int width = page.getWidth();
        int height = page.getHeight();
        if (width <= 0 || height <= 0)
        {
            return null;
        }
        int smallWidth = Math.max(1, width / SHRINK);
        int smallHeight = Math.max(1, height / SHRINK);
        Bitmap small = Bitmap.createBitmap(smallWidth * 2, smallHeight * 2, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(small);
        canvas.drawColor(Color.BLACK);
        canvas.scale(small.getWidth() / (float) width, small.getHeight() / (float) height);
        page.draw(canvas);
        Bitmap smaller = Bitmap.createScaledBitmap(small, smallWidth, smallHeight, true);
        small.recycle();
        return smaller;
    }

    private static Activity activity(Context context)
    {
        while (context instanceof ContextWrapper)
        {
            if (context instanceof Activity)
            {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    /** Whether a softened page is laid over {@code activity} now (for tests). */
    static boolean showing(Activity activity)
    {
        return activity.getWindow().getDecorView().findViewWithTag(TAG) != null;
    }
}
