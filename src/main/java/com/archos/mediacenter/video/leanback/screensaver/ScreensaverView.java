package com.archos.mediacenter.video.leanback.screensaver;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.core.widget.TextViewCompat;

import com.archos.mediacenter.video.leanback.HeroText;
import com.archos.mediacenter.video.leanback.OfficialTitleArtwork;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Order;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Title;
import com.squareup.picasso.Callback;
import com.squareup.picasso.MemoryPolicy;
import com.squareup.picasso.Picasso;

/**
 * The Supernova screensaver (`screensaver-v2/tv/02`): one library backdrop at a time over the whole TV, drifting
 * slowly and fading into the next; the title's logo (or name) and facts small at the bottom left, the clock at the
 * bottom right. The next picture is made ready behind the one on screen, so a fade never shows a half-drawn one.
 */
final class ScreensaverView extends FrameLayout
{
    static final long FADE_MS = 1500;
    /** How far a picture grows while it is on screen. */
    static final float DRIFT = .06f;
    /** How far a picture moves sideways, as a part of its width: always less than the growth hides. */
    static final float SIDEWAYS = .02f;
    /** Pictures that can't be read in a row before it waits for the next turn. */
    static final int TRIES = 5;

    /** Puts a picture in a view and says whether it could. */
    interface Pictures
    {
        void show(ImageView view, Title title, int width, int height, Callback done);
    }

    /** Kept out of the shared memory: a night of pictures would push out all of Home's. */
    static Pictures pictures = (view, title, width, height, done) -> Picasso.get()
        .load(title.picture)
        .resize(width, height)
        .centerCrop()
        .memoryPolicy(MemoryPolicy.NO_CACHE, MemoryPolicy.NO_STORE)
        .noFade()
        .into(view, done);

    /** One picture with its words. */
    private static final class Layer
    {
        final ImageView picture;
        final FrameLayout words;
        final TextView title;
        final TextView facts;
        ObjectAnimator drift;

        Layer(Context context)
        {
            picture = new ImageView(context);
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setAlpha(0f);
            words = new FrameLayout(context);
            words.setAlpha(0f);
            title = new TextView(context);
            HeroText.styleTitle(title);
            // Small, as approved; a long name goes on to a second line and then gets smaller.
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 16, 26, 1, TypedValue.COMPLEX_UNIT_SP);
            title.setTextColor(Color.WHITE);
            title.setTag("semantic:screensaver.title");
            facts = new TextView(context);
            facts.setIncludeFontPadding(false);
            facts.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            facts.setTag("semantic:screensaver.facts");
        }
    }

    private final Layer[] layers;
    private final FrameLayout behindTheWords;
    private final TextClock clock;
    private final boolean showWords;
    private final long everyMs;
    private final Runnable turn = this::turn;
    private final Runnable prepare = this::prepare;

    private Order order;
    private int showing = -1;
    private Title waiting;
    private boolean ready;
    private boolean due;
    private boolean running;
    private int missedInARow;
    int shown;
    int missed;

    ScreensaverView(Context context, boolean showWords, long everyMs)
    {
        super(context);
        this.showWords = showWords;
        this.everyMs = everyMs;
        setBackgroundColor(Color.BLACK);
        setClipChildren(true);
        layers = new Layer[] {new Layer(context), new Layer(context)};
        behindTheWords = new FrameLayout(context);
        for (Layer layer : layers)
        {
            behindTheWords.addView(layer.picture, new LayoutParams(-1, -1));
        }
        addView(behindTheWords, new LayoutParams(-1, -1));
        View shade = new View(context);
        shade.setTag("semantic:screensaver.shade");
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                                                 new int[] {0xE6000000, 0x99000000, 0x00000000}));
        shade.setVisibility(showWords ? VISIBLE : GONE);
        addView(shade, new LayoutParams(-1, half(376), Gravity.BOTTOM));
        for (Layer layer : layers)
        {
            addWords(layer);
        }
        clock = TopNavigation.newClock(context);
        clock.setTextSize(28 * TvLayout.scale(context));
        clock.setPadding(0, 0, 0, 0);
        clock.setVisibility(showWords ? VISIBLE : GONE);
        LayoutParams place = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        place.setMargins(0, 0, half(64), half(68));
        addView(clock, place);
    }

    private void addWords(Layer layer)
    {
        layer.facts.setTextSize(13 * TvLayout.scale(getContext()));
        LayoutParams title = new LayoutParams(half(620), half(130), Gravity.BOTTOM | Gravity.START);
        title.setMargins(half(66), 0, 0, half(112));
        layer.words.addView(layer.title, title);
        LayoutParams facts = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
        facts.setMargins(half(66), 0, 0, half(64));
        layer.words.addView(layer.facts, facts);
        layer.words.setVisibility(showWords ? VISIBLE : GONE);
        addView(layer.words, new LayoutParams(-1, -1));
    }

    /** A length measured on the approved picture (1920 × 1080). */
    private int half(int pixels)
    {
        return TvLayout.dimension(getContext(), pixels / 2f);
    }

    void start(Order titles)
    {
        order = titles;
        running = true;
        due = true;
        // The first turn comes even when none of the first pictures can be read (a drive still waking up).
        removeCallbacks(turn);
        postDelayed(turn, everyMs);
        prepare();
    }

    void stop()
    {
        running = false;
        removeCallbacks(turn);
        removeCallbacks(prepare);
        for (Layer layer : layers)
        {
            if (layer.drift != null)
            {
                layer.drift.cancel();
            }
            layer.picture.animate().cancel();
            layer.words.animate().cancel();
            Picasso.get().cancelRequest(layer.picture);
            layer.picture.setImageDrawable(null);
        }
        clock.animate().cancel();
    }

    /** What is on screen now, for tests and the report; null before the first picture. */
    Title current()
    {
        return showing < 0 ? null : (Title) layers[showing].picture.getTag();
    }

    private Layer behind()
    {
        return layers[showing == 0 ? 1 : 0];
    }

    /** Gets the next picture and its words ready behind the one on screen. */
    private void prepare()
    {
        Title next = order == null ? null : order.next();
        if (!running || next == null)
        {
            return;
        }
        Layer layer = behind();
        waiting = next;
        ready = false;
        layer.picture.setTag(next);
        if (showWords)
        {
            layer.title.setText(next.name);
            layer.facts.setText(next.facts);
            if (next.media != null)
            {
                OfficialTitleArtwork.bind(layer.title, next.media, false);
            }
        }
        // Once more after a fade cut short: the picture behind is never seen while it changes.
        layer.picture.animate().cancel();
        layer.picture.setAlpha(0f);
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        pictures.show(layer.picture, next, width, height, new Callback()
        {
            @Override
            public void onSuccess()
            {
                arrived(next);
            }

            @Override
            public void onError(Exception reason)
            {
                missing(next);
            }
        });
    }

    private void arrived(Title title)
    {
        if (!running || title != waiting)
        {
            return;
        }
        missedInARow = 0;
        ready = true;
        if (due)
        {
            change();
        }
    }

    /** A picture that isn't there (a drive taken out, no internet): on to the next one. */
    private void missing(Title title)
    {
        if (!running || title != waiting)
        {
            return;
        }
        missed++;
        missedInARow++;
        waiting = null;
        if (missedInARow < TRIES)
        {
            post(prepare);
        }
    }

    private void turn()
    {
        due = true;
        if (ready)
        {
            change();
            return;
        }
        if (waiting == null)
        {
            missedInARow = 0;
            prepare();
        }
        if (!ready)
        {
            // Nothing new to show yet: looked at again after the usual time.
            postDelayed(turn, everyMs);
        }
    }

    /** The picture behind comes forward over the one on screen, which goes once it can't be seen. */
    private void change()
    {
        Layer next = behind();
        Layer old = showing < 0 ? null : layers[showing];
        showing = showing == 0 ? 1 : 0;
        shown++;
        due = false;
        ready = false;
        waiting = null;
        behindTheWords.bringChildToFront(next.picture);
        drift(next);
        next.picture.animate().alpha(1f).setDuration(FADE_MS);
        next.words.animate().alpha(1f).setDuration(FADE_MS);
        if (old != null)
        {
            old.words.animate().alpha(0f).setDuration(FADE_MS);
        }
        aside();
        removeCallbacks(turn);
        postDelayed(turn, everyMs);
        // The next one waits until the old picture is covered: it goes into the same view.
        postDelayed(prepare, FADE_MS + 100);
    }

    /** Slow growth and a slow move, left and right in turn; still with "Remove animations". */
    private void drift(Layer layer)
    {
        if (layer.drift != null)
        {
            layer.drift.cancel();
        }
        boolean moves = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
        if (!moves)
        {
            return;
        }
        float aside = getResources().getDisplayMetrics().widthPixels * SIDEWAYS * (shown % 2 == 0 ? 1 : -1);
        layer.drift = ObjectAnimator.ofPropertyValuesHolder(
            layer.picture, PropertyValuesHolder.ofFloat(View.TRANSLATION_X, -aside, aside),
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1 + DRIFT, 1 + DRIFT * 2),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1 + DRIFT, 1 + DRIFT * 2));
        layer.drift.setInterpolator(new LinearInterpolator());
        layer.drift.setDuration(everyMs + FADE_MS);
        layer.drift.start();
    }

    /** The words and the clock move a few pixels with each picture, so nothing is burnt into an OLED TV. */
    private void aside()
    {
        int step = half(8);
        int across = (shown % 3 - 1) * step;
        int down = (shown / 3 % 3 - 1) * step;
        clock.animate().translationX(across).translationY(down).setDuration(FADE_MS);
        FrameLayout words = layers[showing].words;
        words.setTranslationX(across);
        words.setTranslationY(down);
    }
}
