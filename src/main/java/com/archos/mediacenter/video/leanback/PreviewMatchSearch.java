package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import com.archos.mediascraper.*;
import java.util.*;
import java.util.function.Consumer;

/** Shared Find a Match presentation; native search and accepted-save handlers stay in the fragment. */
public final class PreviewMatchSearch extends LinearLayout {
    private final EditText input;
    private final PreviewKeyboard keyboard;
    private final LinearLayout rows;
    private final TextView status;
    private final TextView title;
    private final ScrollView scroll;
    private LinearLayout leftColumn;
    private long currentOnlineId = -1;
    private final List<BaseTags> rendered = new ArrayList<>();
    private final Consumer<BaseTags> choose;
    private final Consumer<String> search;
    private final Runnable query;
    private final TextView help;
    private MatchHints hints = MatchHints.of();
    private String kind = "movie";
    private int showEpisodes;
    private String changeShowName;
    private Runnable changeShow;

    /** The help line under the keyboard, by kind (FILES.md › Fix match page). */
    static final String HELP_MOVIE = "Any style: capitals, dots, dashes and a leading \u201cThe\u201d are ignored. "
        + "A TMDB or IMDb number finds that exact title.";
    static final String HELP_EPISODE = "Type S2 E7, an episode title or its TMDB number.";
    /** The room on the right for the §9 arrows. */
    static final int ARROWS_DP = 22;
    /** The fixed column for the Best match and Current pills. */
    static final int PILLS_DP = 96;

    static String helpShow(int episodes) {
        String all = episodes > 0 ? "all " + episodes + " episodes" : "every episode";
        return "A new match applies to " + all + ". One episode wrong? Use Fix match on that episode in Files or on "
            + "Details.";
    }

    public PreviewMatchSearch(Context context, String initial, Consumer<String> search, Consumer<BaseTags> choose) {
        super(context);
        this.search = search;
        this.choose = choose;
        setOrientation(VERTICAL);
        // One Fix match page (owner, 12 Nov 2026; mock-up network-files-tabs/14b): a page on charcoal, the path
        // across the top, the search and keyboard on the left, the matches on TMDB on the right. Back returns to
        // where it was opened from. Replaces the 0.156 side panel.
        // Opened from a title (owner, 16 Nov 2026; fix-match-from-details/v2): Files › Library Care's page,
        // the tab row with Library Care open, the path, and where Back returns to.
        // #382: the tab row at the same height as on Files itself.
        setPadding(dp(48), PageTabs.top(context), dp(48), dp(20));
        setBackground(new PreviewUtilityBackground(context));
        com.archos.mediacenter.video.leanback.files.FilesTabsPicture tabs =
            new com.archos.mediacenter.video.leanback.files.FilesTabsPicture(context);
        LayoutParams tabsSize = new LayoutParams(-1, -2);
        tabsSize.bottomMargin = dp(20);
        addView(tabs, tabsSize);
        LinearLayout crumb = new LinearLayout(context);
        crumb.setGravity(Gravity.CENTER_VERTICAL);
        TextView where = text("Library Care  ›  ", 17);
        where.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        crumb.addView(where);
        title = text(initial == null || initial.isEmpty() ? "Fix match" : "Fix match · " + initial, 17);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        crumb.addView(title, new LayoutParams(0, -2, 1));
        fromTitle = initial == null ? "" : initial;
        if (!fromTitle.isEmpty()) {
            TextView back = text("From " + fromTitle + " · Back returns there", 13);
            back.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            back.setTag("semantic:match.from");
            crumb.addView(back);
        }
        LayoutParams crumbSize = new LayoutParams(-1, -2);
        crumbSize.bottomMargin = dp(24);
        addView(crumb, crumbSize);
        LinearLayout body = new LinearLayout(context);
        body.setBaselineAligned(false);
        addView(body, new LayoutParams(-1, 0, 1));
        LinearLayout left = new LinearLayout(context);
        left.setOrientation(VERTICAL);
        body.addView(left, new LayoutParams(0, -1, 44));
        leftColumn = left;
        LinearLayout right = new LinearLayout(context);
        right.setOrientation(VERTICAL);
        LayoutParams rightSize = new LayoutParams(0, -1, 56);
        rightSize.leftMargin = dp(30);
        body.addView(right, rightSize);
        input = new KeyboardInput(context);
        input.setTag("semantic:match.query");
        input.setSingleLine(true);
        input.setShowSoftInputOnFocus(false);
        input.setTextColor(Color.WHITE);
        input.setTextSize(17);
        input.setBackground(PreviewDialog.focus(context));
        input.setText(initial);
        input.setSelection(input.length());
        left.addView(input, new LayoutParams(-1, KeyboardInput.compactHeight(context)));
        keyboard = new PreviewKeyboard(context, input, this::focusResults);
        LayoutParams keys = new LayoutParams(-1, -2);
        keys.topMargin = dp(10);
        left.addView(keyboard, keys);
        keyboard.setLeaveDown(this::focusResults);
        // R104 (owner, 12 Dec): a search, so no Done / Cancel row (RULES §15); the keyboard sits wholly on screen.
        keyboard.setDoneRowVisible(false);
        // R106: one help line that wraps and fits (FILES.md › Fix match page).
        help = text(HELP_MOVIE, 13);
        help.setTag("semantic:match.help");
        help.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        help.setSingleLine(false);
        LayoutParams helpSize = new LayoutParams(-1, -2);
        helpSize.topMargin = dp(10);
        left.addView(help, helpSize);
        status = text("Searching…", 15);
        // R192 (owner, 14 Dec): the right side's heading as "This file" is on the left: white, with an icon.
        status.setTextColor(android.graphics.Color.WHITE);
        status.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        PreviewIcon.apply(status, "search", 14);
        status.setPadding(dp(2), 0, 0, dp(10));
        right.addView(status);
        scroll = new ScrollView(context);
        scroll.setTag("semantic:match.scroll");
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        // R109: never a scroll bar, also while loading; the up and down arrows on the right (RULES §9).
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        rows = new LinearLayout(context);
        rows.setOrientation(VERTICAL);
        rows.setClipChildren(false);
        rows.setClipToPadding(false);
        scroll.addView(rows);
        FrameLayout list = new FrameLayout(context);
        list.setClipChildren(false);
        list.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams arrowsSize = new FrameLayout.LayoutParams(dp(ARROWS_DP), -1, Gravity.END);
        arrowsSize.rightMargin = -dp(ARROWS_DP);
        list.addView(new com.archos.mediacenter.video.leanback.files.ScrollArrows(context, scroll, dp(ARROWS_DP)),
                     arrowsSize);
        LayoutParams listSize = new LayoutParams(-1, 0, 1);
        listSize.rightMargin = dp(ARROWS_DP);
        right.addView(list, listSize);
        query = () -> search.accept(input.getText().toString().trim());
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                removeCallbacks(query);
                postDelayed(query, 350);
            }
            @Override
            public void afterTextChanged(Editable value) {
            }
        });
        input.setOnEditorActionListener((v, action, event) -> {
            removeCallbacks(query);
            query.run();
            return true;
        });
        input.setOnKeyListener((v, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_DOWN) {
                keyboard.focusLastKey();
                return true;
            }
            return false;
        });
        post(keyboard::focusLastKey);
    }

    private static void inkWords(LinearLayout words, boolean focused) {
        for (int i = 0; i < words.getChildCount(); i++) {
            if (!(words.getChildAt(i) instanceof TextView))
                continue;
            TextView line = (TextView) words.getChildAt(i);
            int rest = i == 0 ? Color.WHITE : SupernovaStyle.TEXT_SECONDARY;
            line.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : rest);
        }
    }

    private boolean isCurrent(BaseTags tags) {
        return currentOnlineId > 0 && tags.getOnlineId() == currentOnlineId;
    }

    /** The match being fetched and saved, whose row shows it (#305); null at rest. */
    private BaseTags working;
    /** Refresh and stay: the page stays when it is done. */
    private boolean staysHere;

    /** The chosen match is being saved: its row says so in place of its buttons, and the rest stays as it is. */
    public void working(BaseTags tags) {
        working = tags;
        MatchWork line = workLine(tags);
        if (line == null)
            return;
        ((ViewGroup) line.getParent()).getChildAt(1).setVisibility(GONE);
        line.start(isCurrent(tags) ? "Refreshing" : "Matching");
    }

    /** So many of a show's episodes are done. */
    public void worked(int done, int total) {
        MatchWork line = working == null ? null : workLine(working);
        if (line != null)
            line.show(done, total);
    }

    /** The save has ended: true when the page stays, with the match marked Current (Refresh and stay). */
    public boolean settled(boolean saved) {
        BaseTags done = working;
        working = null;
        if (done == null || saved && !staysHere)
            return false;
        if (saved)
            currentOnlineId = done.getOnlineId();
        else
            stayOnFiles = false;
        List<BaseTags> shown = new ArrayList<>(rendered);
        int at = rendered.indexOf(done);
        rows.removeAllViews();
        rendered.clear();
        for (int i = 0; i < shown.size(); i++) {
            rows.addView(resultRow(shown.get(i), i), resultSize());
            rendered.add(shown.get(i));
        }
        ruleRows();
        if (at >= 0)
            rows.getChildAt(at).requestFocus();
        return true;
    }

    private MatchWork workLine(BaseTags tags) {
        int at = rendered.indexOf(tags);
        return at < 0 ? null : rows.getChildAt(at).findViewWithTag(MatchWork.TAG);
    }

    /** The remote rests on the row while its match is saved, as the notice over the page held it before. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return working != null || super.dispatchKeyEvent(event);
    }

    /** The two buttons on a match opened from a title; none when opened from Library Care itself. */
    private TextView[] matchButtons(LinearLayout row, boolean current) {
        if (fromTitle.isEmpty())
            return new TextView[0];
        // On the current match the buttons fetch its details and artwork again (FILES.md › Fix match page).
        String verb = current ? "Refresh" : "Match";
        TextView[] buttons = {text(verb + " and return", 14), text(verb + " and stay", 14)};
        // R105/§10: each button its own icon.
        PreviewIcon.apply(buttons[0], "scan", 14);
        PreviewIcon.apply(buttons[1], "check", 14);
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setPadding(dp(14), dp(6), dp(14), dp(6));
            buttons[i].setSingleLine(true);
            buttons[i].setVisibility(INVISIBLE);
            buttons[i].setTag(i == 0 ? "semantic:match.return" : "semantic:match.stay");
            LayoutParams size = new LayoutParams(-2, -2);
            size.rightMargin = dp(10);
            row.addView(buttons[i], size);
        }
        return buttons;
    }

    private void paintMatchButtons(TextView[] buttons, boolean shown, int chosen) {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setVisibility(shown ? VISIBLE : INVISIBLE);
            android.graphics.drawable.GradientDrawable box = new android.graphics.drawable.GradientDrawable();
            box.setCornerRadius(dp(8));
            if (i == chosen)
                box.setColor(SupernovaStyle.FOCUS_TEXT);
            else
                box.setStroke(Math.max(1, dp(1)), SupernovaStyle.FOCUS_TEXT);
            buttons[i].setBackground(box);
            int ink = i == chosen ? Color.WHITE : SupernovaStyle.FOCUS_TEXT;
            buttons[i].setTextColor(ink);
            // R280: the icon is in its words' colour (it stayed white on the white row).
            SupernovaStyle.inkIcons(buttons[i], ink);
        }
    }

    /** The page's colour: plain charcoal, as every page (RULES). */
    /** R176: the page base is black. */
    static final int PAGE = 0xFF000000;

    /**
     * Shows the hosting activity as the Fix match page, full screen (owner, 12 Nov 2026). Kept under its old name
     * for the two scraping activities.
     */
    public static void asSidePanel(android.app.Activity activity) {
        android.view.Window window = activity.getWindow();
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(PreviewUtilityBackground.SPECKLE_BASE));
    }

    /** Marks the result that is today's match ("Current"). */
    public void setCurrentOnlineId(long onlineId) {
        currentOnlineId = onlineId;
    }

    /**
     * Every piece of artwork has its edge (RULES §14). R282: the picture is cut to the edge's round corners, as on
     * Search; its square ones showed past the edge on the focused white row.
     */
    private void roundedArtwork(ImageView image) {
        android.graphics.drawable.GradientDrawable card = new android.graphics.drawable.GradientDrawable();
        card.setColor(NO_ARTWORK);
        card.setCornerRadius(dp(4));
        image.setBackground(card);
        image.setClipToOutline(true);
        image.setForeground(new ArtworkEdge(getContext(), 4, false));
    }

    private View poster(BaseTags tags) {
        ImageView image = new ImageView(getContext());
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        roundedArtwork(image);
        com.archos.mediascraper.ScraperImage art = tags.getDefaultPoster();
        String url = art == null ? null : art.getThumbUrl();
        if (url == null || url.isEmpty()) {
            // R192: a match with no artwork shows the no-artwork card (charcoal, its kind's icon), not a blank box.
            image.setTag("semantic:match.no-artwork");
            image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            image.setPadding(dp(10), dp(18), dp(10), dp(18));
            image.setImageDrawable(new PreviewIcon(tags instanceof MovieTags ? "movie" : "tv"));
            return image;
        }
        try {
            com.squareup.picasso.Picasso.get().load(url).resize(dp(40), dp(60)).centerCrop().into(image);
        } catch (RuntimeException unavailable) {
            // No picture loader (tests, early start): the grey card stays.
        }
        return image;
    }

    static String displayTitle(BaseTags tags) {
        if (tags instanceof MovieTags)
            return String.valueOf(((MovieTags) tags).getTitle());
        if (tags instanceof EpisodeTags) {
            // An episode reads by its number and name ("S2 E7 · The Long Lunch"; `fix-match-0158-25/tv/03`).
            EpisodeTags episode = (EpisodeTags) tags;
            String number = "S" + episode.getSeason() + " E" + episode.getEpisode();
            String name = episode.getTitle();
            return name == null || name.trim().isEmpty() ? number : number + " · " + name.trim();
        }
        return label(tags);
    }

    /** The card behind a match with no artwork. */
    static final int NO_ARTWORK = 0xFF22262D;

    /** R192 (owner, 14 Dec): "2026 · Movie", "Unknown · Movie" (the app says Movie, never Film), "TV series". */
    static String about(BaseTags tags) {
        if (tags instanceof MovieTags) {
            int year = ((MovieTags) tags).getYear();
            return (year > 0 ? String.valueOf(year) : "Unknown") + " · Movie";
        }
        if (tags instanceof ShowTags) {
            int year = ((ShowTags) tags).getPremieredYear();
            return (year > 0 ? year + " · " : "") + "TV show";
        }
        if (tags instanceof EpisodeTags) {
            java.util.Date aired = ((EpisodeTags) tags).getAired();
            if (aired == null)
                return "Episode";
            java.util.Calendar when = java.util.Calendar.getInstance();
            when.setTime(aired);
            return when.get(java.util.Calendar.YEAR) + " · Episode";
        }
        return "";
    }

    /**
     * The left column's top (FILES.md › Fix match page, `fix-match-0158-25/tv/01`–`03`): **This movie / This show /
     * This episode** with its artwork, the title, what it is matched as now, the file (a show: its seasons and
     * episodes) and where it lives. Labels soft, values white (RULES: label/value pairs).
     */
    public void setThisTitle(String kind, String name, String artUrl, String matchedAs, String fileLabel,
                             String fileValue, String where) {
        if (leftColumn == null || leftColumn.findViewWithTag("semantic:match.this-file") != null)
            return;
        this.kind = kind == null ? "movie" : kind;
        LinearLayout block = new LinearLayout(getContext());
        block.setOrientation(VERTICAL);
        block.setTag("semantic:match.this-file");
        LinearLayout headingLine = new LinearLayout(getContext());
        headingLine.setGravity(Gravity.CENTER_VERTICAL);
        boolean episode = "episode".equals(this.kind);
        boolean show = "show".equals(this.kind);
        TextView heading = text(episode ? "This episode" : show ? "This show" : "This movie", 15);
        heading.setTag("semantic:match.this-heading");
        heading.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        PreviewIcon.apply(heading, episode ? "video" : show ? "tv" : "film", 14);
        headingLine.addView(heading, new LayoutParams(0, -2, 1));
        block.addView(headingLine);
        LinearLayout card = new LinearLayout(getContext());
        card.setGravity(Gravity.TOP);
        card.setPadding(0, dp(10), 0, 0);
        ImageView art = new ImageView(getContext());
        art.setTag("semantic:match.this-art");
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        roundedArtwork(art);
        loadInto(art, artUrl, episode ? 88 : 48, episode ? 50 : 70);
        if (artUrl == null || artUrl.isEmpty()) {
            art.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            art.setPadding(dp(10), dp(14), dp(10), dp(14));
            art.setImageDrawable(new PreviewIcon(show || episode ? "tv" : "movie"));
        }
        card.addView(art, new LayoutParams(dp(episode ? 88 : 48), dp(episode ? 50 : 70)));
        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        TextView title = text(name == null ? "" : name, 16);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);
        String now = matchedAs == null ? "" : matchedAs.replaceFirst("^Matched now as ", "");
        String[][] pairs = {
            {episode ? "Show" : "Matched now as", now.isEmpty() ? "Not matched yet" : now},
            {fileLabel, fileValue},
            {"Where", where}
        };
        for (String[] pair : pairs) {
            if (pair[0] == null || pair[1] == null || pair[1].isEmpty())
                continue;
            TextView line = text("", 13);
            line.setText(pair(pair[0], pair[1]));
            line.setSingleLine(true);
            line.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            line.setPadding(0, dp(3), 0, 0);
            words.addView(line);
        }
        LayoutParams wordsSize = new LayoutParams(0, -2, 1);
        wordsSize.leftMargin = dp(12);
        card.addView(words, wordsSize);
        block.addView(card);
        LayoutParams size = new LayoutParams(-1, -2);
        size.bottomMargin = dp(14);
        leftColumn.addView(block, 0, size);
        help.setText(episode ? HELP_EPISODE : show ? helpShow(showEpisodes) : HELP_MOVIE);
        if (episode && changeShow != null)
            addChangeShow();
    }

    /** "Label value": the label soft near-white, the value pure white. */
    private static CharSequence pair(String label, String value) {
        android.text.SpannableStringBuilder words = new android.text.SpannableStringBuilder(label);
        words.setSpan(new android.text.style.ForegroundColorSpan(SupernovaStyle.TEXT_SECONDARY), 0, label.length(),
                      android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.append(" ").append(value);
        return words;
    }

    private void loadInto(ImageView image, String url, int widthDp, int heightDp) {
        if (url == null || url.isEmpty())
            return;
        try {
            com.squareup.picasso.Picasso.get().load(url).resize(dp(widthDp), dp(heightDp)).centerCrop().into(image);
        } catch (RuntimeException unavailable) {
            // No picture loader (tests, early start): the grey card stays.
        }
    }

    /** A show's episode count, for its help line and its matches' "Matches all N episodes". */
    public void setShowEpisodes(int episodes) {
        showEpisodes = Math.max(0, episodes);
        if ("show".equals(kind))
            help.setText(helpShow(showEpisodes));
    }

    /** The file and folder names, so a number or year in them ranks the right title first (R107). */
    public void setFileHints(String... names) {
        hints = MatchHints.of(names);
    }

    public void setSubject(String fileName) {
        if (!fromTitle.isEmpty())
            return;
        if (fileName == null || fileName.isEmpty())
            title.setText("Fix match");
        else
            title.setText("Fix match · " + fileName);
    }

    private String fromTitle = "";

    /**
     * After "Match and stay" the page that finishes the match opens Files › Library Care instead of returning to the
     * title (owner, 16 Nov 2026). Read once by the scraping activity when it closes.
     */
    public static volatile boolean stayOnFiles;

    /** Opens Files › Library Care if the last choice was "Match and stay". */
    public static void finishTo(android.app.Activity activity) {
        if (!stayOnFiles)
            return;
        stayOnFiles = false;
        activity.startActivity(new android.content.Intent(activity, MainActivityLeanback.class)
                                   .putExtra("preview_tab", 3)
                                   .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP));
    }

    /** The keyboard shows while you type; in the results it folds away so they get the room. */
    private final ViewTreeObserver.OnGlobalFocusChangeListener focusWatcher = this::focusMoved;

    private void focusMoved(View before, View after) {
        if (after == null || !isInside(after, this))
            return;
        // On the full page there is room for both (fix-match-from-details/v2): the keyboard stays in view.
        keyboard.setVisibility(VISIBLE);
    }

    private static boolean isInside(View view, View parent) {
        for (View at = view; at != null; ) {
            if (at == parent)
                return true;
            ViewParent next = at.getParent();
            at = next instanceof View ? (View) next : null;
        }
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(focusWatcher);
    }

    public void searching() {
        setResults(Collections.emptyList());
        status.setText("Searching…");
    }

    public void unavailable() {
        setResults(Collections.emptyList());
        status.setText("Search unavailable. Please try again.");
    }

    public void setResults(List<BaseTags> found) {
        // R107: a number in the file name puts that title first, then the name's year.
        List<BaseTags> results = hints.ranked(found);
        boolean append = results.size() >= rendered.size();
        for (int i = 0; append && i < rendered.size(); i++)
            append = rendered.get(i) == results.get(i);
        if (!append) {
            boolean focused = rows.hasFocus();
            rows.removeAllViews();
            rendered.clear();
            if (focused) {
                keyboard.setVisibility(VISIBLE);
                keyboard.focusLastKey();
            }
        }
        for (int i = rendered.size(); i < results.size(); i++) {
            BaseTags tags = results.get(i);
            rows.addView(resultRow(tags, i), resultSize());
            rendered.add(tags);
        }
        ruleRows();
        if (results.isEmpty())
            status.setText("No matches");
        else
            status.setText("episode".equals(kind) ? episodesHeading() : "Matches on TMDB");
    }

    private LayoutParams resultSize() {
        LayoutParams cell = new LayoutParams(-1, -2);
        cell.bottomMargin = dp(8);
        return cell;
    }

    private LinearLayout resultRow(BaseTags tags, int index) {
        boolean episode = tags instanceof EpisodeTags;
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag("semantic:match.result:" + index);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        row.setPadding(dp(10), dp(8), dp(12), dp(8));
        row.setBackground(null);
        // Artwork on every row (`fix-match-0158-25`): a poster, or an episode's still.
        row.addView(poster(tags), new LayoutParams(dp(episode ? 88 : 40), dp(episode ? 50 : 60)));
        LinearLayout words = new LinearLayout(getContext());
        words.setOrientation(VERTICAL);
        TextView title = text(displayTitle(tags), 16);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);
        String about = about(tags);
        if (!about.isEmpty()) {
            TextView detail = text(about, 13);
            detail.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            detail.setPadding(0, dp(3), 0, 0);
            words.addView(detail);
        }
        String reason = hints.reason(tags);
        if (reason.isEmpty() && tags instanceof ShowTags && showEpisodes > 0)
            reason = "Matches all " + showEpisodes + " episodes";
        if (!reason.isEmpty()) {
            TextView why = text(reason, 13);
            why.setTag("semantic:match.reason");
            why.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            why.setPadding(0, dp(3), 0, 0);
            words.addView(why);
        }
        // R105: an episode's description shows on its focused row, replacing the Match Preview pop-up.
        TextView plot = null;
        String story = tags.getPlot();
        if (episode && story != null && !story.trim().isEmpty()) {
            plot = text(story.trim(), 13);
            plot.setTag("semantic:match.plot");
            plot.setMaxLines(3);
            plot.setEllipsize(TextUtils.TruncateAt.END);
            plot.setPadding(0, dp(6), 0, 0);
            plot.setVisibility(GONE);
            words.addView(plot);
        }
        // R280: the words and the pill share a line; the buttons get the whole width under it (the pill's column took
        // so much of it that the second button broke over four lines).
        LinearLayout beside = new LinearLayout(getContext());
        beside.setGravity(Gravity.CENTER_VERTICAL);
        beside.addView(words, new LayoutParams(0, -2, 1));
        LinearLayout column = new LinearLayout(getContext());
        column.setOrientation(VERTICAL);
        column.addView(beside, new LayoutParams(-1, -2));
        LayoutParams columnSize = new LayoutParams(0, -2, 1);
        columnSize.leftMargin = dp(12);
        row.addView(column, columnSize);
        boolean current = isCurrent(tags);
        TextView pill = null;
        if (current || index == 0) {
            pill = text(current ? "Current" : "Best match", 13);
            pill.setTag(current ? "semantic:match.current" : "semantic:match.best");
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setPadding(dp(8), dp(4), dp(8), dp(4));
            paintPill(pill, false);
        }
        // Pills in a fixed column on the right, so they line up row to row.
        FrameLayout pills = new FrameLayout(getContext());
        if (pill != null)
            pills.addView(pill, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL));
        LayoutParams pillsSize = new LayoutParams(dp(PILLS_DP), -2);
        pillsSize.leftMargin = dp(10);
        beside.addView(pills, pillsSize);
        row.setContentDescription(label(tags));
        // The focused match offers Match and return (first) and Match and stay; on the current match, Refresh.
        int[] choice = {0};
        LinearLayout buttonLine = new LinearLayout(getContext());
        buttonLine.setVisibility(GONE);
        buttonLine.setPadding(0, dp(8), 0, 0);
        column.addView(buttonLine);
        TextView[] actions = matchButtons(buttonLine, current);
        TextView focusPill = pill;
        TextView focusPlot = plot;
        row.setOnFocusChangeListener((v, focused) -> {
            // The focused match is the white box with black text (RULES §3).
            v.setBackground(focused ? SupernovaStyle.rounded(getContext(), SupernovaStyle.FOCUS_FILL, 10)
                                    : rule(rows.indexOfChild(v)));
            inkWords(words, focused);
            if (focusPill != null)
                paintPill(focusPill, focused);
            if (focusPlot != null)
                focusPlot.setVisibility(focused ? VISIBLE : GONE);
            paintMatchButtons(actions, focused, choice[0]);
            buttonLine.setVisibility(focused && actions.length > 0 && working != tags ? VISIBLE : GONE);
        });
        column.addView(new MatchWork(getContext()), new LayoutParams(-1, -2));
        row.setOnClickListener(v -> {
            boolean stay = !fromTitle.isEmpty() && choice[0] == 1;
            staysHere = stay && isCurrent(tags);
            stayOnFiles = stay && !staysHere;
            choose.accept(tags);
        });
        row.setOnKeyListener((v, key, event) -> moveFromRow(row, key, event, actions, choice));
        return row;
    }

    private boolean moveFromRow(LinearLayout row, int key, KeyEvent event, TextView[] actions, int[] choice) {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
            return false;
        int index = rows.indexOfChild(row);
        if (actions.length > 1 && key == KeyEvent.KEYCODE_DPAD_RIGHT && choice[0] == 0) {
            choice[0] = 1;
            paintMatchButtons(actions, true, 1);
            return true;
        }
        if (actions.length > 1 && key == KeyEvent.KEYCODE_DPAD_LEFT && choice[0] == 1) {
            choice[0] = 0;
            paintMatchButtons(actions, true, 0);
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || (key == KeyEvent.KEYCODE_DPAD_UP && index == 0)) {
            keyboard.setVisibility(VISIBLE);
            keyboard.focusLastKey();
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
            return true;
        if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
            int next = index + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
            if (next >= 0 && next < rows.getChildCount())
                rows.getChildAt(next).requestFocus();
            return true;
        }
        return false;
    }

    /** Best match and Current: an outlined pill, white on the page and black on the focused white row. */
    private void paintPill(TextView pill, boolean focused) {
        android.graphics.drawable.GradientDrawable outline = new android.graphics.drawable.GradientDrawable();
        outline.setCornerRadius(dp(14));
        outline.setStroke(Math.max(1, dp(1)), focused ? SupernovaStyle.FOCUS_TEXT : 0xB3FFFFFF);
        pill.setBackground(outline);
        pill.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
    }

    /** R192 (RULES §5): faint lines between the match rows, never under the last. */
    private void ruleRows() {
        for (int i = 0; i < rows.getChildCount(); i++) {
            View row = rows.getChildAt(i);
            if (!row.hasFocus() && !row.isFocused())
                row.setBackground(rule(i));
        }
    }

    private android.graphics.drawable.Drawable rule(int index) {
        if (index < 0 || index >= rows.getChildCount() - 1)
            return null;
        return new RowRule(Math.max(1, dp(1) / 2));
    }

    /** A faint line along a row's foot (about 8% white, RULES §5). */
    static final class RowRule extends android.graphics.drawable.Drawable {
        static final int COLOUR = 0x14FFFFFF;
        private final android.graphics.Paint paint = new android.graphics.Paint();
        private final int height;

        RowRule(int height) {
            this.height = height;
            paint.setColor(COLOUR);
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            android.graphics.Rect b = getBounds();
            canvas.drawRect(b.left, b.bottom - height, b.right, b.bottom, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    public void focusInput() {
        keyboard.setVisibility(VISIBLE);
        keyboard.focusLastKey();
    }

    public void refresh() {
        removeCallbacks(query);
        query.run();
    }

    /**
     * An episode's page (R106, `fix-match-0158-25/tv/03`): the right column is "Episodes of <show>", and **Change
     * show** sits beside the This episode heading. Nothing sits behind a pop-up and every line wraps.
     */
    public void parentSeries(String name, Runnable change) {
        kind = "episode";
        changeShowName = name;
        changeShow = change;
        help.setText(HELP_EPISODE);
        status.setText(episodesHeading());
        addChangeShow();
    }

    private String episodesHeading() {
        return changeShowName == null || changeShowName.isEmpty() ? "Episodes" : "Episodes of " + changeShowName;
    }

    private void addChangeShow() {
        View block = leftColumn == null ? null : leftColumn.findViewWithTag("semantic:match.this-file");
        if (!(block instanceof LinearLayout) || block.findViewWithTag("semantic:match.change-series") != null)
            return;
        TextView action = text("Change show", 14);
        PreviewIcon.apply(action, "swap", 14);
        action.setPadding(dp(12), dp(6), dp(12), dp(6));
        action.setFocusable(true);
        action.setFocusableInTouchMode(true);
        action.setBackground(PreviewDialog.focus(getContext()));
        action.setOnClickListener(view -> changeShow.run());
        action.setTag("semantic:match.change-series");
        ((LinearLayout) ((LinearLayout) block).getChildAt(0)).addView(action);
    }

    private void focusResults() {
        if (rows.getChildCount() > 0)
            rows.getChildAt(0).requestFocus();
    }

    public static String label(BaseTags tags) {
        if (tags instanceof MovieTags) {
            MovieTags movie = (MovieTags) tags;
            return movie.getTitle() + (movie.getYear() > 0 ? " (" + movie.getYear() + ")" : "");
        }
        if (tags instanceof ShowTags)
            return ((ShowTags) tags).getTitle();
        if (tags instanceof EpisodeTags) {
            EpisodeTags episode = (EpisodeTags) tags;
            return episode.getShowTitle() + " · S" + episode.getSeason() + " E" + episode.getEpisode();
        }
        return "Metadata match";
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(focusWatcher);
        removeCallbacks(query);
        super.onDetachedFromWindow();
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        return view;
    }

    private int dp(int size) {
        return PreviewDialog.dp(getContext(), size);
    }
}
