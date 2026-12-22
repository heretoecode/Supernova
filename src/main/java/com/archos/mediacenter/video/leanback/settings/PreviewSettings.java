package com.archos.mediacenter.video.leanback.settings;
import com.archos.mediacenter.video.diagnostics.FocusSearchGuard;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.Transition;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.*;
import android.widget.*;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.*;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.filecorelibrary.sftp.SftpHostTrust;
import com.archos.mediacenter.utils.introdb.IntroSegments;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.foundation.FoundationAboutWorkspace;
import com.archos.mediacenter.video.leanback.PreviewFocusRecycler;
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.StandardSwitchDrawable;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.NetworkScannerUtil;
import java.lang.ref.WeakReference;
import java.util.*;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.leanback.PreviewAccent;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Organizes and styles TV Settings preferences, navigation and focus handling. */
public final class PreviewSettings {
    static final String DIAGNOSTIC_CLEAR = "supernova_diagnostic_clear";
    /** R154: opens a known title in each service's app, one at a time, to see which land on the title. */
    static final String STREAMING_LINKS_TEST = "supernova_streaming_links_test";

    /**
     * R154 (owner, 12 Dec): one row per service with a long-running title on it; choosing a row opens that title
     * through the same hand-off as Details and Search, and the report records the route each one took.
     */
    static void testStreamingLinks(PreferenceFragmentCompat fragment) {
        String[][] titles = com.archos.mediacenter.video.streaming.StreamingLinks.TEST_TITLES;
        String[] rows = new String[titles.length];
        for (int i = 0; i < titles.length; i++)
            rows[i] = titles[i][0] + " · " + titles[i][3];
        PreviewDialog.choose(fragment.requireContext(), "Test streaming links", rows, -1, i -> {
            String[] title = titles[i];
            Diagnostics.event("streaming_link_test", "provider", title[0]);
            com.archos.mediacenter.video.streaming.StreamingActions.openTitle(
                fragment.requireActivity(), title[0], title[1], Long.parseLong(title[2]), title[3], "");
        });
    }

    private static void confirmClearDiagnostics(PreferenceFragmentCompat fragment) {
        android.content.Context context = fragment.requireContext();
        PreviewDialog.choose(context, "Clear diagnostic data?", new String[] {
            "Clear diagnostic data", "Keep it"
        }, 1, choice -> {
            if (choice != 0)
                return;
            android.content.Context app = context.getApplicationContext();
            new Thread(() -> {
                try {
                    Diagnostics.clearAll(app);
                } catch (java.io.IOException failed) {
                    Diagnostics.error("diagnostics_clear_failed", failed);
                }
            }, "diagnostics-clear").start();
            android.widget.Toast.makeText(context, "Diagnostic data cleared", android.widget.Toast.LENGTH_SHORT).show();
        });
    }

    private static final WeakHashMap<Context, WeakReference<TextView>> HELP =
        new WeakHashMap<>();
    private static final
        WeakHashMap<Context, Consumer<Preference>> EDITORS =
        new WeakHashMap<>();
    private static final String[] ORIGINAL_NAMES = {
        "General", "Home & Discovery", "Playback", "Video & Audio",
        "Subtitles", "Library", "Sources & Storage", "Appearance", "Trakt", "Streaming", "Integrations", "Advanced",
        "About", "Legacy"
    };

    public static void organise(PreferenceFragmentCompat fragment) {
        PreferenceScreen root = fragment.getPreferenceScreen();
        if (root == null)
            return;
        Map<String, PreferenceCategory> categories = new LinkedHashMap<>();
        String[] keys = {
            "preferences_about", "category_leanback_user_interface", "preview_playback",
            "preferences_category_video", "preview_subtitles", "scraper_category", "netshare_category",
            "category_user_interface", "trakt_category", "streaming_category", "preview_integrations",
            "preferences_category_advanced_video", "about_category", "preview_legacy"
        };
        for (int i = 0; i < keys.length; i++) {
            Preference p = root.findPreference(keys[i]);
            PreferenceCategory c = p instanceof PreferenceCategory ? (PreferenceCategory) p
                                                                   : new PreferenceCategory(fragment.requireContext());
            if (p == null) {
                c.setKey(keys[i]);
                root.addPreference(c);
            }
            c.setTitle(ORIGINAL_NAMES[i]);
            c.setOrder(i * 100);
            categories.put(ORIGINAL_NAMES[i], c);
        }
        java.util.List<PreferenceCategory> old = new ArrayList<>();
        for (int i = 0; i < root.getPreferenceCount(); i++)
            if (root.getPreference(i) instanceof PreferenceCategory)
                old.add((PreferenceCategory) root.getPreference(i));
        for (PreferenceCategory c : old) {
            String title = String.valueOf(c.getTitle()).toLowerCase(Locale.ROOT);
            if (!categories.containsValue(c)) {
                PreferenceCategory dest = categories.get(title.contains("language") ? "Subtitles"
                                                                                    : "Sources & Storage");
                while (c.getPreferenceCount() > 0) {
                    Preference p = c.getPreference(0);
                    c.removePreference(p);
                    dest.addPreference(p);
                }
                c.setVisible(false);
            }
        }
        if (root.findPreference("preview_sftp_trust") == null) {
            Preference trust = new Preference(fragment.requireContext());
            trust.setKey("preview_sftp_trust");
            trust.setTitle("SFTP server identities");
            trust.setSummary(
                "First connection stores a server identity. Changed identities are rejected. Only reset after verifying a legitimate server key change.");
            trust.setOnPreferenceClickListener(p -> {
                String[] hosts = SftpHostTrust.hosts();
                if (hosts.length == 0) {
                    PreviewDialog.read(fragment.requireContext(), "SFTP server identities",
                        "No identities recorded yet. First-use trust does not protect an already compromised first connection.");
                    return true;
                }
                PreviewDialog.choose(fragment.requireContext(), "Recorded SFTP servers", hosts, -1,
                    n -> PreviewDialog.choose(fragment.requireContext(),
                        "Reset this server identity only after independently verifying its new key",
                        new String[] {
                            "Cancel", "Reset identity for " + hosts[n]
                        }, 0, i -> {
                            if (i == 1)
                                SftpHostTrust.forget(hosts[n]);
                        }));
                return true;
            });
            categories.get("Sources & Storage").addPreference(trust);
        }
        move(root, categories.get("Appearance"), "ui_lang");
        move(root, categories.get("About"), "preferences_version");
        for (String key :
            new String[] {
                "playback_speed", "audio_speed_audiotrack", "resume", "repeat_mode", "playback_repeat_mode"
            })
            move(root, categories.get("Playback"), key);
        if (root.findPreference("remember_library_views") == null) {
            SwitchPreferenceCompat remember = new SwitchPreferenceCompat(fragment.requireContext());
            remember.setKey("remember_library_views");
            remember.setTitle("Remember library view preferences");
            remember.setSummary("Keep Movies and TV Shows views, filters, sort and order separately");
            remember.setDefaultValue(true);
            categories.get("Library").addPreference(remember);
        }
        for (String key : new String[] {
            "subtitles_credentials", "subtitles_hide_default", "favSubLang",
                 "languages_list", "codepage", "subtitles_show_full_for_local_audio", "subtitle_fonts_folder_uri",
                 "subtitle_default_font", "subtitle_use_margins"
        })
            move(root, categories.get("Subtitles"), key);
        if (root.findPreference(SubtitleDiscovery.ENABLED) == null) {
            SwitchPreferenceCompat discovery = new SwitchPreferenceCompat(fragment.requireContext());
            discovery.setKey(SubtitleDiscovery.ENABLED);
            discovery.setTitle("Prepare Subtitle Searches");
            discovery.setSummary(
                "Check your chosen languages when viewing titles or starting playback. Cache results privately; downloads remain your choice. No provider searches during library import.");
            discovery.setDefaultValue(false);
            categories.get("Subtitles").addPreference(discovery);
            SwitchPreferenceCompat season = new SwitchPreferenceCompat(fragment.requireContext());
            season.setKey(SubtitleDiscovery.PREFETCH);
            season.setTitle("Prepare Current Season");
            season.setSummary(
                "Pace searches for remaining local episodes after this season starts playing. Prepare only the next episode at a season boundary.");
            season.setDefaultValue(true);
            categories.get("Subtitles").addPreference(season);
        }
        for (String key : new String[] {
            "display_resume_box", "hide_controls_on_pause", "player_projector_mode_key"
        })
            move(root, categories.get("Playback"), key);
        move(root, categories.get("Library"), "rescan_storage");
        Preference fullScan = root.findPreference("rescan_storage");
        if (fullScan != null) {
            fullScan.setTitle("Full Library Scan");
            fullScan.setSummary("Scan local storage and indexed network folders; retry unmatched descriptions");
        }
        SwitchPreferenceCompat automatic = new SwitchPreferenceCompat(fragment.requireContext());
        automatic.setKey("auto_rescan_on_app_restart");
        automatic.setTitle("Scan network library on return");
        automatic.setSummary(
            "Check indexed sources, including WebDAV, when Supernova opens or returns to the foreground");
        automatic.setDefaultValue(true);
        categories.get("Library").addPreference(automatic);
        ListPreference interval = new ListPreference(fragment.requireContext());
        interval.setKey("preview_scan_interval_control");
        interval.setPersistent(false);
        interval.setTitle("Automatic network scan interval");
        interval.setEntries(new String[] {
            "Off", "15 minutes", "30 minutes", "1 hour", "6 hours", "24 hours"
        });
        interval.setEntryValues(new String[] {
            "0", "900000", "1800000", "3600000", "21600000", "86400000"
        });
        int savedPeriod = NetworkAutoRefresh.getRescanPeriod(fragment.requireContext());
        interval.setValue(String.valueOf(savedPeriod));
        interval.setSummaryProvider(p -> {
            int period = NetworkAutoRefresh.getRescanPeriod(fragment.requireContext());
            return period <= 0 ? "Off" : period / 60000 + " minutes · Android may defer background jobs";
        });
        interval.setOnPreferenceChangeListener((p, value) -> {
            NetworkScannerUtil.scheduleNewRescan(
                fragment.requireContext(), 0, Integer.parseInt(value.toString()), true);
            return true;
        });
        categories.get("Library").addPreference(interval);
        // Only the inert UI placeholder is removed. No updater or saved preference existed.
        Preference updates = root.findPreference("preview_updates");
        if (updates != null && updates.getParent() != null)
            updates.getParent().removePreference(updates);
        for (String key : new String[] {
            "preferences_video_os", "preferences_video_tmdb", "preferences_video_trakt"
        }) {
            Preference attribution = root.findPreference(key);
            if (attribution != null) {
                attribution.setEnabled(false);
                attribution.setSelectable(false);
            }
        }
        for (String key :
            new String[] {
                "always_leanback_on_tv_key", "reset_last_played_row", "reset_last_played_section",
                "preferences_movie_sort_order", "preferences_tv_show_sort_order", "preferences_animes_sort_order",
                "smart_recently_rows", "separate_anime_movie_show", "show_last_added_row",
                "show_last_played_row", "show_watching_up_next_row", "show_all_movies_row", "show_all_tv_shows_row",
                "show_all_animes_row", "show_documentaries", "hide_trailer_row", "show_by_rating"
            }) {
                Preference p = root.findPreference(key);
                if (p != null) {
                    move(root, categories.get("Legacy"), key);
                    p.setEnabled(false);
                    p.setSelectable(false);
                    p.setSummary(key.equals("player_projector_mode_key")
                        ? "Legacy: aligns video and effects to the top of the screen. Existing value is preserved; presentation control retired pending device QA."
                        : "Deprecated in this interface — underlying behaviour and saved value preserved");
                }
            }
        Preference accent = new Preference(fragment.requireContext());
        accent.setKey("preview_accent_picker");
        accent.setTitle("Accent & Colour");
        accent.setSummary("Focus, selected controls and subtle utility gradients");
        accent.setOnPreferenceClickListener(p -> {
            PreviewAccent.choose(fragment.requireContext(), () -> fragment.requireActivity().recreate());
            return true;
        });
        categories.get("Appearance").addPreference(accent);
        Preference rows = new Preference(fragment.requireContext());
        rows.setKey("preview_home_editor");
        rows.setTitle("Home rows");
        rows.setSummary("Create, rename, hide and reorder rows; manage Watch Next");
        rows.setOnPreferenceClickListener(p -> {
            PreviewHomeRows.customise(fragment.requireContext(), () -> {
            });
            return true;
        });
        categories.get("Home & Discovery").addPreference(rows);
        Preference clear = new Preference(fragment.requireContext());
        clear.setKey("preview_clear_watch_next");
        clear.setTitle("Clear Watch Next");
        clear.setSummary("Remove all Watch Next titles after confirmation. Library and playback history are kept.");
        clear.setOnPreferenceClickListener(p -> {
            PreviewHomeRows.clearWatchNext(fragment.requireContext());
            return true;
        });
        categories.get("Home & Discovery").addPreference(clear);
        // Settings › Library › Home Hero (page sheet SETTINGS.md): four sources, at least one stays on.
        String[] sources = HERO_SOURCES;
        String[] sourceNames = {
            "Recently added", "Trending on Trakt", "Popular on Trakt", "Because you watched"
        };
        for (int n = 0; n < sources.length; n++) {
            SwitchPreferenceCompat enabled = new SwitchPreferenceCompat(fragment.requireContext());
            enabled.setKey("preview_featured_" + sources[n]);
            enabled.setTitle(sourceNames[n]);
            enabled.setSummary("In the Home hero.");
            enabled.setDefaultValue(true);
            enabled.setOnPreferenceChangeListener((p, value) -> (Boolean) value || !lastHeroSource(
                androidx.preference.PreferenceManager.getDefaultSharedPreferences(fragment.requireContext()),
                p.getKey()));
            categories.get("Home & Discovery").addPreference(enabled);
        }
        ListPreference started = new ListPreference(fragment.requireContext());
        started.setKey(com.archos.mediacenter.video.utils.PlayUtils.RESUME_CHOICE);
        started.setTitle("When a video was started");
        started.setEntries(new String[] {"Ask", "Resume", "Start over"});
        started.setEntryValues(new String[] {"ask", "resume", "start"});
        started.setDefaultValue("resume");
        categories.get("Home & Discovery").addPreference(started);
        ListPreference every = new ListPreference(fragment.requireContext());
        every.setKey(HERO_INTERVAL);
        every.setTitle("Change every");
        every.setEntries(new String[] {"8 s", "12 s", "20 s"});
        every.setEntryValues(new String[] {"8000", "12000", "20000"});
        every.setDefaultValue("8000");
        categories.get("Home & Discovery").addPreference(every);
        ListPreference look = new ListPreference(fragment.requireContext());
        look.setKey(com.archos.mediacenter.video.scanning.LookForNewVideos.KEY);
        look.setTitle("Look for new videos");
        look.setEntries(com.archos.mediacenter.video.scanning.LookForNewVideos.LABELS);
        look.setEntryValues(com.archos.mediacenter.video.scanning.LookForNewVideos.VALUES);
        look.setDefaultValue(com.archos.mediacenter.video.scanning.LookForNewVideos.DEFAULT);
        look.setOnPreferenceChangeListener((p, value) -> {
            com.archos.mediacenter.video.leanback.PreviewAutoScanPolicy.choose(fragment.requireContext(),
                                                                               String.valueOf(value));
            return true;
        });
        categories.get("Home & Discovery").addPreference(look);
        // Scanning rules (owner, approved 4 Dec; scanning-rules/tv/01–03): Settings › Library › Finding Videos.
        SwitchPreferenceCompat watch = new SwitchPreferenceCompat(fragment.requireContext());
        watch.setKey(com.archos.mediaprovider.video.ScanRules.WATCH_DEVICE);
        watch.setTitle("Watch this device");
        watch.setDefaultValue(true);
        categories.get("Home & Discovery").addPreference(watch);
        ListPreference small = new ListPreference(fragment.requireContext());
        small.setKey(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL);
        small.setTitle("Skip small files");
        small.setEntries(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL_NAMES);
        small.setEntryValues(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL_VALUES);
        small.setDefaultValue("0");
        categories.get("Home & Discovery").addPreference(small);
        Preference skipFolders = new Preference(fragment.requireContext());
        skipFolders.setKey(com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS);
        skipFolders.setTitle("Skip folders named");
        skipFolders.setPersistent(false);
        skipFolders.setOnPreferenceClickListener(p -> {
            SettingsWorkspace workspace = fragment instanceof VideoSettingsFragment.PrefsFragment
                                              ? ((VideoSettingsFragment.PrefsFragment)fragment).workspace : null;
            SkipFoldersPanel.show(fragment.requireContext(), () -> skipFolders.setSummary(
                SkipFoldersPanel.summary(PreferenceManager.getDefaultSharedPreferences(fragment.requireContext()))),
                workspace == null ? null : workspace::openAddName);
            return true;
        });
        categories.get("Home & Discovery").addPreference(skipFolders);
        // Subtitles › Downloading › OpenSubtitles (`settings-v3/tv/05b`, `05c`): the workspace opens the page or panel.
        Preference openSubtitles = new Preference(fragment.requireContext());
        openSubtitles.setKey(InlineOpenSubtitles.KEY);
        openSubtitles.setTitle("OpenSubtitles");
        openSubtitles.setPersistent(false);
        categories.get("Home & Discovery").addPreference(openSubtitles);
        ListPreference earlier = new ListPreference(fragment.requireContext());
        earlier.setKey(com.archos.mediacenter.video.player.StartEarlier.KEY);
        earlier.setTitle("Start a little earlier");
        earlier.setEntries(com.archos.mediacenter.video.player.StartEarlier.LABELS);
        earlier.setEntryValues(com.archos.mediacenter.video.player.StartEarlier.VALUES);
        earlier.setDefaultValue(com.archos.mediacenter.video.player.StartEarlier.DEFAULT);
        categories.get("Home & Discovery").addPreference(earlier);
        SwitchPreferenceCompat diagnostics = new SwitchPreferenceCompat(fragment.requireContext());
        diagnostics.setKey(Diagnostics.KEY);
        diagnostics.setTitle("Diagnostic logging");
        diagnostics.setSummary("Records in full detail on this device. Reports never include passwords.");
        diagnostics.setDefaultValue(Diagnostics.defaultEnabled());
        diagnostics.setOnPreferenceChangeListener((p, value) -> {
            if ((Boolean) value) {
                Diagnostics.setEnabled(fragment.requireContext(), true);
                return true;
            }
            Diagnostics.chooseDisable(
                fragment.requireContext(), checked -> diagnostics.setChecked(checked));
            return false;
        });
        categories.get("Advanced").addPreference(diagnostics);
        // Approved 0.156 (owner notes 0.155 #29): logging always records in full detail, so there is no level
        // choice; Clear diagnostic data removes every saved log and report.
        Preference clearDiagnostics = new Preference(fragment.requireContext());
        clearDiagnostics.setKey(DIAGNOSTIC_CLEAR);
        clearDiagnostics.setTitle("Clear diagnostic data");
        clearDiagnostics.setSummary("Delete every saved log and report on this device.");
        clearDiagnostics.setOnPreferenceClickListener(p -> {
            confirmClearDiagnostics(fragment);
            return true;
        });
        Preference linksTest = new Preference(fragment.requireContext());
        linksTest.setKey(STREAMING_LINKS_TEST);
        linksTest.setTitle("Test streaming links");
        linksTest.setSummary("Open a known title in each service's app and see which land on the title.");
        linksTest.setOnPreferenceClickListener(p -> {
            testStreamingLinks(fragment);
            return true;
        });
        categories.get("Advanced").addPreference(linksTest);
        ListPreference keep = new ListPreference(fragment.requireContext());
        keep.setKey(Diagnostics.KEEP_WEEKS);
        keep.setTitle("Keep diagnostics for");
        keep.setEntries(new String[] {
            "1 week", "2 weeks", "4 weeks"
        });
        keep.setEntryValues(new String[] {
            "1", "2", "4"
        });
        keep.setDefaultValue("2");
        keep.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        categories.get("Advanced").addPreference(keep);
        categories.get("Advanced").addPreference(clearDiagnostics);
        for (String label : new String[] {
            "Report a Problem", "Show Latest Reference"
        }) {
            Preference item = new Preference(fragment.requireContext());
            item.setKey("preview_diagnostic_" + label);
            item.setTitle(label);
            item.setOnPreferenceClickListener(p -> {
                if (label.equals("Show Latest Reference"))
                    Diagnostics.showLatestReference(fragment.requireContext());
                else
                    Diagnostics.reportProblem(fragment.requireContext());
                return true;
            });
            categories.get("Advanced").addPreference(item);
        }
        Preference export = new Preference(fragment.requireContext());
        export.setKey("export_diagnostic_report");
        export.setTitle("Save a diagnostic report");
        export.setSummary("Saved in "
                          + com.archos.mediacenter.video.diagnostics.DiagnosticReportSaver.FOLDER_WORDS + ".");
        // Page sheet (SETTINGS.md): Save runs in the row, "Done · saved at 23:51", no Android file picker.
        export.setOnPreferenceClickListener(p -> {
            com.archos.mediacenter.video.diagnostics.DiagnosticReportSaver.save(fragment.requireContext());
            return true;
        });
        categories.get("Advanced").addPreference(export);
        BackupRows.install(fragment, categories.get("Advanced"));
        androidx.preference.SwitchPreferenceCompat translate =
            new androidx.preference.SwitchPreferenceCompat(fragment.requireContext());
        translate.setKey(com.archos.mediacenter.video.player.ForeignPartsOverlay.KEY);
        translate.setTitle("Also translate other languages");
        translate.setDefaultValue(true);
        categories.get("Advanced").addPreference(translate);
        ListPreference hearing = new ListPreference(fragment.requireContext());
        hearing.setKey(com.archos.mediacenter.video.player.HearingSubtitles.KEY);
        hearing.setTitle("Subtitles for the hard of hearing");
        hearing.setEntries(com.archos.mediacenter.video.player.HearingSubtitles.LABELS);
        hearing.setEntryValues(com.archos.mediacenter.video.player.HearingSubtitles.VALUES);
        hearing.setDefaultValue(com.archos.mediacenter.video.player.HearingSubtitles.EITHER);
        categories.get("Advanced").addPreference(hearing);
        SwitchPreferenceCompat spoilers = new SwitchPreferenceCompat(fragment.requireContext());
        spoilers.setKey(com.archos.mediacenter.video.leanback.HideSpoilers.KEY);
        spoilers.setTitle("Hide spoilers");
        spoilers.setDefaultValue(false);
        categories.get("Home & Discovery").addPreference(spoilers);
        for (String[] choice :
            new String[][] {
                {
                    ViewingHistory.TRACK, "Track Watch History"
                },
                {
                    ViewingHistory.RESUME, "Remember Playback Position"
                }
            }) {
                SwitchPreferenceCompat enabled = new SwitchPreferenceCompat(fragment.requireContext());
                enabled.setKey(choice[0]);
                enabled.setTitle(choice[1]);
                enabled.setDefaultValue(true);
                enabled.setSummary(choice[0].equals(ViewingHistory.TRACK)
                    ? "Keep viewing history until explicitly cleared. Turning this off keeps existing history."
                    : "Save unfinished playback positions independently of viewing-history tracking.");
                categories.get("Library").addPreference(enabled);
            }
        for (String[] backup : new String[][] {
            {
                "supernova_backup_history", "Include Watch History in Backups"
            },
                 {
                     "supernova_backup_resume", "Include Playback Positions in Backups"
                 }
        }) {
            CheckBoxPreference selected = new CheckBoxPreference(fragment.requireContext());
            selected.setKey(backup[0]);
            selected.setTitle(backup[1]);
            selected.setDefaultValue(true);
            selected.setSummary(
                "Controls backup inclusion independently of tracking. Backups can reveal viewing habits.");
            categories.get("Advanced").addPreference(selected);
        }
        Preference clearHistory = new Preference(fragment.requireContext());
        clearHistory.setTitle("Clear Viewing History");
        clearHistory.setKey("supernova_clear_history");
        clearHistory.setOnPreferenceClickListener(p -> {
            PreviewDialog.confirmDelete(fragment.requireContext(), "Clear Viewing History?",
                "Saved watch history will be removed. Unfinished playback positions, media files and sources are kept.",
                () -> ViewingHistory.clear(fragment.requireContext(),
                        () -> Toast
                                .makeText(fragment.requireContext(),
                                    "Watch history cleared. Unfinished playback positions kept.",
                                    Toast.LENGTH_LONG)
                                .show()));
            return true;
        });
        categories.get("Library").addPreference(clearHistory);
        // Search history (owner, 25 Nov 2026; SETTINGS.md › Library › Viewing History).
        SwitchPreferenceCompat keepSearch = new SwitchPreferenceCompat(fragment.requireContext());
        keepSearch.setKey(com.archos.mediacenter.video.leanback.search.PreviewSearch.KEEP_HISTORY);
        keepSearch.setTitle("Keep search history");
        keepSearch.setDefaultValue(true);
        keepSearch.setOnPreferenceChangeListener((p, value) -> {
            if (Boolean.FALSE.equals(value))
                com.archos.mediacenter.video.leanback.search.PreviewSearch.clearHistory(fragment.requireContext());
            return true;
        });
        categories.get("Library").addPreference(keepSearch);
        Preference clearSearch = new Preference(fragment.requireContext());
        clearSearch.setKey(com.archos.mediacenter.video.leanback.search.PreviewSearch.CLEAR_HISTORY);
        clearSearch.setTitle("Clear search history");
        clearSearch.setOnPreferenceClickListener(p -> {
            com.archos.mediacenter.video.leanback.search.PreviewSearch.clearHistory(fragment.requireContext());
            Toast.makeText(fragment.requireContext(), "Done · cleared", Toast.LENGTH_SHORT).show();
            return true;
        });
        categories.get("Library").addPreference(clearSearch);
        consolidate(fragment, root, categories);
        auditPresentation(root);
        style(root);
    }

    private static final String[] NAMES = {
        "Playback", "Video", "Audio", "Subtitles", "Library & Metadata", "Home",
        "Appearance", "Streaming", "Network", "Integrations", "Advanced", "About"
    };

    private static void consolidate(
        PreferenceFragmentCompat fragment, PreferenceScreen root, Map<String, PreferenceCategory> categories) {
            PreferenceCategory video = categories.get("Video & Audio");
            video.setTitle("Video");
            categories.get("Sources & Storage").setTitle("Network");
            categories.get("Library").setTitle("Library & Metadata");
            categories.get("Home & Discovery").setTitle("Home");
            PreferenceCategory audio = new PreferenceCategory(fragment.requireContext());
            audio.setKey("preview_audio");
            audio.setTitle("Audio");
            root.addPreference(audio);
            categories.put("Audio", audio);
            PreferenceCategory general = categories.get("General");
            while (general.getPreferenceCount() > 0) {
                Preference p = general.getPreference(0);
                general.removePreference(p);
                categories.get("About").addPreference(p);
            }
            general.setVisible(false);
            for (String key : new String[] {
                "favAudioLang", "prefer_original_audio_track",
                 "force_audio_passthrough_multiple", "player_spatialization_enabled"
            })
                move(root, audio, key);
            for (String key : new String[] {
                "allow_3rd_party_player", "network_bookmarks",
                 fragment.getString(R.string.reset_brightness_on_start_key)
            })
                move(root, categories.get("Playback"), key);
            for (String key : new String[] {
                 "hide_watched", "sort_ignore_articles", "preference_display_all_files", "pref_create_remote_thumbs"
            })
                move(root, categories.get("Library"), key);
            PreferenceCategory advanced = categories.get("Advanced");
            String[][] compatibility = {
                {
                    "Video Compatibility", "seek_preview_mode", "force_software_decoding", "dec_choice",
                    "parser_sync_mode",
                    "enable_cutout_mode_short_edges", "enable_cutout_both_sidesx", "stream_max_iframe_size"
                },
                {
                    "Audio Compatibility", "audio_interface_choice", "audio_decoder_choice", "force_passthrough",
                    "audio_speed_audiotrack", "supernova_pcm_speed_engine", "enable_dynamic_audio_delay", "disable_downmix",
                    "enable_downmix_androidtv"
                },
                {
                    "Network Compatibility", "pref_smbj", "pref_smbv2", "pref_smb_resolv", "pref_smb_disable_tcp_discovery",
                    "pref_smb_disable_udp_discovery", "pref_smb_disable_mdns_discovery", "pref_sshj", "stream_buffer_size"
                },
                {
                    "Subtitle Compatibility", "codepage"
                }
            };
            for (String[] group : compatibility) {
                PreferenceCategory section = new PreferenceCategory(fragment.requireContext());
                section.setKey("preview_compat_" + group[0]);
                section.setTitle(group[0]);
                advanced.addPreference(section);
                for (int i = 1; i < group.length; i++)
                    move(root, section, group[i]);
            }
            PreferenceCategory backupGroup = new PreferenceCategory(fragment.requireContext());
            backupGroup.setKey("preview_backup_restore");
            backupGroup.setTitle("Backup & Restore");
            advanced.addPreference(backupGroup);
            for (String key : new String[] {
                "supernova_backup_history", "supernova_backup_resume"
            })
                move(root, backupGroup, key);
            PreferenceCategory diagnosticGroup = new PreferenceCategory(fragment.requireContext());
            diagnosticGroup.setKey("preview_diagnostics_group");
            diagnosticGroup.setTitle("Diagnostics");
            advanced.addPreference(diagnosticGroup);
            for (String key : new String[] {
                Diagnostics.KEY,
                 Diagnostics.KEEP_WEEKS, DIAGNOSTIC_CLEAR, STREAMING_LINKS_TEST, "preview_diagnostic_Report a Problem",
                 "preview_diagnostic_Show Latest Reference",
                 "export_diagnostic_report"
            })
                move(root, diagnosticGroup, key);
            PreferenceCategory integrations = categories.get("Integrations"), trakt = categories.get("Trakt");
            root.removePreference(trakt);
            integrations.addPreference(trakt);
            integrationToggle(fragment, trakt, "supernova_integration_trakt", "Enable Trakt");
            PreferenceCategory subtitles = new PreferenceCategory(fragment.requireContext());
            subtitles.setKey("preview_opensubtitles");
            subtitles.setTitle("OpenSubtitles");
            integrations.addPreference(subtitles);
            move(root, subtitles, "subtitles_credentials");
            integrationToggle(fragment, subtitles, "supernova_integration_opensubtitles", "Enable OpenSubtitles");
            PreferenceCategory intro = new PreferenceCategory(fragment.requireContext());
            intro.setKey("preview_introdb");
            intro.setTitle("IntroDB");
            integrations.addPreference(intro);
            SwitchPreferenceCompat skip = new SwitchPreferenceCompat(fragment.requireContext());
            skip.setKey(SegmentSkippingPolicy.MASTER);
            skip.setTitle("Enable IntroDB");
            skip.setSummary("Use available segment boundaries. Uncertain material plays normally.");
            skip.setDefaultValue(true);
            skip.setVisible(false);
            intro.addPreference(skip);
            for (IntroSegments.Type type :
            IntroSegments.Type.values()) {
                ListPreference policy = new ListPreference(fragment.requireContext());
                policy.setKey(SegmentSkippingPolicy.key(type));
                policy.setTitle(type.name().substring(0, 1) + type.name().substring(1).toLowerCase(java.util.Locale.ROOT));
                // Settings page sheet (SETTINGS.md › Playback › Skipping; owner, 19 Nov 2026).
                policy.setEntries(new String[] {
                    "Off", "Show button", "Skip", "Skip when binge-watching"
                });
                policy.setEntryValues(new String[] {
                    "NORMAL", "PROMPT", "AUTO", "SMART"
                });
                policy.setDefaultValue(SegmentSkippingPolicy.defaultMode(type).name());
                policy.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
                intro.addPreference(policy);
            }

            Preference hidden = root.findPreference("subtitles_hide_default");
            if (hidden instanceof TwoStatePreference) {
                TwoStatePreference original = (TwoStatePreference) hidden;
                original.setVisible(false);
                SwitchPreferenceCompat positive = new SwitchPreferenceCompat(fragment.requireContext());
                positive.setKey("preview_subtitles_by_default");
                positive.setTitle("Subtitles by Default");
                positive.setPersistent(false);
                positive.setChecked(!original.isChecked());
                positive.setOnPreferenceChangeListener((p, value) -> {
                    boolean inverse = !(Boolean) value;
                    if (!original.callChangeListener(inverse))
                        return false;
                    original.setChecked(inverse);
                    return true;
                });
                categories.get("Subtitles").addPreference(positive);
            }
            // Source scheduling has one home, backed by NetworkAutoRefresh, in Network & Files.
            for (String key : new String[] {
                "rescan_storage", "auto_rescan_on_app_restart", "preview_scan_interval_control",
                 "share_folders", "uimode", "uimode_leanback"
            }) {
                Preference p = root.findPreference(key);
                if (p != null)
                    p.setVisible(false);
            }
            categories.get("Legacy").setVisible(false);
        }

    /** The Home hero's sources, each with its switch {@code preview_featured_<source>}. */
    static final String[] HERO_SOURCES = {"recent", "trending", "popular", "because"};
    /** How often the Home hero changes, in milliseconds (8, 12 or 20 seconds). */
    public static final String HERO_INTERVAL = "preview_featured_interval";

    /** True when {@code key} is the only hero source still on (so it can't be turned off). */
    static boolean lastHeroSource(android.content.SharedPreferences prefs, String key) {
        for (String source : HERO_SOURCES) {
            String other = "preview_featured_" + source;
            if (!other.equals(key) && prefs.getBoolean(other, true))
                return false;
        }
        return true;
    }

    private static void integrationToggle(
        PreferenceFragmentCompat fragment, PreferenceCategory group, String key, String title) {
            SwitchPreferenceCompat enabled = new SwitchPreferenceCompat(fragment.requireContext());
            enabled.setKey(key);
            enabled.setTitle(title);
            enabled.setDefaultValue(true);
            enabled.setOrder(-100);
            enabled.setVisible(false);
            enabled.setSummary("Connection credentials are kept when disabled.");
            group.addPreference(enabled);
        }

    private static void collectVisibility(PreferenceGroup group, Map<Preference, Boolean> visibility) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference child = group.getPreference(i);
            visibility.put(child, child.isVisible());
            if (child instanceof PreferenceGroup)
                collectVisibility((PreferenceGroup) child, visibility);
        }
    }

    private static void restoreVisibility(PreferenceGroup group, Map<Preference, Boolean> visibility) {
        String enable = "trakt_category".equals(group.getKey()) ? "supernova_integration_trakt"
            : "preview_opensubtitles".equals(group.getKey()) ? "supernova_integration_opensubtitles"
            : "preview_introdb".equals(group.getKey())
            ? SegmentSkippingPolicy.MASTER
            : null;
        boolean enabled = enable == null
            || PreferenceManager.getDefaultSharedPreferences(group.getContext()).getBoolean(enable, true);
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference child = group.getPreference(i);
            child.setVisible(
                Boolean.TRUE.equals(visibility.get(child)) && (enabled || Objects.equals(enable, child.getKey())));
            if (child instanceof PreferenceGroup)
                restoreVisibility((PreferenceGroup) child, visibility);
        }
    }

    private static String contextFor(Preference p) {
        String text = String.valueOf(p.getTitle()) + "\n\n"
            + (p.getSummary() == null ? "Select to change this setting." : p.getSummary());
        if (p instanceof ListPreference) {
            ListPreference list = (ListPreference) p;
            CharSequence[] entries = list.getEntries(), values = list.getEntryValues();
            if (entries != null && values != null) {
                text += "\n";
                for (int i = 0; i < Math.min(entries.length, 6); i++)
                    text += "\n" + (values[i].toString().equals(list.getValue()) ? "●  " : "○  ") + entries[i];
            }
        } else if (p instanceof TwoStatePreference)
            text += "\n\nCurrent value: " + (((TwoStatePreference) p).isChecked() ? "On" : "Off");
        if (String.valueOf(p.getKey()).toLowerCase(Locale.ROOT).contains("sub"))
            text += "\n\nSubtitle preview\nThe next chapter begins.";
        return text;
    }

    private static void focusFirstView(ViewGroup group) {
        ArrayList<View> controls = new ArrayList<>();
        group.addFocusables(controls, View.FOCUS_DOWN);
        for (View view : controls)
            if (view != group && view.isShown() && view.requestFocus())
                return;
    }

    private static void focusFirst(RecyclerView list) {
        list.post(new Runnable() {
            int attempts;
            @Override
            public void run() {
                if (!list.isAttachedToWindow())
                    return;
                if (list.hasPendingAdapterUpdates()) {
                    if (attempts++ < 16)
                        list.postOnAnimation(this);
                    return;
                }
                for (int i = 0; i < list.getChildCount(); i++) {
                    View child = list.getChildAt(i);
                    if (child.isFocusable() && child.isEnabled() && child.requestFocus())
                        return;
                }
                if (attempts++ < 16)
                    list.postOnAnimation(this);
            }
        });
    }

    public static void auditPresentation(PreferenceGroup root) {
        for (String key : new String[] {
            "smart_recently_rows", "separate_anime_movie_show", "show_last_added_row",
                 "show_last_played_row", "show_watching_up_next_row", "show_all_movies_row", "show_all_tv_shows_row",
                 "show_all_animes_row", "show_documentaries", "hide_trailer_row", "show_by_rating"
        }) {
            Preference pref = root.findPreference(key);
            if (pref != null) {
                pref.setEnabled(false);
                pref.setSelectable(false);
                pref.setSummary("Legacy interface only — saved value preserved");
            }
        }
        style(root);
    }

    public static void style(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference p = group.getPreference(i);
            p.setIconSpaceReserved(false);
            p.setLayoutResource(
                p instanceof PreferenceCategory ? R.layout.preview_preference_category : R.layout.preview_preference);
            if (!(p instanceof PreferenceCategory)) {
                PreviewIcon icon = new PreviewIcon(String.valueOf(p.getTitle()));
                p.setIcon(icon);
            }
            if (p instanceof CheckBoxPreference)
                p.setWidgetLayoutResource(R.layout.preview_preference_checkbox);
            if (p instanceof PreferenceGroup)
                style((PreferenceGroup) p);
        }
    }

    private static TextView helpFor(Context context) {
        WeakReference<TextView> ref = HELP.get(context);
        return ref == null ? null : ref.get();
    }

    // Intentional extension of the pinned AndroidX 1.2.1 preference adapter to preserve native preference semantics. Recheck on AndroidX upgrades.
    @SuppressLint("RestrictedApi")
    public static RecyclerView.Adapter<?> adapter(PreferenceScreen root) {
        return new PreferenceGroupAdapter(root) {
            @Override
            public void onBindViewHolder(PreferenceViewHolder holder, int position) {
                super.onBindViewHolder(holder, position);
                Preference p = getItem(position);
                Diagnostics.semantic(
                    holder.itemView, "settings.preference." + p.getKey());
                boolean category = p instanceof PreferenceCategory;
                holder.itemView.setBackgroundColor(Color.TRANSPARENT);
                holder.itemView.setOnFocusChangeListener((v, focused) -> {
                    if (focused) {
                        TextView help = helpFor(activityContext(v.getContext()));
                        if (help != null)
                            help.setText(contextFor(p));
                        Consumer<Preference> editor = EDITORS.get(activityContext(v.getContext()));
                        if (editor != null)
                            editor.accept(p);
                    }
                });
                holder.itemView.setForeground(category
                        ? null
                        : SharedThreePanel.accentFocus(
                              holder.itemView.getContext()));
                if (!category)
                    SharedThreePanel.rowSeparator(holder.itemView);
                holder.itemView.setFocusable(!category && p.isEnabled() && p.isSelectable());
                holder.itemView.setFocusableInTouchMode(!category && p.isEnabled() && p.isSelectable());
                if (holder.itemView.hasFocus()) {
                    TextView help = helpFor(activityContext(holder.itemView.getContext()));
                    if (help != null)
                        help.setText(contextFor(p));
                }
                if (p instanceof ListPreference || p instanceof MultiSelectListPreference)
                    holder.itemView.setOnClickListener(v -> {
                        Consumer<Preference> editor = EDITORS.get(activityContext(v.getContext()));
                        if (editor != null)
                            editor.accept(p);
                        View right = holder.itemView.getRootView().findViewWithTag("settings.inline.choices");
                        if (right instanceof ViewGroup) {
                            ViewGroup group = (ViewGroup) right;
                            for (int n = 0; n < group.getChildCount(); n++)
                                if (group.getChildAt(n).isFocusable()) {
                                    group.getChildAt(n).requestFocus();
                                    break;
                                }
                        }
                    });
                View summary = holder.findViewById(android.R.id.summary);
                if (summary != null)
                    summary.setVisibility(View.GONE);
                holder.itemView.setAlpha(category || p.isEnabled() ? 1f : .38f);
                RecyclerView.LayoutParams lp =
                    new RecyclerView.LayoutParams(
                        -1, category ? -2 : PreviewDialog.dp(holder.itemView.getContext(), 54));
                lp.setMargins(0, 0, 0, PreviewDialog.dp(holder.itemView.getContext(), 6));
                holder.itemView.setLayoutParams(lp);
                android.view.View widget = holder.findViewById(android.R.id.widget_frame);
                if (widget != null && !(p instanceof androidx.preference.TwoStatePreference)) {
                    android.view.ViewGroup.LayoutParams wp = widget.getLayoutParams();
                    wp.width = PreviewDialog.dp(holder.itemView.getContext(), 48);
                    wp.height = PreviewDialog.dp(holder.itemView.getContext(), 30);
                    widget.setLayoutParams(wp);
                    fitBadge(widget);
                }
                tintSwitches(holder.itemView);
                holder.setDividerAllowedAbove(false);
                holder.setDividerAllowedBelow(false);
            }
        };
    }

    // Intentional extension of the pinned AndroidX 1.2.1 preference adapter to preserve native preference semantics. Recheck on AndroidX upgrades.
    @SuppressLint("RestrictedApi")
    public static RecyclerView grid(Context c) {
        PreviewFocusRecycler list =
            new PreviewFocusRecycler(c) {
                @Override
                protected boolean locksHorizontalEdges() {
                    return false;
                }
                @Override
                protected boolean focusablePosition(int p) {
                    if (!(getAdapter() instanceof PreferenceGroupAdapter))
                        return false;
                    Preference item = ((PreferenceGroupAdapter) getAdapter()).getItem(p);
                    return item != null && !(item instanceof PreferenceCategory) && item.isEnabled()
                        && item.isSelectable();
                }
                @Override
                public View focusSearch(View focused, int direction) {
                    View item = findContainingItemView(focused);
                    int pos = item == null ? -1 : getChildAdapterPosition(item);
                    GridLayoutManager lm =
                        (GridLayoutManager) getLayoutManager();
                    if (direction == View.FOCUS_LEFT && pos >= 0 && lm.getSpanSizeLookup().getSpanIndex(pos, 1) == 0
                        && getTag() instanceof View) {
                            Object back = getTag(R.id.preview_settings_return);
                            if (back instanceof Runnable) {
                                ((Runnable) back).run();
                                View restored = getRootView().findFocus();
                                if (restored != null)
                                    return restored;
                            }
                            return (View) getTag();
                        }
                    return super.focusSearch(focused, direction);
                }
            };
        GridLayoutManager layout =
            new GridLayoutManager(c, 1);
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            public int getSpanSize(int position) {
                if (!(list.getAdapter() instanceof PreferenceGroupAdapter))
                    return 1;
                return ((PreferenceGroupAdapter) list.getAdapter()).getItem(position) instanceof PreferenceCategory ? 1
                                                                                                                    : 1;
            }
        });
        list.setLayoutManager(layout);
        list.setClipToPadding(false);
        return list;
    }

    public static void styleSwitch(SwitchCompat toggle) {
        Context context = toggle.getContext();
        Drawable thumb = new SettingsSwitchThumb(context);
        toggle.setShowText(false);
        toggle.setThumbDrawable(thumb);
        toggle.setTrackTintList(null);
        toggle.setTrackDrawable(new StandardSwitchDrawable(context, false));
        toggle.getTrackDrawable().setState(toggle.getDrawableState());
        toggle.setSplitTrack(false);
        toggle.setSwitchMinWidth(
            PreviewDialog.dp(context, StandardSwitchDrawable.WIDTH_DP));
        toggle.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
    }

    /** R128: tells a Settings switch whether its row is focused, so it shows the one focused-row look. */
    public static void focusSwitch(SwitchCompat toggle, boolean focusedRow) {
        if (toggle.getTrackDrawable() instanceof StandardSwitchDrawable)
            ((StandardSwitchDrawable) toggle.getTrackDrawable()).setOnFocusedRow(focusedRow);
        if (toggle.getThumbDrawable() instanceof SettingsSwitchThumb)
            ((SettingsSwitchThumb) toggle.getThumbDrawable()).setOnFocusedRow(focusedRow);
    }

    static void tintSwitches(View view) {
        int colour = PreviewAccent.color(view.getContext());
        ColorStateList tint = new ColorStateList(
            new int[][] {
                new int[] {
                    android.R.attr.state_checked
                }, new int[] {
                }
            }, new int[] {
                colour, 0xff738493
            });
        if (view instanceof SwitchCompat) {
            styleSwitch((SwitchCompat) view);
        } else if (view instanceof CheckBox) {
            CheckBox box = (CheckBox) view;
            box.setButtonTintList(null);
            box.setButtonDrawable(new StandardSwitchDrawable(box.getContext()));
        } else if (view instanceof CompoundButton)
            ((CompoundButton) view).setButtonTintList(tint);
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                tintSwitches(((ViewGroup) view).getChildAt(i));
    }

    private static void fitBadge(View view) {
        if (view instanceof ImageView) {
            ImageView image = (ImageView) view;
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ViewGroup.LayoutParams size = image.getLayoutParams();
            size.width = ViewGroup.LayoutParams.MATCH_PARENT;
            size.height = ViewGroup.LayoutParams.MATCH_PARENT;
            image.setLayoutParams(size);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                fitBadge(group.getChildAt(i));
        }
    }

    private static void move(PreferenceScreen root, PreferenceCategory dest, String key) {
        Preference p = root.findPreference(key);
        if (p == null || p.getParent() == dest)
            return;
        PreferenceGroup parent = p.getParent();
        if (parent != null)
            parent.removePreference(p);
        dest.addPreference(p);
    }

    public static void sidebar(PreferenceFragmentCompat fragment) {
        sidebar(fragment, null);
    }

    public static boolean enterBackup(PreferenceFragmentCompat fragment) {
        View root = fragment.getView();
        if (root == null)
            return false;
        View workspace = root.findViewWithTag("settings.workspace");
        if (workspace instanceof SettingsWorkspace) {
            ((SettingsWorkspace) workspace).open(5, "Backup");
            ((SettingsWorkspace) workspace).enter();
            return true;
        }
        View child = root.findViewWithTag("semantic:settings:section:preview_backup_restore");
        if (child == null) {
            View advanced = root.findViewWithTag("semantic:settings:category:Advanced");
            if (advanced == null)
                return false;
            advanced.performClick();
            child = root.findViewWithTag("semantic:settings:section:preview_backup_restore");
        }
        if (child == null)
            return false;
        child.requestFocus();
        child.performClick();
        return true;
    }

    public static void sidebar(PreferenceFragmentCompat fragment, BackupSettingsController backup) {
        sidebar(fragment, backup, false);
    }

    public static void sidebar(
        PreferenceFragmentCompat fragment, BackupSettingsController backup, boolean restoringBackup) {
            Context c = fragment.requireContext();
            RecyclerView list = fragment.getListView();
            ViewGroup parent = (ViewGroup) list.getParent();
            int index = parent.indexOfChild(list);
            ViewGroup.LayoutParams original = list.getLayoutParams();
            parent.removeView(list);
            LinearLayout links = new LinearLayout(c);
            links.setOrientation(LinearLayout.VERTICAL);
            ScrollView navigationScroll = new ScrollView(c);
            navigationScroll.setFillViewport(true);
            navigationScroll.setClipToPadding(true);
            navigationScroll.addView(links);
            links.setPadding(0, 0, 0, dp(fragment, 20));
            LinearLayout middle = new LinearLayout(c);
            middle.setOrientation(LinearLayout.VERTICAL);
            middle.addView(list, new LinearLayout.LayoutParams(-1, -1));
            LinearLayout overviewBody = new LinearLayout(c);
            overviewBody.setOrientation(LinearLayout.VERTICAL);
            overviewBody.setVisibility(View.GONE);
            middle.addView(overviewBody, new LinearLayout.LayoutParams(-1, -1));
            TextView help = SharedThreePanel.text(c, "", 16);
            LinearLayout helpBody = new LinearLayout(c);
            helpBody.setOrientation(LinearLayout.VERTICAL);
            SharedThreePanel.heading(helpBody, "Information");
            helpBody.addView(help);
            LinearLayout choices = new LinearLayout(c);
            choices.setOrientation(LinearLayout.VERTICAL);
            choices.setTag("settings.inline.choices");
            helpBody.addView(choices);
            ScrollView helpScroll = new ScrollView(c);
            helpScroll.addView(helpBody);
            helpScroll.setFocusable(true);
            helpScroll.setFocusableInTouchMode(true);
            EDITORS.put(activityContext(c), p -> {
                boolean providers = p.getKey() != null && p.getKey().startsWith("streaming_providers_");
                help.setMaxLines(providers ? 2 : Integer.MAX_VALUE);
                helpBody.setLayoutParams(new ScrollView.LayoutParams(-1, providers ? -1 : -2));
                choices.setLayoutParams(new LinearLayout.LayoutParams(-1, providers ? 0 : -2, providers ? 1 : 0));
                helpScroll.setFillViewport(providers);
                InlinePreferenceChoices.show(choices, p);
            });
            final View[] rememberedLeft = {
                null
            }, rememberedCentre = {
                null
            };
            SharedThreePanel split =
            new SharedThreePanel(c) {
                @Override
                public boolean dispatchKeyEvent(KeyEvent event) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN) {
                        int key = event.getKeyCode();
                        if (backup != null && backup.navigation(event))
                            return true;
                        if (backup != null && backup.hasFocus())
                            return super.dispatchKeyEvent(event);
                        if (middle.hasFocus()) {
                            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                                if (list.hasFocus() && list.dispatchKeyEvent(event))
                                    return true;
                                View focused = middle.findFocus();
                                View next = FocusSearchGuard.findNextFocus(
                                    middle, focused, key == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP : View.FOCUS_DOWN);
                                if (next != null && next != focused)
                                    next.requestFocus();
                                return true;
                            }
                            rememberedCentre[0] = middle.findFocus();
                            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                                if (rememberedLeft[0] != null)
                                    rememberedLeft[0].requestFocus();
                                return true;
                            }
                            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                helpScroll.requestFocus();
                                return true;
                            }
                        }
                        if (navigationScroll.hasFocus()
                            && (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)) {
                                ArrayList<View> controls = new ArrayList<>();
                                links.addFocusables(controls, View.FOCUS_DOWN);
                                View focused = links.findFocus();
                                int current = controls.indexOf(focused),
                                next = current + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                                if (next >= 0 && next < controls.size()) {
                                    controls.get(next).requestFocus();
                                    return true;
                                }
                                if (key == KeyEvent.KEYCODE_DPAD_DOWN)
                                    return true;
                            }
                        if (helpScroll.hasFocus()) {
                            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                                View focused = helpScroll.findFocus();
                                View next = FocusSearchGuard.findNextFocus(helpBody, focused,
                                    key == KeyEvent.KEYCODE_DPAD_UP ? View.FOCUS_UP : View.FOCUS_DOWN);
                                if (next != null && next != focused)
                                    next.requestFocus();
                                else
                                    helpScroll.smoothScrollBy(0,
                                        key == KeyEvent.KEYCODE_DPAD_UP ? -PreviewSettings.dp(fragment, 72)
                                                                        : PreviewSettings.dp(fragment, 72));
                                return true;
                            }
                            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                                if (rememberedCentre[0] == null || !rememberedCentre[0].requestFocus())
                                    focusFirst(list);
                                return true;
                            }
                            if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
                                return true;
                        }
                    }
                    return super.dispatchKeyEvent(event);
                }
            };
            split.setPadding(0, dp(fragment, 12), 0, dp(fragment, 8));
            split.panels(navigationScroll, middle, helpScroll);
            split.widths(.28f, .46f, .26f);
            if (backup != null)
                backup.attach(split, middle, helpScroll);
            final FoundationAboutWorkspace about =
                new FoundationAboutWorkspace(fragment, split, middle, helpScroll, links);
            HELP.put(activityContext(c), new WeakReference<>(help));
            parent.addView(SharedThreePanel.viewport(split), index, original);
            PreferenceScreen root = fragment.getPreferenceScreen();
            Map<Preference, Boolean> visibility = new IdentityHashMap<>();
            collectVisibility(root, visibility);
            List<TextView> parents = new ArrayList<>(), nested = new ArrayList<>();
            final TextView[] expanded = {
                null
            };
            final Runnable collapse = () -> {
                for (TextView child : nested)
                    links.removeView(child);
                nested.clear();
                expanded[0] = null;
                if (about != null)
                    about.collapseNavigation();
            };
            String requested = fragment.requireActivity().getIntent().getStringExtra("preview_settings_category");
            boolean streaming = fragment.requireActivity().getIntent().getBooleanExtra("show_streaming_settings", false);
            fragment.requireActivity().getIntent().removeExtra("preview_settings_category");
            fragment.requireActivity().getIntent().removeExtra("show_streaming_settings");
            TextView initial = null;
            for (String name : NAMES) {
                PreferenceCategory found = null;
                for (int i = 0; i < root.getPreferenceCount(); i++)
                    if (root.getPreference(i) instanceof PreferenceCategory
                        && name.contentEquals(root.getPreference(i).getTitle()))
                        found = (PreferenceCategory) root.getPreference(i);
                final PreferenceCategory category = found;
                TextView button = sidebarButton(c, name, false);
                button.setTag("semantic:settings:category:" + name);
                if (Arrays.asList("Advanced", "Integrations", "About").contains(name))
                    button.setText(name + "  ›");
                links.addView(button,
                new LinearLayout.LayoutParams(-1,
                    Math.max(dp(fragment, 32),
                        Math.round(22 * c.getResources().getDisplayMetrics().scaledDensity) + dp(fragment, 8))));
                parents.add(button);
                Runnable show = () -> {
                    if (backup != null)
                        backup.hide();
                    rememberedLeft[0] = button;
                    list.setTag(button);
                    list.setVisibility(View.VISIBLE);
                    overviewBody.setVisibility(View.GONE);
                    helpScroll.setVisibility(View.VISIBLE);
                    split.widths(.28f, .46f, .26f);
                    for (int i = 0; i < root.getPreferenceCount(); i++)
                        root.getPreference(i).setVisible(root.getPreference(i) == category);
                    if (category != null)
                        for (int k = 0; k < category.getPreferenceCount(); k++) {
                            Preference p = category.getPreference(k);
                            if (p instanceof PreferenceGroup)
                                restoreVisibility((PreferenceGroup) p, visibility);
                            p.setVisible(Boolean.TRUE.equals(visibility.get(p)) && !(p instanceof PreferenceCategory));
                        }
                    choices.removeAllViews();
                    help.setText(name + "\n\n"
                    + (name.equals("Advanced")
                            ? "Compatibility controls and local diagnostics. Change compatibility settings only when needed."
                            : name.equals("Integrations")
                            ? "Trakt, IntroDB and OpenSubtitles can be enabled independently. Saved account credentials are kept when disabled."
                            : "Select a setting to see its description."));
                    list.scrollToPosition(0);
                    if (about != null) {
                        if ("About".equals(name)) {
                            about.show(button);
                            if (expanded[0] != button)
                                about.collapseNavigation();
                        } else
                            about.hide();
                    }
                    if ("Advanced".equals(name)) {
                        list.setVisibility(View.GONE);
                        overviewBody.setVisibility(View.VISIBLE);
                        helpScroll.setVisibility(View.GONE);
                        split.widths(.28f, .72f, 0);
                        overviewBody.removeAllViews();
                        SharedThreePanel.heading(overviewBody, "Advanced");
                        overviewBody.addView(SharedThreePanel.text(c,
                        "Compatibility controls and local diagnostics\n\nThese options support devices and media requiring specific behaviour. Change compatibility settings only when needed. Expand Advanced to select a section.",
                        17));
                    }
                    if ("Integrations".equals(name)) {
                        list.setVisibility(View.GONE);
                        overviewBody.setVisibility(View.VISIBLE);
                        overviewBody.removeAllViews();
                        SharedThreePanel.heading(overviewBody, "Integrations");
                        String[] titles = {
                            "Trakt", "IntroDB", "OpenSubtitles"
                        },
                             keys = {
                                 "supernova_integration_trakt",
                                 SegmentSkippingPolicy.MASTER,
                                 "supernova_integration_opensubtitles"
                             };
                        String[] explanations = {
                            "Trakt synchronises supported viewing activity with your connected account. Disabling stops integration without removing credentials.",
                            "IntroDB supplies available intro, recap, outro and credit boundaries. Disabling preserves your segment policies.",
                            "OpenSubtitles supplies downloadable subtitles. Disabling preserves your account credentials."
                        };
                        for (int n = 0; n < titles.length; n++) {
                            final int integrationIndex = n;
                            SwitchCompat toggle = new SwitchCompat(c);
                            toggle.setShowText(false);
                            toggle.setText(titles[n]);
                            toggle.setTextColor(-1);
                            toggle.setTextSize(17);
                            toggle.setFocusable(true);
                            toggle.setChecked(PreferenceManager.getDefaultSharedPreferences(c).getBoolean(keys[n], true));
                            toggle.setBackground(SharedThreePanel.accentFocus(c));
                            toggle.setOnFocusChangeListener((v, yes) -> {
                                if (yes)
                                    help.setText(explanations[integrationIndex]);
                            });
                            toggle.setOnCheckedChangeListener((v, enabled) -> {
                                PreferenceManager.getDefaultSharedPreferences(c)
                                .edit()
                                .putBoolean(keys[integrationIndex], enabled)
                                .apply();
                                Preference model = root.findPreference(keys[integrationIndex]);
                                if (model instanceof TwoStatePreference)
                                    ((TwoStatePreference) model).setChecked(enabled);
                                for (TextView child : nested) {
                                    String tag = String.valueOf(child.getTag());
                                    if (tag.endsWith(integrationIndex == 0 ? "trakt_category"
                                            : integrationIndex == 1 ? "preview_introdb"
                                                                       : "preview_opensubtitles"))
                                        child.setVisibility(enabled ? View.VISIBLE : View.GONE);
                                }
                            });
                            overviewBody.addView(toggle, new LinearLayout.LayoutParams(-1, dp(fragment, 46)));
                            SharedThreePanel.divider(overviewBody);
                        }
                    }
                };
                Runnable toggle = () -> {
                    TransitionManager.endTransitions(links);
                    TransitionSet transition =
                    new TransitionSet()
                        .setOrdering(TransitionSet.ORDERING_TOGETHER)
                        .addTransition(new ChangeBounds())
                        .addTransition(new Fade());
                    transition.setDuration(220);
                    transition.addListener(new Transition.TransitionListener() {
                        public void onTransitionEnd(Transition finished) {
                            finished.removeListener(this);
                            View selected = rememberedLeft[0];
                            if (selected != null && selected.getParent() == links)
                                revealSidebarChild(selected, () -> rememberedLeft[0] == selected);
                        }
                        public void onTransitionStart(Transition started) {
                        }
                        public void onTransitionCancel(Transition cancelled) {
                        }
                        public void onTransitionPause(Transition paused) {
                        }
                        public void onTransitionResume(Transition resumed) {
                        }
                    });

                    TransitionManager.beginDelayedTransition(links, transition);
                    if (expanded[0] == button) {
                        collapse.run();
                        button.requestFocus();
                        return;
                    }
                    collapse.run();
                    expanded[0] = button;
                    if (about != null && "About".equals(name)) {
                        about.show(button);
                        button.requestFocus();
                        return;
                    }
                    int childIndex = links.indexOfChild(button) + 1;
                    if (category != null)
                        for (int k = 0; k < category.getPreferenceCount(); k++) {
                            Preference p = category.getPreference(k);
                            if (!(p instanceof PreferenceCategory) || !Boolean.TRUE.equals(visibility.get(p)))
                                continue;
                            String integration = "trakt_category".equals(p.getKey()) ? "supernova_integration_trakt"
                                : "preview_introdb".equals(p.getKey())
                                ? SegmentSkippingPolicy.MASTER
                                : "preview_opensubtitles".equals(p.getKey()) ? "supernova_integration_opensubtitles"
                                                                             : null;
                            if (integration != null
                                && !PreferenceManager.getDefaultSharedPreferences(c).getBoolean(integration, true))
                                continue;
                            TextView child = sidebarButton(c, String.valueOf(p.getTitle()), true);
                            child.setTag("semantic:settings:section:" + p.getKey());
                            links.addView(child, childIndex++, new LinearLayout.LayoutParams(-1, dp(fragment, 34)));
                            nested.add(child);
                            Runnable select = () -> {
                                if (backup != null)
                                    backup.hide();
                                if (about != null)
                                    about.hide();
                                for (int i = 0; i < root.getPreferenceCount(); i++)
                                    root.getPreference(i).setVisible(root.getPreference(i) == category);
                                list.setVisibility(View.VISIBLE);
                                overviewBody.setVisibility(View.GONE);
                                helpScroll.setVisibility(View.VISIBLE);
                                split.widths(.28f, .46f, .26f);
                                rememberedLeft[0] = child;
                                list.setTag(child);
                                for (int n = 0; n < category.getPreferenceCount(); n++)
                                    category.getPreference(n).setVisible(category.getPreference(n) == p);
                                restoreVisibility((PreferenceGroup) p, visibility);
                                choices.removeAllViews();
                                help.setText(String.valueOf(p.getTitle()));
                                list.scrollToPosition(0);
                                if ("preview_opensubtitles".equals(p.getKey())) {
                                    list.setVisibility(View.GONE);
                                    overviewBody.setVisibility(View.VISIBLE);
                                    new InlineOpenSubtitles(c, overviewBody, help);
                                }
                                if (backup != null && "preview_backup_restore".equals(p.getKey())) {
                                    backup.show(child);
                                }
                            };
                            child.setOnFocusChangeListener((v, yes) -> {
                                if (yes) {
                                    select.run();
                                    revealSidebarChild(v, () -> rememberedLeft[0] == v);
                                }
                            });
                            child.setOnClickListener(v -> {
                                select.run();
                                revealSidebarChild(v, () -> rememberedLeft[0] == v);
                                if (backup != null && backup.isVisible())
                                    backup.enter();
                                else if (overviewBody.getVisibility() == View.VISIBLE)
                                    focusFirstView(overviewBody);
                                else
                                    focusFirst(list);
                            });
                            child.setOnKeyListener((v, key, event) -> {
                                if (event.getAction() != KeyEvent.ACTION_DOWN)
                                    return false;
                                if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                                    if (backup != null && backup.isVisible())
                                        backup.enter();
                                    else if (overviewBody.getVisibility() == View.VISIBLE)
                                        focusFirstView(overviewBody);
                                    else
                                        focusFirst(list);
                                    return true;
                                }
                                if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                                    button.requestFocus();
                                    return true;
                                }
                                return false;
                            });
                        }
                    if (nested.isEmpty()) {
                        expanded[0] = null;
                        if (overviewBody.getVisibility() == View.VISIBLE)
                            focusFirstView(overviewBody);
                        else
                            focusFirst(list);
                    } else
                        button.requestFocus();
                };
                button.setOnFocusChangeListener((v, yes) -> {
                    if (yes) {
                        if (rememberedLeft[0] != button)
                            show.run();
                    }
                });
                button.setOnClickListener(v -> toggle.run());
                button.setOnKeyListener((v, key, event) -> {
                    if (event.getAction() != KeyEvent.ACTION_DOWN)
                        return false;
                    if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        if ("About".equals(name) || "Advanced".equals(name) || "Integrations".equals(name)) {
                            if (expanded[0] != button)
                                toggle.run();
                        } else if (overviewBody.getVisibility() == View.VISIBLE)
                            focusFirstView(overviewBody);
                        else
                            focusFirst(list);
                        return true;
                    }
                    if (key == KeyEvent.KEYCODE_DPAD_LEFT)
                        return true;
                    if (key == KeyEvent.KEYCODE_DPAD_DOWN && expanded[0] == button) {
                        if (about != null && "About".equals(name))
                            about.enter();
                        else if (!nested.isEmpty())
                            nested.get(0).requestFocus();
                        return true;
                    }
                    return false;
                });
                if (initial == null || name.equals(requested) || requested == null && streaming && name.equals("Streaming"))
                    initial = button;
            }
            OnBackPressedCallback back = new OnBackPressedCallback(false) {
                public void handleOnBackPressed() {
                    if (backup != null && backup.isVisible() && backup.back())
                        return;
                    if (about != null && about.handleBack())
                        return;
                    if (rememberedLeft[0] != null)
                        rememberedLeft[0].requestFocus();
                }
            };
            fragment.requireActivity().getOnBackPressedDispatcher().addCallback(fragment.getViewLifecycleOwner(), back);
            list.setTag(R.id.preview_settings_return, (Runnable) back::handleOnBackPressed);
            ViewTreeObserver.OnGlobalFocusChangeListener focus = (oldView, newView) -> back.setEnabled(middle.hasFocus() || helpScroll.hasFocus() || about != null && about.hasFocus()
                || backup != null && backup.hasFocus());
            split.getViewTreeObserver().addOnGlobalFocusChangeListener(focus);
            split.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                }
                @Override
                public void onViewDetachedFromWindow(View v) {
                    if (v.getViewTreeObserver().isAlive())
                        v.getViewTreeObserver().removeOnGlobalFocusChangeListener(focus);
                }
            });
            if (initial != null && !restoringBackup) {
                TextView first = initial;
                first.post(() -> {
                    first.requestFocus();
                });
            }
        }

    private static void revealSidebarChild(View child, BooleanSupplier current) {
        Runnable reveal = () -> {
            if (current.getAsBoolean() && child.isAttachedToWindow() && child.getWidth() > 0 && child.getHeight() > 0) {
                ViewParent parent = child.getParent();
                while (parent instanceof View && !(parent instanceof ScrollView))
                    parent = parent.getParent();
                if (parent instanceof ScrollView) {
                    ScrollView scroll = (ScrollView) parent;
                    ViewGroup content = (ViewGroup) scroll.getChildAt(0);
                    Rect target = new Rect(0, 0, child.getWidth(), child.getHeight());
                    content.offsetDescendantRectToMyCoords(child, target);
                    target.offset(content.getLeft(), content.getTop());
                    int position = scroll.getScrollY(), top = position + scroll.getPaddingTop(),
                        bottom = position + scroll.getHeight() - scroll.getPaddingBottom();
                    if (target.top < top)
                        position = target.top - scroll.getPaddingTop();
                    else if (target.bottom > bottom)
                        position = target.bottom - scroll.getHeight() + scroll.getPaddingBottom();
                    scroll.scrollTo(scroll.getScrollX(), Math.max(0, position));
                }
            }
        };
        child.post(reveal);
        child.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (child.getViewTreeObserver().isAlive())
                    child.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                child.post(reveal);
            }
        });
    }

    private static TextView sidebarButton(Context c, String name, boolean child) {
        TextView button = new TextView(c);
        button.setText(name);
        button.setTextSize(16);
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(PreviewDialog.dp(c, child ? 24 : 10), 0, PreviewDialog.dp(c, 10), 0);
        PreviewIcon.apply(button, name, 22);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setBackground(SharedThreePanel.accentFocus(c));
        SharedThreePanel.rowSeparator(button);
        return button;
    }

    private static Context activityContext(Context c) {
        while (c instanceof ContextWrapper && !(c instanceof Activity))
            c = ((ContextWrapper) c).getBaseContext();
        return c;
    }

    private static int dp(PreferenceFragmentCompat f, int v) {
        return PreviewDialog.dp(f.requireContext(), v);
    }
}
