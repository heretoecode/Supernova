package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.utils.OnlineSubtitles;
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
    /** How far down a list may reach: 24 px above the player's controls. */
    static final int LOWEST_1080P = 856;
    static final String ALL_LANGUAGES = "All languages";
    private static final int QUIET = 0xffc9d3e6;
    private static final int RULE = 0x33ffffff;

    public static Dialog show(Context context, List<OpenSubtitlesSearchResult> results,
                              Consumer<OpenSubtitlesSearchResult> download) {
        Live live = open(context, null, null);
        live.results(results, null, item -> {
            live.dismiss();
            download.accept(item);
        });
        return live.dialog;
    }

    /**
     * P104 (owner, 5 Dec, video IMG_5837): the panel opens at once, its own list saying "Searching OpenSubtitles…"
     * until the results arrive, then fills in place: no other window first, no fade. {@code message} null opens it
     * empty (results follow at once); {@code cancel} runs on Back.
     */
    public static Live open(Context context, String message, Runnable cancel) {
        return open(context, message, cancel, null);
    }

    /**
     * R213/R214 (0.159.4): the list opened at {@code anchor} (screen pixels): its right edge on the anchor's right
     * edge and its top on the anchor's top, so it sits on top of the panel it came from (R257) or just below the row
     * (R215). Null keeps the old place over Playback Settings.
     */
    public static Live open(Context context, String message, Runnable cancel, android.graphics.Rect anchor) {
        Live live = new Live(context);
        live.anchor = anchor;
        if (cancel != null)
            live.dialog.setOnCancelListener(d -> cancel.run());
        if (message != null)
            live.working(message);
        live.showWindow();
        return live;
    }

    /** One Download subtitles panel: the Language row, then the list (a status line or the results). */
    public static final class Live {
        public final Dialog dialog;
        private final Context context;
        private final LinearLayout panel;
        private final LinearLayout header;
        private final TextView value;
        private final View previous;
        private final View next;
        private final LinearLayout rows;
        private final int shadow;
        private List<OpenSubtitlesSearchResult> snapshot = new ArrayList<>();
        private List<String> languages = new ArrayList<>();
        private int chosen;
        private String fallbackTitle;
        private Consumer<OpenSubtitlesSearchResult> download;
        private boolean accepted;
        /** R213: the languages the Language row searches (codes); null steps through the results' languages. */
        private List<String> searchCodes;
        private java.util.function.IntConsumer onLanguage;
        private final Runnable chooseLanguage = () -> {
            if (onLanguage != null)
                onLanguage.accept(chosen);
        };
        private android.graphics.Rect anchor;

        Live(Context context) {
            this.context = context;
            dialog = PreviewDialog.create(context);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            shadow = SupernovaStyle.dp(context, SupernovaStyle.PANEL_SHADOW_DP);
            FrameLayout room = new FrameLayout(context);
            room.setPadding(shadow, shadow, shadow, shadow);
            room.setClipToPadding(false);
            panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setTag("subtitles.download");
            panel.setBackground(SupernovaStyle.glass(context, 14));
            panel.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            // R59 (owner, 11 Dec): clipped to its rounded shape, so no square corners show outside the outline.
            SupernovaStyle.clipToRadius(panel);
            panel.setPadding(u(context, 15), 0, u(context, 15), u(context, 15));
            // #291: the row's own icon and name, a line either side.
            panel.addView(SupernovaStyle.listTitle(context, "download", "Download subtitles", u(context, 26),
                                                   u(context, 24)),
                          new LinearLayout.LayoutParams(-1, u(context, 67)));
            room.addView(panel, new FrameLayout.LayoutParams(-1, -2));
            // P100: one row, "Language ‹ English ›", every piece on one line and the row as tall as it needs.
            header = new LinearLayout(context);
            header.setTag("subtitles.download.language");
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setFocusable(true);
            header.setFocusableInTouchMode(true);
            header.setMinimumHeight(u(context, 76));
            header.setPadding(u(context, 18), u(context, 10), u(context, 18), u(context, 10));
            header.setBackground(SupernovaStyle.focusFill(context, SupernovaStyle.SMALL_BOX_RADIUS_DP));
            ImageView globe = new ImageView(context);
            globe.setImageDrawable(new SubtitlePanelStyle.Icon("language"));
            header.addView(globe, new LinearLayout.LayoutParams(u(context, 28), u(context, 28)));
            TextView label = text(context, "Language", 30);
            label.setSingleLine(true);
            label.setPadding(u(context, 20), 0, 0, 0);
            header.addView(label, new LinearLayout.LayoutParams(-2, -2));
            header.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1));
            previous = chevron(context, "‹");
            header.addView(previous, new LinearLayout.LayoutParams(-2, -2));
            value = text(context, "", 30);
            value.setTag("subtitles.download.language.value");
            value.setTypeface(Typeface.DEFAULT_BOLD);
            value.setSingleLine(true);
            value.setEllipsize(TextUtils.TruncateAt.END);
            value.setPadding(u(context, 22), 0, u(context, 22), 0);
            header.addView(value, new LinearLayout.LayoutParams(-2, -2));
            next = chevron(context, "›");
            header.addView(next, new LinearLayout.LayoutParams(-2, -2));
            panel.addView(header, new LinearLayout.LayoutParams(-1, -2));
            ScrollView scroll = new ScrollView(context);
            scroll.setSmoothScrollingEnabled(false);
            scroll.setVerticalScrollBarEnabled(false);
            rows = new LinearLayout(context);
            rows.setOrientation(LinearLayout.VERTICAL);
            rows.setTag("subtitles.download.list");
            scroll.addView(rows);
            panel.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
            header.setOnKeyListener((v, key, event) -> {
                int count = searchCodes != null ? searchCodes.size() : languages.size();
                if (event.getAction() != KeyEvent.ACTION_DOWN || count < 2)
                    return false;
                int step = key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
                if (step == 0)
                    return false;
                chosen = (chosen + step + count) % count;
                if (searchCodes != null) {
                    // R213: stepping names the language at once; the search waits until the remote rests.
                    showLanguage(OnlineSubtitles.languageName(searchCodes.get(chosen)));
                    header.removeCallbacks(chooseLanguage);
                    header.postDelayed(chooseLanguage, SEARCH_PAUSE_MS);
                    return true;
                }
                render();
                return true;
            });
            header.setOnFocusChangeListener((v, focused) -> tint(header, focused));
            // P125: Searching… → results grows to the new size over 150 ms instead of jumping.
            GrowSmoothly.apply(panel, SupernovaStyle.dp(context, 14));
            showLanguage("");
            tint(header, false);
            dialog.setContentView(room);
        }

        void showWindow() {
            dialog.show();
            place(context, dialog.getWindow(), shadow, anchor);
            // Clear of the controls' line, as the panel it opens from (#297); a longer list scrolls inside.
            int max = context.getResources().getDisplayMetrics().heightPixels - u(context, 80) - 2 * shadow;
            if (anchor != null)
                max = u(context, LOWEST_1080P) - anchor.top;
            int tallest = max;
            panel.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (b - t > tallest && dialog.getWindow() != null)
                    dialog.getWindow().setLayout(dialog.getWindow().getAttributes().width, tallest + 2 * shadow);
            });
            if (!focusFirstRow())
                header.requestFocus();
        }

        /** The list says what is happening ("Searching OpenSubtitles…", "Downloading selected subtitle…"). */
        public void working(String message) {
            rows.removeAllViews();
            LinearLayout line = new LinearLayout(context);
            line.setTag("subtitles.download.status");
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setMinimumHeight(u(context, 72));
            line.setPadding(u(context, 18), u(context, 12), u(context, 18), u(context, 12));
            ImageView ring = new ImageView(context);
            com.archos.mediacenter.video.foundation.DoubleRingDrawable spin =
                new com.archos.mediacenter.video.foundation.DoubleRingDrawable();
            ring.setImageDrawable(spin);
            spin.start();
            LinearLayout.LayoutParams ringSize = new LinearLayout.LayoutParams(u(context, 36), u(context, 36));
            ringSize.rightMargin = u(context, 18);
            line.addView(ring, ringSize);
            TextView words = text(context, message, 28);
            words.setTag("subtitles.download.message");
            words.setSingleLine(true);
            words.setEllipsize(TextUtils.TruncateAt.END);
            line.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            rows.addView(line, new LinearLayout.LayoutParams(-1, -2));
            if (dialog.isShowing() && !header.hasFocus())
                header.requestFocus();
        }

        /** The results, in place of the status line; {@code fallback} names rows the provider sent no title for. */
        public void results(List<OpenSubtitlesSearchResult> results, String fallback,
                            Consumer<OpenSubtitlesSearchResult> download) {
            snapshot = new ArrayList<>(results);
            languages = languages(snapshot);
            if (searchCodes == null)
                chosen = 0;
            fallbackTitle = fallback;
            this.download = download;
            accepted = false;
            render();
            if (dialog.isShowing())
                focusFirstRow();
        }

        /**
         * R213: the Language row searches: it steps through {@code codes} and, once the remote rests on one, runs
         * {@code onChosen} with its place in the list. Results then show unfiltered.
         */
        public void searchLanguages(List<String> codes, int start, java.util.function.IntConsumer onChosen) {
            searchCodes = new ArrayList<>(codes);
            onLanguage = onChosen;
            chosen = Math.max(0, Math.min(start, codes.size() - 1));
            showLanguage(OnlineSubtitles.languageName(searchCodes.get(chosen)));
        }

        /** R213: one quiet line in the list ("No English subtitles found online"); focus stays on Language. */
        public void none(String message) {
            rows.removeAllViews();
            snapshot = new ArrayList<>();
            TextView line = text(context, message, 28);
            line.setTag(NONE_TAG);
            line.setTextColor(QUIET);
            line.setSingleLine(true);
            line.setEllipsize(TextUtils.TruncateAt.END);
            line.setMinHeight(u(context, 72));
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(u(context, 18), u(context, 12), u(context, 18), u(context, 12));
            rows.addView(line, new LinearLayout.LayoutParams(-1, -2));
            if (!header.hasFocus())
                header.requestFocus();
        }

        /** The language the row shows now, as a code (search mode) or a name. */
        public String languageShown() {
            return value.getText().toString();
        }

        public View languageRow() {
            return header;
        }

        public boolean showing() {
            return dialog.isShowing();
        }

        public void dismiss() {
            if (dialog.isShowing())
                dialog.dismiss();
        }

        private void render() {
            rows.removeAllViews();
            String language = searchCodes != null
                                  ? OnlineSubtitles.languageName(searchCodes.get(chosen))
                                  : languages.get(chosen);
            showLanguage(language);
            List<OpenSubtitlesSearchResult> shown =
                searchCodes != null ? new ArrayList<>(snapshot) : filter(snapshot, language);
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
                View row = row(context, item, i == 0, "subtitles.result." + snapshot.indexOf(item), fallbackTitle);
                row.setOnClickListener(v -> {
                    if (accepted || download == null)
                        return;
                    accepted = true;
                    download.accept(item);
                });
                rows.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            if (shown.isEmpty()) {
                TextView empty = text(context, "No subtitles found", 28);
                empty.setPadding(u(context, 18), u(context, 22), 0, u(context, 22));
                rows.addView(empty);
            }
            fitWidth();
        }

        /** R59: the panel a little wider than its widest result line (Best match included), never wider than before. */
        private void fitWidth() {
            // R213: a searching list keeps one size from its first frame to its results.
            if (dialog.getWindow() == null || searchCodes != null || anchor != null)
                return;
            int width = trimmed(fittedWidth(context, header, rows));
            dialog.getWindow().setLayout(width + 2 * shadow, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        /**
         * R59: the estimate laid out for real, then narrowed until the room after the first result's last pill is
         * the download mark plus "a little" (never narrower than the language row or the panel's least width).
         */
        private int trimmed(int width) {
            if (rows.getChildCount() == 0)
                return width;
            int unbounded = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
            panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), unbounded);
            panel.layout(0, 0, width, panel.getMeasuredHeight());
            View top = rows.getChildAt(0).findViewWithTag(R59_TOP_LINE);
            if (!(top instanceof ViewGroup) || ((ViewGroup) top).getChildCount() == 0)
                return width;
            ViewGroup line = (ViewGroup) top;
            View last = line.getChildAt(line.getChildCount() - 1);
            int right = last.getRight();
            for (View at = line; at != null && at != panel; at = (View) at.getParent())
                right += at.getLeft();
            int target = u(context, SPARE_1080P + 16 + 28 + 18) + panel.getPaddingRight();
            int room = width - right;
            if (room <= target)
                return width;
            return Math.max(u(context, MIN_WIDTH_1080P), width - (room - target));
        }

        private void showLanguage(String language) {
            boolean steps = (searchCodes != null ? searchCodes.size() : languages.size()) > 1;
            value.setText(language);
            previous.setVisibility(steps ? View.VISIBLE : View.INVISIBLE);
            next.setVisibility(steps ? View.VISIBLE : View.INVISIBLE);
            header.setContentDescription("Language, " + language);
        }

        private boolean focusFirstRow() {
            if (rows.getChildCount() > 0 && rows.getChildAt(0).isFocusable())
                return rows.getChildAt(0).requestFocus();
            return false;
        }
    }

    private static TextView chevron(Context context, String mark) {
        TextView chevron = text(context, mark, 30);
        chevron.setTag("subtitles.download.language.step");
        chevron.setSingleLine(true);
        return chevron;
    }

    static final String R59_TOP_LINE = "subtitles.result.top";

    /** The narrowest the results panel gets at 1080p (the language row and a short result). */
    /** R59: low enough that a short result sets the width; the language row is measured on its own. */
    static final int MIN_WIDTH_1080P = 420;

    /** How much wider than its widest result line (title and pills) the panel is: "a little wider" (R59). */
    static final int SPARE_1080P = 48;

    /**
     * R59: the panel's width from its content: the widest result's title line (flag, title, pills, download mark)
     * plus a little room, at least the language row, at most the old fixed width.
     */
    static int fittedWidth(Context context, View header, LinearLayout rows) {
        int unbounded = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        // Run 9: the language row never sets the width (it measured wider than any result); its name gives way.
        int widest = 0;
        for (int i = 0; i < rows.getChildCount(); i++) {
            View row = rows.getChildAt(i);
            View top = row.findViewWithTag(R59_TOP_LINE);
            if (top == null || !(row instanceof ViewGroup))
                continue;
            top.measure(unbounded, unbounded);
            int around = row.getPaddingLeft() + row.getPaddingRight() + u(context, 42 + 18) + u(context, 16 + 28);
            widest = Math.max(widest, top.getMeasuredWidth() + around + u(context, SPARE_1080P));
        }
        int panelPadding = u(context, 16) * 2;
        int width = widest + panelPadding;
        return Math.max(u(context, MIN_WIDTH_1080P), Math.min(u(context, PANEL_WIDTH_1080P), width));
    }

    static final String NONE_TAG = "subtitles.download.none";

    /** How long the remote rests on a language before it is searched (R213). */
    static final int SEARCH_PAUSE_MS = 600;

    /**
     * Over Playback Settings: its right edge level with the panel's, a quarter of the way down; or at {@code anchor}
     * (R213/R214): right edge on the anchor's right edge, top on its top.
     */
    private static void place(Context context, Window window, int shadow, android.graphics.Rect anchor) {
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        // P104: no fade in; the panel is simply there.
        window.setWindowAnimations(0);
        window.setGravity(Gravity.TOP | Gravity.END);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.x = Math.max(0, u(context, 104) - shadow);
        attrs.y = Math.max(0, u(context, 250) - shadow);
        if (anchor != null) {
            int screen = context.getResources().getDisplayMetrics().widthPixels;
            attrs.x = Math.max(0, screen - anchor.right - shadow);
            attrs.y = Math.max(0, anchor.top - shadow);
        }
        window.setAttributes(attrs);
        // #289: as wide as the panel it opens over, never out to its left.
        int width = anchor == null ? u(context, PANEL_WIDTH_1080P) : anchor.width();
        window.setLayout(width + 2 * shadow, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** One result: flag, "Title · S1 E27", pills, download mark; the release name only while focused. */
    static View row(Context context, OpenSubtitlesSearchResult item, boolean best, String tag) {
        return row(context, item, best, tag, null);
    }

    /**
     * P100 (owner, 5 Dec): rows of normal height, the title held to about half the row so the pills stay beside it,
     * the release name only while focused.
     */
    static View row(Context context, OpenSubtitlesSearchResult item, boolean best, String tag, String fallback) {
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
        String named = title(item, fallback);
        TextView title = text(context, named, 30);
        title.setTag("subtitles.result.title");
        title.setMaxWidth(u(context, 520));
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
        top.setTag(R59_TOP_LINE);
        copy.addView(top, new LinearLayout.LayoutParams(-1, -2));
        String release = release(item);
        TextView second = text(context, release, 22);
        second.setTag("subtitles.result.release");
        second.setSingleLine(true);
        Marquee.onFocus(second);
        second.setPadding(0, u(context, 6), 0, 0);
        second.setVisibility(View.GONE);
        copy.addView(second, new LinearLayout.LayoutParams(-1, -2));
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(new SubtitlePanelStyle.Icon("download"));
        LinearLayout.LayoutParams m = new LinearLayout.LayoutParams(u(context, 28), u(context, 28));
        m.leftMargin = u(context, 16);
        row.addView(mark, m);
        row.setContentDescription(named + (words.isEmpty() ? "" : ", " + String.join(", ", words))
                                  + ", " + languageName(item.getLanguage()) + ", Download");
        row.setOnFocusChangeListener((v, focused) -> {
            second.setVisibility(focused && !release.isEmpty() ? View.VISIBLE : View.GONE);
            Marquee.focus(second, focused);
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

    /**
     * P100: the provider often sends no title of its own; then the title being played ({@code fallback}, e.g.
     * "Three-Body · S1 E27"), never the bare release name.
     */
    static String title(OpenSubtitlesSearchResult item, String fallback) {
        String show = item.getParentTitle();
        Integer season = item.getSeasonNumber();
        Integer episode = item.getEpisodeNumber();
        boolean isEpisode = season != null && episode != null && (season > 0 || episode > 0);
        if (show != null && !show.trim().isEmpty() && isEpisode)
            return show.trim() + " · S" + season + " E" + episode;
        String name = item.getMovieName();
        if (name != null && !name.trim().isEmpty())
            return name.trim();
        if (fallback != null && !fallback.trim().isEmpty())
            return fallback.trim();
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
