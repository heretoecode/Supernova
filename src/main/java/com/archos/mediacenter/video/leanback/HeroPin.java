package com.archos.mediacenter.video.leanback;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

/** Home's hero at its one place on screen (R183, R199, R240); moved from PreviewPages, whose size may only shrink. */
final class HeroPin
{
    /** R277: frames to wait for the page to stop moving before the hero's place is written to the report. */
    private static final int REPORT_FRAMES = 60;

    private HeroPin()
    {
    }

    /**
     * R183: moves the Home hero so its top sits at {@link TvLayout#heroTop} on the screen, at the list's top.
     * R240 (owner, 18 Dec: the hero 104 px too high at cold starts, after the player, after an automatic change with
     * focus in the top bar and after scrolling to the foot and back): the place was measured from where the card was
     * drawn, which includes any slide or offset the page had at that moment, so a page still moving in left the hero
     * lifted. It is now worked out from scratch from the layout alone (where the list's content starts, no slides,
     * no offsets, no earlier lift), so every call gives the same answer however the page is moving.
     */
    static void pin(View list, LinearLayout holder, View card)
    {
        if (list == null || !card.isAttachedToWindow() || list.getHeight() == 0)
            return;
        if (!(card.getLayoutParams() instanceof ViewGroup.MarginLayoutParams))
            return;
        ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) card.getLayoutParams();
        int contentTop = layoutTop(list) + list.getPaddingTop();
        int[] place = heroPlace(contentTop, TvLayout.heroTop(card.getContext()));
        int top = place[0];
        int lift = place[1];
        // When the list itself starts below the hero's place, the card is lifted by a negative margin into the
        // list's top padding (seen on the Shield: y 124 instead of 112).
        if (margins.topMargin != lift) {
            margins.topMargin = lift;
            if (lift < 0) {
                holder.setClipChildren(false);
                holder.setClipToPadding(false);
                if (list instanceof ViewGroup) {
                    ((ViewGroup) list).setClipToPadding(false);
                    ((ViewGroup) list).setClipChildren(false);
                }
            }
            card.setLayoutParams(margins);
        }
        if (top == holder.getPaddingTop())
            return;
        holder.setPadding(holder.getPaddingLeft(), top, holder.getPaddingRight(), holder.getPaddingBottom());
        ViewGroup.LayoutParams size = holder.getLayoutParams();
        if (size != null && size.height > 0) {
            int gap = Math.round(4 * card.getResources().getDisplayMetrics().density);
            size.height = top + TvLayout.heroHeight(card.getContext()) + gap;
            holder.setMinimumHeight(size.height);
            holder.setLayoutParams(size);
        }
    }

    /**
     * R240: the view's top in its window from the layout alone: each parent's place, less its scroll, with no
     * translation (a page sliding in, a slide, a fade), so a moving page never changes the answer.
     */
    static int layoutTop(View view)
    {
        int top = 0;
        View at = view;
        while (true) {
            top += at.getTop();
            ViewParent parent = at.getParent();
            if (!(parent instanceof View))
                return top;
            at = (View) parent;
            top -= at.getScrollY();
        }
    }

    /**
     * R199/R240: the holder's top padding and the card's top margin that put the card's top at {@code heroTop}, from
     * where the list's content starts ({@code contentTop}). Never cumulative and never from the card's drawn place.
     */
    static int[] heroPlace(int contentTop, int heroTop)
    {
        int needed = heroTop - contentTop;
        if (needed >= 0)
            return new int[] {needed, 0};
        return new int[] {0, needed};
    }

    /** R199: the same, from a card measured with the given padding and margin (where it would be with neither). */
    static int[] heroPlace(int cardTop, int padding, int margin, int heroTop)
    {
        return heroPlace(cardTop - padding - margin, heroTop);
    }

    /**
     * R240: keeps the card at its place after every layout of the window while it is attached (cold start, rebind,
     * change, return from the player, scrolling back to the top), and R277 writes its place to the report once the
     * page is still. Each card follows once, however often it is bound again.
     */
    static void follow(View list, LinearLayout holder, View card, String reason)
    {
        report(card, reason);
        if (card.getTag(R_FOLLOW) != null)
            return;
        ViewTreeObserver.OnGlobalLayoutListener check = () -> {
            ViewParent parent = card.getParent();
            if (parent instanceof LinearLayout)
                pin(list, (LinearLayout) parent, card);
        };
        card.setTag(R_FOLLOW, check);
        if (card.isAttachedToWindow())
            card.getViewTreeObserver().addOnGlobalLayoutListener(check);
        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view)
            {
                view.getViewTreeObserver().addOnGlobalLayoutListener(check);
            }

            @Override
            public void onViewDetachedFromWindow(View view)
            {
                view.getViewTreeObserver().removeOnGlobalLayoutListener(check);
            }
        });
    }

    /** A key for the card's follow listener; any id of this app that no view uses as a tag key. */
    private static final int R_FOLLOW = com.archos.mediacenter.video.R.id.hero_pin_follow;

    /**
     * R277: once the page has stopped moving, writes where the hero's top really is on screen ("home_hero_place"),
     * so the report flags any top other than 112 px at 1080p.
     */
    static void report(View card, String reason)
    {
        ViewTreeObserver.OnPreDrawListener once = new ViewTreeObserver.OnPreDrawListener() {
            private int frames;

            @Override
            public boolean onPreDraw()
            {
                frames++;
                if (moving(card) && frames < REPORT_FRAMES)
                    return true;
                card.getViewTreeObserver().removeOnPreDrawListener(this);
                int[] at = new int[2];
                card.getLocationInWindow(at);
                int expected = TvLayout.heroTop(card.getContext());
                int width = card.getResources().getDisplayMetrics().widthPixels;
                Diagnostics.event("home_hero_place", "reason", reason, "top_px", at[1], "expected_px", expected,
                                  "top_1080p", Math.round(at[1] * 1920f / Math.max(1, width)), "settled",
                                  !moving(card));
                return true;
            }
        };
        card.getViewTreeObserver().addOnPreDrawListener(once);
    }

    /** True while the card or any view above it is offset upwards or downwards (a page moving in). */
    static boolean moving(View card)
    {
        View at = card;
        while (at != null) {
            if (at.getTranslationY() != 0)
                return true;
            ViewParent parent = at.getParent();
            at = parent instanceof View ? (View) parent : null;
        }
        return false;
    }
}
