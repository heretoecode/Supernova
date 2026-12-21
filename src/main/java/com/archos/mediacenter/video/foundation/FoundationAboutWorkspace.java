package com.archos.mediacenter.video.foundation;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Build;
import android.os.StatFs;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.preference.PreferenceFragmentCompat;
import com.archos.mediacenter.video.about.NovaBase;
import com.archos.mediacenter.video.BuildConfig;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.TreeSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** About alone uses the approved four-child rail and flexible centre/right panels. */
public final class FoundationAboutWorkspace extends LinearLayout {
    public static final String[] SECTIONS = {
        "Release Notes", "Open-source Licences", "Credits & Acknowledgements", "Technical Information"
    };
    private boolean singleContent, detailOpen;
    private Runnable sectionReturn;
    private final View normalMiddle, normalHelp;
    private final LinearLayout rail;
    private final List<TextView> navigation = new ArrayList<>();
    private Map<String, Integer> selections = new HashMap<>();
    private final Set<String> expanded = new HashSet<>();
    private final List<TextView> rows = new ArrayList<>();
    private final List<Runnable> rowSelections = new ArrayList<>();
    private final ScrollView catalogue, details;
    private final LinearLayout catalogueBody, detailsBody;
    private TextView parentButton, selectedNavigation;
    private String section = "About";
    private int selectedIndex, requestGeneration;
    private ExecutorService reader;
    private boolean licencesOpened, licenceEntryPending;
    private BundledNoticeReader noticeReader;
    private final Map<String, String> legalCache = new LinkedHashMap<String, String>() {
        protected boolean removeEldestEntry(Map.Entry<String, String> entry) {
            return size() > 4;
        }
    };

    public FoundationAboutWorkspace(
        PreferenceFragmentCompat fragment, LinearLayout split, View middle, View help, LinearLayout links) {
        this(fragment.requireContext(), split, middle, help, links);
    }

    public FoundationAboutWorkspace(Context context, LinearLayout split, View middle, View help, LinearLayout links) {
        super(context);
        normalMiddle = middle;
        normalHelp = help;
        rail = links;
        setOrientation(HORIZONTAL);
        setVisibility(GONE);
        setPadding(dp(12), 0, 0, 0);
        catalogueBody = column();
        detailsBody = column();
        catalogue = scroll(catalogueBody);
        details = scroll(detailsBody);
        SharedThreePanel.decorate(catalogue);
        SharedThreePanel.decorate(details);
        addView(catalogue, new LayoutParams(0, -1, .44f));
        LayoutParams right = new LayoutParams(0, -1, .56f);
        right.leftMargin = dp(20);
        addView(details, right);
        split.addView(this, new LayoutParams(0, -1, .72f));
    }

    /** Category navigation is supplied by the new Settings rail. Catalogue and reader share one column. */
    public void useSingleContent(Runnable sectionReturn) {
        catalogue.setVerticalScrollBarEnabled(false);
        details.setVerticalScrollBarEnabled(false);
        this.singleContent = true;
        this.sectionReturn = sectionReturn;
        setPadding(0, 0, 0, 0);
        setOrientation(VERTICAL);
        catalogue.setLayoutParams(new LayoutParams(-1, 0, 1));
        details.setLayoutParams(new LayoutParams(-1, 0, 1));
        catalogue.setBackgroundColor(Color.TRANSPARENT);
        details.setBackgroundColor(Color.TRANSPARENT);
    }

    private void singleContentVisibility() {
        if (singleContent) {
            boolean listing = !rows.isEmpty() && !detailOpen;
            catalogue.setVisibility(listing ? VISIBLE : GONE);
            details.setVisibility(listing ? GONE : VISIBLE);
        }
    }

    private void openDetails() {
        if (singleContent) {
            detailOpen = true;
            singleContentVisibility();
        }
        if (noticeReader != null)
            noticeReader.focusReader();
        else if (detailsBody.getChildCount() > 0)
            detailsBody.getChildAt(0).requestFocus();
    }

    private LinearLayout column() {
        LinearLayout v = new LinearLayout(getContext());
        v.setOrientation(VERTICAL);
        return v;
    }

    private ScrollView scroll(LinearLayout body) {
        ScrollView v = new ScrollView(getContext());
        v.setFillViewport(false);
        v.setClipToPadding(false);
        v.addView(body, new ScrollView.LayoutParams(-1, -2));
        return v;
    }

    private TextView text(String value, int size) {
        TextView v = SharedThreePanel.text(getContext(), value, size);
        v.setLineSpacing(dp(3), 1);
        return v;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    public void show(TextView aboutButton) {
        parentButton = aboutButton;
        if (navigation.isEmpty())
            for (int index = 0; index < SECTIONS.length; index++) {
                final String name = SECTIONS[index];
                final int position = index;
                TextView child = text(name, 16);
                child.setSingleLine(true);
                child.setEllipsize(TextUtils.TruncateAt.END);
                child.setPadding(dp(24), 0, dp(6), 0);
                child.setGravity(Gravity.CENTER_VERTICAL);
                child.setFocusable(true);
                child.setFocusableInTouchMode(true);
                child.setTag("semantic:settings:about:" + name);
                child.setBackground(PreviewDialog.focus(getContext()));
                SharedThreePanel.rowSeparator(child);
                rail.addView(child,
                    new LayoutParams(-1,
                        Math.max(dp(34),
                            Math.round(child.getPaint().getFontMetrics().bottom - child.getPaint().getFontMetrics().top)
                                + dp(8))));
                navigation.add(child);
                Runnable reveal = () -> {
                    if (!child.hasFocus() || child.getWidth() == 0 || child.getHeight() == 0)
                        return;
                    ViewParent ancestor = child.getParent();
                    while (ancestor != null && !(ancestor instanceof ScrollView))
                        ancestor = ancestor.getParent();
                    if (ancestor instanceof ScrollView) {
                        ScrollView viewport = (ScrollView) ancestor;
                        int[] item = new int[2], pane = new int[2];
                        child.getLocationOnScreen(item);
                        viewport.getLocationOnScreen(pane);
                        int above = pane[1] + viewport.getPaddingTop() + dp(12) - item[1],
                            below = item[1] + child.getHeight() + dp(12)
                            - (pane[1] + viewport.getHeight() - viewport.getPaddingBottom());
                        if (below > 0)
                            viewport.scrollBy(0, below);
                        else if (above > 0)
                            viewport.scrollBy(0, -above);
                    }
                };
                child.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                    if (child.hasFocus())
                        child.post(reveal);
                });
                child.setOnFocusChangeListener((v, focused) -> {
                    if (focused) {
                        select(name, child);
                        child.post(reveal);
                        child.postDelayed(reveal, 240);
                    }
                });
                child.setOnClickListener(v -> {
                    child.requestFocus();
                    select(name, child);
                    enterContentInternal();
                });
                child.setOnKeyListener((v, key, event) -> {
                    if (event.getAction() != KeyEvent.ACTION_DOWN)
                        return false;
                    if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        enterContentInternal(false);
                        return true;
                    }
                    if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                        parentButton.requestFocus();
                        return true;
                    }
                    if (key == KeyEvent.KEYCODE_DPAD_UP) {
                        (position == 0 ? parentButton : navigation.get(position - 1)).requestFocus();
                        return true;
                    }
                    if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                        if (position + 1 < navigation.size())
                            navigation.get(position + 1).requestFocus();
                        return true;
                    }
                    return false;
                });
            }
        for (TextView child : navigation)
            child.setVisibility(VISIBLE);
        normalMiddle.setVisibility(GONE);
        normalHelp.setVisibility(GONE);
        setVisibility(VISIBLE);
        select("About", parentButton);
    }

    public void hide() {
        requestGeneration++;
        licencesOpened = false;
        licenceEntryPending = false;
        for (TextView child : navigation)
            child.setVisibility(GONE);
        setVisibility(GONE);
        normalMiddle.setVisibility(VISIBLE);
        normalHelp.setVisibility(VISIBLE);
    }

    public void collapseNavigation() {
        for (TextView child : navigation)
            child.setVisibility(GONE);
    }

    public void enterContent() {
        enterContentInternal();
    }

    public void enter() {
        if (selectedNavigation == parentButton && !navigation.isEmpty())
            navigation.get(0).requestFocus();
        else if (selectedNavigation != null)
            selectedNavigation.requestFocus();
    }

    /** Keeps each About tab's selected entry across rebuilds (focus audit F14); the owner keeps the map. */
    public void useSelections(Map<String, Integer> kept) {
        if (kept != null)
            selections = kept;
    }

    public void openSection(int index) {
        if (index >= 0 && index < navigation.size()) {
            navigation.get(index).requestFocus();
            select(SECTIONS[index], navigation.get(index));
        }
    }

    public boolean navigationFocused() {
        for (TextView v : navigation)
            if (v.hasFocus())
                return true;
        return false;
    }

    public boolean handleBack() {
        if (singleContent) {
            if (detailOpen && !rows.isEmpty()) {
                detailOpen = false;
                singleContentVisibility();
                focusSelectedRow();
                return true;
            }
            return false;
        }
        if (details.hasFocus()) {
            focusSelectedRow();
            return true;
        }
        if (catalogue.hasFocus()) {
            selectedNavigation.requestFocus();
            return true;
        }
        if (navigationFocused()) {
            parentButton.requestFocus();
            return true;
        }
        return false;
    }

    private void select(String name, TextView child) {
        if (selectedNavigation != null)
            selectedNavigation.setTextColor(Color.WHITE);
        selectedNavigation = child;
        child.setTextColor(Color.WHITE);
        if (name.equals(section) && (catalogueBody.getChildCount() > 0 || detailsBody.getChildCount() > 0))
            return;
        section = name;
        detailOpen = false;
        selectedIndex = selections.getOrDefault(name, 0);
        requestGeneration++;
        catalogueBody.removeAllViews();
        detailsBody.removeAllViews();
        detailsBody.setGravity(Gravity.TOP);
        detailsBody.setPadding(0, 0, 0, 0);
        ((LayoutParams) details.getLayoutParams()).weight = .56f;
        rows.clear();
        rowSelections.clear();
        catalogue.setVisibility(VISIBLE);
        details.setVisibility(VISIBLE);
        try {
            if (name.equals("About"))
                appInformation();
            else if (name.equals(SECTIONS[0]))
                releases();
            else if (name.equals(SECTIONS[1])) {
                licencesOpened = true;
                licenceEntryPending = false;
                loadLicences();
            } else if (name.equals(SECTIONS[2]))
                credits();
            else
                technical();
        } catch (Exception unavailable) {
            showDetails("Information unavailable", "This build could not read the bundled information.", null, null);
        }
        if (!rows.isEmpty()) {
            selectedIndex = Math.min(selectedIndex, rows.size() - 1);
            rowSelections.get(selectedIndex).run();
        }
        singleContentVisibility();
    }

    private void enterContentInternal() {
        enterContentInternal(true);
    }

    private void enterContentInternal(boolean confirmed) {
        if (section.equals(SECTIONS[1]) && rows.isEmpty()) {
            licenceEntryPending = true;
            return;
        }
        if (!rows.isEmpty())
            focusSelectedRow();
        else
            for (int i = 0; i < detailsBody.getChildCount(); i++)
                if (detailsBody.getChildAt(i).isFocusable()) {
                    detailsBody.getChildAt(i).requestFocus();
                    break;
                }
    }

    private void focusSelectedRow() {
        if (!rows.isEmpty())
            rows.get(Math.min(selectedIndex, rows.size() - 1)).requestFocus();
        else
            selectedNavigation.requestFocus();
    }

    private TextView row(String label, Runnable select, Runnable activate) {
        final int index = rows.size();
        TextView row = text(label, 14);
        row.setPadding(dp(10), dp(10), dp(8), dp(10));
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setBackground(PreviewDialog.focus(getContext()));
        row.setTag("semantic:about:row:" + section + ":" + index);
        catalogueBody.addView(row, new LayoutParams(-1, -2));
        rows.add(row);
        if (singleContent && !detailOpen) {
            catalogue.setVisibility(VISIBLE);
            details.setVisibility(GONE);
        }
        Runnable selected = () -> {
            selectedIndex = index;
            selections.put(section, index);
            select.run();
        };
        rowSelections.add(selected);
        row.setOnFocusChangeListener((v, focused) -> {
            if (focused)
                selected.run();
        });
        row.setOnClickListener(v -> {
            selected.run();
            if (activate != null)
                activate.run();
            if (singleContent)
                openDetails();
        });
        row.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (singleContent && sectionReturn != null)
                    sectionReturn.run();
                else
                    selectedNavigation.requestFocus();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (singleContent) {
                    openDetails();
                    return true;
                }
                if (noticeReader != null) {
                    noticeReader.focusReader();
                    return true;
                }
                if (detailsBody.getChildCount() > 0)
                    detailsBody.getChildAt(0).requestFocus();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                int next = index + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                if (next >= 0 && next < rows.size())
                    rows.get(next).requestFocus();
                return true;
            }
            return false;
        });
        SharedThreePanel.divider(catalogueBody);
        return row;
    }

    private void appInformation() {
        catalogue.setVisibility(GONE);
        details.setFillViewport(true);
        ((LayoutParams) details.getLayoutParams()).weight = 1f;
        detailsBody.setGravity(Gravity.CENTER);
        detailsBody.setPadding(dp(20), dp(28), dp(20), dp(20));
        ImageView logo = new ImageView(getContext());
        logo.setImageResource(R.drawable.foundation_ring);
        logo.setContentDescription("Supernova double-ring logo");
        detailsBody.addView(logo, new LayoutParams(dp(116), dp(116)));
        TextView wordmark = text("SUPERNOVA", 28);
        wordmark.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        wordmark.setGravity(Gravity.CENTER);
        detailsBody.addView(wordmark, new LayoutParams(-1, -2));
        TextView info =
            text("Version " + BuildConfig.VERSION_NAME + "\n\nBased on NOVA Video Player " + NovaBase.VERSION
                    + "\n\nApplication: "
                    + BuildConfig.APPLICATION_ID + "\nBuilt (UTC): " + BuildConfig.PREVIEW_BUILD_UTC,
                16);
        info.setPadding(0, dp(20), 0, 0);
        info.setGravity(Gravity.START);
        info.setFocusable(true);
        detailsBody.addView(info, new LayoutParams(-2, -2));
        wordmark.setFocusable(true);
        wordmark.setOnKeyListener((v, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_LEFT) {
                selectedNavigation.requestFocus();
                return true;
            }
            return false;
        });
        info.setOnKeyListener((v, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_LEFT) {
                selectedNavigation.requestFocus();
                return true;
            }
            return false;
        });
    }

    private void releases() throws Exception {
        JSONObject history = readJson("foundation/release-history.json");
        JSONObject current = history.getJSONObject("current");
        releaseRow(current, true);
        JSONArray old = history.getJSONArray("history");
        for (int i = 0; i < old.length(); i++)
            releaseRow(old.getJSONObject(i), false);
    }

    private void releaseRow(JSONObject entry, boolean current) throws Exception {
        String version = current ? BuildConfig.VERSION_NAME : entry.getString("version");
        String kind = entry.optString("kind", current ? "In development" : "Development build");
        String label = version + " · " + kind;
        String date = current ? BuildConfig.PREVIEW_BUILD_UTC : entry.optString("date", "Date unavailable");
        String notes = notes(entry.optJSONArray("notes"));
        String details = notes
            + (current ? "" : "\n\nRetrospective build label; the original APK's embedded version was not changed.");
        TextView row = row(label + "\n" + date, () -> showDetails(version, details, null, null), null);
        final String heading = label + "\n" + date;
        if (current) {
            expanded.add(version);
            row.setText(heading);
        } else {
            row.setText("▸ " + heading);
            row.setOnClickListener(v -> {
                selectedIndex = rows.indexOf(row);
                selections.put(section, selectedIndex);
                showDetails(version, details, null, null);
                if (expanded.contains(version))
                    expanded.remove(version);
                else
                    expanded.add(version);
                row.setText((expanded.contains(version) ? "▾ " : "▸ ") + heading);
            });
            if (expanded.contains(version))
                row.setText("▾ " + heading);
        }
    }

    private String notes(JSONArray notes) {
        StringBuilder out = new StringBuilder();
        if (notes != null)
            for (int i = 0; i < notes.length(); i++) {
                String note = notes.optString(i);
                // Grouped notes (0.157, approved style): "## New Look" is a heading, not a point.
                if (note.startsWith("## "))
                    out.append(out.length() == 0 ? "" : "\n").append("— ").append(note.substring(3)).append(" —\n");
                else
                    out.append("• ").append(note).append('\n');
            }
        return out.toString().trim();
    }

    private ExecutorService reader() {
        if (reader == null || reader.isShutdown())
            reader = new ThreadPoolExecutor(
                1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2), r -> {
                    Thread t = new Thread(r, "SupernovaLegalReader");
                    t.setDaemon(true);
                    return t;
                }, new ThreadPoolExecutor.DiscardOldestPolicy());
        return reader;
    }

    private void loadLicences() {
        final int generation = ++requestGeneration;
        showDetails("Open-source Licences", "Loading locally bundled catalogue…", null, null);
        reader().execute(() -> {
            try {
                JSONArray components = readJson("foundation/licences.json").getJSONArray("components");
                post(() -> {
                    if (generation != requestGeneration || !isAttachedToWindow() || !section.equals(SECTIONS[1]))
                        return;
                    catalogueBody.removeAllViews();
                    SharedThreePanel.heading(catalogueBody, "Components");
                    rows.clear();
                    rowSelections.clear();
                    for (int i = 0; i < components.length(); i++) {
                        JSONObject component = components.optJSONObject(i);
                        if (component == null)
                            continue;
                        String name = component.optString("name"),
                               version = component.optString("version", "Version unavailable");
                        TextView componentRow = row(name, () -> loadLegal(component, name + " · " + version), null);
                        componentRow.setSingleLine(true);
                        componentRow.setEllipsize(TextUtils.TruncateAt.END);
                        componentRow.setMinimumHeight(dp(44));
                    }
                    if (!rows.isEmpty()) {
                        selectedIndex = Math.min(selectedIndex, rows.size() - 1);
                        if (licenceEntryPending) {
                            licenceEntryPending = false;
                            focusSelectedRow();
                        } else
                            rowSelections.get(selectedIndex).run();
                    }
                });
            } catch (Exception error) {
                post(() -> {
                    if (generation == requestGeneration)
                        showDetails("Information unavailable",
                            "This build could not read the bundled licence catalogue.", null, null);
                });
            }
        });
    }

    private void loadLegal(JSONObject component, String name) {
        final int generation = ++requestGeneration;
        String asset = component.optString("text_asset");
        String cached = legalCache.get(asset);
        if (cached != null) {
            showDetails(name, cached, component.optString("url"), null);
            return;
        }
        showDetails(
            name, component.optString("licence") + "\n\nLoading locally bundled licence and notices…", null, null);
        reader().execute(() -> {
            String legal;
            try {
                legal = readText(asset);
            } catch (Exception unavailable) {
                legal = "Bundled licence text unavailable. This is a build-conformance failure.";
            }
            final String body = component.optString("licence") + "\n\n" + legal;
            post(() -> {
                if (generation == requestGeneration && isAttachedToWindow()) {
                    legalCache.put(asset, body);
                    showDetails(name, body, component.optString("url"), null);
                }
            });
        });
    }

    private void credits() throws Exception {
        JSONArray entries = readJson("foundation/credits.json").getJSONArray("entries");
        String previous = "";
        for (int i = 0; i < entries.length(); i++) {
            JSONObject entry = entries.getJSONObject(i);
            String group = entry.getString("group");
            if (!group.equals(previous)) {
                TextView heading = text(group, 15);
                heading.setPadding(dp(10), dp(14), 0, dp(4));
                heading.setFocusable(false);
                catalogueBody.addView(heading);
                previous = group;
            }
            row(entry.getString("name") + "\n" + entry.getString("role"),
                ()
                    -> showDetails(entry.optString("name"), NovaBase.fill(entry.optString("text")),
                        entry.optString("url"),
                        entry.optString("logo")),
                null);
        }
        everyComponent();
    }

    /** 0.156: every service and every open-source component in the APK (Codex's checked catalogue). */
    private void everyComponent() {
        java.util.List<com.archos.mediacenter.video.about.AboutCredits.Entry> all;
        try {
            all = com.archos.mediacenter.video.about.AboutCredits.load(getContext());
        } catch (IOException unreadable) {
            return;
        }
        creditGroup("Services Supernova uses", all, true);
        creditGroup("Open-source software", all, false);
    }

    private void creditGroup(String title, java.util.List<com.archos.mediacenter.video.about.AboutCredits.Entry> all,
                             boolean services) {
        int count = 0;
        for (com.archos.mediacenter.video.about.AboutCredits.Entry entry : all)
            if (entry.service == services)
                count++;
        if (count == 0)
            return;
        TextView heading = text(title + " · " + count, 15);
        heading.setPadding(dp(10), dp(14), 0, dp(4));
        heading.setFocusable(false);
        catalogueBody.addView(heading);
        for (com.archos.mediacenter.video.about.AboutCredits.Entry entry : all) {
            if (entry.service != services)
                continue;
            String line = entry.version + " · " + entry.licence;
            String body = entry.role + "\n\nVersion: " + entry.version + "\nLicence: " + entry.licence
                + (entry.textAsset.isEmpty() ? "" : "\n\nThe full licence text is in Open-source Licences.");
            TextView credit = row(entry.name + "\n" + line, () -> showDetails(entry.name, body, entry.url, null), null);
            credit.setTag("about.credit." + entry.id);
        }
    }

    private void technical() {
        row("Application & Build",
            ()
                -> showDetails("Application & Build",
                    "Version: " + BuildConfig.VERSION_NAME + "\nVersion code: " + BuildConfig.VERSION_CODE
                        + "\nApplication ID: " + BuildConfig.APPLICATION_ID + "\nBuild type: " + BuildConfig.BUILD_TYPE
                        + "\nSource: " + BuildConfig.PREVIEW_GIT_SHA + "\nBuilt (UTC): " + BuildConfig.PREVIEW_BUILD_UTC
                        + "\nUpstream: NOVA Video Player " + NovaBase.VERSION,
                    null, null),
            null);
        row("Device & Android TV",
            ()
                -> showDetails("Device & Android TV",
                    "Manufacturer: " + Build.MANUFACTURER + "\nModel: " + Build.MODEL
                        + "\nAndroid: " + Build.VERSION.RELEASE + "\nAPI: " + Build.VERSION.SDK_INT
                        + "\nDevice ABIs: " + TextUtils.join(", ", Build.SUPPORTED_ABIS),
                    null, null),
            null);
        row("Playback & Media Capabilities", () -> {
            Set<String> types = new TreeSet<>();
            try {
                for (MediaCodecInfo codec :
                    new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos())
                    if (!codec.isEncoder())
                        Collections.addAll(types, codec.getSupportedTypes());
            } catch (RuntimeException unavailable) {
                types.clear();
            }
            showDetails("Playback & Media Capabilities",
                "Android-reported decoder types:\n"
                    + (types.isEmpty() ? "Unavailable" : TextUtils.join("\n", types))
                    + "\n\nReported support is not a playback guarantee. File-specific information remains in the existing media Technical Information view.",
                null, null);
        }, null);
        row("Library & Storage", () -> {
            PreviewLibraryLoader.Snapshot snapshot =
                PreviewLibraryLoader.memoryCache();
            String count = snapshot == null ? "Unavailable" : String.valueOf(snapshot.technical.size());
            String free = "Unavailable", capacity = "Unavailable";
            try {
                StatFs fs = new StatFs(getContext().getFilesDir().getAbsolutePath());
                free = Formatter.formatFileSize(getContext(), fs.getAvailableBytes());
                capacity = Formatter.formatFileSize(getContext(), fs.getTotalBytes());
            } catch (RuntimeException unavailable) {
                /* Keep this read-only view usable when storage is unavailable. */
            }
            showDetails("Library & Storage",
                "Cached library files: " + count + "\nApp filesystem free: " + free
                    + "\nApp filesystem capacity: " + capacity
                    + "\n\nCached count is not an authoritative full-library scan. Network paths and account details are not displayed.",
                null, null);
        }, null);
        row("Diagnostics",
            ()
                -> showDetails("Diagnostics",
                    "Optional diagnostic logging: "
                        + (Diagnostics.enabled() ? "On" : "Off")
                        + "\n\nUse the existing Settings controls for logging and export. No new diagnostic viewer or upload is added.",
                    null, null),
            null);
    }

    private void showDetails(String heading, String body, String url, String logo) {
        ((LayoutParams) details.getLayoutParams()).weight = .56f;
        details.setFillViewport(false);
        detailsBody.setGravity(Gravity.TOP);
        detailsBody.setPadding(dp(8), dp(8), dp(8), dp(16));
        boolean restore = details.hasFocus();
        detailsBody.removeAllViews();
        noticeReader = null;
        TextView title = text(heading, 20);
        title.setFocusable(true);
        detailsBody.addView(title);
        if ("tmdb".equals(logo)) {
            int id = R.drawable.tmdb_banner;
            if (id != 0) {
                ImageView image = new ImageView(getContext());
                image.setImageResource(id);
                image.setContentDescription("TMDB");
                detailsBody.addView(image, new LayoutParams(dp(160), dp(48)));
            }
        }
        if (url != null && !url.isEmpty() && !section.equals(SECTIONS[1])) {
            ImageView image = new ImageView(getContext());
            image.setContentDescription("QR code for the official " + heading + " website");
            detailsBody.addView(image, new LayoutParams(dp(124), dp(124)));
            final int generation = requestGeneration;
            reader().execute(() -> {
                Bitmap bitmap = qr(url);
                post(() -> {
                    if (generation == requestGeneration && image.getParent() == detailsBody && isAttachedToWindow())
                        image.setImageBitmap(bitmap);
                    else if (bitmap != null)
                        bitmap.recycle();
                });
            });
        }
        boolean legal = section.equals(SECTIONS[1]) && licencesOpened;
        TextView text = text(legal ? "" : body, 14);
        text.setFocusable(!legal);
        text.setPadding(0, dp(12), 0, 0);
        detailsBody.addView(text);
        if (legal) {
            text.setVisibility(GONE);
            noticeReader = new BundledNoticeReader(getContext(), body, this::focusSelectedRow);
            detailsBody.addView(noticeReader);
        }
        View.OnKeyListener keys = (v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
                return false;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (singleContent) {
                    detailOpen = false;
                    singleContentVisibility();
                }
                focusSelectedRow();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN && noticeReader != null) {
                noticeReader.focusReader();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                details.smoothScrollBy(0, dp(key == KeyEvent.KEYCODE_DPAD_UP ? -48 : 48));
                return true;
            }
            return false;
        };
        title.setOnKeyListener(keys);
        text.setOnKeyListener(keys);
        details.scrollTo(0, 0);
        details.requestLayout();
        singleContentVisibility();
        if (restore)
            title.requestFocus();
    }

    private Bitmap qr(String url) {
        try {
            URI parsed = URI.create(url);
            if (!"https".equals(parsed.getScheme()) || parsed.getHost() == null || parsed.getUserInfo() != null
                || parsed.getQuery() != null || parsed.getFragment() != null)
                return null;
            BitMatrix matrix = new QRCodeWriter().encode(
                url, BarcodeFormat.QR_CODE, 256, 256, Collections.singletonMap(EncodeHintType.MARGIN, 4));
            Bitmap bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[256 * 256];
            for (int y = 0; y < 256; y++)
                for (int x = 0; x < 256; x++)
                    pixels[y * 256 + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            bitmap.setPixels(pixels, 0, 256, 0, 0, 256, 256);
            return bitmap;
        } catch (Exception invalid) {
            return null;
        }
    }

    private JSONObject readJson(String asset) throws Exception {
        return new JSONObject(readText(asset));
    }

    private String readText(String asset) throws Exception {
        if (!asset.startsWith("foundation/") || asset.contains(".."))
            throw new IllegalArgumentException();
        try (InputStream in = getContext().getAssets().open(asset);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                if (bytes.size() + n > 8 * 1024 * 1024)
                    throw new IOException("Bundled information exceeds the reader limit");
                bytes.write(buffer, 0, n);
            }
            return bytes.toString(StandardCharsets.UTF_8.name());
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        requestGeneration++;
        if (reader != null)
            reader.shutdownNow();
        super.onDetachedFromWindow();
    }
}
