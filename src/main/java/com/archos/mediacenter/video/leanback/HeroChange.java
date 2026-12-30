package com.archos.mediacenter.video.leanback;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;

/**
 * Home's hero changing (page sheet HOME.md; P128): the outgoing card is kept as pictures and slides out beside the new
 * one, like a row. One pair of pictures is reused for every change (R39).
 */
final class HeroChange
{
    private final Bitmap[] pictures = new Bitmap[2];
    private final HeroRebind rebind = new HeroRebind();
    /** The hero was bound again while it slid: it is bound once more when the slide is over. */
    private final Runnable late;
    private ValueAnimator move;
    /** R241: the hero holder sliding now. */
    private View sliding;

    /** #299: the key is held, and when the hero last changed under it. */
    private boolean held;
    private long changedAt;

    HeroChange(Runnable late)
    {
        this.late = late;
    }

    /** #299: true for a repeat of a held key that comes before the hero on its way in has arrived. */
    boolean waits(int repeat, long now)
    {
        if (repeat > 0 && now - changedAt < HeroSlide.HELD_MS)
        {
            return true;
        }
        held = repeat > 0;
        changedAt = now;
        return false;
    }

    /** R241: true when this binding should wait for the slide's end. */
    boolean hold(View hero, boolean changing)
    {
        return rebind.hold(hero == sliding && move != null, changing);
    }

    /**
     * The hero as it looks now: its picture without the words, or its words alone; never the carousel dots (they move
     * on their own at the midpoint). Null when it has no size yet.
     */
    BitmapDrawable picture(View hero, View dots, boolean words)
    {
        if (hero.getWidth() <= 0 || hero.getHeight() <= 0 || ((ViewGroup) hero).getChildCount() == 0)
        {
            return null;
        }
        View copy = hero.findViewWithTag("featured.copy");
        if (words && copy == null)
        {
            return null;
        }
        // R39 (owner, 10 Dec): two new full-size bitmaps per change (about 11 MB) piled up in native memory while
        // Home was left alone. The hero now keeps one pair and draws each change into it.
        Bitmap picture = kept(words ? 1 : 0, hero.getWidth(), hero.getHeight());
        picture.eraseColor(Color.TRANSPARENT);
        Canvas canvas = new Canvas(picture);
        if (words)
        {
            Rect at = new Rect(0, 0, copy.getWidth(), copy.getHeight());
            ((ViewGroup) hero).offsetDescendantRectToMyCoords(copy, at);
            canvas.translate(at.left, at.top);
            copy.draw(canvas);
        }
        else
        {
            boolean theirs = dots != null && dots.getParent() == hero;
            int copyWas = hide(copy);
            int dotsWas = hide(theirs ? dots : null);
            hero.draw(canvas);
            if (copy != null)
            {
                copy.setVisibility(copyWas);
            }
            if (theirs)
            {
                dots.setVisibility(dotsWas);
            }
        }
        BitmapDrawable drawable = new BitmapDrawable(hero.getResources(), picture);
        drawable.setBounds(0, 0, hero.getWidth(), hero.getHeight());
        return drawable;
    }

    private static int hide(View view)
    {
        if (view == null)
        {
            return View.VISIBLE;
        }
        int was = view.getVisibility();
        view.setVisibility(View.INVISIBLE);
        return was;
    }

    /** R39: the hero's one reusable bitmap (0 picture, 1 words), made again only when the size changes. */
    private Bitmap kept(int slot, int width, int height)
    {
        Bitmap kept = pictures[slot];
        if (kept != null && !kept.isRecycled() && kept.getWidth() == width && kept.getHeight() == height)
        {
            return kept;
        }
        if (kept != null && !kept.isRecycled())
        {
            kept.recycle();
        }
        pictures[slot] = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        return pictures[slot];
    }

    /** R39: how many bitmaps the hero holds; never more than two, however often it changes. */
    int held()
    {
        int count = 0;
        for (Bitmap kept : pictures)
        {
            count += kept != null && !kept.isRecycled() ? 1 : 0;
        }
        return count;
    }

    /** R39: a slide still running is finished, so its overlay is gone before the pictures are drawn again. */
    void finish()
    {
        rebind.release();
        if (move != null && move.isRunning())
        {
            move.end();
        }
        move = null;
    }

    /** The page is going: nothing is kept. */
    void forget()
    {
        finish();
        for (int slot = 0; slot < pictures.length; slot++)
        {
            if (pictures[slot] != null)
            {
                pictures[slot].recycle();
            }
            pictures[slot] = null;
        }
    }

    /**
     * P128: the outgoing card's picture (and words) drawn in the overlay, moving one card's step ahead of the new
     * card, which carries its own words and More.
     */
    void slide(LinearLayout hero, PreviewFeaturedCard incoming, BitmapDrawable outgoing, BitmapDrawable outgoingWords,
               int direction, Runnable moveDot)
    {
        int width = outgoing.getBounds().width();
        int height = outgoing.getBounds().height();
        int step = TvLayout.heroWidth(hero.getContext()) + Math.round(HeroSlide.GAP_1080P * width / 1920f);
        hero.getOverlay().add(outgoing);
        sliding = hero;
        if (outgoingWords != null)
        {
            hero.getOverlay().add(outgoingWords);
        }
        incoming.setTranslationX(HeroSlide.incoming(0f, step, direction));
        moveDot.run();
        ValueAnimator slide = ValueAnimator.ofFloat(0f, 1f);
        boolean running = held;
        held = false;
        slide.setDuration(running ? HeroSlide.HELD_MS : HeroSlide.DURATION_MS);
        slide.setInterpolator(new LinearInterpolator());
        slide.addUpdateListener(frame -> {
            float t = frame.getAnimatedFraction();
            int at = running ? Math.round(step * Integer.signum(direction) * (1 - t))
                : HeroSlide.incoming(t, step, direction);
            incoming.setTranslationX(at);
            int left = at - step * Integer.signum(direction);
            outgoing.setBounds(left, 0, left + width, height);
            if (outgoingWords != null)
            {
                outgoingWords.setBounds(left, 0, left + width, height);
            }
            hero.invalidate();
        });
        slide.addListener(new AnimatorListenerAdapter()
        {
            @Override
            public void onAnimationEnd(Animator animation)
            {
                hero.getOverlay().remove(outgoing);
                if (outgoingWords != null)
                {
                    hero.getOverlay().remove(outgoingWords);
                }
                incoming.setTranslationX(0);
                if (move == animation)
                {
                    move = null;
                }
                sliding = null;
                if (rebind.release())
                {
                    late.run();
                }
            }
        });
        move = slide;
        slide.start();
    }
}
