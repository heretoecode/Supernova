package com.archos.mediacenter.video.leanback.requests;

import android.app.Activity;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.HeadingReveal;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.leanback.details.MarginRail;
import com.archos.mediacenter.video.leanback.details.PersonInitials;
import com.archos.mediacenter.video.leanback.details.PreviewTmdbCode;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.requests.Person;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;
import com.squareup.picasso.Picasso;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * #364 (DISCOVER_REQUEST.md, `tv/08`): who somebody is, what of theirs is in the library, what they are known for and
 * every title they were in, newest first, each with its state.
 */
public final class PersonPage extends ScrollView
{
    /** So many rows at a time: a long career has hundreds, and each has a picture. */
    private static final int HELPING = 20;
    private static final int NEAR_THE_END = 6;
    private static final int GAP_PX = 64;

    private final Activity activity;
    private final String name;
    private final EveryMinute<Optional<Person>> clock;
    private final LinearLayout column;
    private final LinearLayout buttons;
    private final ImageView portrait;
    private final TextView who;
    private final TextView line;
    private final TextView biography;
    private final TextView source;
    private final LinearLayout rows;
    private LinearLayout list;
    private Person person;
    private InLibrary library = InLibrary.now();
    private String drawn = "";

    PersonPage(Activity activity, long id, String name)
    {
        super(activity);
        this.activity = activity;
        this.name = name == null ? "" : name;
        setTag("person.page");
        setVerticalScrollBarEnabled(false);
        setClipChildren(false);
        setFillViewport(true);
        // The remote waits here until there is something to stand on.
        setFocusable(true);
        setFocusableInTouchMode(true);
        HeadingReveal.watch(this);
        column = column();
        int side = TvLayout.sideMargin(activity);
        column.setPadding(side, px(14), side, px(54));
        addView(column, new LayoutParams(-1, -2));
        LinearLayout head = new LinearLayout(activity);
        head.setClipChildren(false);
        column.addView(head);
        portrait = new ImageView(activity);
        portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        portrait.setImageDrawable(new PersonInitials(this.name));
        portrait.setOutlineProvider(new ViewOutlineProvider()
        {
            @Override
            public void getOutline(View view, Outline outline)
            {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), px(16));
            }
        });
        portrait.setClipToOutline(true);
        portrait.setForeground(new ArtworkEdge(activity, 8, false));
        head.addView(portrait, new LinearLayout.LayoutParams(px(300), px(450)));
        LinearLayout words = column();
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = px(48);
        beside.topMargin = px(14);
        head.addView(words, beside);
        who = text(64, 1);
        who.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        who.setText(this.name);
        words.addView(who);
        line = text(28, 1);
        words.addView(line, below(8));
        biography = text(26, 2);
        biography.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        biography.setLineSpacing(px(7), 1);
        words.addView(biography, below(24));
        biography.getLayoutParams().width = px(1290);
        buttons = new LinearLayout(activity);
        buttons.setClipChildren(false);
        words.addView(buttons, below(48));
        source = text(22, 1);
        source.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        words.addView(source, below(22));
        rows = column();
        column.addView(rows);
        Context app = activity.getApplicationContext();
        clock = new EveryMinute<>(() -> Optional.ofNullable(Person.read(app, id, this.name)), found -> {
            if (found.isPresent())
            {
                show(found.get());
            }
            else if (person == null)
            {
                source.setText("Nothing can be read about them just now");
            }
        });
        source.setText("Looking…");
    }

    /** The page is in front, or not. */
    void there(boolean shown)
    {
        if (!shown)
        {
            clock.stop();
            return;
        }
        library = InLibrary.now();
        if (person != null)
        {
            show(person);
        }
        clock.start();
    }

    /** Up from the buttons goes to the top bar. */
    boolean atTop()
    {
        View focus = findFocus();
        return focus == null || focus == this || focus.getParent() == buttons;
    }

    private void show(Person found)
    {
        if (activity.isDestroyed())
        {
            return;
        }
        boolean first = person == null;
        person = found;
        String now = fingerprint();
        if (now.equals(drawn))
        {
            return;
        }
        drawn = now;
        View focus = findFocus();
        Object stood = focus == null || focus == this ? null : focus.getTag();
        int placed = list == null ? HELPING : Math.max(HELPING, list.getChildCount());
        who.setText(found.name);
        line.setText(found.line);
        line.setVisibility(found.line.isEmpty() ? GONE : VISIBLE);
        biography.setText(found.biography);
        biography.setVisibility(found.biography.isEmpty() ? GONE : VISIBLE);
        source.setText("Biography and filmography from TMDB");
        if (first && !found.portrait.isEmpty())
        {
            Uri uri = Uri.parse("https://image.tmdb.org/t/p/w342" + found.portrait);
            PersonInitials none = new PersonInitials(found.name);
            ArtworkRequest.load(portrait, uri, found.id, "person", "portrait",
                                Picasso.get().load(uri).resize(px(300), px(450)).centerCrop().placeholder(none)
                                    .error(none));
        }
        boolean remote = hasFocus();
        if (remote)
        {
            requestFocus();
        }
        draw(found, placed);
        View back = stood == null ? null : findViewWithTag(stood);
        if (remote)
        {
            (back == null ? buttons.getChildAt(0) : back).requestFocus();
        }
        setFocusable(false);
    }

    /** All that is drawn, so nothing moves while nothing has changed. */
    private String fingerprint()
    {
        StringBuilder words = new StringBuilder(person.line + person.biography);
        for (Person.Credit credit : person.titles)
        {
            words.append('|').append(credit.title.key()).append(library.state(credit.title).words());
        }
        return words.toString();
    }

    private void draw(Person found, int placed)
    {
        List<Person.Credit> here = found.here(library);
        buttons.removeAllViews();
        rows.removeAllViews();
        if (!here.isEmpty())
        {
            LinearLayout row = cards("In Your Library", here.size() == 1 ? "1 title" : here.size() + " titles",
                                     "library", here, false);
            button("In your library: " + here.size(), "library", () -> row.getChildAt(0).requestFocus());
        }
        List<Person.Credit> known = found.knownFor();
        if (!known.isEmpty())
        {
            cards("Known For", "", "star", known, true);
        }
        int all = found.titles.size();
        if (all > 0)
        {
            heading("All Titles", "newest first", "list");
            list = column();
            rows.addView(list);
            more(placed);
            LinearLayout titles = list;
            button(all == 1 ? "1 title" : "All " + all + " titles", "list", () -> titles.getChildAt(0).requestFocus());
        }
        button("Trakt", "trending", () -> PreviewTmdbCode.show(
            activity, "https://trakt.tv/search/tmdb/" + found.id + "?id_type=person", "Scan to open their Trakt page"));
    }

    private void heading(String title, String beside, String icon)
    {
        TextView heading = text(32, 1);
        heading.setText(beside.isEmpty() ? title : SupernovaStyle.beside(title, beside));
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        PreviewIcon.apply(heading, icon, 16);
        LinearLayout.LayoutParams place = below(GAP_PX);
        place.bottomMargin = px(26);
        rows.addView(heading, place);
    }

    private LinearLayout cards(String title, String beside, String icon, List<Person.Credit> credits, boolean known)
    {
        heading(title, beside, icon);
        MarginRail rail = new MarginRail(activity);
        int side = TvLayout.sideMargin(activity);
        int room = px(20);
        rail.setFocusable(false);
        rail.setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        rail.setHorizontalScrollBarEnabled(false);
        rail.setClipChildren(false);
        rail.setClipToPadding(false);
        rail.setPadding(side, room, side, room);
        LinearLayout row = new LinearLayout(activity);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        rail.addView(row);
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(-1, -2);
        wide.setMargins(-side, -room, -side, -room);
        rows.addView(rail, wide);
        for (Person.Credit credit : credits)
        {
            String about = known && library.has(credit.title) ? "In your library" : credit.line();
            PilledCard card = PilledCard.of(activity, credit.title, library, about, true);
            // The same title may stand in both rows.
            card.card.setTag((known ? "known:" : "here:") + credit.title.key());
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-2, -2);
            place.rightMargin = SupernovaStyle.dp(activity, PreviewCardPresenter.Card.ROW_GAP_DP);
            row.addView(card, place);
            card.along(row);
        }
        return row;
    }

    /** All Titles as far as this many. */
    private void more(int upTo)
    {
        for (int i = list.getChildCount(); i < Math.min(upTo, person.titles.size()); i++)
        {
            Person.Credit credit = person.titles.get(i);
            SeerrTitle title = credit.title;
            TitleRow row = new TitleRow(activity);
            row.line(i > 0);
            row.show(title, library.state(title), about(credit, LocalDate.now()),
                     () -> TitlePages.open(activity, title.kind, title.id, title.name, title.backdrop));
            list.addView(row, new LinearLayout.LayoutParams(-1, px(TitleRow.HEIGHT_PX)));
        }
    }

    /** "2027 · as Elsa · not released yet", "2025 · TV show · as June". */
    static String about(Person.Credit credit, LocalDate today)
    {
        SeerrTitle title = credit.title;
        StringBuilder words = new StringBuilder(title.year() > 0 ? String.valueOf(title.year()) : "No date yet");
        words.append(title.show() ? " · TV show" : "").append(credit.part.isEmpty() ? "" : " · " + credit.part);
        return words.append(title.date != null && title.date.isAfter(today) ? " · not released yet" : "").toString();
    }

    @Override
    public void requestChildFocus(View child, View focused)
    {
        super.requestChildFocus(child, focused);
        if (list == null)
        {
            return;
        }
        View row = focused;
        while (row != null && row.getParent() != list)
        {
            row = row.getParent() instanceof View ? (View) row.getParent() : null;
        }
        int count = list.getChildCount();
        if (row != null && list.indexOfChild(row) >= count - NEAR_THE_END && count < person.titles.size())
        {
            post(() -> more(count + HELPING));
        }
    }

    private void button(String words, String icon, Runnable pressed)
    {
        TextView button = text(28, 1);
        button.setText(words);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        PreviewIcon.apply(button, icon, 14);
        button.setTag("person.button:" + icon);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        SupernovaStyle.applyArtworkButton(button);
        button.setOnClickListener(v -> pressed.run());
        button.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                return false;
            }
            View next = buttons.getChildAt(buttons.indexOfChild(v) + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1));
            if (event.getAction() == KeyEvent.ACTION_DOWN && next != null)
            {
                next.requestFocus();
            }
            return true;
        });
        LinearLayout.LayoutParams place =
            new LinearLayout.LayoutParams(-2, SupernovaStyle.dp(activity, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        place.rightMargin = px(16);
        buttons.addView(button, place);
    }

    private LinearLayout column()
    {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        return column;
    }

    private LinearLayout.LayoutParams below(int px)
    {
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-2, -2);
        place.topMargin = px(px);
        return place;
    }

    private TextView text(int px, int lines)
    {
        TextView text = new TextView(activity);
        text.setTextSize(px / 2f);
        text.setTextColor(SupernovaStyle.TEXT);
        text.setIncludeFontPadding(false);
        text.setMaxLines(lines);
        text.setEllipsize(TextUtils.TruncateAt.END);
        return text;
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(activity, px1080);
    }
}
