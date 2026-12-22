package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.List;

/** The rows and headings of the Files page (RULES §5, §7), shared by its tabs. */
final class FileRows
{
    /** Names take a fixed width, so every pill sits in one column, focused or not (F29, F43; RULES §7). */
    static final int WORDS_DP = 330;
    static final int SIDE_DP = 20;
    static final int ICON_DP = 36;
    static final int PILL_DP = 140;
    static final String ROW = "files.row";
    /** Row height (mock-up network-files-tabs/39: 96px at 1080p). */
    static final int ROW_HEIGHT_DP = 48;

    private final Context context;

    FileRows(Context context)
    {
        this.context = context;
    }

    void heading(LinearLayout column, String title, String icon, boolean gapAbove)
    {
        TextView heading = text(title, 16, Color.WHITE);
        PreviewIcon.apply(heading, icon, 16);
        LayoutParams size = new LayoutParams(-2, -2);
        size.topMargin = gapAbove ? SupernovaStyle.dp(context, 32) : 0;
        size.bottomMargin = SupernovaStyle.dp(context, 13);
        column.addView(heading, size);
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
            second.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : FilesPage.SECOND_LINE);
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
            second.setTextColor(inside ? SupernovaStyle.FOCUS_TEXT : FilesPage.SECOND_LINE);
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
        row.setTag(column.findViewWithTag("files.row.first") == null ? "files.row.first" : ROW);
        column.addView(row, new LayoutParams(-1, SupernovaStyle.dp(context, ROW_HEIGHT_DP)));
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

    /**
     * One read-only fact row of Your Library (FILES.md, tv/22 v2): nothing focusable (Down / Up scroll the tab); the
     * value on the right is stacked over a quieter one ("1.4 TB" over "212 videos"), so sizes line up in one column.
     */
    void statRow(LinearLayout column, String icon, String name, String line, String value, String under,
                         boolean first)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(false);
        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        int pad = SupernovaStyle.dp(context, SIDE_DP);
        row.setPadding(pad, 0, pad, 0);
        row.setContentDescription(under.isEmpty() ? name + ", " + value : name + ", " + value + ", " + under);
        TextView mark = new TextView(context);
        PreviewIcon.apply(mark, icon, 16);
        row.addView(mark, new LayoutParams(SupernovaStyle.dp(context, ICON_DP), -2));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(text(name, 18, Color.WHITE));
        words.addView(text(line, 13.5f, FilesPage.SECOND_LINE));
        row.addView(words, new LayoutParams(0, -2, 1));
        LinearLayout figures = new LinearLayout(context);
        figures.setOrientation(LinearLayout.VERTICAL);
        figures.setGravity(Gravity.END);
        TextView figure = text(value, 15, Color.WHITE);
        figure.setGravity(Gravity.END);
        figure.setFontFeatureSettings("tnum");
        figure.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        figures.addView(figure);
        if (!under.isEmpty())
        {
            TextView quiet = text(under, 13.5f, FilesPage.SECOND_LINE);
            quiet.setGravity(Gravity.END);
            quiet.setFontFeatureSettings("tnum");
            figures.addView(quiet);
        }
        row.addView(figures, new LayoutParams(-2, -2));
        Object previous = column.getChildCount() == 0 ? null : column.getChildAt(column.getChildCount() - 1).getTag();
        if (previous instanceof String && ((String) previous).startsWith(ROW))
        {
            // Faint row lines: a long read-only list of facts (FILES.md).
            View divider = new View(context);
            divider.setBackgroundColor(FilesPage.LINE);
            divider.setAlpha(0.5f);
            column.addView(divider, new LayoutParams(-1, Math.max(1, SupernovaStyle.dp(context, 1))));
        }
        row.setTag(first ? "files.stat.first" : ROW);
        column.addView(row, new LayoutParams(-1, SupernovaStyle.dp(context, ROW_HEIGHT_DP)));
    }

    void divider(LinearLayout column)
    {
        Object previous = column.getChildCount() == 0 ? null : column.getChildAt(column.getChildCount() - 1).getTag();
        if (previous instanceof String && ((String) previous).startsWith(ROW))
        {
            View divider = new View(context);
            divider.setBackgroundColor(FilesPage.LINE);
            column.addView(divider, new LayoutParams(-1, Math.max(1, SupernovaStyle.dp(context, 1))));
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
