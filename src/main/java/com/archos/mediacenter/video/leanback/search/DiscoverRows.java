package com.archos.mediacenter.video.leanback.search;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.requests.StatePill;
import com.archos.mediacenter.video.leanback.requests.TitlePages;
import com.archos.mediacenter.video.requests.Discover;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;
import com.squareup.picasso.Picasso;

import java.util.List;
import java.util.function.BiFunction;

/**
 * #364 (DISCOVER_REQUEST.md, `tv/02`): Trending This Week, Popular and Coming Soon above Genres and People; nothing at
 * all while Seerr isn't connected or Discover is switched off.
 */
final class DiscoverRows extends LinearLayout
{
    private final Activity activity;
    private final BiFunction<Integer, Float, FrameLayout> artwork;
    private final Runnable changed;
    private final EveryMinute<Discover> clock;
    private String drawn = "";

    /** {@code artwork}: the page's own artwork card, by corner and by height over width. */
    DiscoverRows(Activity activity, BiFunction<Integer, Float, FrameLayout> artwork, Runnable changed)
    {
        super(activity);
        this.activity = activity;
        this.artwork = artwork;
        this.changed = changed;
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setTag("search.discover");
        Context app = activity.getApplicationContext();
        clock = new EveryMinute<>(() -> Discover.read(app), this::show);
        show(Requests.on(activity, Requests.DISCOVER) ? Discover.last() : null);
    }

    void there(boolean shown)
    {
        boolean on = Requests.on(activity, Requests.DISCOVER);
        if (!on && getVisibility() == VISIBLE)
        {
            show(null);
        }
        if (shown && on)
        {
            clock.start();
        }
        else
        {
            clock.stop();
        }
    }

    boolean shows()
    {
        return getVisibility() == VISIBLE;
    }

    TextView firstHeading()
    {
        return findViewWithTag("search.discover.heading");
    }

    private void show(Discover found)
    {
        InLibrary library = InLibrary.now();
        String now = found == null ? "" : words(found, library);
        if (now.equals(drawn) && found != null)
        {
            return;
        }
        drawn = now;
        View focused = findFocus();
        Object on = focused == null ? null : focused.getTag();
        removeAllViews();
        setVisibility(found == null ? GONE : VISIBLE);
        if (found != null)
        {
            section("Trending This Week", found.trakt ? "from Trakt" : "through Seerr", "trending", found.trending,
                    library);
            section("Popular", "on TMDB", "star", found.popular, library);
            section("Coming Soon", "films and new seasons", "date", found.soon, library);
        }
        changed.run();
        View back = on == null ? null : findViewWithTag(on);
        if (back != null)
        {
            back.requestFocus();
        }
    }

    /** Everything that is drawn, to leave the cards alone while nothing has changed. */
    private static String words(Discover found, InLibrary library)
    {
        StringBuilder words = new StringBuilder(String.valueOf(found.trakt));
        for (List<Discover.Card> row : List.of(found.trending, found.popular, found.soon))
        {
            for (Discover.Card card : row)
            {
                words.append('|').append(card.title.key()).append(card.line).append(library.state(card.title).words());
            }
            words.append("||");
        }
        return words.toString();
    }

    private void section(String name, String from, String icon, List<Discover.Card> cards, InLibrary library)
    {
        if (cards.isEmpty())
        {
            return;
        }
        TextView heading = new TextView(activity);
        heading.setText(SupernovaStyle.beside(name, from));
        heading.setTextSize(16);
        heading.setTextColor(SupernovaStyle.TEXT);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.setSingleLine(true);
        PreviewIcon.apply(heading, icon, 16);
        heading.setPadding(0, 0, 0, dp(6));
        heading.setTag("search.discover.heading");
        LayoutParams above = new LayoutParams(-1, -2);
        above.topMargin = getChildCount() == 0 ? 0 : dp(32);
        above.bottomMargin = dp(7);
        addView(heading, above);
        LinearLayout row = new LinearLayout(activity);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        addView(row, new LayoutParams(-1, -2));
        for (int i = 0; i < Discover.ACROSS; i++)
        {
            LayoutParams share = new LayoutParams(0, -2, 1);
            share.rightMargin = i < Discover.ACROSS - 1 ? dp(12) : 0;
            row.addView(i < cards.size() ? card(cards.get(i), library) : new View(activity), share);
        }
    }

    private View card(Discover.Card shown, InLibrary library)
    {
        SeerrTitle title = shown.title;
        FrameLayout card = artwork.apply(dp(8), 9f / 16f);
        card.setTag("search.discover." + title.key());
        Uri art = Uri.parse(title.artwork(500));
        ImageView picture = (ImageView) card.getChildAt(0);
        ArtworkRequest.load(picture, art, title.id, "search.discover", "backdrop",
                            Picasso.get().load(art).resize(dp(214), dp(120)).centerCrop());
        View fade = new View(activity);
        fade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                                                new int[] {0xF0000000, 0x99000000, 0x00000000}));
        card.addView(fade, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        words.setPadding(dp(8), 0, dp(6), dp(5));
        words.addView(text(title.name, 13, Color.WHITE, SupernovaStyle.LABEL));
        TextView line = text(shown.line, 11, SupernovaStyle.TEXT_SECONDARY, Typeface.DEFAULT);
        words.addView(line);
        card.addView(words, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        TitleState state = library.state(title);
        String tag = tag(state);
        if (!tag.isEmpty())
        {
            card.addView(tag(tag, StatePill.icon(state.kind)), tagPlace());
        }
        card.setContentDescription(title.name + ", " + shown.line + (tag.isEmpty() ? "" : ", " + state.words()));
        card.setOnClickListener(v -> TitlePages.open(activity, title.kind, title.id, title.name, title.backdrop));
        return card;
    }

    /** Only what the card's picture can't say: that it is here, asked for or on its way. */
    static String tag(TitleState state)
    {
        switch (state.kind)
        {
            case IN_LIBRARY:
                return "In library";
            case DOWNLOADING:
                return state.percent + "%";
            case REQUESTED:
            case ARRIVED:
                return state.words();
            case WAITING:
                return "Waiting";
            default:
                return "";
        }
    }

    private FrameLayout.LayoutParams tagPlace()
    {
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-2, dp(17), Gravity.TOP | Gravity.START);
        place.leftMargin = dp(5);
        place.topMargin = dp(5);
        return place;
    }

    private View tag(String words, String icon)
    {
        TextView tag = text(words, 10, Color.WHITE, SupernovaStyle.LABEL);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(dp(7), 0, dp(7), 0);
        PreviewIcon.apply(tag, icon, 9);
        tag.setCompoundDrawablePadding(dp(4));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xE616181C);
        shape.setCornerRadius(dp(9));
        tag.setBackground(shape);
        return tag;
    }

    private TextView text(String words, int size, int colour, Typeface face)
    {
        TextView text = new TextView(activity);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setTypeface(face);
        text.setSingleLine(true);
        text.setIncludeFontPadding(false);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setShadowLayer(dp(4), 0, dp(1), 0xCC000000);
        return text;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(activity, value);
    }
}
