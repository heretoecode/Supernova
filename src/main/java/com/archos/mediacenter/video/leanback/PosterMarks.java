package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings › Library › Marks on posters (#367, F22; `finer-settings-v1/tv/05` and `06`): on a library page's posters,
 * a white corner on a title nobody has started, the tick on a finished one, and on a show under way how many episodes
 * are left. A film part-way through keeps its clock-like badge, and so does a show when Episodes left is off.
 */
public final class PosterMarks
{
    public static final String UNWATCHED = "supernova_mark_unwatched";
    public static final String WATCHED = "supernova_mark_watched";
    public static final String LEFT = "supernova_mark_episodes_left";
    public static final String[] KEYS = {UNWATCHED, WATCHED, LEFT};
    public static final String[] NAMES = {"Unwatched corner", "Watched tick", "Episodes left"};
    /** The Settings row that opens the three. */
    public static final String ROW = "supernova_marks_on_posters";

    static final int CORNER_PX_1080 = 54;
    static final int PILL_PX_1080 = 40;

    private PosterMarks()
    {
    }

    public static boolean on(SharedPreferences prefs, String key)
    {
        return prefs.getBoolean(key, true);
    }

    /** "Unwatched corner · Watched tick"; "None" when all are off. */
    public static String chosen(SharedPreferences prefs)
    {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < KEYS.length; i++)
        {
            if (on(prefs, KEYS[i]))
            {
                names.add(NAMES[i]);
            }
        }
        return names.isEmpty() ? "None" : String.join(" · ", names);
    }

    static void bind(FrameLayout poster, Entry title, int progress)
    {
        Context context = poster.getContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        boolean show = title.media instanceof Tvshow;
        boolean watched = LibraryPageModel.watched(title);
        boolean started = progress > 0 || LibraryPageModel.started(title);
        int left = show && !watched ? LibraryPageModel.episodesLeft(title) : 0;
        if (watched)
        {
            ProgressBadge.apply(poster, 0, on(prefs, WATCHED), ProgressBadge.SIZE_PX_1080);
        }
        else if (!started)
        {
            if (on(prefs, UNWATCHED))
            {
                ProgressBadge.mark(poster, new Corner(), CORNER_PX_1080, CORNER_PX_1080, 0, "Not started");
            }
            else
            {
                ProgressBadge.apply(poster, 0, false, ProgressBadge.SIZE_PX_1080);
            }
        }
        else if (left > 0 && on(prefs, LEFT))
        {
            String count = String.valueOf(left);
            int width = Math.max(ProgressBadge.SIZE_PX_1080, 20 + 14 * count.length());
            ProgressBadge.mark(poster, new Count(count), width, PILL_PX_1080, 10,
                               left == 1 ? "1 episode left" : count + " episodes left");
        }
        else
        {
            ProgressBadge.apply(poster, progress / 100f, false, ProgressBadge.SIZE_PX_1080);
        }
    }

    /** The poster's own corner, filled white; the card's rounding cuts it to shape. */
    static final class Corner extends Mark
    {
        @Override
        public void draw(Canvas canvas)
        {
            Rect b = getBounds();
            Path corner = new Path();
            corner.moveTo(b.left, b.top);
            corner.lineTo(b.right, b.top);
            corner.lineTo(b.right, b.bottom);
            corner.close();
            canvas.drawPath(corner, paint);
        }
    }

    /** "12", bold and black in a white pill. */
    static final class Count extends Mark
    {
        final String count;

        Count(String count)
        {
            this.count = count;
        }

        @Override
        public void draw(Canvas canvas)
        {
            RectF b = new RectF(getBounds());
            paint.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(b, b.height() / 2, b.height() / 2, paint);
            paint.setColor(0xFF000000);
            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(b.height() * .55f);
            canvas.drawText(count, b.centerX(), b.centerY() - (paint.ascent() + paint.descent()) / 2, paint);
        }
    }

    private abstract static class Mark extends Drawable
    {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mark()
        {
            paint.setColor(0xFFFFFFFF);
        }

        @Override
        public void setAlpha(int alpha)
        {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter)
        {
            paint.setColorFilter(filter);
        }

        @SuppressWarnings("deprecation") // every Drawable must still have it
        @Override
        public int getOpacity()
        {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
