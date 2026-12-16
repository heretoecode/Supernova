package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The delete warning (owner, 20 Nov 2026; LIBRARY.md › Delete warnings, RULES §7b; `rows-captions/tv/16a`, `16`, `17`,
 * `18`), one for every place that deletes a title's files (library pages, Search, Details):
 * <ul>
 * <li>one file: "Deletes <b>file</b> (2160p · 58.2 GB) from <b>server</b>.";</li>
 * <li>several versions of a film: tick the ones to delete, Select all, the total, the button follows the ticks;</li>
 * <li>a show: the episodes grouped by season, four visible, Select all, the total.</li>
 * </ul>
 * Then **Clean Up** (clear viewing history: off; remove from Trakt history: off, only when Trakt is connected; delete
 * the folder if it is left empty: on) and the buttons, **Keep** focused first. "This can't be undone." shows only
 * while Delete is focused. Left-aligned throughout.
 */
public final class DeleteWarning
{
    /** One file the warning may delete. */
    public static final class File
    {
        public final Uri uri;
        public final String name;
        /** "2160p · HDR10 · Dolby Atmos" (the first three facts the file has), may be empty. */
        public final String facts;
        /** The server or drive ("Home server", "This device"). */
        public final String place;
        public final long bytes;
        /** Shows only: "S1 E1 · The Long Tide", and its season number for the grouping. */
        public String episode = "";
        public int season = -1;
        /** False for a video file in the show's folders that the library doesn't know (the "Not in library" pill). */
        public boolean inLibrary = true;
        boolean ticked = true;

        public File(Uri uri, String name, String facts, String place, long bytes)
        {
            this.uri = uri;
            this.name = name == null ? "" : name;
            this.facts = facts == null ? "" : facts;
            this.place = place == null ? "" : place;
            this.bytes = bytes;
        }
    }

    /** What the user chose. */
    public interface Choice
    {
        void delete(List<Uri> files, boolean clearHistory, boolean removeFromTrakt, boolean deleteEmptyFolder);
    }

    static final int VISIBLE_EPISODES = 4;

    private final Context context;
    private final String title;
    private final boolean show;
    private final List<File> files;
    private final boolean trakt;
    private final Choice choice;
    private Dialog dialog;
    private TextView total;
    private TextView deleteButton;
    private View selectAll;
    private boolean selectAllOn = true;
    private final boolean[] cleanUp = {false, false, true};
    private final List<View> ticks = new ArrayList<>();

    private DeleteWarning(Context context, String title, boolean show, List<File> files, boolean trakt, Choice choice)
    {
        this.context = context;
        this.title = title;
        this.show = show;
        this.files = files;
        this.trakt = trakt;
        this.choice = choice;
    }

    /** Shows the warning; {@code trakt} when Trakt is connected (its Clean Up row shows). */
    public static Dialog show(Context context, String title, boolean show, List<File> files, boolean trakt,
                              Choice choice)
    {
        DeleteWarning warning = new DeleteWarning(context, title, show, files, trakt, choice);
        return warning.build();
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }

    /** RULES §5: lines between selectable rows are faint, about 8% white. */
    static final int ROW_LINE = 0x14FFFFFF;
    /** R99: the gap kept between the warning and the screen's foot. */
    static final int FOOT_DP = 12;
    static final int WIDTH_DP = 450;
    static final int PAD_DP = 22;

    /**
     * R99 (owner, 231927): the warning ran off the top and bottom of the screen. Built to `rows-captions/tv/18`: the
     * heading "Delete <title>?" with the bin, Select all as one switch, four episodes with the list's arrows (fewer when
     * there are fewer), Clean Up, then the total, then the buttons; it sits under the top bar and never past the foot.
     */
    private Dialog build()
    {
        dialog = PreviewDialog.create(context, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("delete.warning");
        panel.setPadding(dp(PAD_DP), dp(18), dp(PAD_DP), dp(16));
        panel.setBackground(SupernovaStyle.glass(context));
        panel.addView(heading());
        boolean several = files.size() != 1 || show;
        if (!several)
        {
            File only = files.get(0);
            panel.addView(spaced(text(oneLine(only), 13), 10));
            panel.addView(spaced(soft("Its own subtitle and .nfo files go with it; anything else in the folder stays."),
                                 4));
        }
        else
        {
            panel.addView(spaced(text(show ? new SpannableStringBuilder(
                                                 "Tick the episodes to delete, including any not yet in your library.")
                                           : bold("You have ", files.size() + " versions",
                                                  ". Tick the ones to delete."), 13), 10));
            selectAll = switchRow("delete.select.all", null, "Select all", true, on -> {
                selectAllOn = on;
                for (File file : files)
                {
                    file.ticked = on;
                }
                refreshTicks();
            });
            panel.addView(spaced(selectAll, 8));
            panel.addView(spaced(list(), 4));
        }
        panel.addView(spaced(SupernovaStyle.groupHeading(context, "Clean Up", 12), 10));
        List<View> cleanUpRows = new ArrayList<>();
        cleanUpRows.add(switchRow("delete.cleanup.history", "history", "Also clear viewing history in Supernova",
                                  cleanUp[0], on -> cleanUp[0] = on));
        if (trakt)
        {
            cleanUpRows.add(switchRow("delete.cleanup.trakt", "trakt", "Also remove it from your Trakt history",
                                      cleanUp[1], on -> cleanUp[1] = on));
        }
        cleanUpRows.add(switchRow("delete.cleanup.folder", "folder", "Delete the folder if it's left empty",
                                  cleanUp[2], on -> cleanUp[2] = on));
        for (int i = 0; i < cleanUpRows.size(); i++)
        {
            if (i > 0)
            {
                panel.addView(line());
            }
            panel.addView(cleanUpRows.get(i));
        }
        if (several)
        {
            total = text("", 13);
            total.setTag("delete.total");
            panel.addView(spaced(total, 12));
            panel.addView(spaced(soft(show ? "An episode's own subtitle files go with it; anything else in the folders"
                                             + " stays."
                                           : "Each file's own subtitle and .nfo files go with it; anything else in the"
                                             + " folder stays."), 2));
        }
        panel.addView(spaced(buttons(), 14));
        refreshTicks();
        int top = TvLayout.heroTop(context);
        int room = context.getResources().getDisplayMetrics().heightPixels - top - dp(FOOT_DP);
        CappedScroll scroll = new CappedScroll(context, room, null);
        scroll.setTag("delete.scroll");
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(panel);
        dialog.setContentView(scroll);
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            android.view.WindowManager.LayoutParams at = window.getAttributes();
            at.y = top;
            window.setAttributes(at);
            window.setLayout(dp(WIDTH_DP), -2);
        }
        dialog.show();
        View keep = panel.findViewWithTag("delete.keep");
        if (keep != null)
        {
            keep.requestFocus();
        }
        return dialog;
    }

    /** The bin, then "Delete <title>?" (R99: never "Delete every episode of …", which wrapped). */
    private View heading()
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView bin = new ImageView(context);
        bin.setImageDrawable(new PreviewIcon("delete"));
        row.addView(bin, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView words = text(headingWords(title), 18);
        words.setTag("delete.heading");
        words.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.setSingleLine(true);
        words.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(0, -2, 1);
        after.leftMargin = dp(10);
        row.addView(words, after);
        return row;
    }

    /** "Delete Greenwood?", for a film or a show alike. */
    static String headingWords(String title)
    {
        return "Delete " + title + "?";
    }

    /** A faint line between two selectable rows (RULES §5), never under the last. */
    private View line()
    {
        View line = new View(context);
        line.setTag("delete.line");
        line.setBackgroundColor(ROW_LINE);
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.5f))));
        return line;
    }

    /**
     * A scroll that is only as tall as it needs, up to a cap: a fixed height, or (for the episodes) the height down to
     * the fourth row, so two episodes leave no empty gap and twelve show four with the arrows.
     */
    static final class CappedScroll extends ScrollView
    {
        private final int cap;
        private final java.util.function.IntSupplier rows;

        CappedScroll(Context context, int cap, java.util.function.IntSupplier rows)
        {
            super(context);
            this.cap = cap;
            this.rows = rows;
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec)
        {
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int wanted = getMeasuredHeight();
            int limit = rows == null ? cap : rows.getAsInt();
            if (limit > 0 && wanted > limit)
            {
                wanted = limit;
            }
            setMeasuredDimension(getMeasuredWidth(), wanted);
        }
    }

    /** The height of the list down to the end of its {@code count}th file row (season headings and lines count). */
    static int heightTo(LinearLayout rows, int count)
    {
        int height = 0;
        int seen = 0;
        for (int i = 0; i < rows.getChildCount(); i++)
        {
            View child = rows.getChildAt(i);
            LinearLayout.LayoutParams size = (LinearLayout.LayoutParams) child.getLayoutParams();
            height += child.getMeasuredHeight() + size.topMargin + size.bottomMargin;
            if (child.getTag() instanceof String && ((String) child.getTag()).startsWith("delete.file:")
                && ++seen == count)
            {
                return height;
            }
        }
        return 0;
    }

    /** "Deletes <b>Anora.2024.2160p.mkv</b> (2160p · 58.2 GB) from <b>Home server</b>." */
    static CharSequence oneLine(File file)
    {
        SpannableStringBuilder line = new SpannableStringBuilder("Deletes ");
        int start = line.length();
        line.append(file.name);
        line.setSpan(new StyleSpan(Typeface.BOLD), start, line.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        String facts = joined(firstFact(file.facts), size(file.bytes));
        if (!facts.isEmpty())
        {
            line.append(" (").append(facts).append(")");
        }
        if (!file.place.isEmpty())
        {
            line.append(" from ");
            start = line.length();
            line.append(file.place);
            line.setSpan(new StyleSpan(Typeface.BOLD), start, line.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return line.append(".");
    }

    /** "Deletes <b>2 files · 72.3 GB</b>." */
    static CharSequence totalLine(List<File> files)
    {
        int count = 0;
        long bytes = 0;
        for (File file : files)
        {
            if (file.ticked)
            {
                count++;
                bytes += Math.max(0, file.bytes);
            }
        }
        String what = count + (count == 1 ? " file" : " files") + (bytes > 0 ? " · " + size(bytes) : "");
        return bold("Deletes ", what, ".");
    }

    /** The button's words follow the ticks: "Delete file", "Delete 2 files". */
    static String deleteWords(List<File> files, boolean show)
    {
        int count = 0;
        for (File file : files)
        {
            if (file.ticked)
            {
                count++;
            }
        }
        if (files.size() == 1 && !show)
        {
            return "Delete file";
        }
        return count == 1 ? "Delete 1 file" : "Delete " + count + " files";
    }

    /** "58.2 GB", "700 MB"; empty when unknown. */
    static String size(long bytes)
    {
        if (bytes <= 0)
        {
            return "";
        }
        double gb = bytes / 1_000_000_000d;
        if (gb >= 1)
        {
            return String.format(Locale.ROOT, "%.1f GB", gb);
        }
        return Math.max(1, Math.round(bytes / 1_000_000d)) + " MB";
    }

    private static String firstFact(String facts)
    {
        String[] parts = facts.split(" · ");
        return parts.length == 0 ? "" : parts[0].trim();
    }

    private static String joined(String... parts)
    {
        List<String> kept = new ArrayList<>();
        for (String part : parts)
        {
            if (part != null && !part.isEmpty())
            {
                kept.add(part);
            }
        }
        return android.text.TextUtils.join(" · ", kept);
    }

    private static SpannableStringBuilder bold(String before, String strong, String after)
    {
        SpannableStringBuilder text = new SpannableStringBuilder(before);
        int start = text.length();
        text.append(strong);
        text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text.append(after);
    }

    /** The versions or episodes, each with the app's tick; shows grouped by season, four episodes visible. */
    private View list()
    {
        LinearLayout rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setTag("delete.rows");
        int lastSeason = Integer.MIN_VALUE;
        boolean previousRow = false;
        for (File file : files)
        {
            if (show && file.season != lastSeason)
            {
                lastSeason = file.season;
                rows.addView(seasonHeading(file.season, rows.getChildCount() == 0 ? 0 : 10));
                previousRow = false;
            }
            if (previousRow)
            {
                rows.addView(line());
            }
            rows.addView(fileRow(file));
            previousRow = true;
        }
        if (!show)
        {
            return rows;
        }
        CappedScroll scroll = new CappedScroll(context, 0, () -> heightTo(rows, VISIBLE_EPISODES));
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setTag("delete.episodes");
        scroll.addView(rows);
        // The list's arrows sit in the panel's right margin, beside the rows (LIBRARY.md, `18`).
        android.widget.FrameLayout frame = new android.widget.FrameLayout(context);
        android.widget.FrameLayout.LayoutParams inside = new android.widget.FrameLayout.LayoutParams(-1, -2);
        inside.rightMargin = dp(PAD_DP);
        frame.addView(scroll, inside);
        frame.addView(new com.archos.mediacenter.video.leanback.files.ScrollArrows(context, scroll, dp(PAD_DP)),
                      new android.widget.FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(-1, -2);
        wide.rightMargin = -dp(PAD_DP);
        frame.setLayoutParams(wide);
        return frame;
    }

    private View seasonHeading(int season, int topDp)
    {
        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(10), 0, dp(10), dp(2));
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(new PreviewIcon("list"));
        heading.addView(mark, new LinearLayout.LayoutParams(dp(11), dp(11)));
        TextView words = text(season > 0 ? "Season " + season : "Other episodes", 11);
        words.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(-2, -2);
        after.leftMargin = dp(6);
        heading.addView(words, after);
        return spaced(heading, topDp);
    }

    private View fileRow(File file)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setTag("delete.file:" + file.name);
        row.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        String first = show ? (file.episode.isEmpty() ? file.name : file.episode)
                            : file.facts.isEmpty() ? file.name : file.facts;
        String second = show ? joined(file.facts, size(file.bytes))
                             : joined(file.facts.isEmpty() ? "" : file.name, file.place, size(file.bytes));
        TextView line1 = text(first, 13);
        line1.setTag("first");
        TextView line2 = text(second, 10);
        line2.setTag("second");
        words.addView(line1);
        words.addView(line2);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        if (!file.inLibrary)
        {
            // LIBRARY.md: files the library doesn't know carry a Not in library pill between the text and the tick
            // (outline = information, RULES §3).
            TextView pill = text("Not in library", 10);
            pill.setTag("delete.notInLibrary");
            pill.setPadding(dp(8), dp(2), dp(8), dp(2));
            android.graphics.drawable.GradientDrawable outline = new android.graphics.drawable.GradientDrawable();
            outline.setCornerRadius(dp(10));
            outline.setStroke(Math.max(1, dp(1)), 0xB3FFFFFF);
            pill.setBackground(outline);
            LinearLayout.LayoutParams pillSize = new LinearLayout.LayoutParams(-2, -2);
            pillSize.leftMargin = dp(12);
            pillSize.rightMargin = dp(12);
            row.addView(pill, pillSize);
        }
        ImageView tick = new ImageView(context);
        tick.setTag("tick");
        row.addView(tick, new LinearLayout.LayoutParams(dp(16), dp(16)));
        row.setTag(com.archos.mediacenter.video.R.id.panel_button_picked, file);
        row.setOnClickListener(v -> {
            file.ticked = !file.ticked;
            boolean all = true;
            for (File each : files)
            {
                all &= each.ticked;
            }
            selectAllOn = all;
            refreshTicks();
        });
        row.setOnFocusChangeListener((v, has) -> paintRow(row, has, file.ticked));
        ticks.add(row);
        return spaced(row, 0);
    }

    private void paintRow(LinearLayout row, boolean focused, boolean ticked)
    {
        row.setBackground(focused ? SupernovaStyle.rounded(context, SupernovaStyle.FOCUS_FILL,
                                                           SupernovaStyle.SMALL_BOX_RADIUS_DP) : null);
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        TextView first = row.findViewWithTag("first");
        TextView second = row.findViewWithTag("second");
        first.setTextColor(ink);
        second.setTextColor(focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : SupernovaStyle.TEXT_SECONDARY);
        ImageView tick = row.findViewWithTag("tick");
        PreviewIcon mark = new PreviewIcon("check");
        mark.setColorFilter(new android.graphics.PorterDuffColorFilter(ink, android.graphics.PorterDuff.Mode.SRC_IN));
        tick.setImageDrawable(ticked ? mark : null);
        row.setContentDescription(first.getText() + (ticked ? ", ticked" : ", not ticked"));
    }

    private void refreshTicks()
    {
        for (View row : ticks)
        {
            File file = (File) row.getTag(com.archos.mediacenter.video.R.id.panel_button_picked);
            paintRow((LinearLayout) row, row.isFocused(), file.ticked);
        }
        if (selectAll != null)
        {
            ((Runnable) selectAll.getTag(com.archos.mediacenter.video.R.id.panel_button_picked)).run();
        }
        if (total != null)
        {
            total.setText(totalLine(files));
        }
        if (deleteButton != null)
        {
            deleteButton.setText(deleteWords(files, show));
            boolean any = false;
            for (File file : files)
            {
                any |= file.ticked;
            }
            deleteButton.setEnabled(any);
            deleteButton.setAlpha(any ? 1f : .4f);
        }
    }

    /** A switch row (RULES §8); OK flips it. Its tag holds a refresh for Select all. */
    private View switchRow(String tag, String icon, String label, boolean on, java.util.function.Consumer<Boolean> set)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setClickable(true);
        row.setPadding(dp(10), dp(5), dp(10), dp(5));
        ImageView mark = new ImageView(context);
        if (icon != null)
        {
            row.addView(mark, new LinearLayout.LayoutParams(dp(15), dp(15)));
        }
        TextView name = text(label, 13);
        LinearLayout.LayoutParams nameSize = new LinearLayout.LayoutParams(0, -2, 1);
        nameSize.leftMargin = icon == null ? 0 : dp(10);
        row.addView(name, nameSize);
        ImageView knob = new ImageView(context);
        row.addView(knob, new LinearLayout.LayoutParams(dp(30), dp(18)));
        boolean[] state = {on};
        Runnable paint = () -> {
            if (selectAll == row)
            {
                state[0] = selectAllOn;
            }
            boolean focused = row.isFocused();
            row.setBackground(focused ? SupernovaStyle.rounded(context, SupernovaStyle.FOCUS_FILL,
                                                               SupernovaStyle.SMALL_BOX_RADIUS_DP) : null);
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            if (icon != null)
            {
                PreviewIcon glyph = new PreviewIcon(icon);
                glyph.setColorFilter(new android.graphics.PorterDuffColorFilter(
                    ink, android.graphics.PorterDuff.Mode.SRC_IN));
                mark.setImageDrawable(glyph);
            }
            name.setTextColor(ink);
            knob.setImageDrawable(StandardSwitchDrawable.snapshot(context, state[0], focused));
            row.setContentDescription(label + ", " + (state[0] ? "On" : "Off"));
        };
        row.setTag(com.archos.mediacenter.video.R.id.panel_button_picked, paint);
        row.setOnFocusChangeListener((v, has) -> paint.run());
        row.setOnClickListener(v -> {
            state[0] = !state[0];
            set.accept(state[0]);
            paint.run();
        });
        paint.run();
        return row;
    }

    /** Keep (focused first) · Delete; "This can't be undone." beside Delete only while it is focused. */
    private View buttons()
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        boolean several = show || files.size() > 1;
        TextView keep = TvButton.create(context, several ? "Keep files" : "Keep file", dialog::dismiss, false);
        keep.setTag("delete.keep");
        row.addView(keep);
        deleteButton = TvButton.create(context, deleteWords(files, show), this::confirm, false);
        deleteButton.setTag("delete.confirm");
        deleteButton.setTextColor(SupernovaStyle.destructiveContent());
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(10);
        row.addView(deleteButton, gap);
        TextView undone = text("This can't be undone.", 13);
        undone.setTag("delete.undone");
        undone.setTextColor(Color.WHITE);
        undone.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams undoneAt = new LinearLayout.LayoutParams(-2, -2);
        undoneAt.leftMargin = dp(14);
        row.addView(undone, undoneAt);
        View.OnFocusChangeListener look = deleteButton.getOnFocusChangeListener();
        deleteButton.setOnFocusChangeListener((v, has) -> {
            if (look != null)
            {
                look.onFocusChange(v, has);
            }
            undone.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
        });
        return row;
    }

    private void confirm()
    {
        List<Uri> chosen = new ArrayList<>();
        for (File file : files)
        {
            if (file.ticked)
            {
                chosen.add(file.uri);
            }
        }
        if (chosen.isEmpty())
        {
            return;
        }
        dialog.dismiss();
        choice.delete(chosen, cleanUp[0], trakt && cleanUp[1], cleanUp[2]);
    }

    private TextView text(CharSequence words, int size)
    {
        TextView text = new TextView(context);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(Color.WHITE);
        text.setIncludeFontPadding(false);
        text.setLineSpacing(dp(3), 1f);
        return text;
    }

    private TextView soft(String words)
    {
        TextView text = text(words, 13);
        text.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        return text;
    }

    private View spaced(View view, int topDp)
    {
        LinearLayout.LayoutParams size = view.getLayoutParams() instanceof LinearLayout.LayoutParams
            ? (LinearLayout.LayoutParams) view.getLayoutParams() : new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(topDp);
        view.setLayoutParams(size);
        return view;
    }
}
