package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** The rows and headings of the Files page (RULES §5, §7), shared by its tabs. */
final class FileRows
{
    /** Names take a fixed width, so every pill sits in one column, focused or not (F29, F43; RULES §7). */
    static final int WORDS_DP = 330;
    static final int SIDE_DP = 20;
    static final int ICON_DP = 36;
    static final int PILL_DP = 140;
    static final String ROW = "files.row";
    private static final String HEADING = "files.heading";
    /** A row's storage bar (#322). */
    static final String BAR = "files.row.bar";
    /** Row height (mock-up network-files-tabs/39: 96px at 1080p). */
    static final int ROW_HEIGHT_DP = 48;
    /** Two figures side by side: each keeps its own column (network-stats-v1/tv/01: 268px at 1080p). */
    static final int FIGURE_DP = 134;
    /** A list as long as the library or a big folder shows this many; the next ones come up as these are done. */
    static final int LONG_LIST = 40;
    /** The soft red of a line that is worth a look. */
    static final int WORTH_A_LOOK = 0xFFFF9A8A;

    private final Context context;
    /** Where the remote stood as the page is drawn again: a long list is made around it. */
    private RowPlace stood;

    FileRows(Context context)
    {
        this.context = context;
    }

    /** The page is about to be drawn again, with the remote in this row; null for another page, or none. */
    void drawnAgain(RowPlace stood)
    {
        this.stood = stood;
    }

    /**
     * A list as long as the library may be: its rows are made around the remote only (R339, R345). Two may have the
     * same name, so {@code what} tells them apart.
     */
    <T> void list(LinearLayout column, List<T> all, Function<T, Object> what, BiConsumer<LinearLayout, T> row)
    {
        if (all.isEmpty())
        {
            return;
        }
        divider(column);
        LongColumn list = new LongColumn(context);
        list.setTag(ROW);
        list.setClipChildren(false);
        int start = stood == null ? 0 : Math.max(0, Math.min(all.size() - 1, stood.within(column)));
        column.addView(list, new LayoutParams(-1, -2));
        list.show(all.size(), start, index -> {
            row.accept(list, all.get(index));
            list.getChildAt(list.placed() - 1).setTag(R.id.files_row, what.apply(all.get(index)));
        });
    }

    /** "Library Care › Suggested tags · 48 titles", the page's own name bright. */
    void crumb(LinearLayout column, String tab, String name, String count)
    {
        String path = tab + " › ";
        SpannableString words = new SpannableString(path + name + (count.isEmpty() ? "" : " · " + count));
        int from = path.length();
        words.setSpan(new ForegroundColorSpan(Color.WHITE), from, from + name.length(),
                      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.setSpan(new StyleSpan(Typeface.BOLD), from, from + name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView crumb = text("", 15, FilesPage.SECOND_LINE);
        crumb.setTag("care.crumb");
        crumb.setText(words);
        LayoutParams size = new LayoutParams(-2, -2);
        size.bottomMargin = SupernovaStyle.dp(context, 12);
        column.addView(crumb, size);
    }

    void heading(LinearLayout column, CharSequence title, String icon, boolean gapAbove)
    {
        TextView heading = text("", 16, Color.WHITE);
        heading.setText(title);
        PreviewIcon.apply(heading, icon, 16);
        heading.setTag(HEADING);
        LayoutParams size = new LayoutParams(-2, -2);
        size.topMargin = gapAbove ? SupernovaStyle.dp(context, 32) : 0;
        size.bottomMargin = SupernovaStyle.dp(context, 13);
        column.addView(heading, size);
    }

    static <T> List<T> shown(List<T> all)
    {
        return all.subList(0, Math.min(LONG_LIST, all.size()));
    }

    /** What is left of a long list, under it. */
    void more(LinearLayout column, List<?> all)
    {
        if (all.size() > LONG_LIST)
        {
            foot(column, "and " + (all.size() - LONG_LIST) + " more, as these are done");
        }
    }

    /** A plain line under a list. */
    void foot(LinearLayout column, String words)
    {
        TextView note = text(words, 14, FilesPage.SECOND_LINE);
        note.setSingleLine(false);
        note.setPadding(SupernovaStyle.dp(context, 14), SupernovaStyle.dp(context, 14), 0, 0);
        column.addView(note);
    }

    /**
     * A plain row: icon, name and second line, the pill in its fixed column, › only when OK opens something. A row
     * with nothing to open (a "None" row) has no › and OK does nothing (F46, RULES §10).
     */
    void row(LinearLayout column, String icon, String name, String line, String pill, Runnable open,
                     boolean first)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        int pad = SupernovaStyle.dp(context, SIDE_DP);
        row.setPadding(pad, 0, SupernovaStyle.dp(context, 10), 0);
        row.setContentDescription(pill == null ? name : name + ", " + pill);
        TextView mark = new TextView(context);
        PreviewIcon.apply(mark, icon, 16);
        row.addView(mark, new LayoutParams(SupernovaStyle.dp(context, ICON_DP), -2));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(name, 18, Color.WHITE);
        TextView second = text(line, 13.5f, FilesPage.SECOND_LINE);
        words.addView(title);
        words.addView(second);
        row.addView(words, new LayoutParams(SupernovaStyle.dp(context, WORDS_DP), -2));
        TextView status = text(pill == null ? "" : pill, 13.5f, Color.WHITE);
        status.setGravity(Gravity.CENTER);
        // A row without a status keeps the column's space, so names and pills stay lined up.
        status.setVisibility(pill == null ? View.INVISIBLE : View.VISIBLE);
        // R160: the same pill column as the rows with buttons (actionRow), so every pill on the page lines up.
        LayoutParams statusSize = new LayoutParams(SupernovaStyle.dp(context, PILL_DP), SupernovaStyle.dp(context, 24));
        statusSize.leftMargin = SupernovaStyle.dp(context, 16);
        row.addView(status, statusSize);
        row.addView(new View(context), new LayoutParams(0, 1, 1));
        TextView chevron = text(open == null ? "" : "›", 20, Color.WHITE);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LayoutParams(SupernovaStyle.dp(context, 24), -2));
        if (open != null)
        {
            row.setOnClickListener(view -> open.run());
        }
        Runnable restyle = () -> {
            boolean focused = row.isFocused();
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            title.setTextColor(ink);
            second.setTextColor(focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : FilesPage.SECOND_LINE);
            bar(row, focused);
            status.setTextColor(ink);
            status.setBackground(pill == null ? null : outline(ink));
            chevron.setTextColor(ink);
            mark.setTextColor(ink);
            SupernovaStyle.inkIcons(mark, ink);
            row.setBackground(focused ? box(SupernovaStyle.FOCUS_FILL) : null);
        };
        row.setOnFocusChangeListener((view, focused) -> restyle.run());
        restyle.run();
        divider(column);
        row.setTag(first ? "files.row.first" : ROW);
        row.setTag(R.id.files_row, name);
        column.addView(row, new LayoutParams(-1, SupernovaStyle.dp(context, ROW_HEIGHT_DP)));
    }

    /**
     * A row whose buttons appear when it is focused (RULES §7): focus lands on the first button, Left and Right move
     * between them, Up and Down move to the next row. The pill keeps its column; › shows at rest when OK opens a
     * page. Black ink on the white box, icons included (F13, F30, F47).
     */
    void actionRow(LinearLayout column, String icon, String name, String line, String pill,
                           List<Action> actions, boolean opens)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        int pad = SupernovaStyle.dp(context, SIDE_DP);
        row.setPadding(pad, 0, SupernovaStyle.dp(context, 10), 0);
        row.setContentDescription(pill == null ? name : name + ", " + pill);
        TextView mark = new TextView(context);
        PreviewIcon.apply(mark, icon, 16);
        row.addView(mark, new LayoutParams(SupernovaStyle.dp(context, ICON_DP), -2));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(name, 18, Color.WHITE);
        TextView second = text(line, 13.5f, FilesPage.SECOND_LINE);
        words.addView(title);
        words.addView(second);
        boolean wide = pill == null && !opens;
        row.addView(words, wide ? new LayoutParams(0, -2, 1)
            : new LayoutParams(SupernovaStyle.dp(context, WORDS_DP), -2));
        TextView status = text(pill == null ? "" : pill, 13.5f, Color.WHITE);
        status.setGravity(Gravity.CENTER);
        status.setVisibility(pill == null ? (wide ? View.GONE : View.INVISIBLE) : View.VISIBLE);
        LayoutParams statusSize = new LayoutParams(SupernovaStyle.dp(context, PILL_DP), SupernovaStyle.dp(context, 24));
        // FL6: a clear gap between a long name's "…" and its pill.
        statusSize.leftMargin = SupernovaStyle.dp(context, 16);
        row.addView(status, statusSize);
        if (!wide)
        {
            row.addView(new View(context), new LayoutParams(0, 1, 1));
        }
        List<TextView> buttons = new java.util.ArrayList<>();
        TextView chevron = text(opens ? "›" : "", 20, Color.WHITE);
        chevron.setGravity(Gravity.CENTER);
        Runnable restyle = () -> {
            boolean inside = row.hasFocus();
            row.setBackground(inside ? box(SupernovaStyle.FOCUS_FILL) : null);
            int ink = inside ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            title.setTextColor(ink);
            second.setTextColor(inside ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : FilesPage.SECOND_LINE);
            bar(row, inside);
            status.setTextColor(ink);
            status.setBackground(pill == null ? null : outline(ink));
            mark.setTextColor(ink);
            SupernovaStyle.inkIcons(mark, ink);
            chevron.setVisibility(inside || !opens ? View.GONE : View.VISIBLE);
            for (TextView button : buttons)
            {
                boolean focused = button.isFocused();
                button.setVisibility(inside ? View.VISIBLE : View.GONE);
                int buttonInk = focused ? Color.WHITE : SupernovaStyle.FOCUS_TEXT;
                button.setTextColor(buttonInk);
                button.setBackground(focused ? box(SupernovaStyle.FOCUS_TEXT) : box(0x1F000000));
                SupernovaStyle.inkIcons(button, buttonInk);
            }
        };
        for (Action action : actions)
        {
            // FL5 (owner, 18 Nov 2026): smaller buttons, the one small-box size (RULES §3).
            TextView button = text(action.label, 13, Color.WHITE);
            button.setGravity(Gravity.CENTER);
            button.setFocusable(true);
            button.setFocusableInTouchMode(true);
            int inner = SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_SIDE_DP);
            button.setPadding(inner, 0, inner, 0);
            // Render check (19 Nov 2026): five buttons beside the pill don't fit with icons, so a row with five shows
            // the words alone.
            if (actions.size() < 5)
            {
                PreviewIcon.apply(button, action.icon, 14);
            }
            button.setTag(action.label);
            button.setContentDescription(action.label + ", " + name);
            button.setOnClickListener(view -> action.run.run());
            button.setOnFocusChangeListener((view, focused) -> row.post(restyle));
            LayoutParams size = new LayoutParams(-2, SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
            size.leftMargin = SupernovaStyle.dp(context, 4);
            row.addView(button, size);
            buttons.add(button);
        }
        row.addView(chevron, new LayoutParams(SupernovaStyle.dp(context, 24), -2));
        row.setOnFocusChangeListener((view, focused) -> {
            if (focused && !buttons.isEmpty())
            {
                for (TextView button : buttons)
                {
                    button.setVisibility(View.VISIBLE);
                }
                buttons.get(0).requestFocus();
            }
            row.post(restyle);
        });
        restyle.run();
        if (!actions.isEmpty())
        {
            // OK on the row itself (before focus reaches a button) presses the first button.
            row.setOnClickListener(view -> actions.get(0).run.run());
        }
        divider(column);
        boolean first = column instanceof LongColumn ? ((LongColumn) column).makingFirst()
            : column.findViewWithTag("files.row.first") == null;
        row.setTag(first ? "files.row.first" : ROW);
        row.setTag(R.id.files_row, name);
        column.addView(row, new LayoutParams(-1, SupernovaStyle.dp(context, ROW_HEIGHT_DP)));
    }

    static final String MORE = "More";

    /**
     * #331: a file's, folder's, drive's, connection's or copy's row shows its two first actions and More, which opens
     * all of them as a menu; a row with only those two needs no More.
     */
    static List<Action> withMore(List<Action> all, Runnable menu)
    {
        if (all.size() <= 2)
        {
            return all;
        }
        List<Action> shown = new java.util.ArrayList<>(all.subList(0, 2));
        shown.add(new Action(MORE, "more", menu));
        return shown;
    }

    /** Every action as a menu beside the button that opens it, each with its icon (RULES §10). */
    static void menu(View beside, String name, List<Action> all)
    {
        String[] labels = new String[all.size()];
        String[] icons = new String[all.size()];
        for (int index = 0; index < labels.length; index++)
        {
            labels[index] = all.get(index).label;
            icons[index] = all.get(index).icon;
        }
        PreviewDialog.menu(beside.getContext(), beside, name, labels, icons, -1,
                           choice -> all.get(choice).run.run());
    }

    /** {@link #actionRow} with {@link #withMore}; the remote's Menu button and holding OK open the same menu. */
    void moreRow(LinearLayout column, String icon, String name, String line, String pill, List<Action> all)
    {
        View[] row = {null};
        Runnable menu = () -> {
            View more = row[0].findViewWithTag(MORE);
            menu(more == null ? row[0].findFocus() : more, name, all);
        };
        actionRow(column, icon, name, line, pill, withMore(all, menu), true);
        row[0] = column.getChildAt(column.getChildCount() - 1);
        ViewGroup buttons = (ViewGroup) row[0];
        for (int index = 0; index < buttons.getChildCount(); index++)
        {
            View button = buttons.getChildAt(index);
            if (!button.isFocusable())
            {
                continue;
            }
            button.setOnLongClickListener(held -> {
                menu.run();
                return true;
            });
            button.setOnKeyListener((pressed, key, event) -> {
                if (key == KeyEvent.KEYCODE_MENU && event.getAction() == KeyEvent.ACTION_UP)
                {
                    menu.run();
                }
                return key == KeyEvent.KEYCODE_MENU;
            });
        }
    }

    /** A button on a focused row. */
    static final class Action
    {
        final String label;
        final String icon;
        final Runnable run;

        Action(String label, String icon, Runnable run)
        {
            this.label = label;
            this.icon = icon;
            this.run = run;
        }
    }

    /** A row of figures: name and second line on the left, the figures in white on the right. */
    void statRow(LinearLayout column, String icon, String name, String line, String value, boolean first)
    {
        statRow(column, icon, name, line, value, "", first);
    }

    /** A section's plain sentence, straight under its heading and in line with it. */
    void note(LinearLayout column, String words)
    {
        TextView note = text(words, 13.5f, FilesPage.SECOND_LINE);
        note.setSingleLine(false);
        LayoutParams size = new LayoutParams(-2, -2);
        size.bottomMargin = SupernovaStyle.dp(context, 12);
        column.addView(note, size);
    }

    /** "1.4 TB", as sizes read everywhere in Files. */
    String size(long bytes)
    {
        return android.text.format.Formatter.formatShortFileSize(context, bytes);
    }

    /** One figure at the right of a fact row, stacked over a quieter word or count ("92 MB/s" over "average speed"). */
    static final class Figure
    {
        final String value;
        final String under;
        final int underColour;

        Figure(String value, String under, int underColour)
        {
            this.value = value;
            this.under = under;
            this.underColour = underColour;
        }
    }

    /**
     * One read-only fact row of Your Library (FILES.md, tv/22 v2): nothing focusable (Down / Up scroll the tab); the
     * value on the right is stacked over a quieter one ("1.4 TB" over "212 videos"), so sizes line up in one column.
     */
    void statRow(LinearLayout column, String icon, String name, String line, String value, String under,
                         boolean first)
    {
        LinearLayout row = statRow(column, icon, name, line, FilesPage.SECOND_LINE,
                                   new Figure(value, under, FilesPage.SECOND_LINE));
        if (first)
        {
            row.setTag("files.stat.first");
        }
    }

    /** A fact row with any number of figures; every one but the last starts from its own column. */
    LinearLayout statRow(LinearLayout column, String icon, String name, String line, int lineColour, Figure... figures)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(false);
        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        int pad = SupernovaStyle.dp(context, SIDE_DP);
        row.setPadding(pad, 0, pad, 0);
        TextView mark = new TextView(context);
        PreviewIcon.apply(mark, icon, 16);
        row.addView(mark, new LayoutParams(SupernovaStyle.dp(context, ICON_DP), -2));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(text(name, 18, Color.WHITE));
        words.addView(text(line, 13.5f, lineColour));
        row.addView(words, new LayoutParams(0, -2, 1));
        StringBuilder spoken = new StringBuilder(name);
        for (Figure figure : figures)
        {
            spoken.append(", ").append(figure.value);
            if (!figure.under.isEmpty())
            {
                spoken.append(", ").append(figure.under);
            }
            int width = figures.length == 1 ? -2 : SupernovaStyle.dp(context, FIGURE_DP);
            row.addView(stacked(figure), new LayoutParams(width, -2));
        }
        row.setContentDescription(spoken);
        Object previous = column.getChildCount() == 0 ? null : column.getChildAt(column.getChildCount() - 1).getTag();
        if (previous instanceof String && ((String) previous).startsWith(ROW))
        {
            // Faint row lines: a long read-only list of facts (FILES.md).
            View divider = new View(context);
            divider.setBackgroundColor(FilesPage.LINE);
            divider.setAlpha(0.5f);
            column.addView(divider, new LayoutParams(-1, Math.max(1, SupernovaStyle.dp(context, 1))));
        }
        row.setTag(ROW);
        column.addView(row, new LayoutParams(-1, SupernovaStyle.dp(context, ROW_HEIGHT_DP)));
        return row;
    }

    private LinearLayout stacked(Figure figure)
    {
        LinearLayout figures = new LinearLayout(context);
        figures.setOrientation(LinearLayout.VERTICAL);
        figures.setGravity(Gravity.END);
        TextView value = text(figure.value, 15, Color.WHITE);
        value.setGravity(Gravity.END);
        value.setFontFeatureSettings("tnum");
        value.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        figures.addView(value);
        if (!figure.under.isEmpty())
        {
            TextView quiet = text(figure.under, 13.5f, figure.underColour);
            quiet.setGravity(Gravity.END);
            quiet.setFontFeatureSettings("tnum");
            figures.addView(quiet);
        }
        return figures;
    }

    void divider(LinearLayout column)
    {
        int end = column instanceof LongColumn ? ((LongColumn) column).placed() : column.getChildCount();
        View above = end == 0 ? null : column.getChildAt(end - 1);
        Object previous = above == null ? null : above.getTag();
        if (HEADING.equals(previous))
        {
            LayoutParams size = (LayoutParams) above.getLayoutParams();
            size.bottomMargin = SupernovaStyle.dp(context, SupernovaStyle.HEADING_OVER_ROW_DP);
            above.setLayoutParams(size);
        }
        if (previous instanceof String && ((String) previous).startsWith(ROW))
        {
            View divider = new View(context);
            divider.setBackgroundColor(FilesPage.LINE);
            column.addView(divider, new LayoutParams(-1, Math.max(1, SupernovaStyle.dp(context, 1))));
        }
    }

    /** #322: a storage bar turns to dark ink with its row, or the white box would swallow it. */
    private static void bar(View row, boolean focused)
    {
        TransferRow.Bar bar = row.findViewWithTag(BAR);
        if (bar != null)
        {
            bar.onRow(focused);
        }
    }

    TextView text(String value, float size, int colour)
    {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    GradientDrawable outline(int colour)
    {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(SupernovaStyle.dp(context, 11));
        shape.setStroke(Math.max(1, SupernovaStyle.dp(context, 1)), colour);
        return shape;
    }

    GradientDrawable box(int colour)
    {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(SupernovaStyle.dp(context, 10));
        shape.setColor(colour);
        return shape;
    }
}
