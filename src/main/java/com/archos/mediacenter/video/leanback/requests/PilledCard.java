package com.archos.mediacenter.video.leanback.requests;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.details.PreviewLandscapeCard;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;

/**
 * #364: a row card with the state pill under it where the title isn't in the library (`tv/07`, `tv/08`): grey until it
 * has the remote, and then its pill is filled. OK opens the title's page.
 */
public final class PilledCard extends LinearLayout
{
    private static final int GAP_PX = 18;
    public final PreviewLandscapeCard card;
    private final StatePill pill;

    /** {@code over}: the pill lies on the picture (`tv/08`) instead of under it (`tv/07`). */
    private PilledCard(Context context, boolean over)
    {
        super(context);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        card = new PreviewLandscapeCard(context);
        int width = SupernovaStyle.dp(context, PreviewCardPresenter.Card.ROW_WIDTH_DP);
        pill = new StatePill(context);
        if (over)
        {
            FrameLayout both = new FrameLayout(context);
            both.setClipChildren(false);
            both.addView(card, new FrameLayout.LayoutParams(width, width * 9 / 16));
            FrameLayout.LayoutParams corner =
                new FrameLayout.LayoutParams(-2, ProgressBadge.px(context, StatePill.HEIGHT_PX - 6));
            corner.topMargin = ProgressBadge.px(context, 14);
            corner.leftMargin = ProgressBadge.px(context, 14);
            both.addView(pill, corner);
            pill.onPicture();
            addView(both, new LayoutParams(width, width * 9 / 16));
        }
        else
        {
            addView(card, new LayoutParams(width, width * 9 / 16));
            LayoutParams below = new LayoutParams(-2, ProgressBadge.px(context, StatePill.HEIGHT_PX));
            below.topMargin = ProgressBadge.px(context, GAP_PX);
            below.leftMargin = ProgressBadge.px(context, 8);
            addView(pill, below);
        }
        OnFocusChangeListener own = card.getOnFocusChangeListener();
        card.setOnFocusChangeListener((v, focused) -> {
            own.onFocusChange(v, focused);
            pill.fill(focused);
        });
    }

    /** What the pill adds under a row of cards. */
    public static int room(Context context)
    {
        return ProgressBadge.px(context, GAP_PX + StatePill.HEIGHT_PX);
    }

    /** {@code line}: "2023 · not in your library". */
    public static PilledCard of(Activity activity, SeerrTitle title, InLibrary library, String line)
    {
        return of(activity, title, library, line, false);
    }

    public static PilledCard of(Activity activity, SeerrTitle title, InLibrary library, String line, boolean over)
    {
        PilledCard made = new PilledCard(activity, over);
        boolean here = library.has(title);
        String art = title.artwork(780);
        made.card.bind(title.name, line, art.isEmpty() ? null : Uri.parse(art), false, title.id, "requests.card",
                       "backdrop");
        made.card.setTag("title:" + title.key());
        made.card.outside(!here && !over);
        TitleState state = library.state(title);
        made.pill.show(StatePill.icon(state.kind), over ? state.words().replace(" · ", " ") : state.words());
        made.pill.setVisibility(here ? INVISIBLE : VISIBLE);
        made.card.setContentDescription(title.name + " · " + line + (here ? "" : " · " + made.pill.getText()));
        made.card.setOnClickListener(v -> TitlePages.open(activity, title.kind, title.id, title.name, title.backdrop));
        return made;
    }

    /** Left and Right along a row of these. */
    public void along(ViewGroup row)
    {
        card.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN
                || key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                return false;
            }
            View next = row.getChildAt(row.indexOfChild(this) + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1));
            if (next != null)
            {
                next.requestFocus();
            }
            return true;
        });
    }

    /** The year and where it is, as on a collection's cards. */
    public static String where(SeerrTitle title, InLibrary library)
    {
        String where = library.has(title) ? "in your library" : "not in your library";
        return title.year() > 0 ? title.year() + " · " + where
                                : where.substring(0, 1).toUpperCase(java.util.Locale.UK) + where.substring(1);
    }
}
