package com.archos.mediacenter.video.leanback;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.RecyclerView;

/** Home's hero at its one place on screen (R183, R199); moved from PreviewPages, whose size may only shrink. */
final class HeroPin
{
    private HeroPin()
    {
    }

    /**
     * R183: moves the Home hero so its top sits at {@link TvLayout#heroTop} on the screen, at the list's top.
     * R199 (owner, 17 Dec: on every cold start the hero sat at 8 px): the padding and margin are worked out afresh
     * from where the card would sit with neither, never added to the last lift, so a measurement taken while the
     * window settles is undone by the next one.
     */
    static void pin(RecyclerView list, LinearLayout holder, View card) {
        if (list == null || list.computeVerticalScrollOffset() != 0 || !card.isAttachedToWindow())
            return;
        if (!(card.getLayoutParams() instanceof ViewGroup.MarginLayoutParams))
            return;
        ViewGroup.MarginLayoutParams margins =
            (ViewGroup.MarginLayoutParams) card.getLayoutParams();
        int[] at = new int[2];
        card.getLocationInWindow(at);
        int[] place = heroPlace(at[1], holder.getPaddingTop(), margins.topMargin, TvLayout.heroTop(card.getContext()));
        int top = place[0];
        int lift = place[1];
        // When the list itself starts below the hero's place, the card is lifted by a negative margin into the
        // list's top padding (seen on the Shield: y 124 instead of 112).
        if (margins.topMargin != lift) {
            margins.topMargin = lift;
            if (lift < 0) {
                holder.setClipChildren(false);
                holder.setClipToPadding(false);
                list.setClipToPadding(false);
                list.setClipChildren(false);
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
     * R199: the holder's top padding and the card's top margin that put the card's top at {@code heroTop}, from where
     * the card is now ({@code cardTop}, with the {@code padding} and {@code margin} it has now). Never cumulative:
     * the result depends only on where the card would be with no padding and no margin.
     */
    static int[] heroPlace(int cardTop, int padding, int margin, int heroTop) {
        int bare = cardTop - padding - margin;
        int needed = heroTop - bare;
        if (needed >= 0)
            return new int[] {needed, 0};
        return new int[] {0, needed};
    }

    /** R199: re-checks the hero's place on the first few frames after it appears (the window settling). */
    static void afterFirstFrames(RecyclerView list, LinearLayout holder, View card) {
        ViewTreeObserver.OnPreDrawListener check = new ViewTreeObserver.OnPreDrawListener() {
            private int frames;

            @Override
            public boolean onPreDraw() {
                frames++;
                if (frames > 8) {
                    card.getViewTreeObserver().removeOnPreDrawListener(this);
                    return true;
                }
                // Not while the card is moving (a slide or fade): its place on screen isn't its resting place.
                if (card.getTranslationY() == 0 && holder.getTranslationY() == 0 && list.getTranslationY() == 0)
                    pin(list, holder, card);
                return true;
            }
        };
        card.getViewTreeObserver().addOnPreDrawListener(check);
        // Taken off when the card leaves the window, while its observer is still the window's.
        card.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                view.getViewTreeObserver().removeOnPreDrawListener(check);
                view.removeOnAttachStateChangeListener(this);
            }
        });
    }
}
