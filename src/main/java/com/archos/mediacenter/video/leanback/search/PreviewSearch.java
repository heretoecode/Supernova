package com.archos.mediacenter.video.leanback.search;

import android.app.Activity;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.data.LibraryNews;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediacenter.video.leanback.TvLayout;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.os.SystemClock;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.recyclerview.widget.*;
import androidx.leanback.widget.Presenter;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.mappers.TvshowCursorMapper;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.browser.adapters.mappers.VideoCursorMapper;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediaprovider.video.ScraperStore;
import com.archos.mediaprovider.video.VideoStore;
import com.squareup.picasso.Picasso;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.people.WhoseLine;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.utils.WhileOnScreen;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Local Nova search, with recycled compact rows and no remote discovery result universe. */
public final class PreviewSearch extends LinearLayout {
    private final Activity activity;
    private final EditText query;
    private PreviewKeyboard keyboard;
    private final TextView status;
    private final WholeRowList results;
    private final LinearLayoutManager layout;
    private final ResultAdapter adapter = new ResultAdapter(false);
    /**
     * R153 (owner, 12 Dec): the results split in two: **In your library** in the top two-thirds and **Stream more
     * from …** in the bottom third, each its own list scrolling on its own with fade bands and arrows.
     */
    private final ResultAdapter streamAdapter = new ResultAdapter(true);
    private PreviewFocusRecycler streamResults;
    private ResultLists split;
    private LinearLayout libraryPart;
    private LinearLayout streamPart;
    private TextView libraryHeading;
    private TextView libraryCount;
    private TextView streamTitle;
    /** The library row the remote left for the streaming list, so Up comes back to it. */
    private int libraryRowLeft;
    private final List<Result> items = new ArrayList<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    /** R11: online lookups have their own threads, so they never queue behind or ahead of a library search. */
    private final ExecutorService online = Executors.newFixedThreadPool(2);
    static final long ONLINE_LIMIT_MS = 8000;
    private CancellationSignal cancellation;
    private int generation;
    private long selectedId = -1;
    private boolean restoring;
    private Parcelable scrollState;
    private Runnable pending;
    /** The search whose results show, and which library they were found in, and when. */
    private int foundFor = -1;
    private int foundIn = -1;
    private long foundAt;
    private final LibraryNews news;
    /** A title was removed or deleted, here or on its Details page on top: its row goes at once. */
    private final Runnable departed = this::withoutTheDeparted;
    private String detailsFocusToken = "";
    private WeakReference<View> detailsOpener = new WeakReference<>(null);
    private boolean detailsWindowAway;
    private final int mode;

    private static class Result {
        Video video;
        Tvshow show;
        String genres;
        int rank;
        long showId;
        boolean people;
        /** A 16:9 backdrop for the thumbnail (SEARCH.md), when the library has one. */
        Uri backdrop;
        /** For a person match, who and why: "Taylor Sheridan · director" (SEARCH.md). */
        String reason = "";

        Result(Video video, String genres) {
            this.video = video;
            this.genres = genres;
        }

        Result(Tvshow show, String genres) {
            this.show = show;
            this.genres = genres;
        }

        /** A title to stream, under its group's heading ("Stream more from the world of …"). */
        SearchStreaming.Title stream;
        String streamHeading = "";
        /** #364: a title Seerr can ask for, under "Not in Your Library". */
        com.archos.mediacenter.video.requests.SeerrTitle outside;

        Result(com.archos.mediacenter.video.requests.SeerrTitle outside) {
            this.outside = outside;
            this.streamHeading = OutsideResults.HEADING;
            this.genres = "";
        }

        /** In the lower list: what streams and what can be asked for. */
        boolean elsewhere() {
            return stream != null || outside != null || loading;
        }

        Result(SearchStreaming.Title stream, String heading) {
            this.stream = stream;
            this.streamHeading = heading;
            this.genres = "";
        }

        /** The streaming group's "Looking on your services" row while it loads (SEARCH.md `tv/04`). */
        boolean loading;

        long id() {
            if (loading)
                return -1_999_999_999L;
            if (stream != null)
                return -2_000_000_000L - stream.id;
            if (outside != null)
                return -4_000_000_000L - 2 * outside.id - (outside.show() ? 1 : 0);
            return show == null ? video.getId() : -show.getTvshowId() - 2;
        }

        /** Films · TV shows · Episodes · People (matched by cast, crew or studio rather than the title). */
        String group() {
            if (elsewhere())
                return STREAM;
            if (people)
                return PEOPLE;
            if (show != null)
                return SHOWS;
            return video instanceof Episode ? EPISODES : FILMS;
        }
    }

    private ScrollView guidancePanel;
    /** Before typing: Genres and People in your library (SEARCH.md; `search-v6/tv/09`, `10`). */
    private TextView genreHeading;
    private LinearLayout genreGrid;
    private TextView peopleHeading;
    private LinearLayout peopleRow;
    private SearchLanding landing;
    /** #364: Trending, Popular and Coming Soon before typing; and what Seerr finds that isn't here. */
    private DiscoverRows discover;
    private OutsideResults outside;
    private OutsideResults.Found outsideFound;
    /** Nothing in the library matches (`search-v6/tv/06`): centred on the right. */
    private LinearLayout nothingPanel;
    private TextView nothingTitle;
    private TextView nothingLines;
    private LinearLayout filters;
    /** The search field's box and icon, for Voice's "Listening…" (`search-v6/tv/07`). */
    private LinearLayout searchBox;
    private ImageView fieldIcon;
    private android.speech.SpeechRecognizer recognizer;
    private boolean listening;
    private LinearLayout recentChips;
    private View recentLine;
    private LinearLayout resultColumn;
    private int levelShift;
    private String filter = ALL;
    private String lastQuery = "";

    static final String ALL = "All";
    static final String FILMS = "Films";
    static final String SHOWS = "TV shows";
    static final String EPISODES = "Episodes";
    static final String PEOPLE = "People";
    static final String STREAM = "Stream";
    static final String[] FILTERS = {ALL, FILMS, SHOWS, EPISODES, PEOPLE};
    static final String RECENT_KEY = "preview_search_recent";
    static final int RECENT_MAX = 8;
    /** Recent searches on the landing: the last three (owner, 25 Nov; search-v6/tv/09). */
    static final int RECENT_SHOWN = 3;
    static final int GROUP_CAP = 20;
    static final int MATCH = 0xFFFFFFFF;

    public PreviewSearch(Activity activity, int mode, Bundle state) {
        super(activity);
        Diagnostics.uiState("search", "results", "list", "none", "none", 0);
        this.activity = activity;
        this.mode = mode;
        news = new LibraryNews(activity, this::libraryChanged);
        outside = new OutsideResults(activity, this::outsideFound);
        setOrientation(VERTICAL);
        setPadding(TvLayout.sideMargin(getContext()), dp(8), TvLayout.sideMargin(getContext()), dp(14));
        setBackgroundColor(Color.TRANSPARENT);
        // Approved 0.156 Search (mock-ups search/01-07): one charcoal panel, keyboard left, results right.
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(HORIZONTAL);
        android.graphics.drawable.GradientDrawable glass = new android.graphics.drawable.GradientDrawable();
        glass.setColor(SupernovaStyle.GLASS);
        glass.setCornerRadius(dp(Math.round(SupernovaStyle.PANEL_RADIUS_DP)));
        glass.setStroke(Math.max(1, dp(1)), SupernovaStyle.GLASS_EDGE);
        // 0.158 (page sheet SEARCH.md): plain charcoal, content straight on the page, no panel.
        panel.setBackground(null);
        panel.setPadding(0, dp(12), 0, dp(10));
        addView(panel, new LayoutParams(-1, 0, 1));
        LinearLayout keyboardColumn = new LinearLayout(activity);
        keyboardColumn.setOrientation(VERTICAL);
        LayoutParams keyboardSize = new LayoutParams(0, -1, .41f);
        panel.addView(keyboardColumn, keyboardSize);
        View divider = new View(activity);
        divider.setBackgroundColor(SupernovaStyle.HEADING_LINE);
        LayoutParams dividerSize = new LayoutParams(Math.max(1, dp(1)), -1);
        dividerSize.leftMargin = dp(18);
        dividerSize.rightMargin = dp(18);
        divider.setVisibility(INVISIBLE);
        panel.addView(divider, dividerSize);
        LinearLayout search = new LinearLayout(activity);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(12), 0, dp(8), 0);
        android.graphics.drawable.GradientDrawable field = new android.graphics.drawable.GradientDrawable();
        field.setColor(SupernovaStyle.PANEL_REST);
        field.setCornerRadius(dp(12));
        search.setBackground(field);
        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.drawable.preview_search);
        search.addView(icon, new LayoutParams(dp(18), dp(18)));
        searchBox = search;
        fieldIcon = icon;
        query = new KeyboardInput(activity);
        query.setId(View.generateViewId());
        query.setHint("Movies, TV shows, people…");
        query.setTextColor(-1);
        query.setHintTextColor(0xff9aa3b2);
        query.setTextSize(17);
        query.setSingleLine(true);
        query.setMaxLines(1);
        query.setGravity(Gravity.CENTER_VERTICAL);
        query.setIncludeFontPadding(false);
        query.setBackgroundColor(Color.TRANSPARENT);
        query.setCursorVisible(true);
        query.setLongClickable(false);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH |
                            EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        query.setPadding(dp(12), 0, dp(12), 0);
        search.addView(query, new LayoutParams(0, dp(38), 1));
        LayoutParams searchSize = new LayoutParams(-1, -2);
        searchSize.bottomMargin = dp(8);
        keyboardColumn.addView(search, searchSize);
        query.setShowSoftInputOnFocus(false);

        resultColumn = new LinearLayout(activity);
        resultColumn.setOrientation(VERTICAL);
        panel.addView(resultColumn, new LayoutParams(0, -1, .59f));
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        filters = new LinearLayout(activity);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        for (String name : FILTERS)
            filters.addView(filterChip(name));
        top.addView(filters, new LayoutParams(-2, -2));
        status = text("", 12);
        status.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        status.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        top.addView(status, new LayoutParams(0, -2, 1));
        resultColumn.addView(top, new LayoutParams(-1, -2));
        resultColumn.addView(searchingLine(), new LayoutParams(-1, -2));
        filters.setVisibility(GONE);
        results = new WholeRowList(activity);
        results.setId(View.generateViewId());
        query.setNextFocusRightId(results.getId());
        layout = new LinearLayoutManager(activity);
        results.setLayoutManager(layout);
        results.setAdapter(adapter);
        FrameLayout resultArea = new FrameLayout(activity);
        resultColumn.addView(resultArea, new LayoutParams(-1, 0, 1));
        resultArea.addView(splitLists(), new FrameLayout.LayoutParams(-1, -1));
        guidancePanel = new ScrollView(activity) {
            /** #364: what the remote is on comes in whole: its ring, and a person's name and titles under it. */
            @Override
            protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
                int room = Math.max(0, getChildAt(0).getHeight() - rect.bottom);
                Rect whole = new Rect(rect.left, rect.top, rect.right, rect.bottom + Math.min(dp(48), room));
                return super.computeScrollDeltaToGetChildRectOnScreen(whole);
            }
        };
        // More than fits: arrows in the margin, never a scroll bar (RULES §16).
        guidancePanel.setVerticalScrollBarEnabled(false);
        guidancePanel.setClipChildren(false);
        guidancePanel.addView(guidance());
        resultArea.addView(guidancePanel, new FrameLayout.LayoutParams(-1, -1));
        resultArea.addView(nothing(), new FrameLayout.LayoutParams(-1, -1));
        results.setVisibility(GONE);
        Diagnostics.uiRebuild(results, "search.results", "adapter_created", 0, adapter.getItemCount(), true);
        buildKeyboard(keyboardColumn);
        View spacer = new View(activity);
        keyboardColumn.addView(spacer, new LayoutParams(-1, 0, 1));

        query.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                schedule(s.toString());
            }
            @Override
            public void afterTextChanged(Editable e) {
            }
        });
        query.setOnEditorActionListener((v, id, event) -> {
            hideKeyboard();
            if (!items.isEmpty())
                results.requestFocus();
            return true;
        });
        if (state != null) {
            selectedId = state.getLong("preview_search_selected", -1);
            scrollState = state.getParcelable("preview_search_scroll");
            restoring = state.getBoolean("preview_search_results_focused", selectedId != -1);
            filter = state.getString("preview_search_filter", ALL);
            keyboard.restoreKey(state.getString("preview_search_key", "T"));
            query.setText(state.getString("preview_search_query", ""));
        }
        if (!restoring)
            keyboard.focusLastKey();
        // R150: the index is ready before the first key (built once in the background and kept).
        if (query.length() == 0)
            main.post(this::warmIndex);
    }

    /**
     * P107 (owner, 5 Dec): the right-hand column's first line ("Searching for …" while a search runs, the first heading
     * before typing) sits on the search box's centre line; everything under it moves up by the same amount. Measured
     * after each layout, so it holds whatever the font and the size.
     */
    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        TextView first = firstRightLine();
        if (first == null || searchBox == null || resultColumn == null || first.getHeight() == 0)
            return;
        int box = yIn(searchBox) + searchBox.getHeight() / 2;
        int line = yIn(first) + (first.getPaddingTop() + first.getHeight() - first.getPaddingBottom()) / 2;
        // Where it stands unscrolled: the landing is longer than the page since Discover (#364).
        if (guidancePanel != null && guidancePanel.getVisibility() == VISIBLE)
            line += guidancePanel.getScrollY();
        int delta = line - box;
        if (Math.abs(delta) < 1)
            return;
        levelShift -= delta;
        post(() -> {
            LayoutParams size = (LayoutParams) resultColumn.getLayoutParams();
            if (size.topMargin == levelShift)
                return;
            size.topMargin = levelShift;
            resultColumn.setLayoutParams(size);
        });
    }

    /** The right column's first line: the searching title, else the first heading of the landing, else none. */
    private TextView firstRightLine() {
        if (searchingLine != null && searchingLine.getVisibility() == VISIBLE)
            return searchingTitle;
        // R146: In your library sits on the field text's centre line too (it was about 15 px low).
        if (libraryPart != null && libraryPart.getVisibility() == VISIBLE)
            return libraryHeading;
        if (streamPart != null && streamPart.getVisibility() == VISIBLE)
            return streamTitle;
        if (guidancePanel == null || guidancePanel.getVisibility() != VISIBLE)
            return null;
        if (recentLine != null && recentLine.getVisibility() == VISIBLE)
            return (TextView) ((ViewGroup) recentLine).getChildAt(0);
        if (discover != null && discover.shows())
            return discover.firstHeading();
        if (genreHeading != null && genreHeading.getVisibility() == VISIBLE)
            return genreHeading;
        return null;
    }

    private int yIn(View view) {
        int y = 0;
        View at = view;
        while (at != null && at != this) {
            y += at.getTop();
            at = at.getParent() instanceof View ? (View) at.getParent() : null;
            if (at != null && at != this)
                y -= at.getScrollY();
        }
        return y;
    }

    // ---- before typing: recent searches and "What you can search" ------------------------------------------

    /**
     * Before typing (SEARCH.md, `search-v6/tv/09` with history, `tv/10` without): Recent searches (clock icon), the
     * last three as rows with a magnifying glass, Clear history at the end of the heading; Genres in your library (tag
     * icon), 16:9 cards four across; People in your library (person icon), six cast cards. Headings with icons, about
     * 26 px below and 64 px above (RULES §5).
     */
    private View guidance() {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        column.setPadding(dp(8), dp(4), dp(8), dp(16));
        LinearLayout line = new LinearLayout(activity);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = heading("Recent searches", "history");
        line.addView(heading, new LayoutParams(0, -2, 1));
        TextView clear = TvButton.create(activity, "Clear history", this::clearRecent, false);
        PreviewIcon.apply(clear, "close", 12);
        SupernovaStyle.applyPlainButton(clear);
        clear.setTag("search.recent.clear");
        line.addView(clear);
        column.addView(line, new LayoutParams(-1, -2));
        recentLine = line;
        recentChips = new LinearLayout(activity);
        recentChips.setOrientation(VERTICAL);
        recentChips.setPadding(0, dp(6), 0, 0);
        column.addView(recentChips, new LayoutParams(-1, -2));
        discover = new DiscoverRows(activity, this::artworkCard, this::discoverChanged);
        column.addView(discover, new LayoutParams(-1, -2));
        genreHeading = heading("Genres in Your Library", "tag");
        column.addView(genreHeading, new LayoutParams(-1, -2));
        genreGrid = new LinearLayout(activity);
        genreGrid.setOrientation(VERTICAL);
        genreGrid.setClipChildren(false);
        genreGrid.setClipToPadding(false);
        column.addView(genreGrid, new LayoutParams(-1, -2));
        peopleHeading = heading("People in Your Library", "people");
        column.addView(peopleHeading, new LayoutParams(-1, -2));
        peopleRow = new LinearLayout(activity);
        peopleRow.setClipChildren(false);
        peopleRow.setClipToPadding(false);
        column.addView(peopleRow, new LayoutParams(-1, -2));
        genreHeading.setVisibility(GONE);
        peopleHeading.setVisibility(GONE);
        bindRecent();
        // R207 (owner, 17 Dec): the landing and its pictures prepared once the library was read, so the page opens
        // with them in place; read afresh below only when nothing is prepared yet.
        SearchLanding prepared = SearchLandingCache.landing();
        if (prepared != null) {
            landing = prepared;
            bindLanding();
            return column;
        }
        Context app = activity.getApplicationContext();
        worker.execute(() -> {
            SearchLanding found = SearchLanding.load(app);
            main.post(() -> {
                if (landing != null)
                    return;
                landing = found;
                bindLanding();
            });
        });
        return column;
    }

    /** One row of genres with recent searches, two without (SEARCH.md); then the six people. */
    void bindLanding() {
        if (landing == null || genreGrid == null)
            return;
        boolean recent = recentChips.getVisibility() == VISIBLE;
        boolean above = recent || discover.shows();
        int shown = Math.min(landing.genres.size(), SearchLanding.GENRES_ACROSS * (above ? 1 : 2));
        genreGrid.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < shown; i++) {
            if (i % SearchLanding.GENRES_ACROSS == 0) {
                row = new LinearLayout(activity);
                row.setClipChildren(false);
                row.setClipToPadding(false);
                LayoutParams gap = new LayoutParams(-1, -2);
                gap.bottomMargin = i + SearchLanding.GENRES_ACROSS < shown ? dp(12) : 0;
                genreGrid.addView(row, gap);
            }
            row.addView(genreCard(landing.genres.get(i)), shareOfRow(i % SearchLanding.GENRES_ACROSS,
                                                                     SearchLanding.GENRES_ACROSS));
        }
        // #404: a row that isn't full keeps the cards' one size, as the people's row does.
        for (int i = shown; i % SearchLanding.GENRES_ACROSS != 0; i++)
            row.addView(new View(activity), shareOfRow(i % SearchLanding.GENRES_ACROSS, SearchLanding.GENRES_ACROSS));
        genreHeading.setVisibility(shown > 0 ? VISIBLE : GONE);
        spaceAbove(discover, recent);
        spaceAbove(genreHeading, above);
        peopleRow.removeAllViews();
        // R145: seven across, the same width as the four genres; their size is set by the width.
        for (int i = 0; i < SearchLanding.PEOPLE; i++) {
            if (i < landing.people.size())
                peopleRow.addView(personCard(landing.people.get(i)), shareOfRow(i, SearchLanding.PEOPLE));
            else
                peopleRow.addView(new View(activity), shareOfRow(i, SearchLanding.PEOPLE));
        }
        peopleHeading.setVisibility(landing.people.isEmpty() ? GONE : VISIBLE);
        spaceAbove(peopleHeading, above || shown > 0);
    }

    /** #364: Discover came, went or changed: what the remote is on below it stays where it is on the screen. */
    private void discoverChanged() {
        if (genreGrid == null)
            return;
        View focused = guidancePanel == null ? null : guidancePanel.findFocus();
        int was = focused == null || discover.hasFocus() ? -1 : yIn(focused);
        Object tag = focused == null ? null : focused.getTag();
        bindLanding();
        View same = was < 0 || tag == null ? null : guidancePanel.findViewWithTag(tag);
        if (same == null)
            return;
        if (!same.isFocused())
            same.requestFocus();
        WhileOnScreen.beforeNextPicture(guidancePanel, () -> guidancePanel.scrollBy(0, yIn(same) - was));
    }

    /** A later section's heading sits 64 px below the section above (RULES §5); the first has no gap. */
    private void spaceAbove(View heading, boolean sectionAbove) {
        LayoutParams where = (LayoutParams)heading.getLayoutParams();
        where.topMargin = sectionAbove ? dp(32) : 0;
        where.bottomMargin = dp(7);
        heading.setLayoutParams(where);
    }

    /** R145: an equal share of the row's width, 12 dp between cards and none after the last. */
    private LayoutParams shareOfRow(int index, int across) {
        LayoutParams share = new LayoutParams(0, -2, 1);
        share.rightMargin = index < across - 1 ? dp(12) : 0;
        return share;
    }

    /** A genre's name on its card: this size, or smaller until a long one fits (owner, 1 Jan 2027). */
    private static final int GENRE_NAME_SP = 13;
    private static final int GENRE_NAME_SMALLEST_SP = 9;

    /**
     * A genre card (`search-v6/tv/09`): 214 × 120 at 1080p, a backdrop from a library title of that genre with the
     * artwork edge, the genre and "42 titles" over the foot on a dark fade. Focus grows it with the 4 px ring.
     */
    private View genreCard(SearchLanding.Card genre) {
        FrameLayout card = artworkCard(dp(8), 9f / 16f);
        card.setTag("search.genre." + genre.name);
        card.setContentDescription(genre.name + ", " + genre.count());
        ImageView picture = (ImageView)card.getChildAt(0);
        android.graphics.Bitmap ready = SearchLandingCache.picture(genre.artwork);
        if (ready != null) {
            picture.setImageBitmap(ready);
        } else if (!genre.artwork.isEmpty()) {
            // R207: a picture not prepared yet fades in rather than popping.
            Uri art = Uri.parse(genre.artwork);
            ArtworkRequest.load(picture, art, 0, "search.landing", "backdrop",
                                Picasso.get().load(art).resize(dp(214), dp(120)).centerCrop());
        }
        // R187 (owner, 14 Dec): a stronger shade from the bottom-left, so the words read on any picture.
        View fade = new View(activity);
        fade.setTag("search.genre.shade");
        android.graphics.drawable.GradientDrawable shade = new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.BL_TR,
            new int[] {0xF0000000, 0x99000000, 0x00000000});
        fade.setBackground(shade);
        card.addView(fade, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        words.setPadding(dp(8), 0, dp(6), dp(5));
        TextView name = new FittingName(activity, GENRE_NAME_SP, GENRE_NAME_SMALLEST_SP);
        name.setText(genre.name);
        name.setTag("search.genre.name");
        name.setTextColor(SupernovaStyle.TEXT);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        // R187: the genre's own icon before its name, and a soft shadow behind the words.
        name.setCompoundDrawablesRelative(genreIcon(genre.name), null, null, null);
        name.setCompoundDrawablePadding(dp(5));
        name.setShadowLayer(dp(4), 0, dp(1), 0xCC000000);
        words.addView(name);
        TextView count = text(genre.count(), 10);
        count.setTextColor(0xFFDCE3EE);
        count.setShadowLayer(dp(4), 0, dp(1), 0xCC000000);
        words.addView(count);
        card.addView(words, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        card.setOnClickListener(v -> fill(genre.name));
        return card;
    }

    /** A person card as Details' cast cards (2:3, 112 × 168 at 1080p, initials when no photo), name and count under. */
    private View personCard(SearchLanding.Card person) {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        FrameLayout card = artworkCard(dp(6), 1.5f);
        card.setTag("search.person." + person.name);
        card.setContentDescription(person.name + ", " + person.count());
        ImageView picture = (ImageView)card.getChildAt(0);
        // R188 (owner, 14 Dec): only people with a photo reach here (SearchLanding); no initials card.
        android.graphics.Bitmap ready = SearchLandingCache.picture(person.artwork);
        if (ready != null) {
            picture.setImageBitmap(ready);
        } else if (!person.artwork.isEmpty()) {
            Uri art = Uri.parse(person.artwork);
            ArtworkRequest.load(picture, art, 0, "search.landing", "portrait",
                                Picasso.get().load(art).resize(dp(112), dp(168)).centerCrop());
        }
        card.setOnClickListener(v -> {
            // #364: with Seerr connected a person has a page of their own (`discover-request-v1/tv/08`).
            if (com.archos.mediacenter.video.requests.Seerr.connected(activity))
                activity.startActivity(com.archos.mediacenter.video.leanback.requests.PersonActivity.intent(
                    activity, 0, person.name));
            else
                fill(person.name);
        });
        column.addView(card, new LayoutParams(-1, -2));
        TextView name = text(person.name, 11);
        name.setTextColor(SupernovaStyle.TEXT);
        name.setPadding(0, dp(6), 0, 0);
        column.addView(name);
        TextView count = text(person.count(), 10);
        count.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        column.addView(count);
        return column;
    }

    /** Artwork that is a card: the edge always, focus grows it with the solid ring, never a box (RULES §14). */
    private FrameLayout artworkCard(int radius, float ratio) {
        // R145: the card's height follows its width (genres 16:9, people 2:3), so the row's width sets the size.
        FrameLayout card = new FrameLayout(activity) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                if (MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY) {
                    int height = Math.round(MeasureSpec.getSize(widthSpec) * ratio);
                    heightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
                }
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setClickable(true);
        android.graphics.drawable.GradientDrawable frame = new android.graphics.drawable.GradientDrawable();
        frame.setColor(0xFF22262D);
        frame.setCornerRadius(radius);
        card.setBackground(frame);
        card.setClipToOutline(true);
        ImageView picture = new ImageView(activity);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        float radiusDp = radius / activity.getResources().getDisplayMetrics().density;
        card.setForeground(new ArtworkEdge(activity, radiusDp, false));
        card.setOnFocusChangeListener((v, focused) -> {
            card.setForeground(new ArtworkEdge(activity, radiusDp, focused));
            float scale = focused ? 1.08f : 1f;
            card.animate().scaleX(scale).scaleY(scale).setDuration(140).start();
        });
        return card;
    }

    /** R187: the genre's monochrome icon (Drama its own sad mask, R91), white, sized to the name. */
    private android.graphics.drawable.Drawable genreIcon(String genre) {
        android.graphics.drawable.Drawable icon = new com.archos.mediacenter.video.leanback.PreviewGenres.Icon(genre);
        icon.setBounds(0, 0, dp(13), dp(13));
        return icon;
    }

    /** OK on a recent search, a genre or a person: fills the field as if typed (`tv/11`). */
    private void fill(String words) {
        query.setText(words);
        query.setSelection(query.length());
    }

    /** The first thing on the right before typing: a recent search, else the first genre or person card. */
    private View firstLandingItem() {
        if (recentChips.getVisibility() == VISIBLE && recentChips.getChildCount() > 0)
            return recentChips.getChildAt(0);
        View first = discover.shows() ? firstFocusable(discover) : null;
        if (first != null)
            return first;
        View genre = firstFocusable(genreGrid);
        return genre != null ? genre : firstFocusable(peopleRow);
    }

    /** The first focusable view inside, whatever the nesting (R145's cards sit straight in the grid or in rows). */
    private static View firstFocusable(View view) {
        if (view.isFocusable() && view.getVisibility() == VISIBLE)
            return view;
        if (!(view instanceof ViewGroup))
            return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View found = firstFocusable(group.getChildAt(i));
            if (found != null)
                return found;
        }
        return null;
    }

    /**
     * Nothing in the library matches (`search-v6/tv/06`): centred on the right, an icon, "Nothing in your library
     * matches “terminus”", then two soft lines (Where to Watch off: the first only). Focus stays on the keyboard.
     */
    private View nothing() {
        nothingPanel = new LinearLayout(activity);
        nothingPanel.setOrientation(VERTICAL);
        nothingPanel.setGravity(Gravity.CENTER);
        nothingPanel.setTag("search.nothing");
        nothingPanel.setFocusable(false);
        ImageView icon = new ImageView(activity);
        icon.setImageDrawable(new PreviewIcon("search"));
        icon.setAlpha(.7f);
        nothingPanel.addView(icon, new LayoutParams(dp(28), dp(28)));
        nothingTitle = text("", 17);
        nothingTitle.setTextColor(SupernovaStyle.TEXT);
        nothingTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        nothingTitle.setGravity(Gravity.CENTER);
        nothingTitle.setSingleLine(false);
        nothingTitle.setMaxLines(2);
        nothingTitle.setPadding(dp(24), dp(14), dp(24), dp(8));
        nothingPanel.addView(nothingTitle, new LayoutParams(-1, -2));
        nothingLines = text("", 14);
        nothingLines.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        nothingLines.setGravity(Gravity.CENTER);
        nothingLines.setSingleLine(false);
        nothingLines.setLineSpacing(dp(3), 1f);
        nothingPanel.addView(nothingLines, new LayoutParams(-1, -2));
        nothingPanel.setVisibility(GONE);
        return nothingPanel;
    }

    /** The words of the nothing-found panel (SEARCH.md). */
    static String[] nothingWords(String typed, boolean streaming) {
        return nothingWords(typed, streaming, false);
    }

    /** {@code seerr}: what isn't here is looked for there too (#364). */
    static String[] nothingWords(String typed, boolean streaming, boolean seerr) {
        String title = "Nothing in your library matches \u201c" + typed + "\u201d";
        String first = seerr ? "What Seerr can find shows up here by itself."
                             : "Search looks only in your library.";
        String lines = streaming ? first + "\nTitles you can stream show up under what it finds." : first;
        return new String[] {title, lines};
    }

    /**
     * What you can search (SEARCH.md, owner 25 Nov): under the keyboard at all times, results or not; plain tips, no
     * lines, not focusable.
     */
    private View tips() {
        LinearLayout tips = new LinearLayout(activity);
        tips.setOrientation(VERTICAL);
        tips.setTag("search.tips");
        tips.setFocusable(false);
        tips.setPadding(0, dp(20), 0, 0);
        tips.addView(heading("What you can search", "info"));
        List<String[]> features = new ArrayList<>(Arrays.asList(
            new String[] {"film", "Titles",
                          OutsideResults.on(activity) ? "in your library, and not yet in it"
                                                      : "your movies and TV shows"},
            new String[] {"people", "People", "actors, directors and writers"},
            new String[] {"genre", "Genres", "e.g. \"comedy\" or \"crime drama\""},
            new String[] {"year", "Years", "e.g. \"1994\" or \"1990s\""}));
        if (com.archos.mediacenter.video.streaming.StreamingRepository.enabled(activity))
            features.add(new String[] {"cloud", "Your services",
                                       "related titles you can stream"});
        for (String[] feature : features) {
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(3), 0, dp(3));
            ImageView glyph = new ImageView(activity);
            glyph.setImageDrawable(new PreviewIcon(feature[0]));
            row.addView(glyph, new LayoutParams(dp(16), dp(16)));
            TextView name = text(feature[1], 15);
            name.setTextColor(SupernovaStyle.TEXT);
            name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            LayoutParams nameSize = new LayoutParams(dp(120), -2);
            nameSize.leftMargin = dp(12);
            row.addView(name, nameSize);
            TextView line2 = text(feature[2], 14);
            line2.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            // P91 (0.158.20): a line too long for the column wraps under itself; it is never cut.
            line2.setSingleLine(false);
            line2.setMaxLines(2);
            line2.setEllipsize(null);
            row.addView(line2, new LayoutParams(0, -2, 1));
            tips.addView(row);
        }
        return tips;
    }

    /** A section heading with its icon, white, medium weight (RULES §5). */
    private TextView heading(String words, String icon) {
        TextView heading = text(words, 16);
        heading.setTextColor(SupernovaStyle.TEXT);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        PreviewIcon.apply(heading, icon, 16);
        heading.setPadding(0, 0, 0, dp(6));
        return heading;
    }

    /** Settings › Library › Viewing History › Keep search history (owner, 25 Nov; SETTINGS.md, SEARCH.md). */
    public static final String KEEP_HISTORY = "supernova_keep_search_history";
    public static final String CLEAR_HISTORY = "supernova_clear_search_history";

    public static boolean keepsHistory(Context context) {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(KEEP_HISTORY, true);
    }

    /** Settings' Clear search history, and turning Keep search history off. */
    public static void clearHistory(Context context) {
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).edit().remove(RECENT_KEY).apply();
    }

    static List<String> recent(Context context) {
        if (!keepsHistory(context))
            return new ArrayList<>();
        String saved = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                           .getString(RECENT_KEY, "");
        List<String> values = new ArrayList<>();
        for (String value : saved.split("\n"))
            if (!value.trim().isEmpty())
                values.add(value);
        return values;
    }

    /** Remembers a search that led somewhere (a result was opened), newest first, eight at most. */
    static void remember(Context context, String value) {
        String clean = value == null ? "" : value.trim().replace('\n', ' ');
        if (clean.isEmpty() || !keepsHistory(context))
            return;
        List<String> values = recent(context);
        values.removeIf(old -> old.equalsIgnoreCase(clean));
        values.add(0, clean);
        while (values.size() > RECENT_MAX)
            values.remove(values.size() - 1);
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(RECENT_KEY, TextUtils.join("\n", values)).apply();
    }

    /** Clear history: cleared at once, with an Undo notice (sheet). */
    private void clearRecent() {
        String saved = androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
                           .getString(RECENT_KEY, "");
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity).edit().remove(RECENT_KEY).apply();
        bindRecent();
        bindLanding();
        keyboard.focusLastKey();
        UndoNotice.show(activity, "history", "Recent searches cleared", () -> {
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity).edit()
                .putString(RECENT_KEY, saved).apply();
            bindRecent();
            bindLanding();
        });
    }

    /** Recent searches as rows with a magnifying glass; faint lines between rows only (RULES §5). */
    private void bindRecent() {
        recentChips.removeAllViews();
        List<String> values = recent(activity);
        recentLine.setVisibility(values.isEmpty() ? GONE : VISIBLE);
        recentChips.setVisibility(values.isEmpty() ? GONE : VISIBLE);
        for (String value : values) {
            if (recentChips.getChildCount() >= RECENT_SHOWN * 2 - 1)
                break; // the last three (SEARCH.md), each row with the line before it
            if (recentChips.getChildCount() > 0) {
                View rule = new View(activity);
                rule.setBackgroundColor(0x1FFFFFFF);
                recentChips.addView(rule, new LayoutParams(-1, Math.max(1, dp(1) / 2)));
            }
            TextView row = TvButton.create(activity, value, () -> fill(value), false);
            PreviewIcon.apply(row, "search", 14);
            SupernovaStyle.applyPlainButton(row);
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            row.setTag("search.recent." + value);
            recentChips.addView(row, new LayoutParams(-1, dp(34)));
        }
    }

    // ---- filters --------------------------------------------------------------------------------------------

    private TextView filterChip(String name) {
        TextView chip = TvButton.create(activity, name, () -> setFilter(name), false);
        chip.setTag("search.filter." + name);
        LayoutParams gap = new LayoutParams(-2, -2);
        gap.rightMargin = dp(8);
        chip.setLayoutParams(gap);
        chip.setOnKeyListener((v, code, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            if (code == KeyEvent.KEYCODE_DPAD_DOWN) {
                focusFirstResult();
                return true;
            }
            if (code == KeyEvent.KEYCODE_DPAD_LEFT && filters.indexOfChild(v) == 0) {
                keyboard.focusLastKey();
                return true;
            }
            return code == KeyEvent.KEYCODE_DPAD_UP;
        });
        return chip;
    }

    void setFilter(String name) {
        filter = name;
        for (int i = 0; i < filters.getChildCount(); i++) {
            View chip = filters.getChildAt(i);
            chip.setSelected(("search.filter." + name).equals(chip.getTag()));
        }
        refreshLists();
        updateStatus(null);
    }

    /**
     * R153 (owner, 12 Dec; `search-0158-25/tv/3`–`4`): In your library above, its count on the right of its heading,
     * Stream more from … below, each list scrolling on its own by whole rows ({@link ResultLists} shares the room).
     */
    private View splitLists() {
        split = new ResultLists(activity);
        split.setTag("search.split");
        libraryPart = new LinearLayout(activity);
        libraryPart.setOrientation(VERTICAL);
        libraryPart.setTag("search.library");
        LinearLayout headingLine = new LinearLayout(activity);
        headingLine.setGravity(Gravity.CENTER_VERTICAL);
        libraryHeading = heading("In Your Library", "library");
        libraryHeading.setTag("search.library.heading");
        headingLine.addView(libraryHeading, new LayoutParams(0, -2, 1));
        libraryCount = text("", 12);
        libraryCount.setTag("search.library.count");
        libraryCount.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        headingLine.addView(libraryCount, new LayoutParams(-2, -2));
        libraryPart.addView(headingLine, new LayoutParams(-1, -2));
        libraryPart.addView(results, new LayoutParams(-1, -2));
        streamPart = new LinearLayout(activity);
        streamPart.setOrientation(VERTICAL);
        streamPart.setTag("search.streaming");
        streamTitle = heading("", "cloud");
        streamTitle.setTag("search.streaming.heading");
        streamPart.addView(streamTitle, new LayoutParams(-1, -2));
        WholeRowList streams = new WholeRowList(activity);
        streamResults = streams;
        streamResults.setId(View.generateViewId());
        streamResults.setTag("search.streaming.list");
        streamResults.setLayoutManager(new LinearLayoutManager(activity));
        streamResults.setAdapter(streamAdapter);
        streamResults.addItemDecoration(new GroupHeadings());
        streamPart.addView(streamResults, new LayoutParams(-1, -2));
        split.hold(libraryPart, results, streamPart, streams);
        libraryPart.setVisibility(GONE);
        streamPart.setVisibility(GONE);
        return split;
    }

    /** Both lists after any change: each shows only when it has rows; the headings and the count follow. */
    private void refreshLists() {
        adapter.notifyDataSetChanged();
        streamingChanged();
    }

    /** R406: what streams came or went; the library's rows, and the remote on one of them, are left alone. */
    private void streamingChanged() {
        streamAdapter.notifyDataSetChanged();
        if (libraryPart == null)
            return;
        List<Result> library = visible();
        List<Result> streaming = streamVisible();
        libraryPart.setVisibility(library.isEmpty() ? GONE : VISIBLE);
        if (!library.isEmpty())
            results.setVisibility(VISIBLE);
        libraryCount.setText(titlesCount(library.size()));
        streamPart.setVisibility(streaming.isEmpty() ? GONE : VISIBLE);
        String first = streaming.isEmpty() ? "" : streaming.get(0).streamHeading;
        streamTitle.setText(first.equals(OutsideResults.HEADING) ? SupernovaStyle.beside(first, "through Seerr")
                                                                 : first);
        split.requestLayout();
    }

    /** "1 title", "243 titles". */
    static String titlesCount(int count) {
        return String.format(Locale.UK, "%,d %s", count, count == 1 ? "title" : "titles");
    }

    /** R153: Right, or Down from the last library row, goes into the streaming list; it remembers the row left. */
    private boolean intoStreaming(int fromRow) {
        if (streamPart == null || streamPart.getVisibility() != VISIBLE || streamAdapter.getItemCount() == 0)
            return false;
        libraryRowLeft = fromRow;
        RecyclerView.ViewHolder first = streamResults.findViewHolderForAdapterPosition(0);
        if (first != null && first.itemView.isFocusable())
            return first.itemView.requestFocus();
        streamResults.scrollToPosition(0);
        streamResults.post(() -> {
            RecyclerView.ViewHolder row = streamResults.findViewHolderForAdapterPosition(0);
            if (row != null)
                row.itemView.requestFocus();
        });
        return true;
    }

    /** R153: Up from the streaming list's first row comes back to the library row it was left from. */
    private boolean backToLibrary() {
        if (adapter.getItemCount() == 0)
            return false;
        int target = Math.max(0, Math.min(libraryRowLeft, adapter.getItemCount() - 1));
        RecyclerView.ViewHolder row = results.findViewHolderForAdapterPosition(target);
        if (row != null)
            return row.itemView.requestFocus();
        results.scrollToPosition(target);
        results.post(() -> {
            RecyclerView.ViewHolder back = results.findViewHolderForAdapterPosition(target);
            if (back != null)
                back.itemView.requestFocus();
        });
        return true;
    }

    private void focusFirstResult() {
        if (visible().isEmpty())
            return;
        results.scrollToPosition(0);
        results.post(() -> {
            RecyclerView.ViewHolder first = results.findViewHolderForAdapterPosition(0);
            if (first != null)
                first.itemView.requestFocus();
        });
    }

    /** R153: the library's results (the top list). */
    List<Result> visible() {
        List<Result> library = new ArrayList<>();
        for (Result result : visibleAll())
            if (!result.elsewhere())
                library.add(result);
        return library;
    }

    /** R153: the streaming groups and their loading line (the bottom list). */
    List<Result> streamVisible() {
        List<Result> streaming = new ArrayList<>();
        for (Result result : visibleAll())
            if (result.elsewhere())
                streaming.add(result);
        return streaming;
    }

    /** The results under the current filter; All shows every group, each capped at twenty. */
    List<Result> visibleAll() {
        List<Result> shown = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        for (String group : new String[] {FILMS, SHOWS, EPISODES, PEOPLE, STREAM})
            for (Result result : items) {
                if (!group.equals(result.group()) || !here(result))
                    continue;
                if (!ALL.equals(filter) && !filter.equals(group))
                    continue;
                int count = counts.merge(group, 1, Integer::sum);
                if (ALL.equals(filter) && count > GROUP_CAP)
                    continue;
                shown.add(result);
            }
        return shown;
    }

    int groupCount(String group) {
        int count = 0;
        for (Result result : items)
            if (group.equals(result.group()))
                count++;
        return count;
    }

    private void updateStatus(String error) {
        searching(false);
        if (error != null) {
            status.setText(error);
            return;
        }
        if (lastQuery.isEmpty()) {
            status.setText("");
            return;
        }
        int count = ALL.equals(filter) ? items.size() : groupCount(filter);
        status.setText("");
        boolean empty = count == 0;
        if (empty) {
            String[] words = nothingWords(lastQuery,
                                          com.archos.mediacenter.video.streaming.StreamingRepository.enabled(activity),
                                          OutsideResults.on(activity));
            nothingTitle.setText(words[0]);
            nothingLines.setText(words[1]);
        }
        nothingPanel.setVisibility(empty ? VISIBLE : GONE);
    }

    private void buildKeyboard(LinearLayout column) {
        keyboard = new PreviewKeyboard(activity, query, this::focusRight);
        column.addView(keyboard, new LayoutParams(-1, -2));
        column.addView(tips(), new LayoutParams(-1, -2));
        keyboard.setActions(this::focusRight, () -> activity.onBackPressed());
        // Search keeps the keyboard up while browsing results, so there is no Done · Cancel row.
        keyboard.setDoneRowVisible(false);
        if (activity instanceof VideoSearchActivity)
            keyboard.setVoice(((VideoSearchActivity)activity)::startVoice);
    }

    /**
     * Right from the keyboard's last column: the first item on the right, a recent search, a genre card or a result
     * (SEARCH.md). Nothing found: focus stays on the keyboard.
     */
    private void focusRight() {
        if (visible().isEmpty() && intoStreaming(0))
            return;
        if (!items.isEmpty()) {
            results.scrollToPosition(0);
            results.post(() -> {
                RecyclerView.ViewHolder first = results.findViewHolderForAdapterPosition(0);
                if (first != null)
                    first.itemView.requestFocus();
            });
            return;
        }
        if (guidancePanel.getVisibility() == VISIBLE) {
            View first = firstLandingItem();
            if (first != null)
                first.requestFocus();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (!focused && !detailsFocusToken.isEmpty())
            detailsWindowAway = true;
        if (focused) {
            hideKeyboard();
            if (detailsWindowAway && !detailsFocusToken.isEmpty())
                main.post(() -> {
                    if (!isAttachedToWindow() || detailsFocusToken.isEmpty())
                        return;
                    View requested = detailsOpener.get(), restored = findFocus();
                    Diagnostics.focusRestored(detailsFocusToken, requested, restored, requested != restored,
                                              restored != null && results.hasFocus());
                    detailsFocusToken = "";
                    detailsOpener.clear();
                    detailsWindowAway = false;
                });
        }
    }

    private void recordDetailsEntry(View opener) {
        detailsOpener = new WeakReference<>(opener);
        detailsFocusToken = Diagnostics.focusEntry(opener, "search.details");
        detailsWindowAway = false;
    }

    public boolean atTop() {
        return keyboard.atTop();
    }

    public void focusQuery() {
        keyboard.focusLastKey();
    }

    /** What had the remote has gone (Clear history, say): it goes back to the key it was last on, not the first one. */
    @Override
    protected boolean onRequestFocusInDescendants(int direction, android.graphics.Rect from) {
        return from == null && keyboard.focusLastKey() || super.onRequestFocusInDescendants(direction, from);
    }

    static final int VOICE_PERMISSION = 4107;

    /**
     * Voice (`search-v6/tv/07`): the field turns into "Listening…" with the microphone and a soft ring; the words fill
     * the field as they are heard and the results follow; the right keeps what it showed until then. Returns false
     * when this device has no speech service, so the caller can fall back to Android's own voice screen.
     */
    public boolean listen() {
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(activity))
            return false;
        if (androidx.core.content.ContextCompat.checkSelfPermission(activity, android.Manifest.permission.RECORD_AUDIO)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            androidx.core.app.ActivityCompat.requestPermissions(
                activity, new String[] {android.Manifest.permission.RECORD_AUDIO}, VOICE_PERMISSION);
            return true;
        }
        if (recognizer == null) {
            recognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(activity);
            recognizer.setRecognitionListener(new Heard());
        }
        android.content.Intent speak = new android.content.Intent(
            android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speak.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                       android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speak.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        showListening(true);
        try {
            recognizer.startListening(speak);
        } catch (RuntimeException unavailable) {
            Diagnostics.error("search_voice_unavailable", unavailable);
            showListening(false);
            return false;
        }
        return true;
    }

    /** "Listening…" in the field, the microphone instead of the magnifying glass, and a soft ring round the box. */
    void showListening(boolean on) {
        listening = on;
        android.graphics.drawable.GradientDrawable field = new android.graphics.drawable.GradientDrawable();
        field.setColor(SupernovaStyle.PANEL_REST);
        field.setCornerRadius(dp(12));
        if (on) {
            field.setStroke(dp(2), 0x99FFFFFF);
            query.setText("");
        }
        searchBox.setBackground(field);
        query.setHint(on ? "Listening…" : "Movies, TV shows, people…");
        if (on)
            fieldIcon.setImageDrawable(new PreviewIcon("mic"));
        else
            fieldIcon.setImageResource(R.drawable.preview_search);
        searchBox.setTag(on ? "search.field.listening" : null);
    }

    /** The words as they are heard fill the field; the results follow as if typed. */
    private final class Heard implements android.speech.RecognitionListener {
        public void onReadyForSpeech(Bundle params) {
        }

        public void onBeginningOfSpeech() {
        }

        public void onRmsChanged(float rms) {
        }

        public void onBufferReceived(byte[] buffer) {
        }

        public void onEndOfSpeech() {
        }

        public void onError(int error) {
            Diagnostics.event("search_voice_ended", "reason", "error_" + error);
            showListening(false);
        }

        public void onResults(Bundle results) {
            heard(results);
            showListening(false);
        }

        public void onPartialResults(Bundle partial) {
            heard(partial);
        }

        public void onEvent(int type, Bundle params) {
        }

        private void heard(Bundle bundle) {
            List<String> words = bundle == null ? null
                : bundle.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
            if (words == null || words.isEmpty() || words.get(0).trim().isEmpty())
                return;
            query.setText(words.get(0));
            query.setSelection(query.length());
        }
    }

    public void acceptVoice(String text) {
        query.setText(text);
        query.setSelection(query.length());
    }

    public void save(Bundle state) {
        state.putBoolean("preview_search_results_focused", results.hasFocus());
        state.putString("preview_search_key", keyboard.focusedKey());
        state.putString("preview_search_query", query.getText().toString());
        state.putLong("preview_search_selected", selectedId);
        state.putString("preview_search_filter", filter);
        state.putParcelable("preview_search_scroll", layout.onSaveInstanceState());
    }

    private void hideKeyboard() {
        InputMethodManager ime = (InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (ime != null)
            ime.hideSoftInputFromWindow(query.getWindowToken(), 0);
    }

    private void schedule(String value) {
        if (pending != null)
            main.removeCallbacks(pending);
        if (cancellation != null)
            cancellation.cancel();
        int request = ++generation;
        String search = value.trim();
        // #383: "the" alone is a title begun, not yet a word to look for; saying nothing matches it would be untrue.
        if (PreviewSearchText.prepare(search).isEmpty()) {
            int previous = items.size();
            items.clear();
            lastQuery = "";
            results.setVisibility(GONE);
            filters.setVisibility(GONE);
            outside.forget();
            bindRecent();
            bindLanding();
            guidancePanel.setVisibility(VISIBLE);
            nothingPanel.setVisibility(GONE);
            refreshLists();
            Diagnostics.uiRebuild(results, "search.results", "query_cleared", previous, 0, false);
            searching(false);
            status.setText("");
            return;
        }
        // P24 (owner, 27 Nov): from the first letter, the searching line with the loading ring until the results
        // arrive (P78: its own line at the top of the results).
        searchingFor = search;
        searching(true);
        pending = () -> load(search, request);
        main.postDelayed(pending, 250);
    }

    /**
     * P78 (owner, 4 Dec; `search-v7/tv/12`–`13`): a line of its own at the top of the results, the ring and
     * 'Searching for "june"…' together, "Looking through 2,155 titles in your library" under it; Genres and People
     * in your library stay below. It gives way when the results arrive. (Replaces P24's split status line.)
     */
    private View searchingLine() {
        searchingLine = new LinearLayout(activity);
        searchingLine.setGravity(Gravity.CENTER_VERTICAL);
        searchingLine.setPadding(dp(14), dp(4), dp(8), dp(12));
        searchingLine.setTag("search.searching");
        searchingRing = new com.archos.mediacenter.video.foundation.DoubleRingDrawable();
        ImageView ring = new ImageView(activity);
        ring.setImageDrawable(searchingRing);
        LayoutParams ringSize = new LayoutParams(dp(24), dp(24));
        ringSize.rightMargin = dp(16);
        searchingLine.addView(ring, ringSize);
        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        searchingTitle = text("", 17);
        searchingTitle.setTextColor(Color.WHITE);
        searchingTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        searchingTitle.setSingleLine(true);
        searchingTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(searchingTitle);
        searchingDetail = text("", 12);
        searchingDetail.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        searchingDetail.setSingleLine(true);
        words.addView(searchingDetail);
        searchingLine.addView(words, new LayoutParams(0, -2, 1));
        searchingLine.setVisibility(GONE);
        return searchingLine;
    }

    private LinearLayout searchingLine;
    private TextView searchingTitle;
    private TextView searchingDetail;
    private com.archos.mediacenter.video.foundation.DoubleRingDrawable searchingRing;
    private String searchingFor = "";

    /** P78: "Looking through 2,155 titles in your library" (films and shows), or without a count before it's known. */
    static String lookingThrough(int titles) {
        if (titles <= 0)
            return "Looking through your library";
        if (titles == 1)
            return "Looking through 1 title in your library";
        return String.format(Locale.UK, "Looking through %,d titles in your library", titles);
    }

    private static int libraryTitles() {
        com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot library =
            com.archos.mediacenter.video.leanback.PreviewLibraryLoader.memoryCache();
        return library == null ? 0 : library.movies.size() + library.shows.size();
    }

    /** P78: the searching line at the top of the results while a search runs; gone once results arrive. */
    void searching(boolean on) {
        status.setCompoundDrawablesRelative(null, null, null, null);
        if (searchingLine == null)
            return;
        if (on) {
            searchingTitle.setText("Searching for \"" + searchingFor + "\"…");
            searchingDetail.setText(lookingThrough(libraryTitles()));
            searchingLine.setVisibility(VISIBLE);
            searchingRing.start();
            return;
        }
        searchingRing.stop();
        searchingLine.setVisibility(GONE);
    }

    /** R150: builds (or confirms) the kept index as Search opens, so the first key only ranks. */
    void warmIndex() {
        load("", -1);
    }

    private void load(String value, int request) {
        final long started = SystemClock.elapsedRealtime();
        final String operation = Diagnostics.operation("search");
        LibraryRead films = switch (mode) {
            case VideoSearchActivity.SEARCH_MODE_MOVIE -> LibraryRows.searchFilms("");
            case VideoSearchActivity.SEARCH_MODE_EPISODE -> LibraryRows.searchEpisodes(activity, "");
            case VideoSearchActivity.SEARCH_MODE_NON_SCRAPED -> LibraryRows.searchUnmatched("");
            default -> LibraryRows.search(activity, "");
        };
        Uri uri = films.uri;
        String[] extra = {
            VideoStore.Video.VideoColumns.SCRAPER_M_GENRES,  VideoStore.Video.VideoColumns.SCRAPER_S_GENRES,
            VideoStore.Video.VideoColumns.SCRAPER_ACTORS,    VideoStore.Video.VideoColumns.SCRAPER_DIRECTORS,
            VideoStore.Video.VideoColumns.SCRAPER_WRITERS,   VideoStore.Video.VideoColumns.SCRAPER_STUDIOS,
            VideoStore.Video.VideoColumns.SCRAPER_E_ACTORS,  VideoStore.Video.VideoColumns.SCRAPER_E_DIRECTORS,
            VideoStore.Video.VideoColumns.SCRAPER_E_WRITERS, VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID};
        String[] art = {VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_URL,
                        VideoStore.Video.VideoColumns.SCRAPER_S_BACKDROP_URL};
        String[] projection = LibraryRows.with(LibraryRows.with(films.projection, extra), art);
        String selection = films.selection;
        String sort = films.sortOrder;
        String[] args = films.selectionArgs;
        CancellationSignal signal = new CancellationSignal();
        cancellation = signal;
        Context app = activity.getApplicationContext();
        LibraryRead series = LibraryRows.shows(activity);
        worker.execute(() -> {
            try {
                searchLibrary(value, request, operation, started, uri, projection, extra, selection, args, sort,
                              signal, app, series);
            } catch (RuntimeException failure) {
                // R17: one bad title can never end the app; the search says it couldn't finish.
                Diagnostics.error("search_worker_failed", failure);
                Diagnostics.finishOperation(operation, "search", started);
                main.post(() -> {
                    if (request != generation || !isAttachedToWindow() || request == foundFor)
                        return;
                    present(new ArrayList<>(), value, "Library search is temporarily unavailable", request);
                });
            }
        });
    }

    /** R11: what a search shows for one indexed title or series. */
    static final class Indexed {
        Video video;
        Tvshow show;
        String genres = "";
        Uri backdrop;
        Uri showBackdrop;
        long showId = -1;
    }

    private void searchLibrary(String value, int request, String operation, long started, Uri uri,
                               String[] projection, String[] extra, String selection, String[] args, String sort,
                               CancellationSignal signal, Context app, LibraryRead series) {
        // R11: the library is read and cleaned once into a prepared index, kept until the library changes.
        SearchIndex.watch(app);
        int library = LibraryChanges.version();
        long read = SystemClock.elapsedRealtime();
        boolean wantShows = mode != VideoSearchActivity.SEARCH_MODE_MOVIE
                            && mode != VideoSearchActivity.SEARCH_MODE_NON_SCRAPED;
        long readStart = SystemClock.elapsedRealtime();
        boolean cached = true;
        String error = null;
        SearchIndex<Indexed> videos = null;
        SearchIndex<Indexed> shows = null;
        // R150 (owner, 12 Dec: "d", "du", "dun" each threw away a half-built index): the index is built to the end
        // whatever is typed next, and kept; a newer key only skips this search's ranking.
        CancellationSignal keepBuilding = new CancellationSignal();
        try {
            String videoKey = "videos:" + mode;
            videos = SearchIndex.kept(videoKey);
            if (videos == null) {
                cached = false;
                videos = buildVideoIndex(app, uri, projection, extra, selection, args, sort, keepBuilding);
                SearchIndex.keep(videoKey, videos);
            }
            if (wantShows) {
                String showKey = "shows:" + mode;
                shows = SearchIndex.kept(showKey);
                if (shows == null) {
                    cached = false;
                    shows = buildShowIndex(app, videos, series, keepBuilding);
                    SearchIndex.keep(showKey, shows);
                }
            }
            if (signal.isCanceled() || request < 0) {
                Diagnostics.event("search_index_ready", "operation_id", operation, "index",
                                  cached ? "kept" : "built", "ms", SystemClock.elapsedRealtime() - readStart,
                                  "why", request < 0 ? "opened" : "newer_key");
                Diagnostics.finishOperation(operation, "search", started);
                return;
            }
        } catch (OperationCanceledException cancelled) {
            Diagnostics.event("search_cancelled", "operation_id", operation);
            Diagnostics.finishOperation(operation, "search", started);
            return;
        } catch (RuntimeException failure) {
            Diagnostics.error("search_failed", failure);
            error = "Library search is temporarily unavailable";
        }
        long rankStart = SystemClock.elapsedRealtime();
        List<Result> found = rankAll(value, videos, shows);
        long sortStart = SystemClock.elapsedRealtime();
        // R17: a title with no name sorts as its file name (or ""), never a crash in the sort.
        sortByRankThenName(found, item -> item.rank, PreviewSearch::sortName);
        long done = SystemClock.elapsedRealtime();
        String message = error;
        Diagnostics.finishOperation(operation, "search", started);
        Diagnostics.event("search_results", "operation_id", operation, "count", found.size(),
                          "read_ms", rankStart - readStart, "rank_ms", sortStart - rankStart,
                          "sort_ms", done - sortStart, "index", cached ? "kept" : "built");
        main.post(() -> {
            if (request != generation || !isAttachedToWindow() || request == foundFor && message != null)
                return;
            foundIn = library;
            foundAt = read;
            present(found, value, message, request);
        });
    }

    /** R11: the search's results from the prepared index: series first, then titles, as before. */
    static List<Result> rankAll(String value, SearchIndex<Indexed> videos, SearchIndex<Indexed> shows) {
        List<Result> found = new ArrayList<>();
        Map<Long, Integer> bestEpisode = new HashMap<>();
        if (videos != null) {
            for (SearchIndex.Hit<Indexed> hit : videos.search(value)) {
                Indexed item = hit.entry.item;
                Result result = new Result(item.video, item.genres);
                result.rank = hit.rank;
                result.backdrop = item.backdrop;
                result.showId = item.showId;
                result.people = hit.people;
                if (hit.people)
                    result.reason = reason(value, hit.entry.peopleColumns, hit.entry.peopleValues);
                else
                    result.reason = hit.entry.fields.reason(PreviewSearchText.prepare(value));
                found.add(result);
                if (item.showId > 0)
                    bestEpisode.merge(item.showId, hit.rank, Math::max);
            }
        }
        if (shows == null)
            return found;
        Map<Long, SearchIndex.Hit<Indexed>> showHits = new HashMap<>();
        for (SearchIndex.Hit<Indexed> hit : shows.search(value))
            showHits.put(hit.entry.item.show.getTvshowId(), hit);
        List<Result> parents = new ArrayList<>();
        for (SearchIndex.Entry<Indexed> entry : shows.entries) {
            long id = entry.item.show.getTvshowId();
            SearchIndex.Hit<Indexed> hit = showHits.get(id);
            int rank = Math.max(hit == null ? 0 : hit.rank, bestEpisode.getOrDefault(id, 0));
            if (rank <= 0)
                continue;
            Result result = new Result(entry.item.show, "");
            result.rank = rank;
            result.backdrop = entry.item.backdrop;
            result.people = hit != null && hit.people;
            if (hit != null && !hit.people)
                result.reason = entry.fields.reason(PreviewSearchText.prepare(value));
            else
                result.reason = reason(value, entry.peopleColumns, entry.peopleValues);
            parents.add(result);
        }
        found.addAll(0, parents);
        return found;
    }

    private SearchIndex<Indexed> buildVideoIndex(Context app, Uri uri, String[] projection, String[] extra,
                                                 String selection, String[] args, String sort,
                                                 CancellationSignal signal) {
        int version = SearchIndex.version();
        Map<Long, String[]> movieNames = metadata(app, false, signal);
        Map<Long, String[]> showNames = metadata(app, true, signal);
        List<SearchIndex.Entry<Indexed>> entries = new ArrayList<>();
        try (Cursor cursor = app.getContentResolver().query(uri, projection, selection, args, sort, signal)) {
            if (cursor == null)
                return new SearchIndex<>(entries, version);
            VideoCursorMapper mapper = new VideoCursorMapper();
            mapper.bindColumns(cursor);
            List<String> peopleColumns = new ArrayList<>();
            for (String column : extra)
                if (person(column))
                    peopleColumns.add(column);
            // The library's own films and episodes, not a second set of them beside it (#284, check 8).
            Map<Long, Video> library = PreviewLibraryLoader.currentVideos();
            PreviewSearchText.Words words = new PreviewSearchText.Words();
            int id = cursor.getColumnIndexOrThrow(android.provider.BaseColumns._ID);
            while (cursor.moveToNext()) {
                signal.throwIfCanceled();
                Video known = library.get(cursor.getLong(id));
                Video video = known != null ? known : (Video) mapper.bind(cursor);
                // P40 (owner, 30 Nov): a title shows nowhere, Search included, until it is matched.
                if (!ready(video))
                    continue;
                entries.add(videoEntry(cursor, video, peopleColumns, movieNames, showNames, words));
            }
        }
        return new SearchIndex<>(entries, version);
    }

    private static SearchIndex.Entry<Indexed> videoEntry(Cursor cursor, Video video, List<String> peopleColumns,
                                                         Map<Long, String[]> movieNames,
                                                         Map<Long, String[]> showNames,
                                                         PreviewSearchText.Words words) {
        String name = cell(cursor, LibraryRows.COLUMN_NAME);
        String episode = cell(cursor, VideoStore.Video.VideoColumns.SCRAPER_E_NAME);
        Indexed item = new Indexed();
        item.video = video;
        item.showId = longCell(cursor, VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID);
        item.genres = words.one(cell(cursor, video instanceof Episode ? VideoStore.Video.VideoColumns.SCRAPER_S_GENRES
                                                                      : VideoStore.Video.VideoColumns.SCRAPER_M_GENRES));
        item.backdrop = words.address(cell(cursor, VideoStore.Video.VideoColumns.SCRAPER_BACKDROP_URL));
        item.showBackdrop = words.address(cell(cursor, VideoStore.Video.VideoColumns.SCRAPER_S_BACKDROP_URL));
        List<String> titles = new ArrayList<>(Arrays.asList(name, episode));
        String[] local = video instanceof Movie ? movieNames.get(((Movie) video).getMovieId())
                         : video instanceof Episode ? showNames.get(item.showId) : null;
        if (local != null)
            Collections.addAll(titles, local);
        List<String> people = new ArrayList<>();
        for (String column : peopleColumns)
            people.add(words.one(cell(cursor, column)));
        // R151: a film matches on its genres and year too; an episode's show carries them (buildShowIndex).
        boolean film = video instanceof Movie;
        List<String> genres = film ? genreNames(item.genres) : Collections.emptyList();
        int year = film ? ((Movie) video).getYear() : 0;
        PreviewSearchText.Fields fields = new PreviewSearchText.Fields(titles, people, genres, year, words);
        return new SearchIndex.Entry<>(item, fields, peopleColumns, words.list(people));
    }

    /** R151: the people columns: cast, directors and writers; studios, genres and the show id never match. */
    static boolean person(String column) {
        String name = column.toLowerCase(Locale.ROOT);
        return !name.endsWith("genres") && !name.contains("studio")
               && !column.equals(VideoStore.Video.VideoColumns.SCRAPER_SHOW_ID);
    }

    /** The genre names in a stored list ("Drama, Crime"). */
    static List<String> genreNames(String genres) {
        List<String> names = new ArrayList<>();
        if (genres == null)
            return names;
        for (String part : genres.split("[,|]"))
            if (!part.trim().isEmpty())
                names.add(part.trim());
        return names;
    }

    private SearchIndex<Indexed> buildShowIndex(Context app, SearchIndex<Indexed> videos,
                                                LibraryRead series, CancellationSignal signal) {
        int version = SearchIndex.version();
        Map<Long, String[]> showNames = metadata(app, true, signal);
        Map<Long, Uri> showArt = new HashMap<>();
        Map<Long, String> showGenres = new HashMap<>();
        if (videos != null)
            for (SearchIndex.Entry<Indexed> entry : videos.entries) {
                Indexed item = entry.item;
                Uri art = item.showBackdrop;
                if (item.showId > 0 && art != null)
                    showArt.putIfAbsent(item.showId, art);
                if (item.showId > 0 && item.genres != null && !item.genres.isEmpty())
                    showGenres.putIfAbsent(item.showId, item.genres);
            }
        List<SearchIndex.Entry<Indexed>> entries = new ArrayList<>();
        List<String> columns = Collections.singletonList("actors");
        try (Cursor cursor = app.getContentResolver().query(series.uri, series.projection, series.selection,
                                                            series.selectionArgs, series.sortOrder, signal)) {
            if (cursor == null)
                return new SearchIndex<>(entries, version);
            TvshowCursorMapper mapper = new TvshowCursorMapper();
            mapper.bindColumns(cursor);
            while (cursor.moveToNext()) {
                signal.throwIfCanceled();
                Tvshow show = (Tvshow) mapper.bind(cursor);
                Indexed item = new Indexed();
                item.show = show;
                item.backdrop = showArt.get(show.getTvshowId());
                List<String> titles = new ArrayList<>();
                titles.add(show.getName());
                String[] local = showNames.get(show.getTvshowId());
                if (local != null)
                    Collections.addAll(titles, local);
                List<String> people = Collections.singletonList(show.getActors());
                List<String> genres = genreNames(showGenres.get(show.getTvshowId()));
                PreviewSearchText.Fields fields =
                    new PreviewSearchText.Fields(titles, people, genres, show.getYear());
                entries.add(new SearchIndex.Entry<>(item, fields, columns, people));
            }
        }
        return new SearchIndex<>(entries, version);
    }

    /** R17: the name a result sorts and shows by: its title, else its file name, else "". Never null. */
    static String shownName(String name, String filePath) {
        if (name != null && !name.trim().isEmpty())
            return name;
        if (filePath == null)
            return "";
        int slash = filePath.lastIndexOf('/');
        return slash >= 0 ? filePath.substring(slash + 1) : filePath;
    }

    private static String sortName(Result item) {
        if (item.show != null)
            return shownName(item.show.getName(), null);
        if (item.video != null)
            return shownName(item.video.getName(), item.video.getFilePath());
        return "";
    }

    /** R17: best rank first, then case-insensitive name; a missing name sorts as "" (never a crash). */
    static <T> void sortByRankThenName(List<T> list, ToIntFunction<T> rank, Function<T, String> name) {
        Function<T, String> safe = item -> {
            String value = name.apply(item);
            return value == null ? "" : value;
        };
        list.sort(Comparator.comparingInt(rank).reversed().thenComparing(safe, TitleOrder.BY_NAME));
    }

    /** Shows what a search found (main thread): results, the streaming group, or the nothing-found panel. */
    void present(List<Result> found, String value, String message, int request) {
        // R342: the genre, person or recent search just pressed goes as its results come; so does the remote (`tv/11`).
        boolean pressed = guidancePanel.hasFocus();
        boolean focusResults = results.hasFocus() || pressed;
        int previous = items.size();
        int row = rowOf(selectedId);
        // The library has changed since: found again for the same words, and what streams stays as it is.
        boolean again = request == foundFor;
        foundFor = request;
        items.removeIf(old -> !again || !old.elsewhere());
        items.addAll(0, found);
        lastQuery = value;
        if (!again)
            outsideFound = null;
        List<Tvshow> shows = new ArrayList<>();
        for (Result result : found)
            if (result.show != null && !result.people)
                shows.add(result.show);
        outside.look(value, shows);
        results.setVisibility(items.isEmpty() ? GONE : VISIBLE);
        // No filter chips on the 0.158 Search (page sheet): one list, library first.
        filters.setVisibility(GONE);
        if (!again)
            loadStreaming(found, request);
        setFilter(filter);
        if (pressed && visible().isEmpty())
            keyboard.focusLastKey();
        else if (pressed)
            results.requestFocus();
        guidancePanel.setVisibility(GONE);
        Diagnostics.uiRebuild(results, "search.results", "query_result", previous, items.size(), false);
        updateStatus(message);
        // Coming back from Details restores the same query, filter and row (approved search/06).
        if (scrollState != null) {
            layout.onRestoreInstanceState(scrollState);
            scrollState = null;
        }
        if (restoring || focusResults)
            focusRow(again ? row : 0);
        restoring = false;
    }

    /** The remote on the title it was last on, or on the row that took this place when that one has gone. */
    private void focusRow(int place) {
        int row = rowOf(selectedId);
        int target = row >= 0 ? row : Math.max(0, Math.min(place, visible().size() - 1));
        results.scrollToPosition(target);
        WhileOnScreen.beforeNextPicture(results, () -> {
            RecyclerView.ViewHolder h = results.findViewHolderForAdapterPosition(target);
            if (h != null)
                h.itemView.requestFocus();
            else if (visible().isEmpty())
                keyboard.focusLastKey();
        });
    }

    private int rowOf(long id) {
        List<Result> library = visible();
        for (int i = 0; i < library.size(); i++)
            if (library.get(i).id() == id)
                return i;
        return -1;
    }

    private void withoutTheDeparted() {
        keepingRow(() -> setFilter(filter));
    }

    private void keepingRow(Runnable change) {
        boolean focused = results.hasFocus();
        int row = rowOf(selectedId);
        change.run();
        if (focused)
            focusRow(row);
    }

    private boolean here(Result result) {
        return result.elsewhere() ||
            Departures.here(result.show != null ? result.show : result.video, result.showId, foundAt);
    }

    /** Search is in front: its results follow the library, first of all what was done on a Details page on top. */
    public void resumed() {
        news.start();
        discover.there(true);
        outside.there(true);
        libraryChanged();
    }

    public void paused() {
        news.stop();
        discover.there(false);
        outside.there(false);
    }

    /** What was found is looked up again where it stands, without the "Searching for…" line. */
    private void libraryChanged() {
        if (!lastQuery.isEmpty() && foundFor == generation && !LibraryChanges.unchangedSince(foundIn))
            load(lastQuery, generation);
    }

    int generation() {
        return generation;
    }

    /**
     * P25 (owner, 27 Nov): Up from the top result goes to the top bar, as Up from the top of every page; never sideways
     * to the keyboard (Left goes there).
     */
    boolean focusTopBar() {
        for (android.view.ViewParent parent = getParent(); parent != null; parent = parent.getParent())
            if (parent instanceof com.archos.mediacenter.video.leanback.TopNavigation)
                return ((com.archos.mediacenter.video.leanback.TopNavigation)parent).focusSelectedTab();
        return false;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN &&
            (e.getUnicodeChar() != 0 || e.getKeyCode() == KeyEvent.KEYCODE_DEL ||
             e.getKeyCode() == KeyEvent.KEYCODE_FORWARD_DEL) &&
            query.onKeyDown(e.getKeyCode(), e))
            return true;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_MENU && results.hasFocus()) {
            View focus = results.findFocus();
            View row = focus == null ? null : results.findContainingItemView(focus);
            if (row != null && row.performLongClick())
                return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_MENU
            && streamResults != null && streamResults.hasFocus()) {
            View focus = streamResults.findFocus();
            View row = focus == null ? null : streamResults.findContainingItemView(focus);
            if (row != null && row.performLongClick())
                return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT &&
            (results.hasFocus() || streamResults != null && streamResults.hasFocus())) {
            keyboard.focusLastKey();
            return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && results.hasFocus()
            && (e.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT || e.getKeyCode() == KeyEvent.KEYCODE_DPAD_DOWN)) {
            View focus = results.findFocus(), row = focus == null ? null : results.findContainingItemView(focus);
            int at = row == null ? -1 : results.getChildAdapterPosition(row);
            boolean last = at >= 0 && at == adapter.getItemCount() - 1;
            if (at >= 0 && (e.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT || last) && intoStreaming(at))
                return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP
            && streamResults != null && streamResults.hasFocus()) {
            View focus = streamResults.findFocus();
            View row = focus == null ? null : streamResults.findContainingItemView(focus);
            if (row != null && streamResults.getChildAdapterPosition(row) == 0
                && (backToLibrary() || focusTopBar()))
                return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP && results.hasFocus()) {
            View focus = results.findFocus(), row = focus == null ? null : results.findContainingItemView(focus);
            if (row != null && results.getChildAdapterPosition(row) == 0) {
                // Up from the first result reaches the filters (approved search/06).
                View chip = filters.findViewWithTag("search.filter." + filter);
                if (chip != null && filters.getVisibility() == VISIBLE)
                    chip.requestFocus();
                else if (!focusTopBar())
                    keyboard.focusLastKey();
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Departures.listen(departed);
    }

    @Override
    protected void onDetachedFromWindow() {
        Departures.unlisten(departed);
        main.removeCallbacksAndMessages(null);
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        if (cancellation != null)
            cancellation.cancel();
        worker.shutdownNow();
        online.shutdownNow();
        super.onDetachedFromWindow();
    }

    private static long longCell(Cursor cursor, String column) {
        int index = cursor.getColumnIndex(column);
        return index < 0 ? -1 : cursor.getLong(index);
    }

    private static String cell(Cursor cursor, String column) {
        int index = cursor.getColumnIndex(column);
        return index < 0 || cursor.isNull(index) ? "" : cursor.getString(index);
    }

    private static Map<Long, String[]> metadata(Context context, boolean shows, CancellationSignal cancellation) {
        Map<Long, String[]> result = new HashMap<>();
        String[] columns =
            shows ? new String[] {"_id", "original_title_show"} : new String[] {"_id", "original_title_movie"};
        Uri uri = shows ? ScraperStore.Show.URI.ALL
                                    : ScraperStore.Movie.URI.ALL;
        try (Cursor cursor = context.getContentResolver().query(uri, columns, null, null, null, cancellation)) {
            if (cursor != null)
                while (cursor.moveToNext()) {
                    String[] values = new String[columns.length - 1];
                    for (int i = 1; i < columns.length; i++)
                        values[i - 1] = cell(cursor, columns[i]);
                    result.put(cursor.getLong(cursor.getColumnIndexOrThrow("_id")), values);
                }
        } catch (OperationCanceledException cancelled) {
            return result;
        } catch (RuntimeException unavailable) {
            Diagnostics.error("search_indexed_metadata_unavailable", unavailable);
        }
        return result;
    }

    private int dp(int n) {
        return PreviewDialog.dp(activity, n);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xffc0d3df);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    /**
     * A result row (SEARCH.md): about 96 px, a 16:9 thumbnail 128 × 72 with the artwork edge and the progress badge
     * scaled to 30 px (RULES §14c, owner 25 Nov A), the name (32 px) and second line (24 px), a pill in a fixed column
     * only where it adds words ("Resume S2 E3").
     */
    private class Holder extends RecyclerView.ViewHolder {
        FrameLayout thumb;
        ImageView image;
        TextView title;
        TextView metadata;
        TextView pill;
        View ring;

        Holder(LinearLayout row) {
            super(row);
            thumb = new FrameLayout(activity);
            android.graphics.drawable.GradientDrawable frame = new android.graphics.drawable.GradientDrawable();
            frame.setColor(0xFF22262D);
            frame.setCornerRadius(dp(4));
            thumb.setBackground(frame);
            thumb.setClipToOutline(true);
            thumb.setForeground(new ArtworkEdge(activity, 4, false));
            image = new ImageView(activity);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.addView(image, new FrameLayout.LayoutParams(-1, -1));
            row.addView(thumb, new LayoutParams(dp(64), dp(36)));
            ring = new View(activity);
            ring.setVisibility(GONE);
            LayoutParams ringSize = new LayoutParams(dp(14), dp(14));
            ringSize.leftMargin = dp(4);
            row.addView(ring, ringSize);
            LinearLayout labels = new LinearLayout(activity);
            labels.setOrientation(VERTICAL);
            labels.setPadding(dp(12), 0, dp(12), 0);
            title = text("", 16);
            title.setTextColor(SupernovaStyle.TEXT);
            metadata = text("", 12);
            metadata.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            labels.addView(title);
            labels.addView(metadata);
            row.addView(labels, new LayoutParams(0, -2, 1));
            pill = text("", 12);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(10), dp(4), dp(10), dp(4));
            row.addView(pill, new LayoutParams(-2, -2));
        }

        /** Back to a plain result row (a recycled loading row hides its ring and shows its thumbnail). */
        void reset() {
            itemView.setAlpha(1f);
            itemView.setFocusable(true);
            thumb.setVisibility(VISIBLE);
            ring.setVisibility(GONE);
            ring.setBackground(null);
            ProgressBadge.apply(thumb, 0f, false, ProgressBadge.SMALL_PX_1080);
            itemView.setOnLongClickListener(null);
        }
    }

    /**
     * Long-press / Menu on a library result: the library long-press menu beside the row (LIBRARY.md; `tv/03`), the
     * same rows and order as on a library page. The results follow what is changed from it.
     */
    private void menu(Result r, View anchor) {
        Base media = r.show != null ? r.show : r.video;
        List<PreviewLibraryLoader.Entry> episodes = TitleMenu.episodes(activity, r.show);
        LibraryItemMenu.Spec spec = TitleMenu.of(activity, media, episodes);
        Video matchable = r.video != null ? r.video : SearchShowEpisodes.first(episodes);
        if (r.show != null)
            spec.fixMatch = () -> LibraryActions.openShowMatch(activity, r.show);
        else if (matchable != null)
            spec.fixMatch = () -> {
                android.content.Intent fix = new android.content.Intent(
                    activity, com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity.class);
                fix.putExtra(com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity.EXTRA_VIDEO,
                             matchable);
                activity.startActivity(fix);
            };
        spec.remove = () -> Removal.from(activity, media);
        if (Deletion.possible(media))
            spec.delete = () -> Deletion.of(activity, media, Removal.name(media));
        LibraryItemMenu.show(activity, anchor, spec);
    }

    /** "Dune" with the typed letters bold and underlined wherever a word starts with them. */
    static CharSequence highlighted(String title, String typed) {
        SpannableStringBuilder text = new SpannableStringBuilder(title == null ? "" : title);
        if (typed == null || typed.trim().isEmpty() || text.length() == 0)
            return text;
        String lower = text.toString().toLowerCase(Locale.ROOT);
        for (String word : typed.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (word.isEmpty())
                continue;
            int from = 0;
            while (from <= lower.length() - word.length()) {
                int at = lower.indexOf(word, from);
                if (at < 0)
                    break;
                boolean start = at == 0 || !Character.isLetterOrDigit(lower.charAt(at - 1));
                if (start) {
                    text.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), at, at + word.length(),
                                 Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    text.setSpan(new android.text.style.UnderlineSpan(), at, at + word.length(),
                                 Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                from = at + word.length();
            }
        }
        return text;
    }

    /** "Film · 155 min · 4K HDR · Science Fiction, Adventure": only what is known, never "unavailable". */
    static String details(String kind, int minutes, String quality, String genres) {
        List<String> parts = new ArrayList<>();
        parts.add(kind);
        if (minutes > 0)
            parts.add(minutes + " min");
        if (quality != null && !quality.isEmpty() && !quality.toLowerCase(Locale.ROOT).contains("unavailable"))
            parts.add(quality);
        if (genres != null && !genres.trim().isEmpty())
            parts.add(genres.trim());
        return TextUtils.join(" · ", parts);
    }

    /** The second line (SEARCH.md): "2019 · TV show · 4 seasons", "2025 · Movie · 1 h 52 min"; only what is known. */
    static String secondLine(int year, String kind, String extra) {
        List<String> parts = new ArrayList<>();
        if (year > 0)
            parts.add(String.valueOf(year));
        parts.add(kind);
        if (extra != null && !extra.isEmpty())
            parts.add(extra);
        return TextUtils.join(" · ", parts);
    }

    /** "52 min", "1 h 52 min", "2 h" (RULES §6, as the library pages). */
    static String length(long ms) {
        return com.archos.mediacenter.video.player.TitleBlockLine.length(ms);
    }

    /**
     * Pills in a fixed column (RULES §7; sheet): "Resume S5 E3" (or "Resume" for a film), "Watched", "Unwatched";
     * plain text in a thin outline, no colour; never "In library" (the heading says so).
     */
    /**
     * A title to stream (SEARCH.md): name and year, "Movie · sequel", the service's pill with the open-in-app icon;
     * OK opens it in the service's app (its own link where there is one), never a Supernova page.
     */
    private void bindStream(Holder h, SearchStreaming.Title title) {
        Diagnostics.semantic(h.itemView, "search.result.stream." + title.id);
        ArtworkRequest.cancel(h.image);
        h.image.setImageDrawable(null);
        h.title.setText(title.name);
        h.metadata.setText(secondLine(title.year, title.kind, title.relation));
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(dp(12));
        shape.setColor(Color.TRANSPARENT);
        shape.setStroke(Math.max(1, dp(1)), 0x80FFFFFF);
        h.pill.setText(com.archos.mediacenter.video.streaming.StreamingLinks.pill(title.service));
        h.pill.setTextColor(SupernovaStyle.TEXT);
        h.pill.setBackground(shape);
        PreviewIcon.apply(h.pill, "external", 12);
        h.pill.setVisibility(VISIBLE);
        if (!title.poster.isEmpty()) {
            Uri art = Uri.parse("https://image.tmdb.org/t/p/w300" + title.poster);
            ArtworkRequest.load(h.image, art, title.id, "search.results", "backdrop",
                                Picasso.get().load(art).resize(dp(128), dp(72)).centerCrop().noFade());
        }
        h.itemView.setOnFocusChangeListener(null);
        h.itemView.setOnClickListener(v -> {
            remember(activity, lastQuery);
            // R120 / R154: the title in the service's app (its link, then its search, then the app), not a browser.
            com.archos.mediacenter.video.streaming.StreamingActions.openTitle(activity, title.service,
                "TV show".equals(title.kind) ? "tv" : "movie", title.id, title.name, title.link);
        });
    }

    /**
     * Still fetching (`search-v6/tv/04`): under the streaming heading one row with the small loading ring (RULES §21)
     * and "Looking on your services"; not focusable.
     */
    private void bindLoading(Holder h) {
        Diagnostics.semantic(h.itemView, "search.result.loading");
        h.itemView.setFocusable(false);
        h.itemView.setOnClickListener(null);
        h.itemView.setOnFocusChangeListener(null);
        h.thumb.setVisibility(GONE);
        com.archos.mediacenter.video.foundation.DoubleRingDrawable spinner =
            new com.archos.mediacenter.video.foundation.DoubleRingDrawable();
        h.ring.setBackground(spinner);
        h.ring.setVisibility(VISIBLE);
        spinner.start();
        h.title.setText("Looking on your services");
        h.title.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        h.metadata.setText("");
        h.pill.setVisibility(GONE);
    }

    /**
     * After the library results: the film's streaming group, if its story has titles on your services. While it is
     * fetched, the heading and a "Looking on your services" row show; the found titles replace the row, or the heading
     * and row fade out together when none are found (nothing below them moves: they are last).
     */
    private void loadStreaming(List<Result> found, int request) {
        if (!com.archos.mediacenter.video.streaming.StreamingRepository.enabled(activity))
            return;
        Movie source = null;
        java.util.Set<Long> owned = new java.util.HashSet<>();
        for (Result result : found)
            if (result.video instanceof Movie && ((Movie)result.video).getOnlineId() > 0) {
                owned.add(((Movie)result.video).getOnlineId());
                if (source == null && !result.people)
                    source = (Movie)result.video;
            }
        if (source == null) {
            loadPersonStreaming(found, owned, request);
            return;
        }
        Movie film = source;
        boolean nonFiction = PreviewGenres.parse(genresOf(found, film)).stream()
                                 .anyMatch(genre -> genre.equalsIgnoreCase("Documentary"));
        Result waiting = new Result((SearchStreaming.Title)null, SearchStreaming.heading(film.getName(), nonFiction));
        waiting.loading = true;
        items.add(waiting);
        Context app = activity.getApplicationContext();
        fetchOnline(request, "related_titles", () -> SearchStreaming.worldOf(app, film.getOnlineId(), film.getName(),
                                                           film.getYear(), owned, () -> request != generation));
    }

    /**
     * Only people matched (SEARCH.md): "Stream more from Mara Ellison", the person's other work on your services,
     * found through the first matching library film's credits; the same loading row and fade as a film's group.
     */
    private void loadPersonStreaming(List<Result> found, java.util.Set<Long> owned, int request) {
        Movie film = null;
        String person = "";
        for (Result result : found)
            if (result.people && result.video instanceof Movie && ((Movie)result.video).getOnlineId() > 0
                && !result.reason.isEmpty()) {
                film = (Movie)result.video;
                person = result.reason.split(" · ", 2)[0];
                break;
            }
        if (film == null)
            return;
        Result waiting = new Result((SearchStreaming.Title)null, SearchStreaming.personHeading(person));
        waiting.loading = true;
        items.add(waiting);
        Context app = activity.getApplicationContext();
        long id = film.getOnlineId();
        String name = person;
        fetchOnline(request, "person_titles", () -> SearchStreaming.fromPerson(app, id, name, owned, () -> request != generation));
    }

    /**
     * R11: online results fill in after the library's, on their own threads (a slow service never holds up the next
     * library search) and within {@link #ONLINE_LIMIT_MS}: past it the loading row fades out and a late answer is
     * dropped.
     */
    private void fetchOnline(int request, String asked,
                             java.util.function.Supplier<SearchStreaming.Group> fetch) {
        java.util.concurrent.atomic.AtomicBoolean settled = new java.util.concurrent.atomic.AtomicBoolean();
        long started = SystemClock.elapsedRealtime();
        main.postDelayed(() -> {
            if (!settled.compareAndSet(false, true) || request != generation || !isAttachedToWindow())
                return;
            Diagnostics.event("search_online_timeout", "limit_ms", ONLINE_LIMIT_MS);
            fadeOutLoading();
        }, ONLINE_LIMIT_MS);
        online.execute(() -> {
            SearchStreaming.Group fetched = null;
            try {
                fetched = fetch.get();
            } catch (RuntimeException failure) {
                Diagnostics.error("search_online_failed", failure);
            }
            SearchStreaming.Group group = fetched;
            long took = SystemClock.elapsedRealtime() - started;
            main.post(() -> {
                if (!settled.compareAndSet(false, true) || request != generation || !isAttachedToWindow())
                    return;
                // R152 / item 16: what the streaming search asked, how long it took and how many came back.
                Diagnostics.event("search_online", "asked", asked, "ms", took, "count",
                                  group == null ? 0 : group.titles.size());
                if (group == null) {
                    fadeOutLoading();
                    return;
                }
                items.removeIf(item -> item.stream != null || item.loading);
                for (SearchStreaming.Title title : group.titles)
                    items.add(new Result(title, group.heading));
                streamingChanged();
            });
        });
    }

    /** #364: Seerr has answered: its titles stand first in the lower list, and a show here says what it lacks. */
    private void outsideFound(OutsideResults.Found found) {
        outsideFound = found;
        List<Result> titles = new ArrayList<>();
        com.archos.mediacenter.video.requests.InLibrary library =
            com.archos.mediacenter.video.requests.InLibrary.now();
        for (com.archos.mediacenter.video.requests.SeerrTitle title : OutsideResults.outside(found.titles, library))
            titles.add(new Result(title));
        View focus = streamResults.findFocus();
        View row = focus == null ? null : streamResults.findContainingItemView(focus);
        int at = row == null ? -1 : streamResults.getChildAdapterPosition(row);
        long on = at < 0 || at >= streamVisible().size() ? 0 : streamVisible().get(at).id();
        items.removeIf(old -> old.outside != null);
        int lower = 0;
        while (lower < items.size() && !items.get(lower).elsewhere())
            lower++;
        items.addAll(lower, titles);
        if (results.hasFocus())
            keepingRow(this::refreshLists);
        else
            refreshLists();
        updateStatus(null);
        if (at >= 0)
            focusLower(on, at);
    }

    /** The remote on the same title of the lower list, or on the one that took its place. */
    private void focusLower(long id, int place) {
        List<Result> shown = streamVisible();
        if (shown.isEmpty()) {
            if (!backToLibrary())
                keyboard.focusLastKey();
            return;
        }
        int found = -1;
        for (int i = 0; i < shown.size(); i++)
            if (shown.get(i).id() == id)
                found = i;
        int target = found >= 0 ? found : Math.min(place, shown.size() - 1);
        streamResults.scrollToPosition(target);
        WhileOnScreen.beforeNextPicture(streamResults, () -> {
            RecyclerView.ViewHolder row = streamResults.findViewHolderForAdapterPosition(target);
            if (row != null)
                row.itemView.requestFocus();
        });
    }

    /** A title that isn't in the library (`discover-request-v1/tv/01`): what it is, and how it stands; OK its page. */
    private void bindOutside(Holder h, com.archos.mediacenter.video.requests.SeerrTitle title, String typed) {
        Diagnostics.semantic(h.itemView, "search.result.outside." + title.key());
        ArtworkRequest.cancel(h.image);
        h.image.setImageDrawable(null);
        h.title.setText(highlighted(title.name, typed));
        h.metadata.setText(OutsideResults.line(title, java.time.LocalDate.now()));
        pill(h.pill, com.archos.mediacenter.video.leanback.requests.StatePill.icon(title.state.kind),
             OutsideResults.pill(title.state));
        String picture = title.artwork(300);
        if (!picture.isEmpty()) {
            Uri art = Uri.parse(picture);
            ArtworkRequest.load(h.image, art, title.id, "search.results", "backdrop",
                                Picasso.get().load(art).resize(dp(128), dp(72)).centerCrop().noFade());
        }
        h.itemView.setOnFocusChangeListener(null);
        h.itemView.setOnClickListener(v -> {
            remember(activity, lastQuery.isEmpty() ? typed : lastQuery);
            hideKeyboard();
            recordDetailsEntry(v);
            com.archos.mediacenter.video.leanback.requests.TitlePages.open(activity, title.kind, title.id,
                                                                           title.name, title.backdrop);
        });
    }

    private void pill(TextView pill, String icon, String words) {
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(dp(12));
        shape.setColor(Color.TRANSPARENT);
        shape.setStroke(Math.max(1, dp(1)), 0x80FFFFFF);
        pill.setText(words);
        pill.setTextColor(SupernovaStyle.TEXT);
        pill.setBackground(shape);
        PreviewIcon.apply(pill, icon, 12);
        pill.setCompoundDrawablePadding(dp(5));
        pill.setVisibility(VISIBLE);
    }

    private static String genresOf(List<Result> found, Movie film) {
        for (Result result : found)
            if (result.video == film)
                return result.genres;
        return "";
    }

    /** No titles to stream: the heading and the loading line fade out together, then leave. */
    private void fadeOutLoading() {
        int at = -1;
        List<Result> shown = streamVisible();
        for (int i = 0; i < shown.size(); i++)
            if (shown.get(i).loading)
                at = i;
        RecyclerView.ViewHolder row = at < 0 ? null : streamResults.findViewHolderForAdapterPosition(at);
        Runnable gone = () -> {
            items.removeIf(item -> item.loading);
            streamingChanged();
        };
        if (row == null) {
            gone.run();
            return;
        }
        row.itemView.animate().alpha(0f).setDuration(300).setUpdateListener(step -> streamResults.invalidate())
            .withEndAction(gone).start();
    }

    /**
     * Who matched and as what (SEARCH.md: "Taylor Sheridan · creator"): the first name in cast, crew or studio that the
     * typed words find, with its role from the field.
     */
    static String reason(String typed, List<String> columns, List<String> values) {
        for (int i = 0; i < columns.size() && i < values.size(); i++) {
            String value = values.get(i);
            if (value == null || value.trim().isEmpty())
                continue;
            for (String part : value.split("[,|]")) {
                String name = part.replaceAll("\\(.*?\\)", "").trim();
                if (name.isEmpty() || PreviewSearchText.rank(typed, name) <= 0)
                    continue;
                String column = columns.get(i).toLowerCase(Locale.ROOT);
                String role = column.contains("director") ? "director"
                              : column.contains("writer") ? "writer"
                              : column.contains("studio") ? "studio"
                                                          : "cast";
                return name + " · " + role;
            }
        }
        return "";
    }

    /**
     * Progress (owner, 25 Nov, A): the corner badge on the thumbnail; a pill only where it adds words, "Resume S2 E3"
     * (▶) or "Resume" for a film. No Watched, Unwatched or In library pills.
     */
    private void bindPill(TextView pill, Video video) {
        String words = pillWords(video);
        if (words.isEmpty()) {
            pill.setVisibility(GONE);
            return;
        }
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(dp(12));
        shape.setColor(Color.TRANSPARENT);
        shape.setStroke(Math.max(1, dp(1)), 0x80FFFFFF);
        pill.setText(words);
        pill.setCompoundDrawables(null, null, null, null);
        pill.setTextColor(SupernovaStyle.TEXT);
        pill.setBackground(shape);
        pill.setVisibility(VISIBLE);
    }

    static String pillWords(Video video) {
        if (video == null || video.isWatched() || video.getResumeMs() <= 0)
            return "";
        if (video instanceof Episode)
            return "▶ Resume S" + ((Episode)video).getSeasonNumber() + " E" + ((Episode)video).getEpisodeNumber();
        return "▶ Resume";
    }

    /** The group headings ("Films · 2") drawn above the first row of each group, without becoming list items. */
    private final class GroupHeadings extends RecyclerView.ItemDecoration {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        GroupHeadings() {
            paint.setColor(SupernovaStyle.TEXT);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            paint.setTextSize(16 * activity.getResources().getDisplayMetrics().scaledDensity);
        }

        /**
         * "In your library" above the first result (sheet: the library is the key), then each streaming group's own
         * heading ("Stream more from the world of …") above its first title.
         */
        private String heading(int position) {
            // R153: the lists' first headings are real lines above them; only a later streaming group is drawn here.
            List<Result> shown = streamVisible();
            if (position <= 0 || position >= shown.size())
                return null;
            Result here = shown.get(position);
            return shown.get(position - 1).streamHeading.equals(here.streamHeading) ? null : here.streamHeading;
        }

        @Override
        public void getItemOffsets(android.graphics.Rect out, View view, RecyclerView parent,
                                   RecyclerView.State state) {
            int at = parent.getChildAdapterPosition(view);
            // A later group's heading sits clearly apart from the group above (RULES §5).
            out.set(0, heading(at) == null ? 0 : at == 0 ? dp(36) : dp(58), 0, 0);
        }

        @Override
        public void onDraw(android.graphics.Canvas canvas, RecyclerView parent, RecyclerView.State state) {
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                String text = heading(parent.getChildAdapterPosition(child));
                if (text != null && ((WholeRowList)parent).whole(child)) {
                    int alpha = Math.round(255 * child.getAlpha());
                    paint.setAlpha(alpha);
                    PreviewIcon books = new PreviewIcon(text.startsWith("Stream") ? "cloud" : "library");
                    int size = dp(16);
                    int top = child.getTop() - dp(13) - size;
                    books.setBounds(child.getLeft() + dp(4), top, child.getLeft() + dp(4) + size, top + size);
                    books.setAlpha(alpha);
                    books.draw(canvas);
                    canvas.drawText(text, child.getLeft() + dp(4) + size + dp(10), child.getTop() - dp(14), paint);
                }
            }
        }
    }

    private class ResultAdapter extends RecyclerView.Adapter<Holder> {
        private final boolean streaming;

        ResultAdapter(boolean streaming) {
            this.streaming = streaming;
        }

        private List<Result> shown() {
            return streaming ? streamVisible() : visible();
        }

        @Override
        public int getItemCount() {
            return shown().size();
        }

        public Holder onCreateViewHolder(ViewGroup parent, int type) {
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(6), dp(12), dp(6));
            row.setFocusable(true);
            row.setFocusableInTouchMode(true);
            row.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
            row.setBackground(SupernovaStyle.rowFocus(activity));
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(-1, dp(WholeRowList.ROW_DP));
            lp.bottomMargin = dp(WholeRowList.BETWEEN_DP);
            row.setLayoutParams(lp);
            return new Holder(row);
        }

        public void onBindViewHolder(Holder h, int position) {
            Result r = shown().get(position);
            h.reset();
            h.title.setTextColor(SupernovaStyle.TEXT);
            if (r.loading) {
                bindLoading(h);
                return;
            }
            if (r.stream != null) {
                bindStream(h, r.stream);
                return;
            }
            if (r.outside != null) {
                bindOutside(h, r.outside, query.getText().toString());
                return;
            }
            Diagnostics.semantic(h.itemView, "search.result." + (r.show == null ? "video." : "series.") +
                                                 (r.show == null ? r.video.getId() : r.show.getTvshowId()));
            String typed = query.getText().toString();
            ArtworkRequest.cancel(h.image);
            h.image.setImageDrawable(null);
            h.itemView.setOnLongClickListener(v -> {
                menu(r, v);
                return true;
            });
            if (r.show != null) {
                Tvshow show = r.show;
                h.title.setText(highlighted(show.getName(), typed));
                String seasons = show.getSeasonCount() > 0
                                     ? show.getSeasonCount() + (show.getSeasonCount() == 1 ? " season" : " seasons")
                                     : "";
                com.archos.mediacenter.video.requests.SeerrTitle whole = outsideFound == null ? null
                    : outsideFound.shows.get(com.archos.mediacenter.video.requests.InLibrary.now().number(show));
                java.time.LocalDate today = java.time.LocalDate.now();
                String missing = whole == null ? "" : OutsideResults.missing(whole, show.getSeasonCount(), today);
                if (!missing.isEmpty())
                    seasons = OutsideResults.seasons(whole, show.getSeasonCount(), today);
                String about = secondLine(show.getYear(), "TV show", seasons);
                about(h, show, r.reason.isEmpty() ? about : r.reason + " · " + about);
                h.pill.setVisibility(GONE);
                if (!missing.isEmpty())
                    pill(h.pill, "plus", missing);
                ProgressBadge.apply(h.thumb, show.getEpisodeCount() > 0
                                                 ? (float)show.getEpisodeWatchedCount() / show.getEpisodeCount()
                                                 : 0f,
                                    show.getEpisodeCount() > 0 && show.isWatched(), ProgressBadge.SMALL_PX_1080);
                Uri art = r.backdrop != null ? r.backdrop : show.getPosterUri();
                if (art != null)
                    ArtworkRequest.load(
                        h.image, art, show.getTvshowId(), "search.results", "backdrop",
                        Picasso.get().load(art).resize(dp(128), dp(72)).centerCrop().noFade());
                h.itemView.setOnFocusChangeListener((v, focused) -> {
                    if (focused) {
                        selectedId = r.id();
                        Diagnostics.focusedMedia(show.getTvshowId());
                    }
                });
                h.itemView.setOnClickListener(v -> {
                    selectedId = r.id();
                    remember(activity, lastQuery.isEmpty() ? typed : lastQuery);
                    hideKeyboard();
                    recordDetailsEntry(v);
                    VideoViewClickedListener.showTvshowDetails(activity, show, new Presenter.ViewHolder(v));
                });
                return;
            }
            Video video = r.video;
            long length = video.getDurationMs() > 0 ? video.getDurationMs() : 0;
            if (video instanceof Episode) {
                Episode e = (Episode)video;
                String name = TextUtils.isEmpty(e.getEpisodeName()) ? "Episode " + e.getEpisodeNumber()
                                                                    : e.getEpisodeName();
                h.title.setText(highlighted(e.getShowName() + " · " + name, typed));
                about(h, e, secondLine(0, "Episode · S" + e.getSeasonNumber() + " E" + e.getEpisodeNumber(),
                                       length(length)));
            } else {
                int year = video instanceof Movie ? ((Movie)video).getYear() : 0;
                h.title.setText(highlighted(shownName(video.getName(), video.getFilePath()), typed));
                String about = secondLine(year, "Movie", length(length));
                about(h, video, r.reason.isEmpty() ? about : r.reason + " · " + about);
            }
            bindPill(h.pill, video);
            boolean watched = video.isWatched();
            ProgressBadge.apply(h.thumb, watched ? 1f : ProgressBadge.fraction(video.getResumeMs(), length), watched,
                                ProgressBadge.SMALL_PX_1080);
            Uri art = video instanceof Episode ? ((Episode)video).getPictureUri()
                      : r.backdrop != null ? r.backdrop : video.getPosterUri();
            if (art != null)
                ArtworkRequest.load(h.image, art, video.getId(), "search.results",
                                    video instanceof Episode ? "episode_still" : "backdrop",
                                    HideSpoilers.guard(
                                        Picasso.get().load(art).resize(dp(128), dp(72)).centerCrop().noFade(),
                                        HideSpoilers.hides(h.image.getContext(), video)));
            h.itemView.setOnFocusChangeListener((v, focused) -> {
                if (focused) {
                    selectedId = video.getId();
                    Diagnostics.focusedMedia(video.getId());
                }
            });
            h.itemView.setOnClickListener(v -> {
                selectedId = video.getId();
                remember(activity, lastQuery.isEmpty() ? typed : lastQuery);
                hideKeyboard();
                recordDetailsEntry(v);
                VideoViewClickedListener.showVideoDetails(activity, video, new Presenter.ViewHolder(v), true, -1);
            });
        }

        /** The second line; a title that isn't in this user's view says whose it is (users and tags). */
        private void about(Holder h, Base media, String line) {
            boolean several = com.archos.mediacenter.video.people.People.of(activity).several();
            h.metadata.setText(several ? WhoseLine.with(activity, line, Titles.of(media)) : line);
        }

        public void onViewRecycled(Holder h) {
            ArtworkRequest.cancel(h.image);
            h.image.setImageDrawable(null);
        }
    }

    /** P40: only matched films and episodes are listed; a file still being matched, or not matched, is not. */
    static boolean ready(Video video) {
        return video instanceof com.archos.mediacenter.video.browser.adapters.object.Movie
               || video instanceof com.archos.mediacenter.video.browser.adapters.object.Episode;
    }
}
