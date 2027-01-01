package com.archos.mediacenter.video.player;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.archos.mediacenter.video.leanback.FinishedCard;
import com.archos.mediacenter.video.leanback.ProgressBadge;

/**
 * #365, #368: as a film's credits start, the card that asks how it was and whether it may go (ARR_SPACE_NIGHT.md,
 * `ideas-v1/tv/02`), where Up Next sits for episodes. Once for a film; Back, or going back into the film, takes it
 * away, and the film plays on behind it.
 */
final class FilmEnds
{
    /** What the player says of the film; tests answer for it. */
    interface Film
    {
        /** Tells this playing from another; null while no film of the library's is on. */
        Object playing();

        boolean inCredits();

        /** The controls, a menu or another question has the screen. */
        boolean busy();

        /** What there is to ask, worked out off the main thread; called once for each playing. */
        void ask(java.util.function.Consumer<Asked> ready);

        /** Leaves the player. */
        void leave();
    }

    /** {@code space}: null where Done with it? isn't asked. */
    record Asked(String title, boolean rates, String space, FinishedCard.Answers answers)
    {
    }

    private static final int EVERY_MS = 500;
    private static final int RIGHT_PX = 54;
    private static final int FOOT_PX = 275;

    private final Activity activity;
    private final Film film;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** The playing whose question was asked for already. */
    private Object seen;
    private Asked waiting;
    private FinishedCard card;
    private FrameLayout layer;

    FilmEnds(Activity activity, Film film)
    {
        this.activity = activity;
        this.film = film;
        handler.post(new Runnable()
        {
            @Override
            public void run()
            {
                check();
                handler.postDelayed(this, EVERY_MS);
            }
        });
    }

    /** Also called by tests. */
    void check()
    {
        Object playing = film.playing();
        boolean credits = playing != null && film.inCredits();
        if (!credits)
        {
            remove();
            waiting = playing == null || !playing.equals(seen) ? null : waiting;
            return;
        }
        if (!playing.equals(seen))
        {
            seen = playing;
            waiting = null;
            film.ask(asked -> waiting = playing.equals(seen) ? asked : waiting);
        }
        if (waiting != null && card == null && !film.busy())
        {
            show(waiting);
        }
    }

    private void show(Asked asked)
    {
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null || !asked.rates() && asked.space() == null)
        {
            waiting = null;
            return;
        }
        FinishedCard.Answers answers = asked.answers();
        card = new FinishedCard(activity, "You've finished", asked.title(), asked.rates(), asked.space(),
                                new FinishedCard.Answers()
        {
            @Override
            public void rated(int rating)
            {
                answers.rated(rating);
            }

            @Override
            public void remove()
            {
                answers.remove();
                film.leave();
            }

            @Override
            public void keep()
            {
                answers.keep();
            }

            @Override
            public void askInAWeek()
            {
                answers.askInAWeek();
            }

            @Override
            public void done()
            {
                waiting = null;
                FilmEnds.this.remove();
                answers.done();
            }
        });
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(card.widthPx(), -2, Gravity.BOTTOM | Gravity.END);
        place.rightMargin = ProgressBadge.px(activity, RIGHT_PX);
        place.bottomMargin = ProgressBadge.px(activity, FOOT_PX);
        // All of the screen, so the card's shadow isn't cut off at its corners
        layer = new FrameLayout(activity);
        layer.setClipChildren(false);
        layer.addView(card, place);
        content.addView(layer, new ViewGroup.LayoutParams(-1, -1));
        card.take();
    }

    boolean handleKey(KeyEvent event)
    {
        return card != null && card.handleKey(event);
    }

    boolean back()
    {
        if (card == null)
        {
            return false;
        }
        waiting = null;
        remove();
        return true;
    }

    private void remove()
    {
        View gone = layer;
        layer = null;
        card = null;
        if (gone != null && gone.getParent() instanceof ViewGroup)
        {
            ((ViewGroup) gone.getParent()).removeView(gone);
        }
    }

    void stop()
    {
        handler.removeCallbacksAndMessages(null);
        remove();
    }
}
