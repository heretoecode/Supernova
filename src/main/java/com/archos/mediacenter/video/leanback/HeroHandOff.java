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

    private static long mediaId = -1;
    private static Bitmap picture;
    private static long givenAt;

    private HeroHandOff() {
    }

    /** Home: the hero's backdrop for this title, if it is showing. */
    public static synchronized void give(long id, Drawable showing) {
        mediaId = -1;
        picture = null;
        if (!(showing instanceof BitmapDrawable))
            return;
        Bitmap bitmap = ((BitmapDrawable) showing).getBitmap();
        if (bitmap == null || bitmap.isRecycled())
            return;
        mediaId = id;
        picture = bitmap;
        givenAt = SystemClock.elapsedRealtime();
    }

    /** Details: the picture Home handed over for this title, or null. Taken once. */
    public static synchronized Drawable take(long id, Resources resources) {
        Bitmap bitmap = picture;
        boolean fresh = SystemClock.elapsedRealtime() - givenAt <= KEEP_MS;
        boolean same = id == mediaId;
        mediaId = -1;
        picture = null;
        if (bitmap == null || !fresh || !same || bitmap.isRecycled())
            return null;
        return new BitmapDrawable(resources, bitmap);
    }
}
