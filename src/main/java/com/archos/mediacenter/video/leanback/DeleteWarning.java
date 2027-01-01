package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The delete warning (owner, 20 Nov 2026; LIBRARY.md › Delete warnings, RULES §7b; `rows-captions/tv/17`, `18`,
 * `details-v3/tv/21`, `28`), one for every place that deletes a title's files (library pages, Search, Details):
 * <ul>
 * <li>one file: its name on a line of its own, its facts, size and place under it;</li>
 * <li>several versions of a title: tick the ones to delete, Select all, the total, the button follows the ticks;</li>
 * <li>a show or a season: the episodes grouped by season, four visible, Select all, the total;</li>
 * <li>one episode on Details: which earlier ones go with it ({@link EarlierEpisodes}).</li>
 * </ul>
 * Then **Clean Up** (clear viewing history: off; remove from Trakt history: off, only when Trakt is connected; delete
 * the folder if it is left empty: on, only where a folder could go) and the buttons, **Keep** focused first. "This
 * can't be undone." shows only while Delete is focused. Left-aligned throughout.
 */
final class DeleteWarning
{
    /** One file the warning may delete. */
    static final class File
    {
        final Uri uri;
        final String name;
        /** "2160p · HDR10 · Dolby Atmos" (the first three facts the file has), may be empty. */
        final String facts;
        /** The server or drive ("Home server", "This device"). */
        final String place;
        final long bytes;
        /** Episodes only: "S1 E1 · The Long Tide", and its season number for the grouping. */
        String episode = "";
        int season = -1;
        /** False for a video file in the show's folders that the library doesn't know (the "Not in library" pill). */
        boolean inLibrary = true;
        /** As the library has it; null for a file it doesn't know. */
        Video video;
        boolean ticked = true;

        File(Uri uri, String name, String facts, String place, long bytes)
        {
            this.uri = uri;
            this.name = name == null ? "" : name;
            this.facts = facts == null ? "" : facts;
            this.place = place == null ? "" : place;
            this.bytes = bytes;
        }
    }

    /**
     * What is asked.
     *
     * @param title "Delete <title>?"
     * @param show the files are the episodes of a show or a season
     * @param earlier which earlier episodes may go too; empty when that isn't asked
     * @param trakt whether Trakt is connected
     * @param folders whether a folder could go with these files
     * @param services what else is to be told (#365)
     */
    record Question(String title, boolean show, List<File> files, List<EarlierEpisodes.Step> earlier, boolean trakt,
                    boolean folders, Services services)
    {
        Question(String title, boolean show, List<File> files, List<EarlierEpisodes.Step> earlier, boolean trakt,
                 boolean folders)
        {
            this(title, show, files, earlier, trakt, folders, Services.NONE);
        }
    }

    /**
     * #365, `ideas-v1/tv/05`: the title's other places.
     *
     * @param server "Radarr" or "Sonarr", when it can be told to stop looking for the title; else null
     * @param stop whether it is told unless the switch is moved
     * @param watchlist whether the title may be on a Trakt watchlist
     * @param undo the files go only once an Undo notice has run out
     */
    record Services(String server, boolean stop, boolean watchlist, boolean undo)
    {
        static final Services NONE = new Services(null, false, false, false);
    }

    /** What was chosen. */
    record Answer(List<File> files, boolean clearHistory, boolean removeFromTrakt, boolean deleteEmptyFolders,
                  boolean stopLooking, boolean offWatchlist)
    {
    }

    static final int VISIBLE_EPISODES = 4;

    private final Context context;
    private final Question asked;
    private final List<File> files;
    private final Consumer<Answer> answer;
    private Dialog dialog;
    private TextView total;
    private TextView keepButton;
    private TextView deleteButton;
    private TextView traktWords;
    private View selectAll;
    private boolean selectAllOn = true;
    private int step;
    private boolean clearHistory;
    private boolean removeFromTrakt;
    private boolean deleteEmptyFolders;
    private boolean stopLooking;
    private boolean offWatchlist;
    private final List<View> ticks = new ArrayList<>();

    private DeleteWarning(Context context, Question asked, Consumer<Answer> answer)
    {
        this.context = context;
        this.asked = asked;
        this.answer = answer;
        files = asked.files();
        step = EarlierEpisodes.first(asked.earlier());
        deleteEmptyFolders = asked.folders();
        stopLooking = asked.services().stop();
    }

    /** Asks; {@code answer} is only called when Delete is pressed. */
    static Dialog show(Context context, Question asked, Consumer<Answer> answer)
    {
        return new DeleteWarning(context, asked, answer).build();
    }

    /** All that goes if Delete is pressed now. */
    private List<File> chosen()
    {
        List<File> chosen = new ArrayList<>(files);
        chosen.removeIf(file -> !file.ticked);
        chosen.addAll(others());
        return chosen;
    }

    /** The earlier episodes' files that go too. */
    private List<File> others()
    {
        return asked.earlier().isEmpty() ? List.of() : asked.earlier().get(step).files();
    }

    /** One file and nothing else, now: what there is to say names no numbers. */
    private boolean oneFile()
    {
        return !several() && others().isEmpty();
    }

    /** Whether there is a list to tick. */
    private boolean several()
    {
        return files.size() != 1 || asked.show();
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
    private static final int ROW_PAD_DP = 10;
    private static final int ROW_ICON_DP = 15;
    private static final int ROW_GAP_DP = 10;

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
        panel.setPadding(dp(PAD_DP), dp(14), dp(PAD_DP), dp(12));
        panel.setBackground(SupernovaStyle.glass(context));
        panel.addView(heading());
        if (several())
        {
            panel.addView(spaced(text(asked.show() ? "Tick the episodes to delete, including any not yet in your library."
                                                   : bold("You have ", files.size() + " copies",
                                                          ". Tick the ones to delete."), 13), 8));
            selectAll = switchRow("delete.select.all", null, "Select all", true, on -> {
                selectAllOn = on;
                for (File file : files)
                {
                    file.ticked = on;
                }
                refresh();
            });
            panel.addView(spaced(selectAll, 6));
            if (!asked.show())
            {
                panel.addView(SupernovaStyle.groupHeading(context, "Delete Which Copy?", 12));
            }
            panel.addView(spaced(list(), 4));
        }
        else
        {
            onlyFile(panel);
        }
        if (!asked.earlier().isEmpty())
        {
            panel.addView(SupernovaStyle.groupHeading(context, "Earlier Episodes", 12));
            panel.addView(alsoDelete());
            total = small("", 12);
            LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-1, -2);
            under.leftMargin = dp(ROW_PAD_DP + ROW_ICON_DP + ROW_GAP_DP);
            total.setLayoutParams(under);
            panel.addView(spaced(total, 2));
        }
        cleanUp(panel);
        if (several() && asked.earlier().isEmpty())
        {
            total = text("", 13);
            panel.addView(spaced(total, 8));
            panel.addView(spaced(soft(asked.show() ? "An episode's own subtitle files go with it; anything else in the"
                                                       + " folders stays."
                                                   : "Each file's own subtitle and .nfo files go with it; anything else"
                                                       + " in the folder stays."), 2));
        }
        if (total != null)
        {
            total.setTag("delete.total");
        }
        panel.addView(spaced(buttons(), 10));
        refresh();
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
        keepButton.requestFocus();
        return dialog;
    }

    /**
     * `details-v3/tv/21`: the name on a line of its own, so no word is left alone on the next, then what it is and
     * where it lives.
     */
    private void onlyFile(LinearLayout panel)
    {
        File file = files.get(0);
        TextView name = text(file.name, 13);
        name.setTag("delete.name");
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        panel.addView(spaced(name, 10));
        TextView facts = small(factsLine(file), 12);
        facts.setTag("delete.facts");
        panel.addView(spaced(facts, 4));
        if (asked.earlier().isEmpty())
        {
            TextView companions =
                small("Its own subtitle and .nfo files go with it; anything else in the folder stays.", 11.5f);
            companions.setTag("delete.companions");
            panel.addView(spaced(companions, 4));
        }
    }

    /** "2160p · HDR10 · Dolby Atmos · 18.7 GB · Media server"; an episode says first which one it is. */
    static String factsLine(File file)
    {
        String which = file.episode.isEmpty() ? "" : file.episode.split(" · ")[0];
        return joined(which, file.facts, size(file.bytes), file.place);
    }

    private void cleanUp(LinearLayout panel)
    {
        panel.addView(SupernovaStyle.groupHeading(context, "Clean Up", 12));
        Services services = asked.services();
        if (services.server() != null)
        {
            panel.addView(switchRow("delete.cleanup.server", "search",
                                    "Tell " + services.server() + " to stop looking for " + them(), stopLooking,
                                    on -> stopLooking = on));
            panel.addView(line());
        }
        panel.addView(switchRow("delete.cleanup.history", "history", "Also clear viewing history in Supernova",
                                clearHistory, on -> clearHistory = on));
        if (asked.trakt())
        {
            View row = switchRow("delete.cleanup.trakt", "trakt", traktLabel(), removeFromTrakt,
                                 on -> removeFromTrakt = on);
            traktWords = row.findViewWithTag("label");
            panel.addView(line());
            panel.addView(row);
        }
        if (services.watchlist())
        {
            panel.addView(line());
            panel.addView(switchRow("delete.cleanup.watchlist", "bookmark", "Also take it off your Trakt watchlist",
                                    offWatchlist, on -> offWatchlist = on));
        }
        if (asked.folders())
        {
            panel.addView(line());
            panel.addView(switchRow("delete.cleanup.folder", "folder", "Delete the folder if it's left empty",
                                    deleteEmptyFolders, on -> deleteEmptyFolders = on));
        }
    }

    private String traktLabel()
    {
        return "Also remove " + (others().isEmpty() ? "it" : "them") + " from your Trakt history";
    }

    /** One title, or the episodes of one. */
    private String them()
    {
        return asked.show() || !asked.earlier().isEmpty() ? "them" : "it";
    }

    /**
     * `details-v3/tv/28`: more than two choices, so one value stepped with Left / Right (RULES §8); OK moves on and
     * goes round.
     */
    private View alsoDelete()
    {
        LinearLayout row = row("delete.earlier");
        ImageView mark = new ImageView(context);
        row.addView(mark, new LinearLayout.LayoutParams(dp(ROW_ICON_DP), dp(ROW_ICON_DP)));
        TextView label = text("Also delete", 13);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = dp(ROW_GAP_DP);
        row.addView(label, beside);
        TextView value = text("", 13);
        value.setTag("delete.earlier.value");
        value.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        value.setSingleLine(true);
        row.addView(value, new LinearLayout.LayoutParams(-2, -2));
        Runnable paint = () -> {
            int ink = ink(row);
            mark.setImageDrawable(icon("ticked-list", ink));
            label.setTextColor(ink);
            value.setTextColor(ink);
            String words = asked.earlier().get(step).words();
            SpannableString stepped = new SpannableString("‹  " + words + "  ›");
            int arrows = row.isFocused() ? ink : FloatingPanel.ARROW_REST;
            stepped.setSpan(new ForegroundColorSpan(arrows), 0, 1, 0);
            stepped.setSpan(new ForegroundColorSpan(arrows), stepped.length() - 1, stepped.length(), 0);
            value.setText(stepped);
            row.setContentDescription(label.getText() + ", " + words);
        };
        int last = asked.earlier().size() - 1;
        row.setOnFocusChangeListener((v, has) -> paint.run());
        row.setOnClickListener(v -> step(step == last ? 0 : step + 1, paint));
        row.setOnKeyListener((v, key, event) -> {
            boolean left = key == KeyEvent.KEYCODE_DPAD_LEFT;
            if (!left && key != KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN)
            {
                step(Math.max(0, Math.min(last, left ? step - 1 : step + 1)), paint);
            }
            return true;
        });
        paint.run();
        return row;
    }

    private void step(int to, Runnable paint)
    {
        step = to;
        paint.run();
        refresh();
    }

    /** The bin, then "Delete <title>?" (R99: never "Delete every episode of …", which wrapped). */
    private View heading()
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView bin = new ImageView(context);
        bin.setImageDrawable(new PreviewIcon("delete"));
        row.addView(bin, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView words = text(headingWords(asked.title()), 18);
        words.setTag("delete.heading");
        words.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.setSingleLine(true);
        words.setEllipsize(TextUtils.TruncateAt.END);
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

    /** "2 files · 72.3 GB". */
    static String count(List<File> files)
    {
        long bytes = 0;
        for (File file : files)
        {
            bytes += Math.max(0, file.bytes);
        }
        return files.size() + (files.size() == 1 ? " file" : " files") + (bytes > 0 ? " · " + size(bytes) : "");
    }

    /** The button's words follow what is chosen: "Delete file", "Delete 2 files". */
    static String deleteWords(int chosen, boolean oneFile)
    {
        return oneFile ? "Delete file" : chosen == 1 ? "Delete 1 file" : "Delete " + chosen + " files";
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
        return TextUtils.join(" · ", kept);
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
        List<Uri> places = new ArrayList<>();
        files.forEach(file -> places.add(file.uri));
        List<String> icons = asked.show() ? List.of() : CopyRows.icons(places);
        for (File file : files)
        {
            if (asked.show() && file.season != lastSeason)
            {
                lastSeason = file.season;
                rows.addView(seasonHeading(file.season, rows.getChildCount() == 0 ? 0 : 10));
                previousRow = false;
            }
            if (previousRow)
            {
                rows.addView(line());
            }
            rows.addView(fileRow(file, icons.isEmpty() ? null : icons.get(files.indexOf(file))));
            previousRow = true;
        }
        if (!asked.show())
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
        TextView words = text(season == 0 ? "Specials" : "Season " + season, 11);
        words.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        LinearLayout.LayoutParams after = new LinearLayout.LayoutParams(-2, -2);
        after.leftMargin = dp(6);
        heading.addView(words, after);
        return spaced(heading, topDp);
    }

    /** A second copy of an episode in the list: its place tells it from the other. */
    private boolean twin(File file)
    {
        return files.stream().filter(other -> other.episode.equals(file.episode)).count() > 1;
    }

    /** @param place the icon of where a copy lives (#315); null in a show's list */
    private View fileRow(File file, String place)
    {
        LinearLayout row = row("delete.file:" + file.name);
        row.setPadding(dp(ROW_PAD_DP), dp(3), dp(ROW_PAD_DP), dp(3));
        if (place != null)
        {
            ImageView mark = new ImageView(context);
            mark.setTag("place");
            mark.setContentDescription(place);
            row.addView(mark, new LinearLayout.LayoutParams(dp(ROW_ICON_DP), dp(ROW_ICON_DP)));
        }
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        String first = asked.show() ? file.episode : file.facts.isEmpty() ? file.name : file.facts;
        String second = asked.show() ? joined(file.facts, size(file.bytes), twin(file) ? file.place : "")
                                     : joined(size(file.bytes), file.place);
        TextView line1 = text(first, 13);
        line1.setTag("first");
        TextView line2 = text(second, 10);
        line2.setTag("second");
        words.addView(line1);
        words.addView(line2);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = place == null ? 0 : dp(ROW_GAP_DP);
        row.addView(words, beside);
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
        row.setTag(R.id.panel_button_picked, file);
        row.setOnClickListener(v -> {
            file.ticked = !file.ticked;
            boolean all = true;
            for (File each : files)
            {
                all &= each.ticked;
            }
            selectAllOn = all;
            refresh();
        });
        row.setOnFocusChangeListener((v, has) -> paintRow(row, file.ticked));
        ticks.add(row);
        return spaced(row, 0);
    }

    private void paintRow(LinearLayout row, boolean ticked)
    {
        int ink = ink(row);
        TextView first = row.findViewWithTag("first");
        TextView second = row.findViewWithTag("second");
        first.setTextColor(ink);
        second.setTextColor(row.isFocused() ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS : SupernovaStyle.TEXT_SECONDARY);
        ImageView place = row.findViewWithTag("place");
        if (place != null)
        {
            place.setImageDrawable(icon(place.getContentDescription().toString(), ink));
        }
        ImageView tick = row.findViewWithTag("tick");
        tick.setImageDrawable(ticked ? icon("check", ink) : null);
        row.setContentDescription(first.getText() + (ticked ? ", ticked" : ", not ticked"));
    }

    /** Everything that follows what is chosen. */
    private void refresh()
    {
        for (View row : ticks)
        {
            paintRow((LinearLayout) row, ((File) row.getTag(R.id.panel_button_picked)).ticked);
        }
        if (selectAll != null)
        {
            ((Runnable) selectAll.getTag(R.id.panel_button_picked)).run();
        }
        List<File> chosen = chosen();
        if (total != null)
        {
            total.setText(asked.earlier().isEmpty() ? bold("Deletes ", count(chosen), ".")
                                                    : "Deletes " + count(chosen) + ".");
        }
        if (traktWords != null)
        {
            traktWords.setText(traktLabel());
        }
        keepButton.setText(oneFile() ? "Keep file" : "Keep files");
        deleteButton.setText(deleteWords(chosen.size(), oneFile()));
        deleteButton.setEnabled(!chosen.isEmpty());
        deleteButton.setAlpha(chosen.isEmpty() ? .4f : 1f);
    }

    private LinearLayout row(String tag)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setClickable(true);
        row.setPadding(dp(ROW_PAD_DP), dp(5), dp(ROW_PAD_DP), dp(5));
        return row;
    }

    /** The white box round the row that has the remote; returns the colour of what is in it. */
    private int ink(View row)
    {
        row.setBackground(row.isFocused() ? SupernovaStyle.rounded(context, SupernovaStyle.FOCUS_FILL,
                                                                   SupernovaStyle.SMALL_BOX_RADIUS_DP) : null);
        return row.isFocused() ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
    }

    private static PreviewIcon icon(String kind, int ink)
    {
        PreviewIcon icon = new PreviewIcon(kind);
        icon.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
        return icon;
    }

    /** A switch row (RULES §8); OK flips it. Its tag holds a refresh for Select all. */
    private View switchRow(String tag, String icon, String words, boolean on, Consumer<Boolean> set)
    {
        LinearLayout row = row(tag);
        ImageView mark = new ImageView(context);
        if (icon != null)
        {
            row.addView(mark, new LinearLayout.LayoutParams(dp(ROW_ICON_DP), dp(ROW_ICON_DP)));
        }
        TextView label = text(words, 13);
        label.setTag("label");
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = icon == null ? 0 : dp(ROW_GAP_DP);
        row.addView(label, beside);
        ImageView knob = new ImageView(context);
        row.addView(knob, new LinearLayout.LayoutParams(dp(30), dp(18)));
        boolean[] state = {on};
        Runnable paint = () -> {
            if (selectAll == row)
            {
                state[0] = selectAllOn;
            }
            int ink = ink(row);
            if (icon != null)
            {
                mark.setImageDrawable(icon(icon, ink));
            }
            label.setTextColor(ink);
            knob.setImageDrawable(StandardSwitchDrawable.snapshot(context, state[0], row.isFocused()));
            row.setContentDescription(label.getText() + ", " + (state[0] ? "On" : "Off"));
        };
        row.setTag(R.id.panel_button_picked, paint);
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
        keepButton = TvButton.create(context, "Keep file", dialog::dismiss, false);
        keepButton.setTag("delete.keep");
        row.addView(keepButton);
        deleteButton = TvButton.create(context, "Delete file", this::confirm, false);
        deleteButton.setTag("delete.confirm");
        deleteButton.setTextColor(SupernovaStyle.destructiveContent());
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(10);
        row.addView(deleteButton, gap);
        TextView undone = text(asked.services().undo() ? "You have 6 seconds to undo it." : "This can't be undone.",
                               13);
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
        List<File> chosen = chosen();
        if (!chosen.isEmpty())
        {
            dialog.dismiss();
            answer.accept(new Answer(chosen, clearHistory, removeFromTrakt, deleteEmptyFolders, stopLooking,
                                     offWatchlist));
        }
    }

    private TextView text(CharSequence words, float size)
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
        return small(words, 13);
    }

    private TextView small(String words, float size)
    {
        TextView text = text(words, size);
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
