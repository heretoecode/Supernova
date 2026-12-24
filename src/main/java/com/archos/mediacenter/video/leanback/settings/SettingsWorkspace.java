package com.archos.mediacenter.video.leanback.settings;

import com.archos.mediacenter.video.leanback.HeadingReveal;
import android.annotation.SuppressLint;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.*;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenRowsPanel;
import com.archos.mediacenter.video.foundation.FoundationAboutWorkspace;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import java.util.*;

/** New grid/category presentation. The preference hierarchy is a retained model, never the visible UI. */
final class SettingsWorkspace extends LinearLayout implements TopNavigation.ContentFocus {
    private static final java.util.concurrent.Executor COUNTING =
        java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());
    private final VideoSettingsFragment.PrefsFragment fragment;
    private final BackupSettingsController backup;
    private final SettingsRegistry registry;
    private final SharedPreferences prefs;
    private final FrameLayout stage;
    private final Map<String, Row> bindings = new LinkedHashMap<>();
    private final Map<Integer, String> sections = new HashMap<>();
    private final Map<String, String> anchors = new HashMap<>();
    private final List<View> cards = new ArrayList<>();
    private final List<TextView> railButtons = new ArrayList<>();
    private LinearLayout body, rail, right;
    private ScrollView rightScroll;
    private FoundationAboutWorkspace about;
    /** Stage 5 (SETTINGS.md): the approved About page; the older About workspace is no longer opened. */
    private SettingsAboutPage aboutPage;
    private final java.util.Map<String, Integer> aboutSelections = new java.util.HashMap<>();
    private RecyclerView.Adapter<?> observed;
    private int category = -1, gridSelection;
    /** How many backups the folder holds, from its last count; -1 until the first one. */
    private int backups = -1;
    private boolean counting;
    private String section = "";
    private boolean queued, disposed, subtitleEnabled, rebuilding;
    private View rowAnchor;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceObserver = (p, k) -> schedule();
    private final RecyclerView.AdapterDataObserver observer = new RecyclerView.AdapterDataObserver() {
        @Override
        public void onChanged() {
            schedule();
        }
        @Override
        public void onItemRangeChanged(int start, int count) {
            schedule();
        }
        @Override
        public void onItemRangeInserted(int start, int count) {
            schedule();
        }
        @Override
        public void onItemRangeRemoved(int start, int count) {
            schedule();
        }
    };

    SettingsWorkspace(VideoSettingsFragment.PrefsFragment fragment, BackupSettingsController backup, Bundle state) {
        super(fragment.requireContext());
        this.fragment = fragment;
        this.backup = backup;
        registry = new SettingsRegistry(getContext());
        prefs = PreferenceManager.getDefaultSharedPreferences(getContext());
        setTag("settings.workspace");
        setOrientation(VERTICAL);
        setBackground(new PreviewUtilityBackground(getContext()));
        // R27 (owner, 10 Dec): the tab row sits straight under the top bar, as on Files (was 20 + 4 + 11 dp lower).
        // R181 + R185 (owner, 14 Dec; RULES §1): the tabs and the rows on the one side margin, the top bar's edges
        // (they were 84 px in: 28 dp here and 14 dp on the panel).
        int side = TvLayout.sideMargin(getContext());
        setPadding(side, 0, side, dp(27));
        setClipChildren(false);
        // Approved 2 Nov 2026: no page title on top-level pages; the top bar shows where you are.
        stage = new FrameLayout(getContext());
        LayoutParams area = new LayoutParams(-1, 0, 1);
        addView(stage, area);
        prefs.registerOnSharedPreferenceChangeListener(preferenceObserver);
        post(() -> {
            if (disposed)
                return;
            observed = fragment.getListView().getAdapter();
            if (observed != null)
                observed.registerAdapterDataObserver(observer);
        });
        Bundle saved = state == null ? null : state.getBundle("supernova_settings_workspace");
        int requested = saved == null
                            ? fragment.requireActivity().getIntent().getIntExtra("supernova_settings_category", -1)
                            : saved.getInt("category", -1);
        String requestedSection =
            saved == null ? fragment.requireActivity().getIntent().getStringExtra("supernova_settings_section")
                          : saved.getString("section");
        if (saved != null) {
            gridSelection = saved.getInt("grid", 0);
            for (int i = 0; i < 8; i++)
                if (saved.containsKey("section_" + i))
                    sections.put(i, saved.getString("section_" + i));
            String anchor = saved.getString("row");
            if (anchor != null && requested >= 0)
                anchors.put(requested + ":" + requestedSection, anchor);
        }
        String legacy = fragment.requireActivity().getIntent().getStringExtra("preview_settings_category");
        if (fragment.requireActivity().getIntent().getBooleanExtra("show_streaming_settings", false) ||
            "Streaming".equals(legacy))
            requested = 4;
        else if (legacy != null) {
            if (Arrays.asList("Playback", "Video").contains(legacy))
                requested = 0;
            else if (legacy.equals("Audio"))
                requested = 1;
            else if (legacy.equals("Subtitles"))
                requested = 2;
            else if (Arrays.asList("Home", "Library & Metadata", "Library").contains(legacy))
                requested = 3;
            else if (Arrays.asList("Network", "Integrations").contains(legacy))
                requested = 4;
            else if (Arrays.asList("Advanced", "Appearance").contains(legacy))
                requested = 5;
            else if (legacy.equals("About"))
                requested = 7;
        }
        fragment.requireActivity().getIntent().removeExtra("preview_settings_category");
        fragment.requireActivity().getIntent().removeExtra("show_streaming_settings");
        // 0.158 (page sheet SETTINGS.md): no landing tiles; Settings opens on Playback, or the tab last used.
        if (requested == 6 || requested < 0 || requested > 7)
            requested = 0;
        open(requested, requestedSection);
        if (saved != null && saved.getBoolean("on_a_row"))
            post(this::enter);
    }

    @Override
    public boolean focusFromNavigation() {
        if (category < 0)
            return !cards.isEmpty() && cards.get(Math.max(0, Math.min(7, gridSelection))).requestFocus();
        return selectedRail().requestFocus();
    }

    boolean atNavigationBoundary() {
        View focused = findFocus();
        if (category < 0)
            return cards.indexOf(focused) >= 0 && cards.indexOf(focused) < 4;
        // Up from any tab reaches the top bar (tabs are the top row of every Settings page).
        if (railButtons.contains(focused))
            return true;
        return false;
    }

    private float scale() {
        return Math.max(.5f, Math.min(1.25f, Math.min(getResources().getConfiguration().screenWidthDp / 960f,
                                                      getResources().getConfiguration().screenHeightDp / 540f)));
    }

    private int dp(float value) {
        return Math.max(1, Math.round(value * scale() * getResources().getDisplayMetrics().density));
    }

    private TextView text(String value, int size) {
        TextView v = SharedThreePanel.text(getContext(), value, size);
        v.setTextSize(size * scale());
        v.setIncludeFontPadding(false);
        return v;
    }

    private void schedule() {
        if (queued || disposed)
            return;
        queued = true;
        post(() -> {
            queued = false;
            if (!disposed && category >= 0) {
                if (section.equals("OpenSubtitles") &&
                    subtitleEnabled != prefs.getBoolean("supernova_integration_opensubtitles", true))
                    select(section);
                else if (!special())
                    renderRows();
            }
        });
    }

    /** Library › Skip folders named › Add a name (`scanning-rules/tv/03`): a page of its own. */
    static final String ADD_NAME_PAGE = "Add a name";
    private AddNamePage addNamePage;

    /** Opens the Add a name page; Done, Add, Cancel or Back return to Skip folders named, open again. */
    void openAddName() {
        select(ADD_NAME_PAGE);
        enter();
    }

    private void backToSkipFolders() {
        select(ALL);
        String tag = "settings.preference." + com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS;
        View row = right.findViewWithTag(tag);
        if (row == null)
            return;
        row.requestFocus();
        post(row::performClick);
    }

    /** The OpenSubtitles sign-in page while it is open (`05b`). */
    private InlineOpenSubtitles subtitlesPage;

    /** Signed in: back to Subtitles with the OpenSubtitles row focused and its account panel open (`05c`). */
    private void showSubtitlesAccount() {
        select(ALL);
        View row = right.findViewWithTag("settings.preference." + InlineOpenSubtitles.KEY);
        if (row == null)
            return;
        row.requestFocus();
        post(() -> openSubtitlesAccount(row));
    }

    private void openSubtitlesAccount(View row) {
        InlineOpenSubtitles.showAccount(getContext(), row, () -> {
            select("OpenSubtitles");
            enter();
        }, () -> {
            renderRows();
            View again = right.findViewWithTag("settings.preference." + InlineOpenSubtitles.KEY);
            if (again != null)
                again.requestFocus();
        });
    }

    /** Services › Trakt opens as a page of its own (SETTINGS.md, `11a`, `11b`). */
    static final String TRAKT_PAGE = "Trakt account";

    private boolean special() {
        return category == 7 || section.equals("Backup & restore") || section.equals("OpenSubtitles")
            || section.equals(TRAKT_PAGE) || section.equals(ADD_NAME_PAGE);
    }

    private void clearPage() {
        if (backup.isVisible())
            backup.hide();
        if (about != null) {
            about.hide();
            about = null;
        }
        bindings.clear();
        railButtons.clear();
        stage.removeAllViews();
    }

    private void remember() {
        if (category < 0)
            return;
        View focused = findFocus();
        if (focused != null && focused.getTag() instanceof String)
            anchors.put(category + ":" + section, (String)focused.getTag());
        sections.put(category, section);
    }

    void showGrid() {
        remember();
        clearPage();
        category = -1;
        section = "";
        cards.clear();
        fragment.requireActivity().getIntent().putExtra("supernova_settings_category", -1);
        ScrollView scroll = new ScrollView(getContext());
        HeadingReveal.watch(scroll);
        scroll.setFillViewport(true);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout grid = new LinearLayout(getContext()) {
            @Override
            protected void onMeasure(int w, int h) {
                int available = MeasureSpec.getSize(h);
                int minimum = getResources().getConfiguration().fontScale > 1.2f
                                  ? dp(500 * getResources().getConfiguration().fontScale)
                                  : available;
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(Math.max(available, minimum), MeasureSpec.EXACTLY));
            }
        };
        grid.setTag("settings.grid");
        grid.setOrientation(VERTICAL);
        grid.setClipChildren(false);
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -1));
        stage.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(getContext());
            line.setBaselineAligned(false);
            line.setClipChildren(false);
            LayoutParams rowSize = new LayoutParams(-1, 0, 1);
            if (r == 0)
                rowSize.bottomMargin = dp(12);
            grid.addView(line, rowSize);
            for (int col = 0; col < 4; col++) {
                final int index = r * 4 + col;
                // Shared landing tile (Settings and Network & Files use the same one).
                LinearLayout card = LandingTile.create(getContext(), SettingsRegistry.ICONS[index],
                                                       SettingsRegistry.LABELS[index],
                                                       SettingsRegistry.DESCRIPTIONS[index], scale());
                card.setTag("settings.grid." + index);
                LayoutParams size = new LayoutParams(0, -1, 1);
                if (col < 3)
                    size.rightMargin = dp(12);
                line.addView(card, size);
                cards.add(card);
                card.setOnClickListener(v -> open(index, null));
                card.setOnFocusChangeListener((v, yes) -> {
                    if (yes)
                        gridSelection = index;
                });
                card.setOnKeyListener((v, key, event) -> {
                    if (event.getAction() != KeyEvent.ACTION_DOWN)
                        return false;
                    int next = index;
                    if (key == KeyEvent.KEYCODE_DPAD_LEFT && index % 4 > 0)
                        next--;
                    else if (key == KeyEvent.KEYCODE_DPAD_RIGHT && index % 4 < 3)
                        next++;
                    else if (key == KeyEvent.KEYCODE_DPAD_UP && index >= 4)
                        next -= 4;
                    else if (key == KeyEvent.KEYCODE_DPAD_DOWN && index < 4)
                        next += 4;
                    else if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT &&
                             key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN)
                        return false;
                    cards.get(next).requestFocus();
                    return true;
                });
            }
        }
        cards.get(Math.max(0, Math.min(7, gridSelection))).requestFocus();
    }

    void open(int index, String requestedSection) {
        remember();
        clearPage();
        category = index;
        gridSelection = index;
        List<String> names = registry.sections(index);
        section = requestedSection != null && names.contains(requestedSection) && index != 7
                      ? requestedSection
                      : ALL;
        if (index == 7)
            section = requestedSection != null && names.contains(requestedSection) ? requestedSection : names.get(0);
        // 0.158 (page sheet SETTINGS.md): a full page with tabs, like Files; no tiles, no panel, no page title.
        LinearLayout panel = new LinearLayout(getContext());
        panel.setTag("settings.category");
        panel.setOrientation(VERTICAL);
        panel.setBackground(null);
        panel.setPadding(0, 0, 0, dp(8));
        stage.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        rail = new LinearLayout(getContext());
        rail.setTag("settings.tabs");
        rail.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(rail, new LayoutParams(-1, -2));
        // R179 + R180: the one lifted-pen line, 12 px under the boxes (the underline is part of the gap).
        LayoutParams lineSize = new LayoutParams(-1, LiftedPenLine.height(getContext()));
        lineSize.topMargin = PageTabs.lineGap(getContext());
        lineSize.bottomMargin = dp(13);
        panel.addView(PageTabs.rowLine(getContext()), lineSize);
        right = new LinearLayout(getContext());
        right.setTag("settings.content");
        right.setOrientation(VERTICAL);
        panel.addView(right, new LayoutParams(-1, 0, 1));
        for (int t = 0; t < SettingsLayout.TABS.length; t++) {
            final int tabCategory = SettingsLayout.TABS[t];
            String name = SettingsLayout.TAB_NAMES[t];
            // R27 (owner, 10 Dec): the one tab row (PageTabs): Files' words and icons, the 52 px box with 20 px
            // corners, the open tab's underline right under the box (was 12 sp words and a grey box).
            TextView tab = new TextView(getContext());
            tab.setText(name);
            tab.setTag("settings.tab." + tabCategory);
            PageTabs.styleWord(tab, SettingsLayout.TAB_ICONS[t]);
            tab.setTextSize(PageTabs.TEXT_SP * scale());
            tab.setFocusable(true);
            tab.setFocusableInTouchMode(true);
            int pad = PageTabs.boxSide(getContext());
            tab.setPadding(pad, 0, pad, PageTabs.underlineHeight(getContext()));
            tab.setGravity(Gravity.CENTER_VERTICAL);
            int tabHeight = PageTabs.boxHeight(getContext()) + PageTabs.underlineHeight(getContext());
            LayoutParams size = new LayoutParams(-2, tabHeight);
            if (!railButtons.isEmpty())
                size.leftMargin = PageTabs.boxGap(getContext());
            rail.addView(tab, size);
            railButtons.add(tab);
            tab.setOnFocusChangeListener((v, yes) -> {
                // Moving along the tabs switches the page at once (RULES §4); a rebuild passing over is ignored.
                if (yes && !rebuilding && category != tabCategory)
                    switchTab(tabCategory);
                post(this::paintRail);
            });
            tab.setOnClickListener(v -> {
                if (category != tabCategory)
                    switchTab(tabCategory);
                enter();
            });
            tab.setOnKeyListener((v, key, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN)
                    return false;
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    enter();
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    int n = railButtons.indexOf(tab) + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                    if (n >= 0 && n < railButtons.size())
                        railButtons.get(n).requestFocus();
                    return true;
                }
                return false;
            });
        }
        select(section);
        selectedRail().requestFocus();
    }

    private TextView selectedRail() {
        for (TextView v : railButtons)
            if (("settings.tab." + category).equals(v.getTag()))
                return v;
        return railButtons.get(0);
    }

    /** Shows another tab's rows; the tab row stays as it is so focus never moves. */
    private void switchTab(int tabCategory) {
        remember();
        category = tabCategory;
        gridSelection = tabCategory;
        List<String> names = registry.sections(tabCategory);
        select(tabCategory == 7 ? names.get(0) : ALL);
    }

    /**
     * The tabs follow the 0.158 top bar (PS1 / DT2; page sheet): the white box where the remote is; once focus
     * goes down, the open tab keeps a soft grey box with a faded word; no underlines.
     */
    private void paintRail() {
        boolean inRail = rail != null && rail.hasFocus();
        boolean inContent = right != null && right.hasFocus();
        for (TextView v : railButtons) {
            boolean open = ("settings.tab." + category).equals(v.getTag());
            boolean focused = v.isFocused();
            v.setSelected(false);
            // R27: the same faces as Files (PageTabs): the white box where the remote is; the open tab's underline,
            // bright while the remote is in its rows, dull otherwise.
            PageTabs.Underline line = PageTabs.underline(open, focused, inContent && !inRail);
            v.setBackground(focused || line != PageTabs.Underline.NONE
                                ? new PageTabs.Face(getContext(), focused, line)
                                : null);
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            v.setTextColor(ink);
            SupernovaStyle.inkIcons(v, ink);
        }
    }

    private void select(String name) {
        remember();
        if (backup.isVisible())
            backup.hide();
        if (about != null) {
            about.hide();
            about = null;
        }
        section = name;
        subtitlesPage = null;
        addNamePage = null;
        sections.put(category, name);
        bindings.clear();
        // Clearing the page while one of its rows holds focus lets Android give focus to the first tab, which would
        // switch tabs and drop this page (Add a name came back as the tab's rows); that pass-over is ignored.
        boolean wasRebuilding = rebuilding;
        rebuilding = true;
        right.removeAllViews();
        rebuilding = wasRebuilding;
        fragment.requireActivity()
            .getIntent()
            .putExtra("supernova_settings_category", category)
            .putExtra("supernova_settings_section", section);
        paintRail();
        aboutPage = null;
        if (category == 7) {
            aboutPage = new SettingsAboutPage(getContext());
            right.addView(aboutPage, new LayoutParams(-1, -1));
            return;
        }
        if (category == 7) {
            LinearLayout shadowRail = new LinearLayout(getContext()), host = new LinearLayout(getContext());
            right.addView(host, new LayoutParams(-1, -1));
            about = new FoundationAboutWorkspace(getContext(), host, new View(getContext()), new View(getContext()),
                                                 shadowRail);
            about.useSelections(aboutSelections);
            about.useSingleContent(() -> selectedRail().requestFocus());
            TextView parent = text("App information", 18);
            shadowRail.addView(parent);
            about.show(parent);
            int position = registry.sections(7).indexOf(section);
            if (position > 0)
                about.openSection(position - 1);
            return;
        }
        if (section.equals("Backup & restore")) {
            backup.attachTwoColumn(right);
            backup.show(selectedRail());
            return;
        }
        rightScroll = new ScrollView(getContext());
        HeadingReveal.watch(rightScroll);
        rightScroll.setFillViewport(false);
        rightScroll.setVerticalScrollBarEnabled(false);
        body = new LinearLayout(getContext());
        body.setOrientation(VERTICAL);
        rightScroll.addView(body);
        right.addView(rightScroll, new LayoutParams(-1, 0, 1));
        if (section.equals(ADD_NAME_PAGE)) {
            addNamePage = new AddNamePage(getContext(), this::backToSkipFolders);
            body.addView(addNamePage, new LayoutParams(-1, -2));
            return;
        }
        if (section.equals(TRAKT_PAGE)) {
            body.addView(new SettingsTraktPage(getContext()), new LayoutParams(-1, -2));
            return;
        }
        if (section.equals("OpenSubtitles")) {
            subtitleEnabled = prefs.getBoolean("supernova_integration_opensubtitles", true);
            if (!prefs.getBoolean("supernova_integration_opensubtitles", true)) {
                body.addView(
                    text("OpenSubtitles is disabled. Enable it in Service integrations to use the account form.", 16));
                return;
            }
            // `05b`: the sign-in page, its own status line placed by the page under Sign in.
            TextView information = text("", 13);
            information.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            LinearLayout form = new LinearLayout(getContext());
            form.setOrientation(VERTICAL);
            form.setPadding(dp(8), dp(4), dp(8), dp(8));
            body.addView(form, new LayoutParams(-1, -2));
            subtitlesPage = new InlineOpenSubtitles(getContext(), form, information);
            subtitlesPage.onSignedIn(this::showSubtitlesAccount);
            return;
        }
        renderRows();
    }


    private String subsectionIcon(String name) {
        switch (name) {
            case "Playback": return "play";
            // R29 (owner, 10 Dec; settings-v3/tv/01): sliders for General (the cog is the System tab's) and the
            // resume arrow for Resume (the play triangle is the Playback tab's and its first row's).
            case "General": return "sliders";
            case "Resume": return "resume-arrow";
            case "Picture": return "tv";
            case "Streaming": return "cloud";
            case "Language": return "language";
            case "Sound": return "speaker";
            case "When To Show": return "eye";
            case "Languages": return "language";
            case "Downloading": return "download";
            case "Default Appearance": return "edit";
            case "Your Library": return "library";
            case "Finding Videos": return "scan";
            case "Details": return "details";
            case "Home Hero": return "home";
            case "Shield Home Screen": return "tv";
            case "Viewing History": return "history";
            case "Where To Watch": return "streaming";
            case "Ratings": return "star";
            case "Resume & Progress": return "resume";
            case "Skipping": return "chevrons";
            case "Video & Display": return "tv";
            case "Audio output & tracks": return "audio";
            case "Subtitles": return "sub";
            case "Subtitle style": return "edit";
            case "Library": return "library";
            case "Library & metadata": return "details";
            case "Home": return "home";
            case "Watch history": return "history";
            case "Streaming services": return "streaming";
            case "Interface & theme": return "appearance";
            case "Service integrations": return "integrations";
            case "Trakt": return "trakt";
            case "OpenSubtitles": return "sub";
            case "Backup & restore": return "save";
            case "Backup": return "save";
            case "Screensaver": return "picture";
            case "Diagnostics": return "health";
            case "Advanced": return "advanced";
            default: return "info";
        }
    }

    private boolean integrationDisabled() {
        return integrationDisabled(section);
    }

    private boolean integrationDisabled(String section) {
        return section.equals("Trakt") && !prefs.getBoolean("supernova_integration_trakt", true) ||
            (section.equals("IntroDB") || section.equals("Skipping")) &&
                !prefs.getBoolean(SegmentSkippingPolicy.MASTER, true);
    }

    private void refreshStoredValues() {
        // External restores can update SharedPreferences while the native model stays alive.
        // Setters reconcile model/dependency state, but never replay change/action listeners.
        PreferenceScreen screen = fragment.getPreferenceScreen();
        for (SettingsRegistry.Entry entry : registry.entries) {
            Preference p = entry.resolve(screen);
            if (p == null || !p.isPersistent() || p.getKey() == null || p.getPreferenceDataStore() != null)
                continue;
            SharedPreferences store = p.getSharedPreferences();
            if (store == null || !store.contains(p.getKey()))
                continue;
            Object value = store.getAll().get(p.getKey());
            if (p instanceof TwoStatePreference && value instanceof Boolean)
                ((TwoStatePreference)p).setChecked((Boolean)value);
            else if (p instanceof ListPreference && value instanceof String)
                ((ListPreference)p).setValue((String)value);
            else if (p instanceof MultiSelectListPreference && value instanceof Set &&
                     !((MultiSelectListPreference)p).getValues().equals(value))
                ((MultiSelectListPreference)p).setValues(new HashSet<>((Set<String>)value));
            else if (p instanceof EditTextPreference && value instanceof String &&
                     !Objects.equals(((EditTextPreference)p).getText(), value))
                ((EditTextPreference)p).setText((String)value);
        }
        TwoStatePreference inverse = screen.findPreference("subtitles_hide_default"),
                           positive = screen.findPreference("preview_subtitles_by_default");
        if (inverse != null && positive != null) {
            positive.setChecked(!inverse.isChecked());
            for (String key : new String[] {"favSubLang", "subtitles_show_full_for_local_audio"}) {
                Preference dependent = screen.findPreference(key);
                if (dependent != null) {
                    dependent.setEnabled(!inverse.isChecked());
                    dependent.setSelectable(!inverse.isChecked());
                }
            }
        }
    }

    private void renderRows() {
        if (body == null || special())
            return;
        refreshStoredValues();
        // 0.158 page sheet: a tab shows every one of its sections, each under its heading.
        List<String> shownSections = ALL.equals(section) ? registry.sections(category)
                                                          : java.util.Collections.singletonList(section);
        List<Object> items = new ArrayList<>();
        List<SettingsRegistry.Entry> candidates = new ArrayList<>();
        for (String s : shownSections) {
            boolean link = s.equals("Backup & restore") || s.equals("OpenSubtitles");
            List<SettingsRegistry.Entry> found = new ArrayList<>();
            // The page sheet has no master switches for services: only "Look up skip times online" stays, and with
            // it off the skipping choices hide while the switch itself stays, so it can be turned back on.
            boolean skippingOff = s.equals("Skipping") && !prefs.getBoolean(SegmentSkippingPolicy.MASTER, true);
            if (!link)
                for (SettingsRegistry.Entry e : registry.in(category, s)) {
                    Preference p = e.resolve(fragment.getPreferenceScreen());
                    if (skippingOff && !e.key.equals(SegmentSkippingPolicy.MASTER))
                        continue;
                    if (SettingsRegistry.visible(p, e.integration()))
                        found.add(e);
                }
            boolean block = s.equals("Default Appearance");
            if (found.isEmpty() && !link && !block)
                continue;
            if (ALL.equals(section))
                items.add(new Heading(s));
            if (block)
                items.add(new StyleBlock());
            if (link)
                items.add(new Link(s));
            items.addAll(found);
            for (SettingsRegistry.Entry e : found)
                if (!JUSTWATCH.equals(e.key))
                    candidates.add(e);
        }
        List<String> ids = new ArrayList<>();
        for (SettingsRegistry.Entry e : candidates)
            ids.add(e.id);
        boolean same = ids.equals(new ArrayList<>(bindings.keySet()));
        if (same)
            for (SettingsRegistry.Entry e : candidates)
                if (bindings.get(e.id).preference != e.resolve(fragment.getPreferenceScreen())) {
                    same = false;
                    break;
                }
        if (!same || bindings.isEmpty()) {
            View focused = body.findFocus();
            int focusedIndex = new ArrayList<>(bindings.values()).indexOf(focused);
            String anchor = focused == null ? anchors.get(category + ":" + section) : String.valueOf(focused.getTag());
            Map<String, Row> previous = new LinkedHashMap<>(bindings);
            bindings.clear();
            rebuilding = true;
            body.removeAllViews();
            boolean first = true;
            for (Object item : items) {
                if (item instanceof Heading) {
                    body.addView(heading(((Heading) item).name, first));
                    first = false;
                } else if (item instanceof StyleBlock) {
                    // The player's own Subtitle Appearance rows, one for one (page sheet: Default Appearance).
                    body.addView(new SubtitleStyleBlock(getContext()), new LayoutParams(-1, -2));
                } else if (item instanceof Link) {
                    body.addView(linkRow(((Link) item).name), new LayoutParams(-1, -2));
                } else if (JUSTWATCH.equals(((SettingsRegistry.Entry) item).key)) {
                    body.addView(creditLine(), new LayoutParams(-1, -2));
                } else {
                    SettingsRegistry.Entry e = (SettingsRegistry.Entry) item;
                    Preference p = e.resolve(fragment.getPreferenceScreen());
                    Row row = previous.get(e.id);
                    if (row == null || row.preference != p)
                        row = new Row(e, p);
                    bindings.put(e.id, row);
                    body.addView(row, new LayoutParams(-1, -2));
                }
            }
            if (items.isEmpty())
                body.addView(text(
                    integrationDisabled(section)
                        ? "This service is disabled. Enable it in Service integrations to use its options."
                        : "No additional options apply to this device or account. Existing saved values are retained.",
                    16));
            if (anchor != null) {
                View restore = body.findViewWithTag(anchor);
                if (focused != null) {
                    if (restore != null)
                        restore.requestFocus();
                    else if (!bindings.isEmpty()) {
                        List<Row> remaining = new ArrayList<>(bindings.values());
                        remaining.get(Math.max(0, Math.min(focusedIndex, remaining.size() - 1))).requestFocus();
                    } else
                        selectedRail().requestFocus();
                }
            }
            rebuilding = false;
        }
        for (Row row : bindings.values())
            row.refresh();
        for (int i = 0; i < body.getChildCount(); i++) {
            View child = body.getChildAt(i);
            if (child instanceof Row) {
                View next = i + 1 < body.getChildCount() ? body.getChildAt(i + 1) : null;
                ((Row)child).separated(next instanceof Row);
            }
        }
    }

    /** R292: the backups folder can be on a drive that has to wake up, so it is counted on a worker. */
    private void countBackups() {
        if (counting)
            return;
        counting = true;
        android.content.Context app = getContext().getApplicationContext();
        COUNTING.execute(() -> {
            int found = BackupFolder.backups(BackupFolder.folder(app)).size();
            MAIN.post(() -> {
                counting = false;
                if (disposed || found == backups)
                    return;
                backups = found;
                for (Row row : bindings.values())
                    if (BackupFolder.RESTORE.equals(row.entry.key))
                        row.refresh();
            });
        });
    }

    /**
     * B1 (0.158.8): every row of the open tab in the order it is drawn, preference rows, the Backup and OpenSubtitles
     * rows and the subtitle style block alike. Before 0.158.8 Up / Down walked the preference rows only, so the
     * Backup row on System could never be reached.
     */
    List<View> verticalOrder() {
        List<View> order = new ArrayList<>();
        if (body == null)
            return order;
        for (int i = 0; i < body.getChildCount(); i++) {
            View child = body.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE)
                continue;
            if (child.isFocusable() || child instanceof ViewGroup && child.hasFocusable())
                order.add(child);
        }
        return order;
    }

    private boolean moveVertically(View from, boolean up) {
        List<View> order = verticalOrder();
        int n = order.indexOf(from) + (up ? -1 : 1);
        if (n >= 0 && n < order.size()) {
            order.get(n).requestFocus(up ? View.FOCUS_UP : View.FOCUS_DOWN);
            // A block of rows (the subtitle style block) is shown whole when it fits, not only its first row.
            reveal(order.get(n));
        }
        else if (n < 0)
            selectedRail().requestFocus();
        return true;
    }

    /** D5 (0.158.8): the focused row is always wholly on screen, with a little room above and below it. */
    void reveal(View row) {
        ScrollView scroll = rightScroll;
        if (scroll == null || row == null)
            return;
        scroll.post(() -> {
            if (!row.isAttachedToWindow() || row.getParent() == null || scroll.getHeight() == 0)
                return;
            android.graphics.Rect bounds = new android.graphics.Rect();
            row.getDrawingRect(bounds);
            try {
                scroll.offsetDescendantRectToMyCoords(row, bounds);
            } catch (IllegalArgumentException notInside) {
                return;
            }
            int margin = dp(24);
            int top = scroll.getScrollY();
            int bottom = top + scroll.getHeight();
            if (bounds.height() > scroll.getHeight())
                scroll.scrollTo(0, Math.max(0, bounds.top - margin));
            else if (bounds.height() + 2 * margin > scroll.getHeight())
                // A row that fits only without the room round it (the 66 px boxes made the page shorter): whole,
                // with what room there is shared above and below.
                scroll.scrollTo(0, Math.max(0, bounds.top - (scroll.getHeight() - bounds.height()) / 2));
            else if (bounds.top - margin < top)
                scroll.scrollTo(0, Math.max(0, bounds.top - margin));
            else if (bounds.bottom + margin > bottom)
                scroll.scrollTo(0, bounds.bottom + margin - scroll.getHeight());
        });
    }

    private static final class Heading {
        final String name;

        Heading(String name) {
            this.name = name;
        }
    }

    private static final class StyleBlock {
    }

    private static final class Link {
        final String name;

        Link(String name) {
            this.name = name;
        }
    }

    /** R28: a section heading's size, 32 px at 1080p. */
    static final int HEADING_SP = 16;

    /**
     * A section heading with its icon (RULES §5): clearly closer to its own rows (26 px) than to the section above
     * (64 px); never a line.
     */
    private View heading(String name, boolean first) {
        // R28 (owner, 10 Dec; RULES §5): white, 32 px at 1080p, medium weight (was grey #B7BFCC and 24 px).
        // R130 (owner, 12 Dec): headings in sentence case ("When to show", "Default appearance").
        TextView heading = text(SettingsLayout.sentenceCase(SettingsLayout.label(name)), HEADING_SP);
        heading.setTag("settings.heading." + name);
        heading.setTextColor(Color.WHITE);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        PreviewIcon.apply(heading, subsectionIcon(name), Math.round(18 * scale()));
        SupernovaStyle.inkIcons(heading, Color.WHITE);
        heading.setCompoundDrawablePadding(dp(7));
        heading.setFocusable(false);
        heading.setPadding(dp(8), first ? dp(4) : dp(32), dp(8), dp(13));
        return heading;
    }

    static final String JUSTWATCH = "(JustWatch)";

    /**
     * R135 (owner, 12 Dec): "Streaming availability from JustWatch" as plain text with JustWatch's mark, not
     * focusable: there is nothing to open on the TV.
     */
    private View creditLine() {
        TextView credit = text("Streaming availability from JustWatch", 12);
        credit.setTag("settings.credit.justwatch");
        credit.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        credit.setFocusable(false);
        credit.setGravity(Gravity.CENTER_VERTICAL);
        credit.setPadding(dp(12), dp(10), dp(12), dp(4));
        android.graphics.drawable.Drawable mark = SettingsAboutPage.serviceMark(getContext(), "JustWatch");
        int side = dp(14);
        mark.setBounds(0, 0, side, side);
        credit.setCompoundDrawablesRelative(mark, null, null, null);
        credit.setCompoundDrawablePadding(dp(8));
        return credit;
    }

    /** A row that opens a view of its own (Backup, OpenSubtitles): its name, a plain second line and ›. */
    private View linkRow(String name) {
        boolean backupRow = name.equals("Backup & restore");
        TextView row = text((backupRow ? "Back up and restore" : "OpenSubtitles") + "   ›", 14);
        row.setTag("settings.link." + name);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinHeight(dp(44));
        row.setPadding(dp(12), 0, dp(12), 0);
        SupernovaStyle.applyButton(row, SupernovaStyle.Surface.STANDARD);
        row.setBackground(SupernovaStyle.focusFill(getContext(), SupernovaStyle.SMALL_BOX_RADIUS_DP));
        PreviewIcon.apply(row, subsectionIcon(name), Math.round(16 * scale()));
        SupernovaStyle.tintIcons(row);
        row.setOnClickListener(v -> {
            remember();
            select(name);
            enter();
        });
        // B1 (0.158.8): Up / Down reach this row like any other (Backup was skipped from General to Diagnostics).
        row.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)
                return moveVertically(row, key == KeyEvent.KEYCODE_DPAD_UP);
            return false;
        });
        row.setOnFocusChangeListener((v, yes) -> {
            if (yes)
                reveal(row);
        });
        return row;
    }

    /**
     * The page sheet's names for a list's choices (SETTINGS.md), in the sheet's order. Only the names and order
     * change; every value stays, so saved choices and backups are untouched. Skipped if the values differ.
     */
    static void useSheetNames(ListPreference list, String key) {
        String[][] sheet = SettingsLayout.choices(key);
        CharSequence[] values = list.getEntryValues();
        if (sheet == null || values == null || values.length != sheet[0].length)
            return;
        java.util.Set<String> have = new java.util.HashSet<>();
        for (CharSequence value : values)
            have.add(value.toString());
        if (!have.containsAll(Arrays.asList(sheet[0])))
            return;
        list.setEntryValues(sheet[0]);
        list.setEntries(sheet[1]);
    }

    /**
     * Up to five choices change on the row with Left / Right (RULES §8): two as chips, three to five as one value
     * with ‹ › (P79, 0.158.21; before, up to five short choices were drawn as chips). More go to the choice list.
     */
    static boolean inline(ListPreference list) {
        CharSequence[] entries = list.getEntries();
        if (entries == null || entries.length < 2 || entries.length > 5)
            return false;
        for (CharSequence entry : entries) {
            // "Skip when binge-watching" (24 letters) is the longest choice in the sheet.
            if (entry == null || entry.length() > 28)
                return false;
        }
        return true;
    }

    /** RULES §8: three or more choices are a stepper, two are chips. */
    static boolean stepper(ListPreference list) {
        return inline(list) && list.getEntries().length > 2;
    }

    private final class Row extends LinearLayout {
        final SettingsRegistry.Entry entry;
        final Preference preference;
        final TextView title, description, value;
        /** `15`: what a running backup or restore is doing, and its bar, before Stop / Restart now. */
        final TextView state;
        final android.widget.ProgressBar bar;
        final LinearLayout segments;
        final SwitchCompat toggle;
        final android.widget.ImageView icon;
        final android.graphics.drawable.Drawable separator;

        /** RULES §5: lines go only between rows, never under the last row of a section (P79). */
        void separated(boolean yes) {
            setForeground(yes ? separator : null);
        }

        // Intentional bridge to the pinned AndroidX 1.2.1 model: preserve its native click/dependency/action semantics.
        @SuppressLint("RestrictedApi")
        Row(SettingsRegistry.Entry entry, Preference preference) {
            super(SettingsWorkspace.this.getContext());
            this.entry = entry;
            this.preference = preference;
            // Everything in a row sits on the row's centre line (RULES; 0.157 Shield review #2): the title with its
            // explanation under it on the left, the value, choices or switch centred on the right.
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(11), dp(8), dp(11), dp(8));
            setMinimumHeight(Math.max(dp(52), Math.round(48 * getResources().getDisplayMetrics().density)));
            setFocusable(true);
            setFocusableInTouchMode(true);
            setTag("settings.preference." + entry.actualKey(getContext()));
            Diagnostics.semantic(this, "settings:preference:" + entry.actualKey(getContext()));
            // The mock-ups (`settings-v3/tv/01`–`20`): the focused row is filled white with black words (P79).
            setBackground(SupernovaStyle.focusFill(getContext(), SupernovaStyle.SMALL_BOX_RADIUS_DP));
            SharedThreePanel.rowSeparator(this);
            separator = getForeground();
            icon = new android.widget.ImageView(getContext());
            icon.setTag("settings.row.icon");
            PreviewIcon rowIcon = new PreviewIcon(SettingsLayout.icon(entry.key));
            icon.setImageDrawable(rowIcon);
            LayoutParams iconSize = new LayoutParams(dp(16), dp(16));
            iconSize.rightMargin = dp(12);
            addView(icon, iconSize);
            LinearLayout words = new LinearLayout(getContext());
            words.setOrientation(VERTICAL);
            words.setGravity(Gravity.CENTER_VERTICAL);
            title = text("", 13);
            // R31 (owner, 10 Dec): row names in regular weight; the values beside them stay a little bolder.
            title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            title.setTag("settings.row.name");
            words.addView(title, new LayoutParams(-1, -2));
            addView(words, new LayoutParams(0, -2, 1));
            LinearLayout line = new LinearLayout(getContext());
            line.setGravity(Gravity.CENTER_VERTICAL);
            state = text("", 10);
            state.setTag("settings.state");
            state.setSingleLine(true);
            state.setVisibility(GONE);
            line.addView(state, new LayoutParams(-2, -2));
            bar = new android.widget.ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
            bar.setTag("settings.progress");
            bar.setMax(100);
            bar.setIndeterminate(false);
            bar.setVisibility(GONE);
            LayoutParams barSize = new LayoutParams(dp(100), dp(4));
            barSize.leftMargin = dp(10);
            line.addView(bar, barSize);
            value = text("", 12);
            value.setTag("settings.value");
            value.setTextColor(0xFFDFE5F1);
            value.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            value.setPadding(dp(12), 0, 0, 0);
            value.setMaxWidth(dp(220));
            value.setSingleLine(true);
            value.setEllipsize(TextUtils.TruncateAt.END);
            line.addView(value, new LayoutParams(-2, -2));
            segments = new LinearLayout(getContext());
            segments.setTag("settings.segments");
            segments.setGravity(Gravity.CENTER_VERTICAL);
            segments.setPadding(dp(2), dp(2), dp(2), dp(2));
            LayoutParams segmentsSize = new LayoutParams(-2, -2);
            segmentsSize.leftMargin = dp(12);
            line.addView(segments, segmentsSize);
            toggle = new SwitchCompat(getContext());
            toggle.setTag("settings.switch");
            toggle.setShowText(false);
            toggle.setTextOn("");
            toggle.setTextOff("");
            toggle.setFocusable(false);
            toggle.setClickable(false);
            toggle.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            LayoutParams toggleSize = new LayoutParams(-2, dp(30));
            toggleSize.leftMargin = dp(12);
            line.addView(toggle, toggleSize);
            PreviewSettings.styleSwitch(toggle);
            addView(line, new LayoutParams(-2, -2));
            description = text("", 10);
            description.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            description.setPadding(0, dp(3), dp(4), 0);
            words.addView(description, new LayoutParams(-1, -2));
            setOnClickListener(v -> {
                if (InlineOpenSubtitles.KEY.equals(preference.getKey())) {
                    // SETTINGS.md round 2: signed out, OK opens the sign-in page straight away (`05b`); signed in,
                    // the account panel beside the row (`05c`).
                    if (InlineOpenSubtitles.signedIn(getContext()))
                        openSubtitlesAccount(this);
                    else {
                        select("OpenSubtitles");
                        enter();
                    }
                    return;
                }
                if ("trakt_signin".equals(preference.getKey())) {
                    // R133 (owner, 12 Dec): signed out, Trakt opens its sign-in pop-up over the blurred page; signed
                    // in, its page (`11b`).
                    if (!SettingsTraktPage.signedIn(prefs)) {
                        TraktSignIn.show(getContext(), () -> {
                            refresh();
                            schedule();
                        });
                        return;
                    }
                    select(TRAKT_PAGE);
                    enter();
                    return;
                }
                if (!preference.isEnabled() || !preference.isSelectable())
                    return;
                if (preference instanceof ListPreference && inline((ListPreference)preference)) {
                    // Inline choices change with Left/Right; OK only runs a row's own click (P82: What to back up
                    // opens its groups on OK when Choose is picked, never when focus or the value arrives).
                    Preference.OnPreferenceClickListener own = preference.getOnPreferenceClickListener();
                    if (own != null)
                        own.onPreferenceClick(preference);
                    return;
                }
                if (!PreviewPreferenceDialogs.show(fragment, preference))
                    preference.performClick();
                refresh();
                schedule();
            });
            setOnFocusChangeListener((v, yes) -> {
                if (yes) {
                    anchors.put(category + ":" + section, String.valueOf(getTag()));
                    rowAnchor = this;
                    reveal(this);
                }
                refresh();
            });
            setOnKeyListener((v, key, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN)
                    return false;
                if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    step(key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                    return true;
                }
                if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)
                    return moveVertically(this, key == KeyEvent.KEYCODE_DPAD_UP);
                return false;
            });
        }

        /** Left/Right on an inline choice: picks the neighbouring value straight away (and saves it). */
        void step(int direction) {
            if (!(preference instanceof ListPreference) || !preference.isEnabled())
                return;
            ListPreference list = (ListPreference)preference;
            if (!inline(list))
                return;
            int current = Math.max(0, list.findIndexOfValue(list.getValue()));
            int next = current + direction;
            if (next < 0 || next >= list.getEntryValues().length)
                return;
            String chosen = list.getEntryValues()[next].toString();
            if (list.callChangeListener(chosen))
                list.setValue(chosen);
            refresh();
            schedule();
        }

        void refresh() {
            if (preference instanceof ListPreference)
                useSheetNames((ListPreference)preference, entry.key);
            String[] copy = SettingsLayout.copy(entry.key);
            title.setText(copy != null ? copy[0] : preference.getTitle());
            CharSequence summary = copy != null ? copy[1] : preference.getSummary();
            String help = summary == null ? "" : summary.toString();
            if (!preference.isEnabled())
                help += (help.isEmpty() ? "" : "\n") + SettingsLayout.unavailable(entry.key);
            boolean twoState = preference instanceof TwoStatePreference;
            boolean choices = preference instanceof ListPreference && inline((ListPreference)preference);
            toggle.setVisibility(twoState ? VISIBLE : GONE);
            segments.setVisibility(choices ? VISIBLE : GONE);
            value.setVisibility(twoState || choices ? GONE : VISIBLE);
            toggle.setEnabled(preference.isEnabled());
            String spoken;
            if (twoState) {
                toggle.setChecked(((TwoStatePreference)preference).isChecked());
                spoken = toggle.isChecked() ? "On" : "Off";
            } else if (choices) {
                ListPreference list = (ListPreference)preference;
                bindSegments(list);
                CharSequence selected = list.getEntry();
                spoken = selected == null ? "Not set" : selected.toString();
                // The chosen value is visible in the control; a summary repeating it would say it twice.
                if (selected != null && help.contentEquals(selected))
                    help = "";
            } else if (preference instanceof ListPreference) {
                CharSequence selected = ((ListPreference)preference).getEntry();
                value.setText(selected == null ? SettingsLayout.notChosen(entry.key) : selected);
                spoken = value.getText().toString();
                if (selected != null && help.contentEquals(selected))
                    help = "";
            } else if (preference instanceof MultiSelectListPreference) {
                value.setText(((MultiSelectListPreference)preference).getValues().size() + " selected");
                spoken = value.getText().toString();
            } else if (com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS.equals(entry.key)) {
                // `scanning-rules/tv/01`: the ticked names before ›, e.g. "Sample, Making of ›".
                String names = SkipFoldersPanel.summary(prefs);
                value.setText(names + "   ›");
                spoken = names;
            } else if (HomeScreen.ROWS.equals(entry.key)) {
                // `home-screen-rows-v1/tv/01`: how many of Home's rows are there, before ›.
                spoken = HomeScreenRowsPanel.count(getContext());
                value.setText(spoken + "   ›");
            } else if (InlineOpenSubtitles.KEY.equals(entry.key)) {
                // `05c`: the account name, or "Not signed in", before ›.
                String account = InlineOpenSubtitles.account(getContext());
                spoken = account.isEmpty() ? "Not signed in" : account;
                value.setText(spoken + "   ›");
            } else if (BackupFolder.RESTORE.equals(entry.key)) {
                // SETTINGS.md: Restore › "3 backups", counted in the backups folder.
                spoken = backups < 0 ? "" : BackupFolder.count(backups);
                value.setText(backups < 0 ? "›" : spoken + "   ›");
                countBackups();
            } else {
                String verb = SettingsLayout.verb(entry.key);
                value.setText(verb != null ? verb : "›");
                spoken = verb != null ? verb : "";
            }
            String rowStatus = BackupFolder.NOW.equals(entry.key) ? prefs.getString(BackupFolder.STATUS, "")
                               : BackupFolder.RESTORE.equals(entry.key)
                                   ? prefs.getString(BackupFolder.RESTORE_STATUS, "") : "";
            if (BackupFolder.KEY.equals(entry.key))
                rowStatus = BackupFolder.label(BackupFolder.folder(getContext()));
            // `15`: a running backup or restore shows what it is doing, its bar and Stop in the row; a finished
            // restore shows "Done · restart to finish" and Restart now, its line saying when it was restored.
            int running = BackupFolder.NOW.equals(entry.key) ? prefs.getInt(BackupFolder.PROGRESS, -1)
                          : BackupFolder.RESTORE.equals(entry.key) ? prefs.getInt(BackupFolder.RESTORE_PROGRESS, -1)
                                                                   : -1;
            long restored = BackupFolder.RESTORE.equals(entry.key) ? prefs.getLong(BackupFolder.RESTORED_AT, 0) : 0;
            state.setVisibility(running >= 0 || restored > 0 ? VISIBLE : GONE);
            bar.setVisibility(running >= 0 ? VISIBLE : GONE);
            if (running >= 0) {
                state.setText(rowStatus.isEmpty() ? "Working…" : rowStatus);
                bar.setProgress(running);
                value.setText("Stop");
                spoken = rowStatus + " · Stop";
                rowStatus = "";
            } else if (restored > 0) {
                state.setText("Done · restart to finish");
                value.setText("Restart now");
                spoken = "Done · restart to finish · Restart now";
                rowStatus = InThisBackupPanel.heading(restored, System.currentTimeMillis()) + " restored";
            }
            if (!rowStatus.isEmpty())
                help = rowStatus;
            if ("export_diagnostic_report".equals(entry.key)) {
                String status = prefs.getString(
                    com.archos.mediacenter.video.diagnostics.DiagnosticReportSaver.STATUS, "");
                if (!status.isEmpty())
                    help = status;
            }
            description.setText(help);
            description.setVisibility(help.isEmpty() ? GONE : VISIBLE);
            boolean focused = hasFocus();
            title.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : 0xFFFFFFFF);
            description.setTextColor(focused ? 0xFF3A3F48 : SupernovaStyle.TEXT_SECONDARY);
            value.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : 0xFFDFE5F1);
            state.setTextColor(focused ? 0xFF3A3F48 : SupernovaStyle.TEXT_SECONDARY);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(
                focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT));
            bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(
                focused ? 0xFFC9CDD4 : 0x40FFFFFF));
            icon.setColorFilter(focused ? SupernovaStyle.FOCUS_TEXT : 0xFFE1E9EF,
                                android.graphics.PorterDuff.Mode.SRC_IN);
            setAlpha(1f);
            toggle.setAlpha(preference.isEnabled() ? 1f : .4f);
            PreviewSettings.focusSwitch(toggle, focused);
            setContentDescription(title.getText() + ". " + help + ". " + spoken);
        }

        private void bindSegments(ListPreference list) {
            CharSequence[] entries = list.getEntries();
            int chosen = list.findIndexOfValue(list.getValue());
            boolean focused = hasFocus();
            if (stepper(list)) {
                bindStepper(entries, chosen, focused);
                return;
            }
            segments.setBackground(null);
            boolean wasStepper = segments.findViewWithTag("settings.stepper.value") != null;
            if (segments.getChildCount() != entries.length || wasStepper) {
                segments.removeAllViews();
                for (CharSequence label : entries) {
                    TextView option = text(label.toString(), 10);
                    option.setTypeface(SupernovaStyle.LABEL);
                    option.setSingleLine(true);
                    option.setPadding(dp(8), dp(5), dp(8), dp(5));
                    segments.addView(option, new LayoutParams(-2, -2));
                }
            }
            for (int i = 0; i < entries.length; i++) {
                TextView option = (TextView)segments.getChildAt(i);
                boolean on = i == chosen;
                option.setTag(on ? "settings.segment.on" : "settings.segment");
                // RULES §8: the chosen chip light grey at rest; black with white words on the focused (white) row.
                int restInk = focused ? 0xFF4A505C : 0xFFAAB3C4;
                option.setTextColor(on ? SupernovaStyle.TEXT : restInk);
                int chip = focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TAB_OPEN;
                option.setBackground(on ? SupernovaStyle.rounded(getContext(), chip, 7) : null);
            }
        }

        /**
         * RULES §8: the current value with ‹ › beside it, always shown; soft (about 45 %) at rest, full strength on
         * the focused row, where the row is white and the words black.
         */
        private void bindStepper(CharSequence[] entries, int chosen, boolean focused) {
            segments.setBackground(null);
            TextView shown = segments.findViewWithTag("settings.stepper.value");
            if (shown == null) {
                segments.removeAllViews();
                segments.addView(arrow("‹", "settings.stepper.left"), new LayoutParams(-2, -2));
                shown = text("", 12);
                shown.setTag("settings.stepper.value");
                shown.setTypeface(SupernovaStyle.LABEL);
                shown.setSingleLine(true);
                shown.setPadding(dp(8), 0, dp(8), 0);
                segments.addView(shown, new LayoutParams(-2, -2));
                segments.addView(arrow("›", "settings.stepper.right"), new LayoutParams(-2, -2));
            }
            shown.setText(chosen < 0 ? SettingsLayout.notChosen(entry.key) : entries[chosen].toString());
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT;
            shown.setTextColor(ink);
            // R142: "Choose" opens a menu, so it reads "Choose ›", not "‹ Choose ›" (Left still steps back).
            boolean opensMenu = chosen >= 0 && "Choose".contentEquals(entries[chosen]);
            for (String tag : new String[] {"settings.stepper.left", "settings.stepper.right"}) {
                TextView side = segments.findViewWithTag(tag);
                side.setTextColor(ink);
                side.setAlpha(focused ? 1f : .45f);
                boolean hidden = opensMenu && tag.endsWith("left");
                side.setVisibility(hidden ? INVISIBLE : VISIBLE);
            }
        }

        private TextView arrow(String mark, String tag) {
            TextView side = text(mark, 14);
            side.setTag(tag);
            side.setPadding(dp(4), 0, dp(4), 0);
            return side;
        }
    }

    void enter() {
        if (backup.isVisible()) {
            backup.enter();
            return;
        }
        if (about != null) {
            about.enterContent();
            return;
        }
        if (aboutPage != null && aboutPage.enter())
            return;
        if (subtitlesPage != null && subtitlesPage.enter())
            return;
        if (addNamePage != null && addNamePage.enter())
            return;
        String anchor = anchors.get(category + ":" + section);
        View restore = anchor == null ? null : right.findViewWithTag(anchor);
        if (restore != null && restore.isShown() && restore.requestFocus())
            return;
        for (View v : right.getFocusables(FOCUS_FORWARD))
            if (v.isShown() && v.requestFocus())
                return;
    }

    boolean back() {
        if (category < 0)
            return false;
        if (backup.isVisible() && backup.hasOperation())
            return backup.back();
        if (about != null && about.handleBack())
            return true;
        // P120: Back in About's right column goes to its left row (from a licence's text, to the list first).
        if (aboutPage != null && aboutPage.handleBack())
            return true;
        // `scanning-rules/tv/03`: Back leaves Add a name without adding, back to Skip folders named.
        if (ADD_NAME_PAGE.equals(section)) {
            backToSkipFolders();
            return true;
        }
        // A backup or OpenSubtitles view opened from its row goes back to the tab's rows (page sheet).
        if (!ALL.equals(section) && category != 7) {
            select(ALL);
            enter();
            return true;
        }
        // From the rows to the open tab; from the tabs to the top bar.
        if (right != null && right.hasFocus()) {
            selectedRail().requestFocus();
            return true;
        }
        return false;
    }

    /** The whole tab: every section of it, one under the other with its heading (0.158 page sheet). */
    static final String ALL = "*";

    void save(Bundle out) {
        remember();
        Bundle state = new Bundle();
        state.putInt("category", category);
        state.putString("section", section);
        state.putInt("grid", gridSelection);
        state.putBoolean("on_a_row", category >= 0 && right.hasFocus());
        state.putString("row", anchors.get(category + ":" + section));
        for (Map.Entry<Integer, String> e : sections.entrySet())
            state.putString("section_" + e.getKey(), e.getValue());
        out.putBundle("supernova_settings_workspace", state);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (category >= 0 && event.getAction() == KeyEvent.ACTION_DOWN &&
            event.getKeyCode() == KeyEvent.KEYCODE_DPAD_LEFT && right.hasFocus() && !(findFocus() instanceof Row)
            && !(subtitlesPage != null && subtitlesPage.handleLeft())
            && !(addNamePage != null && addNamePage.handleLeft())) {
            if (about != null && about.handleBack())
                return true;
            if (aboutPage != null && aboutPage.handleLeft())
                return true;
            selectedRail().requestFocus();
            return true;
        }
        if (backup.isVisible() && backup.navigation(event))
            return true;
        return super.dispatchKeyEvent(event);
    }

    void dispose() {
        if (disposed)
            return;
        disposed = true;
        prefs.unregisterOnSharedPreferenceChangeListener(preferenceObserver);
        if (observed != null)
            observed.unregisterAdapterDataObserver(observer);
    }

    @Override
    protected void onDetachedFromWindow() {
        dispose();
        super.onDetachedFromWindow();
    }
}
