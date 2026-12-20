package com.archos.mediacenter.video.leanback;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * P102 (HOME.md): going into Details from the Home hero, the card stays exactly where it is, picture and all. Home
 * hands over the backdrop it has already decoded; Details shows it in its first frame and loads the sharp copy over
 * it. One hand-off at a time, taken once, and only for a few seconds.
 */
public final class HeroHandOff {
    static final long KEEP_MS = 5000;

    private static String mediaKey = "";
    private static Bitmap picture;
    private static long givenAt;
    private static String logoKey = "";
    private static Bitmap logo;
    private static long logoAt;

    private HeroHandOff() {
    }

    /** Home: the hero's backdrop for this title, if it is showing. */
    public static synchronized void give(String key, Drawable showing) {
        mediaKey = "";
        picture = null;
        Bitmap bitmap = bitmapOf(showing);
        if (bitmap == null || bitmap.isRecycled())
            return;
        mediaKey = key == null ? "" : key;
        picture = bitmap;
        givenAt = SystemClock.elapsedRealtime();
    }

    /**
     * R220 / R242 (owner, 18 Dec): Home's title logo for this title, as it shows it, so Details' first frame has the
     * same logo and nothing swaps. Null clears it.
     */
    public static synchronized void giveLogo(String key, Bitmap showing) {
        logoKey = showing == null || key == null ? "" : key;
        logo = showing;
        logoAt = SystemClock.elapsedRealtime();
    }

    /** Details: the logo Home handed over for this title, or null. Taken once. */
    public static synchronized Bitmap takeLogo(String key) {
        Bitmap bitmap = logo;
        boolean fresh = SystemClock.elapsedRealtime() - logoAt <= KEEP_MS;
        boolean same = key != null && !key.isEmpty() && key.equals(logoKey);
        logoKey = "";
        logo = null;
        if (bitmap == null || !fresh || !same || bitmap.isRecycled())
            return null;
        return bitmap;
    }

    /** Details: the picture Home handed over for this title, or null. Taken once. */
    public static synchronized Drawable take(String key, Resources resources) {
        Bitmap bitmap = picture;
        boolean fresh = SystemClock.elapsedRealtime() - givenAt <= KEEP_MS;
        boolean same = key != null && !key.isEmpty() && key.equals(mediaKey);
        mediaKey = "";
        picture = null;
        if (bitmap == null || !fresh || !same || bitmap.isRecycled())
            return null;
        return new BitmapDrawable(resources, bitmap);
    }

    /**
     * R54: the hero's picture is often not a plain bitmap (a cross-fade between slides is a layered drawable, which
     * the hand-off used to refuse): the top picture of a layered drawable, else the drawable drawn into a bitmap.
     */
    static Bitmap bitmapOf(Drawable showing) {
        if (showing == null)
            return null;
        if (showing instanceof BitmapDrawable)
            return ((BitmapDrawable) showing).getBitmap();
        if (showing instanceof android.graphics.drawable.LayerDrawable) {
            android.graphics.drawable.LayerDrawable layers = (android.graphics.drawable.LayerDrawable) showing;
            for (int i = layers.getNumberOfLayers() - 1; i >= 0; i--) {
                Bitmap top = bitmapOf(layers.getDrawable(i));
                if (top != null)
                    return top;
            }
            return null;
        }
        int width = showing.getIntrinsicWidth() > 0 ? showing.getIntrinsicWidth() : showing.getBounds().width();
        int height = showing.getIntrinsicHeight() > 0 ? showing.getIntrinsicHeight() : showing.getBounds().height();
        if (width <= 0 || height <= 0)
            return null;
        Bitmap drawn = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(drawn);
        android.graphics.Rect bounds = new android.graphics.Rect(showing.getBounds());
        showing.setBounds(0, 0, width, height);
        showing.draw(canvas);
        showing.setBounds(bounds);
        return drawn;
    }
}
