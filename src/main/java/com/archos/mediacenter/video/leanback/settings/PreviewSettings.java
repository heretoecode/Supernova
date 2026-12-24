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
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.StandardSwitchDrawable;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import com.archos.mediacenter.video.utils.WhileOnScreen;
import com.archos.mediaprovider.video.NetworkAutoRefresh;
import com.archos.mediaprovider.video.NetworkScannerUtil;
import java.lang.ref.WeakReference;
import java.util.*;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.LossWarning;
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
        LossWarning.show(context, "Clear diagnostics?", "Every saved log and report on this device is deleted.",
                         List.of(), "Clear", none -> {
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
                "separate_anime_movie_show", "show_last_added_row",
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
        HomeScreenSettings.install(fragment.requireActivity(), categories.get("Home & Discovery"));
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
        ScreensaverRows.install(fragment.requireContext(), categories.get("Advanced"));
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
            HistoryClearing.ask(fragment.requireContext());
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
                 "sort_ignore_articles", "preference_display_all_files", "pref_create_remote_thumbs"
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

    public static void auditPresentation(PreferenceGroup root) {
        for (String key : new String[] {
            "separate_anime_movie_show", "show_last_added_row",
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

    private static void move(PreferenceScreen root, PreferenceCategory dest, String key) {
        Preference p = root.findPreference(key);
        if (p == null || p.getParent() == dest)
            return;
        PreferenceGroup parent = p.getParent();
        if (parent != null)
            parent.removePreference(p);
        dest.addPreference(p);
    }
}
