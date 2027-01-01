package com.archos.mediacenter.video.leanback;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.onboarding.Onboarding;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.leanback.people.UserSwitcher;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.people.Viewer;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.BooleanSupplier;

/** Optional navigation shell; the same native BrowseSupportFragment owns all library rows. */
public final class TopNavigation extends LinearLayout {
    public interface ContentFocus {
        boolean focusFromNavigation();
    }
    private final LinearLayout bar;
    private final TextClock clock;
    private int navigationInset;
    private final PreviewFocusRail group;
    private static final int[] VISUAL_ORDER = {0, 1, 2, 6, 7, 8, 9, 3, 5, 4};
    /** Your own pages' places in the bar: this one and the ones after it (#370). */
    public static final int OWN = 6;
    private final View content;
    private final FrameLayout stage;
    private boolean scrollingContent;
    private final FrameLayout scanStatus;
    private TopBarSignal signal;
    private final FrameLayout status;
    private final BooleanSupplier firstRow;
    private TextView selected;
    private int selectedIndex;
    private final TextView[] tabs = new TextView[OWN + CustomLibraryPage.MOST];
    private final UserSwitcher user;
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public TopNavigation(Context c, View content, IntConsumer navigate, BooleanSupplier firstRow) {
        super(c);
        this.content = content;
        this.firstRow = firstRow;
        scanStatus = new FrameLayout(c);
        scanStatus.setFocusable(false);
        scanStatus.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        scanStatus.setVisibility(GONE);
        setOrientation(VERTICAL);
        TvLayout.applyInsets(this);
        setWillNotDraw(false);
        // One plain charcoal behind every page, Home and the library pages included (owner, 17 Nov 2026; F27).
        setBackground(new PreviewUtilityBackground(c));
        bar = new LinearLayout(c);
        bar.setClipChildren(true);
        bar.setClipToPadding(true);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(TvLayout.sideMargin(c), 0, TvLayout.sideMargin(c), 0);
        bar.setBackgroundColor(Color.TRANSPARENT);
        // 0.158 top bar (owner, 18 Nov 2026; RULES §2): no SUPERNOVA wordmark, the places start at the bar's edge.
        group = new PreviewFocusRail(c);
        // Focus and path (RULES §3): the tabs show the white box and the grey one themselves.
        group.drawNothing();
        group.setClipChildren(false);
        group.setClipToPadding(false);
        group.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        HorizontalScrollView rail = new HorizontalScrollView(c);
        rail.setHorizontalScrollBarEnabled(false);
        rail.setFillViewport(true);
        rail.setClipChildren(true);
        rail.setClipToPadding(true);
        rail.setFocusable(false);
        rail.addView(group, new FrameLayout.LayoutParams(-2, -1));
        bar.addView(rail, new LayoutParams(0, -1, 1));
        user = new UserSwitcher(c, this::userSwitched);
        user.setOnKeyListener(this::userKey);
        LayoutParams first = new LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)));
        first.rightMargin = dp(3);
        group.addView(user, first);
        String[] labels = {"Home", "Movies", "TV Shows", "Files", "Settings", "Search", "+", "", "", ""};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView tab = new BarWord(c);
            tabs[i] = tab;
            tab.setText(labels[i]);
            tab.setContentDescription(labels[i]);
            tab.setTag("semantic:topnav." +
                       new String[] {"home", "movies", "tv", "network", "settings", "search", "custom", "custom2",
                                     "custom3", "custom4"}[index]);
            tab.setTextColor(Color.WHITE);
            tab.setTextSize(19 * TvLayout.scale(c));
            tab.setGravity(Gravity.CENTER);
            // One font, weight and size for every word and the clock (owner, 18 Nov 2026; RULES §2).
            tab.setTypeface(barTypeface());
            tab.setIncludeFontPadding(false);
            if (index >= OWN) {
                tab.setMaxWidth(dp(140));
                tab.setEllipsize(TextUtils.TruncateAt.END);
            }
            tab.setSingleLine(true);
            tab.setFocusable(true);
            tab.setFocusableInTouchMode(true);
            tab.setClickable(true);
            // Compact gutters keep complete icon targets inside the 720p rail after pixel rounding.
            // One shape for every small box (RULES §3): about 22 px side padding at 1080p.
            int horizontal = TvLayout.width(c) < 780 ? 6 : Math.round(SupernovaStyle.SMALL_BOX_SIDE_DP);
            tab.setPadding(dp(horizontal), dp(3), dp(horizontal), dp(3));
            styleTab(tab);
            tab.setOnClickListener(v -> {
                if (here(index))
                    return;
                if ((index == 3 || index == 4) && GuestNotice.refuses(getContext()))
                    return;
                if (index >= OWN && page(index) == null && GuestNotice.locks(getContext()))
                    return;
                requestBrowserExit(content, () -> {
                    if (index >= OWN) {
                        if (!here(index))
                            openOwn(page(index));
                        return;
                    }
                    selectTab(index);
                    navigate.accept(index);
                });
            });
            tab.setOnKeyListener((v, key, event) -> {
                if (key == KeyEvent.KEYCODE_DPAD_DOWN && event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (!focusLibraryEntry(content))
                        content.requestFocus();
                    return true;
                }
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (key == KeyEvent.KEYCODE_DPAD_UP)
                        return true;
                    if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        for (int position = 0; position < VISUAL_ORDER.length; position++) {
                            if (VISUAL_ORDER[position] != index)
                                continue;
                            int step = key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1;
                            int target = position + step;
                            while (target >= 0 && target < VISUAL_ORDER.length
                                   && tabs[VISUAL_ORDER[target]].getVisibility() != VISIBLE)
                                target += step;
                            if (target < 0 && user.getVisibility() == VISIBLE)
                                user.requestFocus();
                            if (target >= 0 && target < VISUAL_ORDER.length)
                                tabs[VISUAL_ORDER[target]].requestFocus();
                            return true;
                        }
                    }
                }
                return false;
            });
            // Tools are words like the places (Files · Search · Settings, no icons; `files-review-0157-1/09` A).
            if (i == 3) {
                View gap = new View(c);
                group.addView(gap, new LayoutParams(0, 1, 1));
                // The signal slot left of Files: scan ring, attention dot or nothing (RULES §2).
                signal = new TopBarSignal(c);
                signal.setTag("semantic:topnav.signal");
                LayoutParams slot = new LayoutParams(dp(14), dp(14));
                slot.gravity = Gravity.CENTER_VERTICAL;
                slot.rightMargin = dp(2);
                group.addView(signal, slot);
            }
            group.addView(tab, new LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP))));
        }
        for (int own = tabs.length - 1; own >= OWN; own--) {
            group.removeView(tabs[own]);
            group.addView(tabs[own], group.indexOfChild(tabs[2]) + 1,
                          new LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP))));
        }
        group.removeView(tabs[5]);
        group.addView(tabs[5], group.indexOfChild(tabs[4]), new LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP))));
        status = new FrameLayout(c);
        bar.addView(status, new LayoutParams(dp(64), dp(46)));
        clock = newClock(c);
        status.addView(clock, new FrameLayout.LayoutParams(-1, -1));
        updateCustomPage();
        selected = tabs[0];
        selected.setSelected(true);
        addView(bar, new LayoutParams(-1, dp(52)));
        stage = new FrameLayout(c);
        navigationInset = dp(52);
        scrollingContent = prepareScrollingContent(content);
        stage.addView(content, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams scanParams =
            new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        scanParams.setMargins(dp(20), dp(12), dp(20), dp(16));
        stage.addView(scanStatus, scanParams);
        addView(stage, new LayoutParams(-1, 0, 1));
        setChildrenDrawingOrderEnabled(true);
    }

    /** Insets belong to the scroll viewport so scrolled pixels can travel behind the bar. */
    private boolean prepareScrollingContent(View view) {
        if (view.getVisibility() == GONE)
            return false;
        if (view instanceof PreviewPages) {
            ((PreviewPages)view).setNavigationInset(dp(52));
            return true;
        }
        if (view instanceof ScrollView) {
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop() + dp(52), view.getPaddingRight(),
                            view.getPaddingBottom());
            ((ScrollView)view).setClipToPadding(false);
            return true;
        }
        if (view instanceof FrameLayout) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++)
                if (prepareScrollingContent(group.getChildAt(i)))
                    return true;
        }
        if (view instanceof ViewGroup) {
            PreviewPages pages = findPreviewPages(view);
            if (pages != null) {
                pages.setNavigationInset(dp(52));
                return true;
            }
        }
        return false;
    }

    /**
     * R2 (BRIEF_0158_C item 12): a library page's PreviewPages may sit in any ViewGroup (the own page's sits in a
     * LinearLayout). Only PreviewPages is looked for through non-FrameLayout groups, so other pages' ScrollViews keep
     * their layout.
     */
    private static PreviewPages findPreviewPages(View view) {
        if (view.getVisibility() == GONE)
            return null;
        if (view instanceof PreviewPages)
            return (PreviewPages)view;
        if (!(view instanceof ViewGroup))
            return null;
        ViewGroup group = (ViewGroup)view;
        for (int i = 0; i < group.getChildCount(); i++) {
            PreviewPages found = findPreviewPages(group.getChildAt(i));
            if (found != null)
                return found;
        }
        return null;
    }

    /**
     * Runs the scrolling-content search again after the page has built (or rebuilt) its content, so a page whose
     * PreviewPages is created after this bar still runs behind it with the bar's current inset (R2).
     */
    public void refreshScrollingContent() {
        if (!scrollingContent) {
            scrollingContent = prepareScrollingContent(content);
            if (!scrollingContent)
                return;
            navigationInset = dp(52);
        }
        PreviewPages pages = findPreviewPages(content);
        if (pages != null)
            pages.setNavigationInset(navigationInset);
        requestLayout();
    }

    /**
     * P111 (owner, 6 Dec): one clock, the top bar's, for every page and the player: the bar's regular weight, the
     * words' size, white, centred on its digits.
     */
    public static TextClock newClock(Context c) {
        BarClock clock = new BarClock(c);
        clock.setId(com.archos.mediacenter.video.R.id.clock);
        clock.setSingleLine(true);
        clock.setTag("preview-default-clock");
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTypeface(barTypeface());
        clock.setTextSize(19 * TvLayout.scale(c));
        clock.setTextColor(Color.WHITE);
        clock.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        clock.setIncludeFontPadding(false);
        int padding = TvLayout.dimension(c, 6);
        clock.setPadding(0, padding, 0, padding);
        return clock;
    }

    /** A word's box height in the bar: the small box, or the word's own line with its padding if taller. */
    static int wordHeight(Context c, TextView word) {
        android.graphics.Paint.FontMetrics metrics = word.getPaint().getFontMetrics();
        int line = Math.round(metrics.bottom - metrics.top) + word.getPaddingTop() + word.getPaddingBottom();
        return Math.max(TvLayout.dimension(c, Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)), line);
    }

    /** The bar's height for words of that box height. */
    static int barHeight(Context c, int wordHeight) {
        return Math.max(TvLayout.dimension(c, 52), wordHeight + TvLayout.dimension(c, 12));
    }

    /** The bar's height on this screen, for a page without a bar of its own (the player's clock, P111). */
    public static int barHeight(Context c) {
        TextView probe = new TextView(c);
        probe.setTextSize(19 * TvLayout.scale(c));
        probe.setTypeface(barTypeface());
        probe.setIncludeFontPadding(false);
        probe.setPadding(0, TvLayout.dimension(c, 3), 0, TvLayout.dimension(c, 3));
        return barHeight(c, wordHeight(c, probe));
    }

    /**
     * P111: the player's clock becomes the bar's clock, at the bar's place: the same right edge (the side margin) and
     * the same centre line (the middle of the bar). Returns the clock now in the layout.
     */
    public static TextView useBarClock(TextView old) {
        if (!(old.getParent() instanceof android.widget.RelativeLayout))
            return old;
        Context c = old.getContext();
        android.widget.RelativeLayout parent = (android.widget.RelativeLayout) old.getParent();
        int index = parent.indexOfChild(old);
        TextClock clock = newClock(c);
        clock.setId(old.getId());
        clock.setVisibility(old.getVisibility());
        int width = Math.max(TvLayout.dimension(c, 64),
                             (int) Math.ceil(clock.getPaint().measureText("00:00")) + TvLayout.dimension(c, 8));
        android.widget.RelativeLayout.LayoutParams place =
            new android.widget.RelativeLayout.LayoutParams(width, barHeight(c));
        place.addRule(android.widget.RelativeLayout.ALIGN_PARENT_TOP);
        place.addRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
        place.setMarginEnd(TvLayout.sideMargin(c));
        parent.removeView(old);
        parent.addView(clock, index, place);
        return clock;
    }

    @Override
    protected void onMeasure(int width, int height) {
        int tabHeight = wordHeight(getContext(), tabs[0]);
        user.getLayoutParams().height = tabHeight;
        for (TextView tab : tabs)
            tab.getLayoutParams().height = tabHeight;
        int inset = barHeight(getContext(), tabHeight);
        bar.getLayoutParams().height = inset;
        status.getLayoutParams().width =
            Math.max(dp(64), (int)Math.ceil(clock.getPaint().measureText("00:00")) + dp(8));
        status.getLayoutParams().height = Math.max(dp(46), tabHeight);
        if (scrollingContent && inset != navigationInset)
            updateNavigationInset(content, inset, inset - navigationInset);
        navigationInset = inset;
        super.onMeasure(width, height);
        if (scrollingContent)
            stage.measure(View.MeasureSpec.makeMeasureSpec(getMeasuredWidth(), View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(getMeasuredHeight(), View.MeasureSpec.EXACTLY));
    }

    private boolean updateNavigationInset(View view, int inset, int delta) {
        if (view.getVisibility() == GONE)
            return false;
        if (view instanceof PreviewPages) {
            ((PreviewPages)view).setNavigationInset(inset);
            return true;
        }
        if (view instanceof ScrollView) {
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop() + delta, view.getPaddingRight(),
                            view.getPaddingBottom());
            return true;
        }
        if (view instanceof FrameLayout) {
            ViewGroup children = (ViewGroup)view;
            for (int n = 0; n < children.getChildCount(); n++)
                if (updateNavigationInset(children.getChildAt(n), inset, delta))
                    return true;
        }
        PreviewPages pages = findPreviewPages(view);
        if (pages != null) {
            pages.setNavigationInset(inset);
            return true;
        }
        return false;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (scrollingContent)
            stage.layout(0, 0, getWidth(), getHeight());
    }

    @Override
    protected int getChildDrawingOrder(int count, int position) {
        return count == 2 ? 1 - position : position;
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener accentListener = (prefs, key) -> {
        if ("preview_accent41".equals(key))
            refreshAccent();
        else if (CustomLibraryPage.KEY.equals(key))
            updateCustomPage();
        else if ("supernova_onboarding_complete".equals(key))
            refreshUser();
    };

    private void refreshAccent() {
        for (TextView tab : tabs)
            styleTab(tab);
        group.refreshColour();
        invalidate();
    }

    private void styleTab(TextView tab) {
        tab.setTextColor(Color.WHITE);
        tab.setShadowLayer(0, 0, 0, 0);
        tab.setBackground(null);
        for (Drawable icon : tab.getCompoundDrawables())
            if (icon instanceof PreviewIcon)
                ((PreviewIcon)icon).focus(false, 0);
    }

    private final ViewTreeObserver.OnGlobalFocusChangeListener pathListener = (before, after) -> {
        openOnFocus(before, after);
        refreshPath();
    };

    /** How long focus rests on a media page before it opens; passing over it on the way opens nothing. */
    static final int OPEN_ON_FOCUS_MS = 250;

    /**
     * The 0.158 top bar (owner, 18 Nov 2026; RULES §2): a plain word; the white box with black text where the remote
     * is; a soft grey box with a faded word for the open page while focus is anywhere else. No underlines.
     */
    void refreshPath() {
        for (TextView tab : tabs) {
            if (tab == null)
                continue;
            boolean focused = tab.isFocused();
            // Owner, 21 Nov: once focus lands on another media page, the old page drops its grey box at once,
            // not after the new page has loaded; a tool (Files, Search, Settings) needs OK, so the page keeps it.
            boolean open = tab == selected && !focused && pendingOpen < 0;
            tab.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : open ? PageTabs.OPEN_INK : Color.WHITE);
            if (tabIndex(tab) < OWN || tab.getAlpha() > .99f)
                tab.setAlpha(1f);
            for (Drawable icon : tab.getCompoundDrawables())
                if (icon != null)
                    icon.setColorFilter(new android.graphics.PorterDuffColorFilter(
                        focused ? SupernovaStyle.FOCUS_TEXT : open ? PageTabs.OPEN_INK : Color.WHITE,
                        android.graphics.PorterDuff.Mode.SRC_IN));
            tab.setBackground(PageTabs.box(getContext(), focused, open));
        }
    }

    /** True for the pages that open as focus lands on them: Home, Movies, TV Shows and your own page. */
    static boolean opensOnFocus(int index) {
        return index <= 2 || index >= OWN;
    }

    /** Who is watching sits before Home: Right goes to it, Down to the page. */
    private boolean userKey(View view, int key, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
            return false;
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
            return tabs[0].requestFocus();
        if (key == KeyEvent.KEYCODE_DPAD_DOWN)
            return focusLibraryEntry(content) || content.requestFocus();
        return key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_LEFT;
    }

    /**
     * Someone else is watching now. Home, the library pages and your own page show it by themselves; Guest has no
     * Files or Settings, so those give way to Home; any other page is made again as the new user sees it.
     */
    private void userSwitched() {
        if ((selectedIndex == 3 || selectedIndex == 4) && Viewer.guest(getContext()))
            tabs[0].performClick();
        else if (findPreviewPages(content) == null && getContext() instanceof Activity)
            UserSwitcher.again((Activity)getContext());
    }

    /** Nobody to choose between until Supernova is set up (ONBOARDING.md draws the bar without it). */
    private void refreshUser() {
        user.setVisibility(Onboarding.neededOnHome(getContext()) ? GONE : VISIBLE);
    }

    private int pendingOpen = -1;
    private final Runnable openFocusedPage = () -> {
        int index = pendingOpen;
        pendingOpen = -1;
        if (index < 0 || !tabs[index].isFocused() || index == selectedIndex) {
            refreshPath();
            return;
        }
        if (here(index))
            return;
        tabs[index].performClick();
    };

    private int tabIndex(View view) {
        for (int i = 0; i < tabs.length; i++)
            if (tabs[i] == view)
                return i;
        return -1;
    }

    /** Media pages open once focus, moved along the bar, rests on them; tools wait for OK. */
    private void openOnFocus(View before, View after) {
        removeCallbacks(openFocusedPage);
        pendingOpen = -1;
        int index = tabIndex(after);
        boolean along = tabIndex(before) >= 0 || before == user;
        if (index < 0 || !along || !opensOnFocus(index) || index == selectedIndex)
            return;
        pendingOpen = index;
        postDelayed(openFocusedPage, OPEN_ON_FOCUS_MS);
    }

    private static Typeface barTypeface() {
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    /**
     * How far to move a line of text so its letters, not the font's box, sit on the view's centre (owner, 18 Nov
     * 2026): room kept for accents and descenders otherwise makes words sit low.
     */
    static float letterCentreShift(TextView view) {
        if (view.getLayout() == null || view.getHeight() == 0)
            return 0f;
        Rect letters = new Rect();
        view.getPaint().getTextBounds("H0", 0, 2, letters);
        float letterCentre = view.getBaseline() + letters.exactCenterY();
        return view.getHeight() / 2f - letterCentre;
    }

    /** A top-bar word centred on its letters. */
    @android.annotation.SuppressLint("AppCompatCustomView")
    static final class BarWord extends TextView {
        BarWord(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shift = letterCentreShift(this);
            canvas.save();
            canvas.translate(0, shift);
            super.onDraw(canvas);
            canvas.restore();
        }
    }

    /** The clock, in the bar's one font and centred on its digits like the words. */
    @android.annotation.SuppressLint("AppCompatCustomView")
    public static final class BarClock extends TextClock {
        BarClock(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shift = letterCentreShift(this);
            canvas.save();
            canvas.translate(0, shift);
            super.onDraw(canvas);
            canvas.restore();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        PreferenceManager.getDefaultSharedPreferences(getContext())
            .registerOnSharedPreferenceChangeListener(accentListener);
        for (TextView tab : tabs)
            styleTab(tab);
        getViewTreeObserver().addOnGlobalFocusChangeListener(pathListener);
        refreshPath();
        refreshUser();
    }

    private boolean scrolled;
    private ValueAnimator scrimAnimation;
    private int scrimAlpha;

    public void setScrolled(boolean value) {
        value = value && (selectedIndex >= 0 && selectedIndex <= 2 || selectedIndex >= OWN);
        if (value && selectedIndex >= 3 && selectedIndex <= 5)
            value = false;
        if (scrolled == value)
            return;
        scrolled = value;
        if (scrimAnimation != null)
            scrimAnimation.cancel();
        scrimAnimation = ValueAnimator.ofInt(scrimAlpha, value ? 255 : 0);
        scrimAnimation.setDuration(220);
        scrimAnimation.addUpdateListener(animation -> {
            scrimAlpha = (int)animation.getAnimatedValue();
            invalidate();
        });
        scrimAnimation.start();
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long time) {
        if (child == stage) {
            // The floating "Scanning…" pill is retired: the top bar's signal slot shows scans (RULES §2).
            if (scanStatus.getVisibility() != GONE)
                scanStatus.setVisibility(GONE);
        }

        if (child == bar)
            drawFade(canvas);
        return super.drawChild(canvas, child, time);
    }

    /** The page base (black, R176). */
    static final int FADE_COLOUR = 0x000000;
    /** How dark the fade is behind the bar's words: with live blur, and without it (P113: the dim does the work). */
    static final float FADE_FULL = .80f;
    static final float FADE_FULL_NO_BLUR = .90f;
    /** R253: full to the foot of the bar's words (84 px at 1080p), then one smooth curve, gone by 150 px. */
    static final int FADE_WORDS_DP = 42;
    static final int FADE_HEIGHT_DP = 75;
    static final int FADE_IN_DP = 60;
    private static final int FADE_STEPS = 12;

    /** Whether this device blurs what runs behind the bar (Android 12 and later); otherwise the deeper fade. */
    static boolean liveBlur(int sdk) {
        return sdk >= 31;
    }

    /** How strong the fade is {@code dp} below the top, as a share of its full strength (pure): no bend anywhere. */
    static float fadeAt(float dp) {
        float t = Math.max(0f, Math.min(1f, (dp - FADE_WORDS_DP) / (FADE_HEIGHT_DP - FADE_WORDS_DP)));
        return 1f - t * t * (3f - 2f * t);
    }

    /**
     * Owner-approved 4 Nov 2026 (docs/design/proposals/top-bar/01–04), reshaped 19 Dec (R253): content passes behind
     * the bar under a fade that eases in over the first ~60dp of scroll and out again; nothing at all at the top of a
     * page. Home, Movies, TV Shows and own pages all draw this one.
     */
    void drawFade(Canvas canvas) {
        if (scrimAlpha <= 0)
            return;
        float height = dp(FADE_HEIGHT_DP);
        float full = liveBlur(android.os.Build.VERSION.SDK_INT) ? FADE_FULL : FADE_FULL_NO_BLUR;
        int[] colours = new int[FADE_STEPS + 2];
        float[] stops = new float[FADE_STEPS + 2];
        colours[0] = Math.round(255 * full) << 24 | FADE_COLOUR;
        for (int i = 0; i <= FADE_STEPS; i++) {
            float at = FADE_WORDS_DP + (FADE_HEIGHT_DP - FADE_WORDS_DP) * i / (float) FADE_STEPS;
            stops[i + 1] = at / FADE_HEIGHT_DP;
            colours[i + 1] = Math.round(255 * full * fadeAt(at)) << 24 | FADE_COLOUR;
        }
        fadePaint.setShader(new LinearGradient(0, 0, 0, height, colours, stops, Shader.TileMode.CLAMP));
        fadePaint.setAlpha(scrimAlpha);
        canvas.drawRect(0, 0, getWidth(), height, fadePaint);
        fadePaint.setShader(null);
    }

    /** How far the page has scrolled, in pixels: the fade follows it (0 at the top, full after ~60dp). */
    public void setScrollOffset(int pixels) {
        // A page opened from another has the fade whichever place the bar marks (#364: a person's page from Search).
        boolean allowed = selectedIndex >= 0 && selectedIndex <= 2 || selectedIndex >= OWN || followsOrigin;
        int alpha = allowed ? Math.max(0, Math.min(255, Math.round(255f * pixels / dp(FADE_IN_DP)))) : 0;
        if (scrimAnimation != null)
            scrimAnimation.cancel();
        scrolled = alpha > 0;
        if (alpha != scrimAlpha) {
            scrimAlpha = alpha;
            invalidate();
        }
    }

    int fadeAlpha() {
        return scrimAlpha;
    }

    /** Gives D-pad focus to the currently selected top-navigation tab. */
    public boolean focusSelectedTab() {
        return selected != null && selected.requestFocus();
    }

    /**
     * RULES §2 (owner, 6 Dec): a page opened from another (Details, a season, a show) marks the page it was opened
     * from, never the title's kind. Every page that is itself a place in the bar records itself here; pages opened
     * from one call {@link #selectOrigin()} and leave the record alone, so Details, then More Like This, then Details
     * still marks where the journey began.
     */
    private static int openPage = 0;
    private boolean followsOrigin;

    /** The page in the bar the user was last on (0 Home … 6 and up, your own pages). */
    public static int origin() {
        return openPage;
    }

    /** For a page opened from another: mark the page it was opened from. */
    public void selectOrigin() {
        followsOrigin = true;
        selectTab(openPage);
    }

    /** A word of the bar on a page that stands on top: Settings and Search open over it, any other place closes it. */
    public static void leave(Activity page, int index) {
        if (index == 4)
            page.startActivity(new Intent(page, SettingsActivity.class));
        else if (index == 5)
            page.startActivity(new Intent(page, VideoSearchActivity.class));
        else {
            page.startActivity(new Intent(page, MainActivityLeanback.class)
                                   .putExtra("preview_tab", index)
                                   .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            page.finish();
        }
    }

    /** The remote was last on the page, not in the bar. */
    private boolean wasOnPage;

    @Override
    public void requestChildFocus(View child, View focused) {
        wasOnPage = child == stage;
        super.requestChildFocus(child, focused);
    }

    /**
     * What had the remote has gone, and Android looks for somewhere to put it: if that was on the page, or the page was
     * opened from another, it is the page, never the bar unasked (R358, R435).
     */
    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect from) {
        if ((followsOrigin || wasOnPage) && from == null && stage.requestFocus(direction))
            return true;
        return super.onRequestFocusInDescendants(direction, from);
    }

    public void selectTab(int index) {
        if (index < 0 || index >= tabs.length)
            return;
        if (!followsOrigin)
            openPage = index;
        boolean moveNavigationFocus = bar.hasFocus() && selectedIndex != index;
        // D18: leaving Home or a library page for Files or Settings releases the artwork held in memory.
        boolean artworkPage = selectedIndex <= 2 || selectedIndex >= OWN;
        if (artworkPage && selectedIndex != index && (index == 3 || index == 5))
            com.archos.mediacenter.video.CustomApplication.releaseArtwork();
        selectedIndex = index;
        updateCustomPage();
        // Plain charcoal on every page (F27): Home and the library pages match Files, Settings and Search exactly.
        setBackground(new PreviewUtilityBackground(getContext()));
        for (TextView t : tabs)
            t.setSelected(false);
        selected = tabs[index];
        selected.setSelected(true);
        refreshPath();
        if (index >= 3 && index <= 5)
            setScrolled(false);
        if (moveNavigationFocus)
            selected.requestFocus();
    }

    @Override
    protected void onDetachedFromWindow() {
        PreferenceManager.getDefaultSharedPreferences(getContext())
            .unregisterOnSharedPreferenceChangeListener(accentListener);
        if (scrimAnimation != null)
            scrimAnimation.cancel();
        scrimAlpha = scrolled ? 255 : 0;
        getViewTreeObserver().removeOnGlobalFocusChangeListener(pathListener);
        removeCallbacks(openFocusedPage);
        super.onDetachedFromWindow();
    }

    /** Exactly one visible scan-status owner: the landing panel or this shell. */
    public void setEmbeddedScanStatus(boolean embedded) {
        // Kept for callers; the pill no longer shows anywhere under the top bar (the signal slot replaces it).
        scanStatus.setVisibility(GONE);
    }

    public FrameLayout getScanContainer() {
        return scanStatus;
    }

    public FrameLayout getStatusContainer() {
        return status;
    }

    private int dp(int n) {
        return TvLayout.dimension(getContext(), n);
    }

    /** Your own page at this place in the bar; null where there is none (yet). */
    private CustomLibraryPage page(int index) {
        List<CustomLibraryPage> pages = CustomLibraryPage.all(getContext());
        return index < OWN || index - OWN >= pages.size() ? null : pages.get(index - OWN);
    }

    /** Your own page that is open now. */
    private boolean here(int index) {
        return index >= OWN && index == selectedIndex && getContext() instanceof CustomLibraryActivity;
    }

    /** One of your own pages over Home, in place of another that was open; null makes a new one. */
    private void openOwn(CustomLibraryPage page) {
        Context c = getContext();
        c.startActivity(CustomLibraryActivity.of(c, page));
        if (c instanceof CustomLibraryActivity)
            ((Activity) c).finish();
    }

    /**
     * Your own pages after TV Shows, each that asks to be there, and the one that is open whether it does or not; a +
     * while there are none, or while a new one is being made.
     */
    public void updateCustomPage() {
        List<CustomLibraryPage> pages = CustomLibraryPage.all(getContext());
        for (int index = OWN; index < tabs.length; index++) {
            TextView tab = tabs[index];
            int place = index - OWN;
            boolean open = index == selectedIndex;
            tab.setAlpha(1f);
            if (place < pages.size()) {
                CustomLibraryPage page = pages.get(place);
                tab.setCompoundDrawables(null, null, null, null);
                tab.setText(page.name);
                tab.setContentDescription(page.name);
                tab.setVisibility(page.topBar || open ? VISIBLE : GONE);
            } else {
                PreviewIcon.apply(tab, "plus", 22);
                tab.setText("");
                tab.setContentDescription("Create a New Page");
                tab.setVisibility(place == pages.size() && (place == 0 || open) ? VISIBLE : GONE);
            }
        }
    }

    private static PageExitGuard editor(View view) {
        if (!view.isShown())
            return null;
        if (view instanceof PageExitGuard)
            return (PageExitGuard)view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++) {
                PageExitGuard found = editor(group.getChildAt(i));
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static void requestBrowserExit(View content, Runnable action) {
        PageExitGuard guard = editor(content);
        if (guard != null) {
            guard.requestExit(action);
            return;
        }
        action.run();
    }

    /** FD-033 lower tabs retain the selected title, without the unrelated application bar. */
    /**
     * Details (DETAILS.md › Behind the top bar): scrolled content runs on behind the bar, dimmed and fading out at the
     * bar's foot; the bar stays, its words on top. Whatever the page under the bar was opened from.
     */
    public void setDetailsScrolled(boolean value) {
        if (scrolled == value)
            return;
        scrolled = value;
        if (scrimAnimation != null)
            scrimAnimation.cancel();
        scrimAnimation = ValueAnimator.ofInt(scrimAlpha, value ? 255 : 0);
        scrimAnimation.setDuration(220);
        scrimAnimation.addUpdateListener(animation -> {
            scrimAlpha = (int)animation.getAnimatedValue();
            invalidate();
        });
        scrimAnimation.start();
    }

    public void setDetailsExpanded(boolean expanded) {
        int visibility = expanded ? INVISIBLE : VISIBLE;
        if (bar.getVisibility() != visibility)
            bar.setVisibility(visibility);
    }

    /** R491: back from your own page, its name still had the remote though another page stood there. */
    void standOnTheOpenPage() {
        View focused = bar.findFocus();
        if (focused instanceof TextView && focused != selected && tabIndex((TextView)focused) >= OWN)
            selected.requestFocus();
    }

    public boolean focusNavigation() {
        if (bar.hasFocus())
            return false;
        selected.requestFocus();
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN || event.getAction() == KeyEvent.ACTION_UP)
            homeInput(content);
        RemoteIdle.touch();
        View previous = findFocus();
        boolean consumed = routeKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN)
            Diagnostics.navigation(previous, findFocus(), event.getKeyCode(),
                                                                            consumed);
        return consumed;
    }

    private static boolean focusLibraryEntry(View view) {
        if (view instanceof ContentFocus)
            return ((ContentFocus)view).focusFromNavigation();
        if (view instanceof PreviewPages)
            return ((PreviewPages)view).focusFromNavigation();
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                if (focusLibraryEntry(((ViewGroup)view).getChildAt(i)))
                    return true;
        return false;
    }

    private static void homeInput(View view) {
        if (view instanceof PreviewPages) {
            ((PreviewPages)view).recordRemoteInput();
            return;
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                homeInput(((ViewGroup)view).getChildAt(i));
    }

    private boolean routeKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP &&
            !bar.hasFocus() && firstRow.getAsBoolean()) {
            selected.requestFocus();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
