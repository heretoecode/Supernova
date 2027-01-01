package com.archos.mediacenter.video.leanback.settings;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.EveningMode;
import com.archos.mediacenter.video.leanback.HideSpoilers;
import com.archos.mediacenter.video.leanback.LibraryChoices;
import com.archos.mediacenter.video.leanback.PosterMarks;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver;
import com.archos.mediacenter.video.leanback.details.ThemeTune;
import com.archos.mediacenter.video.player.MainAudio;
import com.archos.mediacenter.video.player.PlayerChoices;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.player.SubtitleManager;
import com.archos.mediacenter.video.requests.Requests;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The 0.156 Settings layout (owner-approved Settings review, mock-ups docs/design/proposals/settings/01–32): which
 * tabs each page has, which settings each tab shows and in what order, and the plain-English title and one-line
 * explanation each row shows.
 *
 * Section ids stay the internal names used elsewhere (state, intents, special pages); {@link #label} gives the tab
 * text. Settings not listed are not shown (removed by the review, moved elsewhere, or waiting for their new page);
 * their saved values are untouched and backups still carry them.
 */
final class SettingsLayout {
    private SettingsLayout() {
    }

    /** Page titles on the landing tiles and in the page header (two renamed by the review). */
    static final String[] LABELS = {"Playback", "Audio & Subtitles", "Library & Home", "Where to Watch",
                                    "Appearance", "Accounts & Services", "System", "About Supernova"};

    static final String[] DESCRIPTIONS = {"How videos play, resume and skip, and how the picture is shown.",
                                          "Languages, surround sound and subtitles.",
                                          "Your library, details, Home rows and viewing history.",
                                          "Shows which of your services carry a title.",
                                          "Language of the menus and the screensaver.",
                                          "Trakt, OpenSubtitles and IntroDB.",
                                          "Backup, diagnostics and advanced options.",
                                          "Version, credits, what's new and licences."};

    private static final Map<Integer, LinkedHashMap<String, List<String>>> PAGES = new LinkedHashMap<>();
    private static final Map<String, String> TAB_LABELS = new LinkedHashMap<>();
    private static final Map<String, String[]> COPY = new LinkedHashMap<>();
    /** Action rows show their verb as plain text (page sheet, RULES §8), not ›. */
    private static final Map<String, String> VERBS = new LinkedHashMap<>();
    /** Declared before the static block below fills it (static fields initialise in order). */
    private static final Map<String, String[]> CHOICES = new LinkedHashMap<>();

    private static void page(int category, Object... sectionsAndKeys) {
        LinkedHashMap<String, List<String>> sections = new LinkedHashMap<>();
        for (int i = 0; i < sectionsAndKeys.length; i += 2)
            sections.put((String)sectionsAndKeys[i], Arrays.asList((String[])sectionsAndKeys[i + 1]));
        PAGES.put(category, sections);
    }

    /** "17:00", "17:30" … up to, but not with, the last hour; each its own value and name. */
    private static String[] halfHours(int from, int to) {
        String[] times = new String[(to - from) * 4];
        for (int i = 0; i < times.length; i++) {
            int half = from * 2 + i / 2;
            times[i] = String.format(java.util.Locale.ROOT, "%02d:%02d", half / 2 % 24, half % 2 * 30);
        }
        return times;
    }

    private static void copy(String key, String title, String description) {
        COPY.put(key, new String[] {title, description});
    }

    /**
     * The seven tabs of the 0.158 Settings page (page sheet docs/design/pages/SETTINGS.md; owner, 14 and 19 Nov
     * 2026): Playback · Audio · Subtitles · Library · Services · System · About. Each tab shows its sections one under
     * the other with a heading each. Category 6 is no longer a tab; About keeps category 7.
     */
    static final int[] TABS = {0, 1, 2, 3, 4, 5, 7};
    static final String[] TAB_NAMES = {"Playback", "Audio", "Subtitles", "Library", "Services", "System", "About"};
    static final String[] TAB_ICONS = {"play", "audio", "sub", "library", "streaming", "settings.gear", "info"};

    static {
        page(0,
             "General", new String[] {"hide_controls_on_pause", "seek_preview_mode", PlayerChoices.END_TIME,
                                      PlayerChoices.JUMP_BACK, PlayerChoices.JUMP_FORWARD, PlayWhichCopy.WHICH,
                                      "allow_3rd_party_player"},
             // "display_resume_box" is NOVA's resume button on its old main screen, which Supernova's Home doesn't
             // have, so it is not shown; "When a video was started" is Supernova's own Ask · Resume · Start over.
             "Resume", new String[] {"supernova_resume_choice", "supernova_save_resume",
                                     com.archos.mediacenter.video.player.StartEarlier.KEY,
                                     PlayerChoices.WATCHED_AT},
             "Up Next", new String[] {PlayerChoices.NEXT_BY_ITSELF, PlayerChoices.NEXT_CARD,
                                      PlayerChoices.NEXT_BEFORE},
             "Skipping", new String[] {"supernova_segment_enabled", "supernova_segment_intro",
                                       "supernova_segment_recap", "supernova_segment_preview",
                                       "supernova_segment_outro", "supernova_segment_credits",
                                       SegmentSkippingPolicy.FILMS, "supernova_segment_film_intro",
                                       "supernova_segment_film_recap", "supernova_segment_film_preview",
                                       "supernova_segment_film_outro", "supernova_segment_film_credits"},
             // No Advanced section (owner, 2 Dec): its rows move to the tab they belong to.
             "Picture", new String[] {"supernova_match_frame_rate", PlayerChoices.RATE_PAUSE,
                                      PlayerChoices.PICTURE_FORMAT, "dolby_vision_mode", "player_projector_mode_key",
                                      "force_software_decoding", "dec_choice", "stream_max_iframe_size"},
             "Streaming", new String[] {"stream_buffer_size", "parser_sync_mode"});
        page(1,
             "Language", new String[] {"favAudioLang", "prefer_original_audio_track", MainAudio.KEY},
             "TV Show Pages", new String[] {ThemeTune.KEY},
             "Sound", new String[] {"force_audio_passthrough_multiple", "player_spatialization_enabled",
                                    "audio_decoder_choice", "audio_interface_choice",
                                    "supernova_pcm_speed_engine", "enable_downmix_androidtv",
                                    "enable_dynamic_audio_delay"});
        page(2,
             "When To Show", new String[] {"preview_subtitles_by_default", "subtitles_show_full_for_local_audio",
                                           com.archos.mediacenter.video.player.ForeignPartsOverlay.KEY,
                                           com.archos.mediacenter.video.player.HearingSubtitles.KEY},
             "Languages", new String[] {"favSubLang", "languages_list"},
             // `05c`: OpenSubtitles is the first row of Downloading (signed out › `05b`, signed in › its panel).
             "Downloading", new String[] {InlineOpenSubtitles.KEY, "supernova_subtitle_discovery",
                                          "supernova_subtitle_season_prefetch"},
             "Default Appearance", new String[] {"subtitle_default_font", "subtitle_fonts_folder_uri",
                                                 "subtitle_use_margins", SubtitleManager.KEY_RISE,
                                                 SubtitleManager.KEY_GENTLE, SubtitleManager.KEY_MY_STYLE, "codepage"});
        page(3,
             "Library Pages", LibraryPagesRows.keys(),
             "Your Library", new String[] {"sort_ignore_articles", "pref_create_remote_thumbs", HideSpoilers.KEY,
                                          LibraryChoices.HIDE_RATINGS, LibraryChoices.AGE_RATINGS, PosterMarks.ROW},
             "Home Rows", new String[] {LibraryChoices.CONTINUE_OPENS, LibraryChoices.CONTINUE_PICTURE,
                                        LibraryChoices.CONTINUE_DROP, LibraryChoices.RECENT_UNWATCHED},
             "Evening Mode", new String[] {EveningMode.KEY, EveningMode.FROM, EveningMode.UNTIL,
                                           EveningMode.STRENGTH},
             // Scanning rules (owner, approved 4 Dec; `scanning-rules/tv/01`): Look for new videos moves here.
             "Finding Videos", new String[] {com.archos.mediacenter.video.scanning.LookForNewVideos.KEY,
                                             com.archos.mediaprovider.video.ScanRules.WATCH_DEVICE,
                                             com.archos.mediaprovider.video.ScanRules.SKIP_SMALL,
                                             com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS},
             "Details", new String[] {"enable_auto_scrap_key", "favScraperLang", "network_nfo_parse",
                                      "nfo_export_auto", "export_manual_prefkey"},
             "Home Hero", new String[] {"preview_featured_recent", "preview_featured_trending",
                                        "preview_featured_popular", "preview_featured_because",
                                        "preview_featured_interval"},
             "Shield Home Screen", new String[] {HomeScreen.ON, HomeScreen.PLAY_NEXT, HomeScreen.ROWS,
                                                 HomeScreen.FOR},
             "Viewing History", new String[] {"supernova_track_viewing_history", "supernova_clear_history",
                                              "supernova_keep_search_history", "supernova_clear_search_history"});
        page(4,
             // R135 (owner, 12 Dec): the JustWatch credit is a plain line under Where to watch.
             "Where To Watch", new String[] {"streaming_enabled", "streaming_country",
                                             "streaming_providers_{country}", "(JustWatch)"},
             "Trakt", new String[] {"trakt_signin", "trakt_live_scrobbling", "trakt_sync_resume", "trakt_getfull",
                                    "trakt_force_push", "trakt_force_pull", "trakt_wipe"},
             // #363 (owner, approved 1 Jan 2027; `discover-request-v1/tv/10`, `ideas-v1/tv/06`).
             "Requests", new String[] {Requests.SEERR, Requests.IN_SEARCH, Requests.DISCOVER,
                                       Requests.MISSING_EPISODES, Requests.MISSING_FILMS},
             "Coming To Your Library", new String[] {Requests.COMING, Requests.COMING_DAYS},
             "Sonarr And Radarr", new String[] {Requests.SONARR, Requests.RADARR, Requests.TELL,
                                                Requests.SPACE_SAVER, Requests.REMOVE_WATCHED},
             "Ratings", new String[] {"omdb_api_key"});
        page(5,
             "General", new String[] {"ui_lang"},
             "Screensaver", new String[] {Screensaver.OPEN, Screensaver.SHOWS, Screensaver.EVERY,
                                          Screensaver.WORDS},
             "Backup", new String[] {"supernova_backup_what", AutoBackup.KEY, "supernova_backups_folder",
                                     "supernova_backup_now", "supernova_restore"},
             "Diagnostics", new String[] {"supernova_diagnostic_logging", Diagnostics.KEEP_WEEKS,
                                          "export_diagnostic_report", "supernova_diagnostic_clear",
                                          "supernova_streaming_links_test"});

        TAB_LABELS.put("Backup & restore", "Backup");
        TAB_LABELS.put("Resume & Progress", "Resume");
        TAB_LABELS.put("Video & Display", "Picture");
        TAB_LABELS.put("Audio output & tracks", "Audio");
        TAB_LABELS.put("Library & metadata", "Details");
        TAB_LABELS.put("Watch history", "History");
        TAB_LABELS.put("Streaming services", "Where to Watch");
        TAB_LABELS.put("Interface & theme", "Appearance");
        TAB_LABELS.put("Service integrations", "Services");
        TAB_LABELS.put("Backup & restore", "Backup");
        TAB_LABELS.put("Subtitle style", "Style");

        copy("hide_controls_on_pause", "Hide controls when paused",
             "Only the picture shows while you pause");
        copy("allow_3rd_party_player", "Open videos in another player",
             "Play shows your other players to choose from");
        copy("supernova_segment_intro", "Intro", "Opening titles and theme tune");
        copy("supernova_segment_recap", "Recap", "“Previously on…”");
        copy("supernova_segment_preview", "Preview", "Scenes from the next episode");
        copy("supernova_segment_outro", "Outro", "Closing scene after the story ends");
        copy("supernova_segment_credits", "Credits", "End credits. Safe skip never cuts a scene after them");
        copy("favAudioLang", "Preferred audio language", "Chosen first when a file has several");
        copy("prefer_original_audio_track", "Prefer the original language",
             "Original audio first when there is one");
        copy("force_audio_passthrough_multiple", "Surround sound",
             "Passthrough sends it to your amplifier as it is");
        copy("player_spatialization_enabled", "Virtual surround",
             "Surround on stereo speakers or headphones");
        copy("preview_subtitles_by_default", "Show subtitles", "Forced only: signs and lines in another language");
        choices("preview_subtitles_by_default", "off", "Off", "forced", "Forced only", "always", "Always");
        copy(LibraryChoices.HIDE_RATINGS, "Hide ratings until watched", "");
        copy(LibraryChoices.AGE_RATINGS, "Age ratings", "The badge on cards and pages");
        copy(PosterMarks.ROW, "Marks on posters", "");
        copy(LibraryPagesRows.ADD, "Add a page", "Up to four of your own, each with its own folders, tags or genres");
        copy(LibraryChoices.CONTINUE_OPENS, "OK on Continue Watching", "");
        choices(LibraryChoices.CONTINUE_OPENS, LibraryChoices.PLAYS, "Plays", LibraryChoices.DETAILS, "Opens Details");
        copy(LibraryChoices.CONTINUE_PICTURE, "Continue Watching picture", "");
        choices(LibraryChoices.CONTINUE_PICTURE, LibraryChoices.STILL, "Episode still",
                LibraryChoices.SHOW, "Show artwork");
        copy(LibraryChoices.CONTINUE_DROP, "Drop titles untouched for",
             "From Continue Watching only; nothing is deleted");
        choices(LibraryChoices.CONTINUE_DROP, "0", "Never", "3", "3 months", "6", "6 months", "12", "12 months");
        copy(LibraryChoices.RECENT_UNWATCHED, "Hide watched titles in Recently Added", "");
        copy(EveningMode.KEY, "Evening mode", "Warmer, dimmer pages in the evening; films stay as they are");
        copy(EveningMode.FROM, "From", "");
        CHOICES.put(EveningMode.FROM, halfHours(17, 26));
        copy(EveningMode.UNTIL, "Until", "");
        CHOICES.put(EveningMode.UNTIL, halfHours(4, 11));
        copy(EveningMode.STRENGTH, "Strength", "");
        choices(EveningMode.STRENGTH, EveningMode.GENTLE, "Gentle", EveningMode.MEDIUM, "Medium",
                EveningMode.STRONG, "Strong");
        copy(MainAudio.KEY, "Never pick commentary or audio description", "You can still choose them in the player");
        copy(ThemeTune.KEY, "Theme music", "The theme.mp3 in the show’s folder, softly, while its page is open");
        choices(ThemeTune.KEY, ThemeTune.OFF, "Off", ThemeTune.QUIET, "Quiet", ThemeTune.NORMAL, "Normal");
        copy(SubtitleManager.KEY_RISE, "Move up out of the controls’ way", "Rise while the player’s controls show");
        copy(SubtitleManager.KEY_GENTLE, "Gentler in HDR",
             "About 70% bright with a soft shadow during HDR and Dolby Vision");
        copy(SubtitleManager.KEY_MY_STYLE, "Use my style for styled subtitles",
             "Ignore ASS/SSA fonts, colours and positions");
        copy("favSubLang", "Preferred subtitle language", "Chosen first when a file has several");
        copy("languages_list", "Languages to search online", "Asked for when you download");
        copy("supernova_subtitle_season_prefetch", "Prepare subtitles for the next episodes",
             "Looks them up ahead of time while you watch a series");
        copy("supernova_subtitle_discovery", "Find subtitles when none are included",
             "Looks online when the file has none");
        copy("subtitle_fonts_folder_uri", "Custom fonts folder",
             "Your own fonts for subtitles");
        copy("sort_ignore_articles", "Ignore “The” and “A” when sorting", "“The Batman” sorts under B");
        copy("enable_auto_scrap_key", "Find details automatically",
             "Titles, pictures and cast from TMDB");
        copy("favScraperLang", "Details language", "Titles and descriptions in this language");
        copy("network_nfo_parse", "Use .nfo files", "Details saved beside your videos come first");
        copy("nfo_export_auto", "Save details as .nfo files",
             "Writes them next to your files so other apps can use them");
        copy("pref_create_remote_thumbs", "Make thumbnails for network videos",
             "A still from the video when there is no artwork");
        copy("preview_home_editor", "Customise Home…", "Add, hide, move and edit rows; manage Watch Next");
        copy("supernova_track_viewing_history", "Keep viewing history",
             "Where you stopped and what you have watched");
        copy("supernova_clear_history", "Clear viewing history",
             "Your library and files are kept");
        copy("supernova_keep_search_history", "Keep search history",
             "Off: nothing is kept and Recent searches is hidden");
        copy("supernova_clear_search_history", "Clear search history",
             "Removes your recent searches. Your library is kept");
        copy("streaming_enabled", "Show where to watch",
             "Off removes every streaming button and row");
        copy("streaming_country", "Country", "Which services are offered where you are");
        copy("streaming_providers_{country}", "Your services", "Shown first, in your order");
        copy("streaming_preferred_{country}", "Show first",
             "Listed first when a title is on several of your services");
        copy("ui_lang", "Interface language", "The words in Supernova");
        copy("trakt_live_scrobbling", "Scrobble while watching", "Trakt shows what you are watching now");
        copy("trakt_sync_resume", "Sync resume points", "Carry on where you stopped on another device");
        copy("trakt_getfull", "Sync your library to Trakt", "Your films and shows appear in your Trakt collection");
        copy("trakt_wipe", "Remove Supernova’s data from Trakt",
             "Asks first");
        copy("export_diagnostic_report", "Save a diagnostic report",
             "A ZIP of everything Supernova has recorded, saved in Download › Supernova › Diagnostics; never "
                 + "your passwords");
        copy("seek_preview_mode", "Seek preview",
             "Off, the chapter's picture, or the nearest frame, above the seek bar while you skip");
        copy("supernova_diagnostic_logging", "Diagnostic logging", "Records what happens so problems can be found");
        // 0.158 page sheet wording (SETTINGS.md).
        copy("supernova_segment_enabled", "Look up skip times online",
             "TheIntroDB and IntroDB, when the file doesn’t mark its parts");
        copy("display_resume_box", "When a video was started", "What Play does on a video you have started");
        copy("supernova_save_resume", "Remember where you stopped", "On this device and on network files");
        copy("supernova_subtitle_season_prefetch", "Have subtitles ready",
             "Fetched while a video prepares, and for the next two episodes");
        copy("sort_ignore_articles", "Ignore “The” and “A” when sorting", "Sort titles rebuild by themselves");
        copy("pref_create_remote_thumbs", "Make thumbnails for network videos",
             "A still from the video when there is no artwork");
        copy("supernova_pcm_speed_engine", "Sound when speed changes", "Sonic keeps voices natural");
        copy("enable_downmix_androidtv", "Stereo downmix", "Surround squeezed into two speakers");
        copy("player_projector_mode_key", "Projector mode", "Mirrors the picture for rear projection");
        // 0.158.5: every row's wording checked against the page sheet (SETTINGS.md, owner 19 Nov 2026).
        copy("supernova_resume_choice", "When a video was started", "What Play does on a video you have started");
        copy("supernova_subtitle_season_prefetch", "Have subtitles ready",
             "Fetched while a video prepares, and for the next two episodes");
        copy("supernova_match_frame_rate", "Match the video’s frame rate",
             "The TV changes to each film’s frame rate, so camera pans don’t judder");
        copy("dolby_vision_mode", "Dolby Vision", "When the TV and the file both have it");
        copy("audio_decoder_choice", "Audio decoder", "Leave on Automatic unless a file has no sound");
        copy("subtitles_show_full_for_local_audio", "Full subtitles when the audio is in your language",
             "Shows every line, not only signs and songs");
        copy("subtitle_default_font", "Font", "Used for plain subtitles");
        copy("subtitle_use_margins", "Use the black bars", "Subtitles sit in the bars under a wide film");
        copy("codepage", "Text encoding", "Only for old files whose letters look wrong");
        copy("nfo_export_auto", "Write .nfo files for new titles",
             "Saves details beside each new video");
        copy("export_manual_prefkey", "Write .nfo files for the whole library",
             "Once, for every title you have");
        copy("preview_featured_recent", "Recently added", "In the Home hero");
        copy("preview_featured_trending", "Trending on Trakt", "In the Home hero");
        copy("preview_featured_popular", "Popular on Trakt", "In the Home hero");
        copy("preview_featured_because", "Because you watched", "In the Home hero");
        copy("preview_featured_interval", "Change every", "Titles you have started leave the hero");
        copy(HomeScreen.ON, "Supernova on the home screen", "Your rows and titles on the Shield's own home screen");
        copy(HomeScreen.PLAY_NEXT, "Continue Watching in Play Next",
             "Titles you've started join the Shield's Play Next row; OK carries on playing");
        copy(HomeScreen.ROWS, "Rows on the home screen",
             "Which of your Home rows appear; OK on a title opens its Details");
        copy(HomeScreen.FOR, "Rows for", "With more than one person: whose rows and Play Next show");
        copy(com.archos.mediacenter.video.scanning.LookForNewVideos.KEY, "Look for new videos",
             "Plugging in a drive or Scan library always looks at once");
        copy(com.archos.mediaprovider.video.ScanRules.WATCH_DEVICE, "Watch this device",
             "Looks when a video is copied on, never for Supernova's own files");
        copy(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL, "Skip small files", "Keeps samples and trailers out");
        copy(com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS, "Skip folders named",
             "On every drive and connection");
        copy(com.archos.mediacenter.video.player.StartEarlier.KEY, "Go back a little",
             "Videos resume a little earlier");
        copy(InlineOpenSubtitles.KEY, "OpenSubtitles", "Where subtitles are downloaded from");
        copy("trakt_signin", "Trakt", "Your watched history and lists");
        copy("trakt_force_push", "Send everything to Trakt again", "Fixes Trakt when it has missed something");
        copy("trakt_force_pull", "Fetch everything from Trakt again", "Fixes Supernova when it has missed something");
        copy("omdb_api_key", "OMDb ratings key", "For Rotten Tomatoes and Metacritic scores");
        copy(Screensaver.OPEN, "Supernova screensaver",
             "Your library's pictures when the TV is idle; choose it in Android's settings");
        copy(Screensaver.SHOWS, "Shows", "Pictures from these titles");
        copy(Screensaver.EVERY, "Change picture every", "With a slow drift and a cross-fade");
        copy(Screensaver.WORDS, "Show the title and clock", "Small, in the bottom corners");
        copy("supernova_backup_what", "What to back up", "Everything, settings only, or pick the parts");
        copy(com.archos.mediacenter.video.player.ForeignPartsOverlay.KEY, "Also translate other languages · Experimental",
             "Shows a foreign-parts subtitle file beside the video together with your subtitles");
        copy(com.archos.mediacenter.video.player.HearingSubtitles.KEY, "Subtitles for the hard of hearing",
             "SDH: with sounds and speaker names");
        copy(HideSpoilers.KEY, "Hide spoilers", "Blur pictures and hide descriptions of episodes you haven't seen");
        copy(AutoBackup.KEY, "Back up automatically", "Keeps the last five; your own backups are never removed");
        copy("supernova_backups_folder", "Backups folder", "Restore lists the backups in this folder");
        copy("supernova_backup_now", "Back up now", "Saves a backup in the backups folder");
        copy("supernova_restore", "Restore", "Puts a backup back in place");
        copy(Diagnostics.KEEP_WEEKS, "Keep diagnostics for", "Older records are removed by themselves");
        copy("supernova_diagnostic_clear", "Clear diagnostics", "Asks first");
        copy("force_software_decoding", "Force software decoding", "Only if a video shows the wrong colours or freezes");
        copy("dec_choice", "Video decoder", "Leave on Automatic");
        copy("parser_sync_mode", "Parser synchronisation", "Relaxed helps damaged files keep playing");
        copy("stream_buffer_size", "Stream buffer",
             "Larger rides out slow networks, starts later");
        copy("stream_max_iframe_size", "Max I-frame size", "Only for very high bit-rate files");
        copy("audio_interface_choice", "Audio interface", "Change only if sound drops out");
        copy("enable_dynamic_audio_delay", "Automatic audio delay", "Lines sound up with the picture on this TV");

        VERBS.put("export_diagnostic_report", "Save");
        VERBS.put("supernova_backup_now", "Back up");
        VERBS.put(Screensaver.OPEN, "Open Android settings   ›");
        VERBS.put("supernova_backups_folder", "Change");
        VERBS.put("supernova_diagnostic_clear", "Clear");
        VERBS.put("supernova_clear_history", "Clear");
        VERBS.put("supernova_clear_search_history", "Clear");
        VERBS.put("trakt_force_push", "Send");
        VERBS.put("trakt_force_pull", "Fetch");
        VERBS.put("trakt_wipe", "Remove");
        VERBS.put("export_manual_prefkey", "Write");

        copy(Requests.SEERR, "Seerr", "");
        copy(Requests.IN_SEARCH, "Titles not in your library in Search",
             "With Request; off shows only your library");
        copy(Requests.DISCOVER, "Discover on Search", "Trending, Popular and Coming Soon before you type");
        copy(Requests.MISSING_EPISODES, "Missing episodes and seasons",
             "Shown greyed on a show's Episodes, with Request");
        copy(Requests.MISSING_FILMS, "Missing films in a collection", "On More Like This, with Request");
        copy(Requests.COMING, "Row on Home", "Upcoming episodes and what you've requested");
        copy(Requests.COMING_DAYS, "How far ahead", "");
        copy(Requests.SONARR, "Sonarr", "");
        copy(Requests.RADARR, "Radarr", "");
        copy(Requests.TELL, "When I remove a title", "What Sonarr and Radarr are told");
        copy(Requests.SPACE_SAVER, "Space Saver", "Offer to remove what you've watched");
        copy(Requests.REMOVE_WATCHED, "Remove watched titles by themselves",
             "Only titles every user has finished");

        // #367 (owner, approved 1 Jan 2027; `finer-settings-v1/tv/01`).
        copy(PlayerChoices.END_TIME, "Show end time", "“Ends 22:41” beside the time in the player");
        copy(PlayerChoices.JUMP_BACK, "Jump back", "Left in the player");
        copy(PlayerChoices.JUMP_FORWARD, "Jump forward", "Right in the player");
        copy(PlayWhichCopy.WHICH, "Which version plays", "For a title with more than one version");
        copy(PlayerChoices.WATCHED_AT, "Counts as watched at", "Then it leaves Continue Watching");
        copy(PlayerChoices.NEXT_BY_ITSELF, "Play the next episode", "By itself when one ends");
        copy(PlayerChoices.NEXT_CARD, "Up Next card", "The next episode, offered as the credits roll");
        copy(PlayerChoices.NEXT_BEFORE, "Show it before the end", "When the credits aren’t known");
        copy(SegmentSkippingPolicy.FILMS, "Separate rules for films", "Films get their own Intro … Credits choices");
        copy("supernova_segment_film_intro", "Films · Intro", "Opening titles");
        copy("supernova_segment_film_recap", "Films · Recap", "The story so far");
        copy("supernova_segment_film_preview", "Films · Preview", "Scenes from the next film");
        copy("supernova_segment_film_outro", "Films · Outro", "Closing scene after the story ends");
        copy("supernova_segment_film_credits", "Films · Credits",
             "End credits. Safe skip never cuts a scene after them");
        copy(PlayerChoices.RATE_PAUSE, "Pause while the TV switches",
             "So the first seconds aren’t lost while the TV re-syncs");
        copy(PlayerChoices.PICTURE_FORMAT, "Picture format",
             "A change in the player is remembered for that film or show");

        // Choice names from the page sheet, value → name, in the sheet's order (values kept, names only).
        choices("supernova_segment_{type}", "NORMAL", "Off", "PROMPT", "Show button", "COUNT",
                "Skip after 5 seconds", "AUTO", "Skip", "SMART", "Skip when binge-watching");
        choices("supernova_segment_film_{type}", "NORMAL", "Off", "PROMPT", "Show button", "COUNT",
                "Skip after 5 seconds", "AUTO", "Skip");
        for (String jump : new String[] {PlayerChoices.JUMP_BACK, PlayerChoices.JUMP_FORWARD})
            choices(jump, "10", "10 seconds", "15", "15 seconds", "30", "30 seconds", "60", "60 seconds");
        choices(PlayWhichCopy.WHICH, PlayWhichCopy.ASK, "Ask every time", PlayWhichCopy.BEST, "Best for this TV",
                PlayWhichCopy.PER_SHOW, "Remember per show");
        choices(PlayerChoices.WATCHED_AT, "85", "85%", "90", "90%", "95", "95%", PlayerChoices.AT_THE_CREDITS,
                "When the credits start");
        choices(PlayerChoices.NEXT_BEFORE, "10", "10 seconds", "20", "20 seconds", "30", "30 seconds", "60",
                "60 seconds");
        choices(PlayerChoices.RATE_PAUSE, "0", "Off", "1", "1 second", "2", "2 seconds", "3", "3 seconds");
        choices(PlayerChoices.PICTURE_FORMAT, PlayerChoices.NORMAL, "Normal", PlayerChoices.ZOOM, "Zoom",
                PlayerChoices.STRETCH, "Stretch");
        choices("dolby_vision_mode", "auto", "Automatic", "force", "Always", "off", "Off");
        choices("audio_decoder_choice", "0", "Automatic", "2", "Hardware", "1", "Software");
        choices("dec_choice", "0", "Automatic", "4", "Hardware", "1", "Software", "-1", "Android");
        choices("parser_sync_mode", "0", "Timestamps", "1", "Samples");
        choices("stream_buffer_size", "24", "Standard", "48", "Large", "96", "Extra large");
        choices("audio_interface_choice", "0", "Automatic", "1", "AudioTrack", "2", "OpenSL");
        choices("supernova_pcm_speed_engine", "2", "FFmpeg", "3", "Sonic");
        choices(Requests.COMING_DAYS, "3", "3 days", "7", "7 days", "14", "14 days", "30", "30 days");
        choices(Requests.TELL, Requests.TELL_STOP, "Stop looking for it", Requests.TELL_NOTHING, "Nothing",
                Requests.TELL_ASK, "Ask");
        choices(Requests.SPACE_SAVER, Requests.SPACE_AT_THE_END, "At the end", Requests.SPACE_IN_CARE,
                "In Library Care only", Requests.SPACE_OFF, "Off");
        choices(Requests.REMOVE_WATCHED, Requests.NEVER, "Never", "7", "After 7 days", "30", "After 30 days", "90",
                "After 90 days");
        choices("force_audio_passthrough_multiple", "0", "Off", "1", "Passthrough", "2", "Via Android", "3",
                "Convert to AC3");
    }

    /** Every row has its own icon (page sheet "Whole page"; `settings-v3/tv/01`–`20`; P79). */
    private static final Map<String, String> ICONS = new LinkedHashMap<>();

    static {
        ICONS.put("hide_controls_on_pause", "pause");
        ICONS.put("seek_preview_mode", "film");
        ICONS.put("allow_3rd_party_player", "external");
        ICONS.put("supernova_resume_choice", "resume");
        ICONS.put("supernova_save_resume", "bookmark");
        ICONS.put(com.archos.mediacenter.video.player.StartEarlier.KEY, "history");
        ICONS.put("supernova_segment_enabled", "search");
        ICONS.put("supernova_segment_intro", "play");
        ICONS.put("supernova_segment_recap", "history");
        ICONS.put("supernova_segment_preview", "eye");
        ICONS.put("supernova_segment_outro", "next");
        ICONS.put("supernova_segment_credits", "formatting");
        ICONS.put("supernova_match_frame_rate", "health");
        ICONS.put("dolby_vision_mode", "tv");
        ICONS.put("player_projector_mode_key", "size");
        ICONS.put("force_software_decoding", "cog");
        ICONS.put("dec_choice", "chart");
        ICONS.put("stream_max_iframe_size", "size");
        ICONS.put("stream_buffer_size", "cloud");
        ICONS.put("parser_sync_mode", "settings.nodes");
        ICONS.put("favAudioLang", "language");
        ICONS.put("prefer_original_audio_track", "audio");
        ICONS.put("force_audio_passthrough_multiple", "audio");
        ICONS.put("player_spatialization_enabled", "space");
        ICONS.put("audio_decoder_choice", "chart");
        ICONS.put("audio_interface_choice", "integration");
        ICONS.put("supernova_pcm_speed_engine", "voice");
        ICONS.put("enable_downmix_androidtv", "tray");
        ICONS.put("enable_dynamic_audio_delay", "history");
        ICONS.put("preview_subtitles_by_default", "sub");
        ICONS.put("subtitles_show_full_for_local_audio", "sub");
        ICONS.put(com.archos.mediacenter.video.player.ForeignPartsOverlay.KEY, "language");
        ICONS.put("favSubLang", "language");
        ICONS.put("languages_list", "search");
        ICONS.put("supernova_subtitle_discovery", "search");
        ICONS.put("supernova_subtitle_season_prefetch", "save");
        ICONS.put("subtitle_default_font", "formatting");
        ICONS.put("subtitle_fonts_folder_uri", "folder");
        ICONS.put("subtitle_use_margins", "size");
        ICONS.put("codepage", "spelling");
        ICONS.put(LibraryChoices.HIDE_RATINGS, "star");
        ICONS.put(LibraryChoices.AGE_RATINGS, "shield");
        ICONS.put(PosterMarks.ROW, "done");
        ICONS.put(LibraryPagesRows.ADD, "plus");
        ICONS.put(LibraryChoices.CONTINUE_OPENS, "play");
        ICONS.put(LibraryChoices.CONTINUE_PICTURE, "picture");
        ICONS.put(LibraryChoices.CONTINUE_DROP, "stopwatch");
        ICONS.put(LibraryChoices.RECENT_UNWATCHED, "date");
        ICONS.put(EveningMode.KEY, "moon");
        ICONS.put(EveningMode.FROM, "clock");
        ICONS.put(EveningMode.UNTIL, "sun");
        ICONS.put(EveningMode.STRENGTH, "gauge");
        ICONS.put(MainAudio.KEY, "speaker");
        ICONS.put(ThemeTune.KEY, "audio");
        ICONS.put(SubtitleManager.KEY_RISE, "trending");
        ICONS.put(SubtitleManager.KEY_GENTLE, "sparkle");
        ICONS.put(SubtitleManager.KEY_MY_STYLE, "edit");
        ICONS.put("sort_ignore_articles", "spelling");
        ICONS.put("pref_create_remote_thumbs", "film");
        ICONS.put(com.archos.mediacenter.video.scanning.LookForNewVideos.KEY, "scan");
        ICONS.put(com.archos.mediacenter.video.player.HearingSubtitles.KEY, "ear-off");
        ICONS.put(HideSpoilers.KEY, "eye-off");
        ICONS.put(com.archos.mediaprovider.video.ScanRules.WATCH_DEVICE, "tv");
        ICONS.put(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL, "video-file");
        ICONS.put(com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS, "folder");
        ICONS.put("enable_auto_scrap_key", "search");
        ICONS.put("favScraperLang", "language");
        ICONS.put("network_nfo_parse", "file");
        ICONS.put("nfo_export_auto", "save");
        ICONS.put("export_manual_prefkey", "files");
        ICONS.put(HomeScreen.ON, "tv");
        ICONS.put(HomeScreen.PLAY_NEXT, "play");
        ICONS.put(HomeScreen.ROWS, "layers");
        ICONS.put(HomeScreen.FOR, "person");
        ICONS.put("preview_featured_recent", "plus");
        ICONS.put("preview_featured_trending", "chart");
        ICONS.put("preview_featured_popular", "trophy");
        ICONS.put("preview_featured_because", "recommendation");
        ICONS.put("preview_featured_interval", "history");
        ICONS.put("supernova_track_viewing_history", "history");
        ICONS.put("supernova_clear_history", "discard");
        ICONS.put("supernova_keep_search_history", "search");
        ICONS.put("supernova_clear_search_history", "discard");
        ICONS.put("streaming_enabled", "streaming");
        ICONS.put("streaming_country", "language");
        ICONS.put("streaming_providers_{country}", "tv");
        ICONS.put("trakt_signin", "people");
        ICONS.put(InlineOpenSubtitles.KEY, "download");
        ICONS.put("trakt_live_scrobbling", "play");
        ICONS.put("trakt_sync_resume", "bookmark");
        ICONS.put("trakt_getfull", "library");
        ICONS.put("trakt_force_push", "arrow-up");
        ICONS.put("trakt_force_pull", "arrow-down");
        ICONS.put("trakt_wipe", "discard");
        ICONS.put(Requests.SEERR, "server");
        ICONS.put(Requests.IN_SEARCH, "search");
        ICONS.put(Requests.DISCOVER, "sparkle");
        ICONS.put(Requests.MISSING_EPISODES, "tv");
        ICONS.put(Requests.MISSING_FILMS, "layers");
        ICONS.put(Requests.COMING, "home");
        ICONS.put(Requests.COMING_DAYS, "date");
        ICONS.put(Requests.SONARR, "tv");
        ICONS.put(Requests.RADARR, "film");
        ICONS.put(Requests.TELL, "delete");
        ICONS.put(Requests.SPACE_SAVER, "hard drive");
        ICONS.put(Requests.REMOVE_WATCHED, "clock");
        ICONS.put(PlayerChoices.END_TIME, "clock");
        ICONS.put(PlayerChoices.JUMP_BACK, "restart");
        ICONS.put(PlayerChoices.JUMP_FORWARD, "skip");
        ICONS.put(PlayWhichCopy.WHICH, "layers");
        ICONS.put(PlayerChoices.WATCHED_AT, "done");
        ICONS.put(PlayerChoices.NEXT_BY_ITSELF, "play");
        ICONS.put(PlayerChoices.NEXT_CARD, "tv");
        ICONS.put(PlayerChoices.NEXT_BEFORE, "stopwatch");
        ICONS.put(SegmentSkippingPolicy.FILMS, "film");
        ICONS.put("supernova_segment_film_intro", "play");
        ICONS.put("supernova_segment_film_recap", "history");
        ICONS.put("supernova_segment_film_preview", "eye");
        ICONS.put("supernova_segment_film_outro", "next");
        ICONS.put("supernova_segment_film_credits", "formatting");
        ICONS.put(PlayerChoices.RATE_PAUSE, "pause");
        ICONS.put(PlayerChoices.PICTURE_FORMAT, "picture");
        ICONS.put("omdb_api_key", "trophy");
        ICONS.put("ui_lang", "language");
        ICONS.put(Screensaver.OPEN, "picture");
        ICONS.put(Screensaver.SHOWS, "film");
        ICONS.put(Screensaver.EVERY, "stopwatch");
        ICONS.put(Screensaver.WORDS, "clock");
        ICONS.put("supernova_backup_what", "select");
        ICONS.put(AutoBackup.KEY, "history");
        ICONS.put("supernova_backups_folder", "folder");
        ICONS.put("supernova_backup_now", "save");
        ICONS.put("supernova_restore", "copy");
        ICONS.put("supernova_diagnostic_logging", "health");
        ICONS.put(Diagnostics.KEEP_WEEKS, "history");
        ICONS.put("export_diagnostic_report", "save");
        ICONS.put("supernova_diagnostic_clear", "discard");
    }

    /** The row's icon name; the segment and provider keys share theirs by template. */
    static String icon(String key) {
        String found = ICONS.get(key);
        if (found == null && key != null && key.startsWith("streaming_providers_"))
            found = ICONS.get("streaming_providers_{country}");
        return found == null ? "settings.gear" : found;
    }

    private static void choices(String key, String... valuesAndNames) {
        CHOICES.put(key, valuesAndNames);
    }

    /**
     * The sheet's names for a list's choices, as {values, names} in the sheet's order, or null. The segment keys
     * (supernova_segment_intro …) share one set.
     */
    static String[][] choices(String key) {
        String[] pairs = CHOICES.get(key == null ? null : key.startsWith("supernova_segment_film_")
                                     ? "supernova_segment_film_{type}"
                                     : key.startsWith("supernova_segment_")
                                       && !key.equals("supernova_segment_enabled") ? "supernova_segment_{type}" : key);
        if (pairs == null)
            return null;
        String[] values = new String[pairs.length / 2];
        String[] names = new String[pairs.length / 2];
        for (int i = 0; i < values.length; i++) {
            values[i] = pairs[i * 2];
            names[i] = pairs[i * 2 + 1];
        }
        return new String[][] {values, names};
    }

    static boolean has(int category) {
        return PAGES.containsKey(category);
    }

    static List<String> sections(int category) {
        LinkedHashMap<String, List<String>> page = PAGES.get(category);
        return page == null ? Collections.emptyList() : new java.util.ArrayList<>(page.keySet());
    }

    /** The keys (templates, e.g. {@code streaming_providers_{country}}) shown in a tab, in order. */
    static List<String> keys(int category, String section) {
        LinkedHashMap<String, List<String>> page = PAGES.get(category);
        List<String> keys = page == null ? null : page.get(section);
        return keys == null ? Collections.emptyList() : keys;
    }

    /** R130: "When To Show" reads "When to show"; names (Trakt, OpenSubtitles) and short words stay as they are. */
    static String sentenceCase(String heading) {
        if (heading == null || heading.isEmpty())
            return heading;
        String[] words = heading.split(" ");
        StringBuilder out = new StringBuilder(words[0]);
        for (int i = 1; i < words.length; i++) {
            String word = words[i];
            boolean plain = word.length() > 1 && !word.equals("Radarr") && Character.isUpperCase(word.charAt(0))
                            && word.substring(1).equals(word.substring(1).toLowerCase(java.util.Locale.ROOT));
            out.append(' ').append(plain ? word.toLowerCase(java.util.Locale.ROOT) : word);
        }
        return out.toString();
    }

    static String label(String section) {
        String label = TAB_LABELS.get(section);
        return label == null ? section : label;
    }

    /** The verb an action row shows (Save, Clear, Send …), or null. */
    static String verb(String key) {
        return VERBS.get(key);
    }

    /** {title, explanation} for a row, or null to use the setting's own title and summary. */
    static String[] copy(String keyTemplate) {
        return COPY.get(keyTemplate);
    }

    /**
     * R140 (owner, 12 Dec): why a row can't be used, in plain words and with no full stop; never "Unavailable for the
     * current device or account configuration".
     */
    static String unavailable(String key)
    {
        if (key == null)
            return "Not available on this TV";
        if (key.startsWith("trakt_"))
            return "Sign in to Trakt first";
        if (key.startsWith(HomeScreen.ON))
            return "Turn on Supernova on the home screen first";
        // #296: these wait for another setting; what the device can't do isn't shown at all.
        if (key.equals("player_spatialization_enabled") || key.equals("enable_downmix_androidtv")
            || key.equals("enable_dynamic_audio_delay"))
            return "Not used while Surround sound is on";
        if (key.equals("force_audio_passthrough_multiple"))
            return "Needs an amplifier or TV that takes surround sound";
        if (key.equals(PlayerChoices.RATE_PAUSE))
            return "Used with Match the video’s frame rate";
        if (key.equals(EveningMode.FROM) || key.equals(EveningMode.UNTIL) || key.equals(EveningMode.STRENGTH))
            return "Used while Evening mode is on";
        if (key.equals(PlayerChoices.NEXT_BEFORE))
            return "Used with the Up Next card";
        return "Not available on this TV";
    }

    /** R140: a choice with nothing chosen yet: Font says "Default", the rest "Not set". */
    static String notChosen(String key)
    {
        return "subtitle_default_font".equals(key) ? "Default" : "Not set";
    }
}
