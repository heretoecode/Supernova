package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Bitmap;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.squareup.picasso.RequestCreator;
import com.squareup.picasso.Transformation;

/**
 * Settings › Library › Hide spoilers (owner, approved 27 Nov 2026; `settings-v3/tv/07`; built in 0.160.2, off by
 * default): an episode you haven't started has its own picture blurred and its description hidden, everywhere the
 * app shows them. A show's artwork, a film and an episode you have started stay as they are.
 */
public final class HideSpoilers
{
    public static final String KEY = "supernova_hide_spoilers";
    /** In the description's place, so it doesn't look as if there were none. */
    public static final String HIDDEN = "Description hidden until you watch this episode.";
    /** The size the picture is blurred at; it is then drawn as large as it was. */
    private static final int SMALL_WIDTH = 64;
    private static final int SMALL_HEIGHT = 36;
    private static final int REACH = 3;

    private static final Transformation BLUR = new Transformation() {
        @Override
        public Bitmap transform(Bitmap picture)
        {
            Bitmap blurred = blurred(picture);
            picture.recycle();
            return blurred;
        }

        @Override
        public String key()
        {
            return "hide-spoilers";
        }
    };

    private HideSpoilers()
    {
    }

    public static boolean on(Context context)
    {
        return context != null && PreferenceManager.getDefaultSharedPreferences(context).getBoolean(KEY, false);
    }

    /** True for an episode whose picture and description are hidden now. */
    public static boolean hides(Context context, Object media)
    {
        return media instanceof Episode && !started((Episode) media) && on(context);
    }

    /** Pure: watched, or part-way through. */
    static boolean started(Episode episode)
    {
        return episode.isWatched() || PreviewSeriesJourney.completed(episode) || episode.getResumeMs() > 0;
    }

    /** The same request, its picture blurred when {@code hidden}. */
    public static RequestCreator guard(RequestCreator request, boolean hidden)
    {
        return hidden ? request.transform(BLUR) : request;
    }

    /** The description to show for {@code media}. */
    public static String description(Context context, Base media, String text)
    {
        boolean told = text != null && !text.trim().isEmpty();
        return told && hides(context, media) ? HIDDEN : text;
    }

    /** Colours and rough shapes only: no face, place or word can be made out. */
    static Bitmap blurred(Bitmap picture)
    {
        Bitmap small = Bitmap.createScaledBitmap(picture, SMALL_WIDTH, SMALL_HEIGHT, true);
        int[] pixels = new int[SMALL_WIDTH * SMALL_HEIGHT];
        small.getPixels(pixels, 0, SMALL_WIDTH, 0, 0, SMALL_WIDTH, SMALL_HEIGHT);
        for (int pass = 0; pass < 2; pass++)
        {
            pixels = spread(pixels, 1, 0);
            pixels = spread(pixels, 0, 1);
        }
        Bitmap soft = Bitmap.createBitmap(pixels, SMALL_WIDTH, SMALL_HEIGHT, Bitmap.Config.ARGB_8888);
        return Bitmap.createScaledBitmap(soft, Math.max(1, picture.getWidth()), Math.max(1, picture.getHeight()), true);
    }

    /** Each pixel becomes the average of its neighbours along one direction. */
    private static int[] spread(int[] from, int stepX, int stepY)
    {
        int[] to = new int[from.length];
        for (int y = 0; y < SMALL_HEIGHT; y++)
        {
            for (int x = 0; x < SMALL_WIDTH; x++)
            {
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int away = -REACH; away <= REACH; away++)
                {
                    int nearX = Math.max(0, Math.min(SMALL_WIDTH - 1, x + away * stepX));
                    int nearY = Math.max(0, Math.min(SMALL_HEIGHT - 1, y + away * stepY));
                    int pixel = from[nearY * SMALL_WIDTH + nearX];
                    red += pixel >> 16 & 0xFF;
                    green += pixel >> 8 & 0xFF;
                    blue += pixel & 0xFF;
                }
                int count = 2 * REACH + 1;
                to[y * SMALL_WIDTH + x] = 0xFF000000 | red / count << 16 | green / count << 8 | blue / count;
            }
        }
        return to;
    }
}
