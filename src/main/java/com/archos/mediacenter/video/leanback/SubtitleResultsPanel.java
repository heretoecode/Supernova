package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;
import java.util.*;
import java.util.function.Consumer;

/**
 * The Download subtitles list over Playback Settings (P69, owner, 4 Dec 2026; mock-up
 * {@code refine-0158-19/tv/04}): a Language ‹ English › row at the top that steps through the languages the results
 * hold, then one row per result: flag, "Title · S1 E27", pills (Best match, Matches your file, SDH) and the download
 * mark. The release name shows only on the focused row, in a quieter second line. OK downloads; Back closes.
 * Over already retrieved results; no new provider queries.
 */
public final class SubtitleResultsPanel {
    /** Sizes are drawn for a 1920 px wide screen. */
    static final int PANEL_WIDTH_1080P = 1042;
    static final String ALL_LANGUAGES = "All languages";
    private static final int QUIET = 0xffc9d3e6;
    private static final int RULE = 0x33ffffff;

    public static Dialog show(Context context, List<OpenSubtitlesSearchResult> results,
                              Consumer<OpenSubtitlesSearchResult> download) {
        List<OpenSubtitlesSearchResult> snapshot = new ArrayList<>(results);
        Dialog dialog = PreviewDialog.create(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int shadow = SupernovaStyle.dp(context, SupernovaStyle.PANEL_SHADOW_DP);
        FrameLayout room = new FrameLayout(context);
        room.setPadding(shadow, shadow, shadow, shadow);
        room.setClipToPadding(false);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("subtitles.download");
        panel.setBackground(SupernovaStyle.glass(context, 14));
        panel.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        panel.setPadding(u(context, 16), u(context, 14), u(context, 16), u(context, 14));
        room.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        List<String> languages = languages(snapshot);
        int[] chosen = {0};
        LinearLayout header = new LinearLayout(context);
        header.setTag("subtitles.download.language");
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setFocusable(true);
        header.setFocusableInTouchMode(true);
        header.setPadding(u(context, 18), 0, u(context, 18), 0);
        header.setBackground(SupernovaStyle.focusFill(context, SupernovaStyle.SMALL_BOX_RADIUS_DP));
        ImageView globe = new ImageView(context);
        globe.setImageDrawable(new SubtitlePanelStyle.Icon("language"));
        header.addView(globe, new LinearLayout.LayoutParams(u(context, 28), u(context, 28)));
        TextView label = text(context, "Language", 30);
        label.setPadding(u(context, 20), 0, 0, 0);
        header.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = text(context, "", 30);
        value.setTag("subtitles.download.language.value");
        value.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(value, new LinearLayout.LayoutParams(-2, -2));
        panel.addView(header, new LinearLayout.LayoutParams(-1, u(context, 76)));
        ScrollView scroll = new ScrollView(context);
        scroll.setSmoothScrollingEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(rows);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        boolean[] accepted = {false};
        Runnable render = () -> {
            rows.removeAllViews();
            String language = languages.get(chosen[0]);
            value.setText(languages.size() > 1 ? "‹   " + language + "   ›" : language);
            header.setContentDescription("Language, " + language);
            List<OpenSubtitlesSearchResult> shown = filter(snapshot, language);
            for (int i = 0; i < shown.size(); i++) {
                OpenSubtitlesSearchResult item = shown.get(i);
                if (i > 0) {
                    View line = new View(context);
                    line.setBackgroundColor(RULE);
                    LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, Math.max(1, u(context, 1)));
                    l.leftMargin = u(context, 18);
                    l.rightMargin = u(context, 18);
                    rows.addView(line, l);
                }
                View row = row(context, item, i == 0, "subtitles.result." + snapshot.indexOf(item));
                row.setOnClickListener(v -> {
                    if (accepted[0])
                        return;
                    accepted[0] = true;
                    dialog.dismiss();
                    download.accept(item);
                });
                rows.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            if (shown.isEmpty()) {
                TextView empty = text(context, "No subtitles found", 28);
                empty.setPadding(u(context, 18), u(context, 22), 0, u(context, 22));
                rows.addView(empty);
            }
        };
        header.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN || languages.size() < 2)
                return false;
            int step = key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
            if (step == 0)
                return false;
            chosen[0] = (chosen[0] + step + languages.size()) % languages.size();
            render.run();
            return true;
        });
        header.setOnFocusChangeListener((v, focused) -> tint(header, focused));
        tint(header, false);
        render.run();
        dialog.setContentView(room);
        dialog.show();
        place(context, dialog.getWindow(), shadow);
        int max = context.getResources().getDisplayMetrics().heightPixels - u(context, 80) - 2 * shadow;
        panel.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t > max && dialog.getWindow() != null)
                dialog.getWindow().setLayout(dialog.getWindow().getAttributes().width, max + 2 * shadow);
        });
        if (rows.getChildCount() > 0 && rows.getChildAt(0).isFocusable())
            rows.getChildAt(0).requestFocus();
        else
            header.requestFocus();
        return dialog;
    }

    /** Over Playback Settings: its right edge level with the panel's, a quarter of the way down. */
    private static void place(Context context, Window window, int shadow) {
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setGravity(Gravity.TOP | Gravity.END);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.x = Math.max(0, u(context, 104) - shadow);
        attrs.y = Math.max(0, u(context, 250) - shadow);
        window.setAttributes(attrs);
        window.setLayout(u(context, PANEL_WIDTH_1080P) + 2 * shadow, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** One result: flag, "Title · S1 E27", pills, download mark; the release name only while focused. */
    static View row(Context context, OpenSubtitlesSearchResult item, boolean best, String tag) {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        row.setMinimumHeight(u(context, 72));
        row.setPadding(u(context, 18), u(context, 12), u(context, 18), u(context, 12));
        row.setBackground(SupernovaStyle.focusFill(context, SupernovaStyle.SMALL_BOX_RADIUS_DP));
        ImageView flag = new ImageView(context);
        flag.setImageDrawable(new PreviewLanguageIcon(context, PreviewLanguageIcon.providerCode(item.getLanguage())));
        LinearLayout.LayoutParams f = new LinearLayout.LayoutParams(u(context, 42), u(context, 42));
        f.rightMargin = u(context, 18);
        row.addView(flag, f);
        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(context);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(context, title(item), 30);
        title.setTag("subtitles.result.title");
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(title, new LinearLayout.LayoutParams(-2, -2, 0));
        List<String> words = pills(item, best);
        for (String word : words) {
            TextView pill = text(context, word, 20);
            pill.setTag("subtitles.result.pill");
            pill.setPadding(u(context, 14), u(context, 4), u(context, 14), u(context, 4));
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
            pl.leftMargin = u(context, 12);
            top.addView(pill, pl);
        }
        copy.addView(top, new LinearLayout.LayoutParams(-1, -2));
        String release = release(item);
        TextView second = text(context, release, 22);
        second.setTag("subtitles.result.release");
        second.setSingleLine(true);
        second.setEllipsize(TextUtils.TruncateAt.END);
        second.setPadding(0, u(context, 6), 0, 0);
        second.setVisibility(View.GONE);
        copy.addView(second, new LinearLayout.LayoutParams(-1, -2));
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(new SubtitlePanelStyle.Icon("download"));
        LinearLayout.LayoutParams m = new LinearLayout.LayoutParams(u(context, 28), u(context, 28));
        m.leftMargin = u(context, 16);
        row.addView(mark, m);
        row.setContentDescription(title(item) + (words.isEmpty() ? "" : ", " + String.join(", ", words))
                                  + ", " + languageName(item.getLanguage()) + ", Download");
        row.setOnFocusChangeListener((v, focused) -> {
            second.setVisibility(focused && !release.isEmpty() ? View.VISIBLE : View.GONE);
            tint(row, focused);
        });
        tint(row, false);
        return row;
    }

    /** White on charcoal at rest; black text, marks and pill outlines on the white focus box. */
    static void tint(View view, boolean focused) {
        int ink = focused ? 0xff000000 : 0xffffffff;
        if (view instanceof TextView) {
            TextView text = (TextView) view;
            boolean quiet = "subtitles.result.release".equals(view.getTag());
            text.setTextColor(quiet ? (focused ? 0xff3a3f48 : QUIET) : ink);
            if ("subtitles.result.pill".equals(view.getTag())) {
                GradientDrawable box = new GradientDrawable();
                box.setCornerRadius(u(view.getContext(), 40));
                box.setStroke(Math.max(1, u(view.getContext(), 2)), ink);
                text.setBackground(box);
            }
        } else if (view instanceof ImageView) {
            ImageView image = (ImageView) view;
            if (image.getDrawable() instanceof PreviewLanguageIcon)
                return;
            if (focused)
                image.setColorFilter(ink);
            else
                image.clearColorFilter();
        } else if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                tint(((ViewGroup) view).getChildAt(i), focused);
        }
    }

    /** "The Long Tide · S1 E27" for an episode; the film's name; else the file name as words. */
    static String title(OpenSubtitlesSearchResult item) {
        String show = item.getParentTitle();
        Integer season = item.getSeasonNumber();
        Integer episode = item.getEpisodeNumber();
        boolean isEpisode = season != null && episode != null && (season > 0 || episode > 0);
        if (show != null && !show.trim().isEmpty() && isEpisode)
            return show.trim() + " · S" + season + " E" + episode;
        String name = item.getMovieName();
        if (name != null && !name.trim().isEmpty())
            return name.trim();
        return readable(safe(item.getFileName(), "Subtitle file"));
    }

    /** The pills a result earns, from what the provider sent (no download counts or Forced flag are sent). */
    static List<String> pills(OpenSubtitlesSearchResult item, boolean best) {
        List<String> words = new ArrayList<>();
        if (best)
            words.add("Best match");
        if (Boolean.TRUE.equals(item.getMoviehashMatch()))
            words.add("Matches your file");
        if (Boolean.TRUE.equals(item.getHearingImpaired()))
            words.add("SDH");
        return words;
    }

    /** The release name as the provider gave it, else the file name; shown only on the focused row. */
    static String release(OpenSubtitlesSearchResult item) {
        String release = item.getRelease();
        if (release != null && !release.trim().isEmpty())
            return release.trim();
        return safe(item.getFileName(), "").trim();
    }

    /** The languages in the results, in the order they first appear; "All languages" last when more than one. */
    static List<String> languages(List<OpenSubtitlesSearchResult> results) {
        List<String> names = new ArrayList<>();
        for (OpenSubtitlesSearchResult item : results) {
            String name = languageName(item.getLanguage());
            if (!names.contains(name))
                names.add(name);
        }
        if (names.size() > 1)
            names.add(ALL_LANGUAGES);
        if (names.isEmpty())
            names.add(ALL_LANGUAGES);
        return names;
    }

    static List<OpenSubtitlesSearchResult> filter(List<OpenSubtitlesSearchResult> results, String language) {
        List<OpenSubtitlesSearchResult> shown = new ArrayList<>();
        for (OpenSubtitlesSearchResult item : results)
            if (ALL_LANGUAGES.equals(language) || languageName(item.getLanguage()).equals(language))
                shown.add(item);
        return shown;
    }

    private static TextView text(Context context, String words, int size1080p) {
        TextView v = new TextView(context);
        v.setText(words);
        v.setTextColor(0xffffffff);
        v.setIncludeFontPadding(false);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                      u(context, size1080p) * context.getResources().getConfiguration().fontScale);
        return v;
    }

    /** A size drawn for a 1920 px wide screen, in this screen's pixels. */
    static int u(Context context, float at1080p) {
        return Math.max(1, Math.round(at1080p * context.getResources().getDisplayMetrics().widthPixels / 1920f));
    }

    /**
     * The searching (or downloading) state inside the same side panel as the results, instead of a pop-up in the
     * middle of the screen (owner, 4 Nov 2026, 0.155 notes #5, mock-up {@code 0155-checks/05}): a status card with
     * a spinner, grey placeholder rows, and "Back cancels" at the foot. Back or the header arrow calls
     * {@code cancel}.
     */
    public static Dialog working(Context context, String message, String detail, String footer, Runnable cancel) {
        SubtitlePanelStyle p = new SubtitlePanelStyle(context, false, true);
        Dialog dialog = PreviewDialog.create(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = p.panel();
        panel.setTag("subtitles.download.working");
        LinearLayout status = new LinearLayout(context);
        status.setTag("subtitles.download.status");
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setFocusable(true);
        status.setFocusableInTouchMode(true);
        status.setPadding(p.px(22), p.px(18), p.px(22), p.px(18));
        status.setBackground(p.surface(0xff24262b, 0x00000000, 19));
        ProgressBar spinner = new ProgressBar(context);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xffc9d6e6));
        LinearLayout.LayoutParams spinnerSize = new LinearLayout.LayoutParams(p.px(40), p.px(40));
        spinnerSize.rightMargin = p.px(20);
        status.addView(spinner, spinnerSize);
        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title = p.text(message, 25);
        title.setTag("subtitles.download.message");
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(title, new LinearLayout.LayoutParams(-1, -2));
        if (detail != null && !detail.trim().isEmpty()) {
            TextView line = p.text(detail, 21);
            line.setTextColor(0xffc9d6e6);
            line.setSingleLine(true);
            line.setEllipsize(TextUtils.TruncateAt.END);
            line.setPadding(0, p.px(6), 0, 0);
            copy.addView(line, new LinearLayout.LayoutParams(-1, -2));
        }
        status.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        panel.addView(status, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout placeholders = new LinearLayout(context);
        placeholders.setOrientation(LinearLayout.VERTICAL);
        placeholders.setPadding(p.px(18), p.px(24), p.px(18), 0);
        for (int i = 0; i < 4; i++) {
            placeholders.addView(bar(context, p, .66f, p.px(16), i == 0 ? 0 : p.px(36)));
            placeholders.addView(bar(context, p, .33f, p.px(12), p.px(10)));
        }
        LinearLayout.LayoutParams body = new LinearLayout.LayoutParams(-1, 0, 1);
        panel.addView(placeholders, body);
        TextView foot = p.text(footer, 20);
        foot.setTag("subtitles.download.footer");
        foot.setTextColor(0xff9aa3b0);
        foot.setPadding(p.px(6), p.px(12), 0, p.px(4));
        panel.addView(foot, new LinearLayout.LayoutParams(-1, -2));
        dialog.setOnCancelListener(d -> cancel.run());
        p.show(dialog, panel, p.px(765));
        p.capSideHeight(dialog, panel);
        status.requestFocus();
        return dialog;
    }

    /** A grey placeholder line, {@code share} of the panel's width. */
    private static View bar(Context context, SubtitlePanelStyle p, float share, int height, int top) {
        View line = new View(context);
        line.setBackground(p.surface(0xff2a2d33, 0x00000000, height / 2));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(Math.round(p.px(700) * share), height);
        size.topMargin = top;
        line.setLayoutParams(size);
        return line;
    }

    /**
     * A file name as words (PS11: no raw file names): "Show.Name.S01E02.1080p.WEB.srt" reads "Show Name S01E02
     * 1080p WEB". The full name is still shown when a result is picked.
     */
    static String readable(String filename) {
        String name = filename.trim();
        int dot = name.lastIndexOf('.');
        if (dot > 0 && name.length() - dot <= 5)
            name = name.substring(0, dot);
        name = name.replace('_', ' ').replace('.', ' ').replaceAll("\\s+", " ").trim();
        return name.isEmpty() ? filename : name;
    }

    private static String safe(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    static String languageName(String raw) {
        String code = safe(raw, "");
        String name =
            code.isEmpty() ? "Unknown language" : Locale.forLanguageTag(code.replace('_', '-')).getDisplayLanguage();
        if (name.isEmpty() || name.equals(code))
            name = code.isEmpty() ? "Unknown language" : code;
        return name;
    }

    private SubtitleResultsPanel() {
    }
}
