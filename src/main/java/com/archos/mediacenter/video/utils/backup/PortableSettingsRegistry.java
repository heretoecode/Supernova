package com.archos.mediacenter.video.utils.backup;

import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

/** Versioned positive settings ownership; no cache, arbitrary store, path or authentication export. */
public final class PortableSettingsRegistry {
    public static final int SCHEMA = 1;

    public enum Category {
        APPEARANCE,
        AUDIO,
        DIAGNOSTICS,
        INTEGRATIONS,
        LIBRARY,
        NETWORK,
        PLAYBACK,
        STREAMING,
        SUBTITLES,
        VIDEO
    }

    public enum Type {
        BOOLEAN, INT, FLOAT, CHOICE, LANGUAGE, LANGUAGES, COUNTRY, PROVIDER, PROVIDERS, COLUMNS, NAMES
    }

    public static final class Rule {
        public final Category category;
        public final Type type;

        private Rule(Category category, Type type) {
            this.category = category;
            this.type = type;
        }
    }

    private static final Map<String, Rule> RULES = new LinkedHashMap<>();

    private static void rules(Category category, Type type, String keys) {
        for (String key : keys.split(" ")) {
            if (RULES.put(key, new Rule(category, type)) != null)
                throw new IllegalStateException("Overlapping category ownership");
        }
    }

    static {
        rules(Category.APPEARANCE, Type.INT, "preview_accent41 user_defined_density");
        rules(Category.APPEARANCE, Type.BOOLEAN, "enable_sponsor");
        rules(Category.APPEARANCE, Type.LANGUAGE, "ui_lang");
        rules(Category.AUDIO, Type.BOOLEAN,
            "force_passthrough audio_speed_audiotrack enable_dynamic_audio_delay player_spatialization_enabled disable_downmix enable_downmix_androidtv prefer_original_audio_track");
        rules(Category.AUDIO, Type.CHOICE,
            "audio_interface_choice audio_decoder_choice force_audio_passthrough_multiple supernova_pcm_speed_engine");
        rules(Category.AUDIO, Type.LANGUAGE, "favAudioLang");
        rules(Category.AUDIO, Type.FLOAT, "save_audio_speed_setting_pref_key");
        rules(Category.APPEARANCE, Type.CHOICE, "supernova_screensaver_shows supernova_screensaver_every");
        rules(Category.APPEARANCE, Type.BOOLEAN, "supernova_screensaver_words");
        rules(Category.AUDIO, Type.INT, "pref_audio_filt_int_key supernova_clearer_dialogue");
        rules(Category.AUDIO, Type.BOOLEAN, "pref_audio_filt_night_int_key");
        rules(Category.AUDIO, Type.CHOICE, "supernova_night_mode_from");
        rules(Category.DIAGNOSTICS, Type.BOOLEAN, "supernova_diagnostic_logging");
        rules(Category.DIAGNOSTICS, Type.CHOICE, "supernova_diagnostic_keep_weeks supernova_backup_auto");
        rules(Category.INTEGRATIONS, Type.BOOLEAN,
            "supernova_integration_trakt supernova_integration_opensubtitles supernova_segment_enabled introdb_enabled trakt_sync_collection trakt_live_scrobbling trakt_sync_resume");
        // #363: not the servers themselves, and not "Remove watched titles by themselves", which deletes files.
        rules(Category.INTEGRATIONS, Type.BOOLEAN,
            "supernova_seerr_search supernova_seerr_discover supernova_seerr_missing_episodes "
                + "supernova_seerr_missing_films supernova_coming_row");
        rules(Category.INTEGRATIONS, Type.CHOICE,
            "supernova_coming_days supernova_removed_tell supernova_space_saver");
        rules(Category.INTEGRATIONS, Type.CHOICE,
            "supernova_segment_intro supernova_segment_recap supernova_segment_preview supernova_segment_outro supernova_segment_credits "
                + "supernova_segment_film_intro supernova_segment_film_recap supernova_segment_film_preview "
                + "supernova_segment_film_outro supernova_segment_film_credits");
        rules(Category.LIBRARY, Type.BOOLEAN,
            "sort_ignore_articles remember_library_views enable_auto_scrap_key network_nfo_parse scrape_from_database_key nfo_export_auto enable_adult_scrap_key hide_trailer_row show_by_rating separate_anime_movie_show show_last_added_row show_last_played_row show_watching_up_next_row show_all_movies_row show_documentaries show_all_tv_shows_row show_all_animes_row");
        rules(Category.LIBRARY, Type.BOOLEAN, "supernova_hide_spoilers supernova_watch_device");
        rules(Category.LIBRARY, Type.BOOLEAN, "supernova_hide_ratings supernova_age_ratings supernova_recent_unwatched");
        rules(Category.LIBRARY, Type.BOOLEAN,
              "supernova_mark_unwatched supernova_mark_watched supernova_mark_episodes_left supernova_evening_mode");
        rules(Category.LIBRARY, Type.CHOICE,
              "supernova_continue_ok supernova_continue_picture supernova_continue_drop");
        rules(Category.LIBRARY, Type.CHOICE,
              "supernova_evening_from supernova_evening_until supernova_evening_strength");
        rules(Category.LIBRARY, Type.BOOLEAN, "supernova_home_screen supernova_home_screen_play_next");
        rules(Category.LIBRARY, Type.CHOICE, "supernova_look_for_new supernova_skip_small_mb");
        rules(Category.LIBRARY, Type.NAMES, "supernova_skip_folders supernova_skip_folder_names");
        rules(Category.LIBRARY, Type.LANGUAGE, "favScraperLang");
        rules(Category.LIBRARY, Type.INT,
            "PREF_ALL_ANIMESHOWS_DISPLAY_MODE PREF_ALL_ANIMES_DISPLAY_MODE PREF_ALL_MOVIES_DISPLAY_MODE PREF_ALL_TVSHOWS_DISPLAY_MODE PREF_ANIME_COLLECTION_DISPLAY_MODE PREF_LISTING_DISPLAY_MODE PREF_MOVIE_COLLECTION_DISPLAY_MODE PREF_NON_SCRAPED_VIDEOS_DISPLAY_MODE");
        rules(Category.LIBRARY, Type.CHOICE,
            "preferences_movie_sort_order preferences_tv_show_sort_order preferences_animes_sort_order");
        rules(Category.NETWORK, Type.BOOLEAN,
            "pref_smbj pref_smbv2 pref_smb_resolv pref_smb_disable_tcp_discovery pref_smb_disable_udp_discovery pref_smb_disable_mdns_discovery pref_sshj pref_create_remote_thumbs network_bookmarks pref_network_prefer_vpn vpn_mobile auto_rescan_on_app_restart preference_display_all_files");
        rules(Category.NETWORK, Type.INT, "preview_scan_frequency auto_rescan_period auto_rescan_starting_time");
        // Files › Transfers: how copies run. Its folders are this device's own, and "Remove the network copy" deletes
        // files, so it is only ever switched on by hand.
        rules(Category.NETWORK, Type.CHOICE,
            "supernova_copy_clear_after supernova_copy_keep_free supernova_copy_while_watching supernova_copy_full_speed "
                + "supernova_copies_at_once");
        rules(Category.PLAYBACK, Type.BOOLEAN,
            "display_resume_box hide_controls_on_pause make_time_negative playback_speed allow_3rd_party_player reset_brightness_on_start supernova_track_viewing_history supernova_keep_search_history supernova_save_resume PREF_PRIVATE_MODE preview_featured_recent preview_featured_trending preview_featured_popular preview_featured_because");
        // R296: these were missing, or held as switches, so a backup left them out and a restore put them back to new.
        rules(Category.PLAYBACK, Type.CHOICE,
            "preview_featured_interval supernova_resume_choice seek_preview_mode supernova_start_earlier "
                + "supernova_jump_back supernova_jump_forward supernova_which_version supernova_watched_at "
                + "supernova_up_next_before");
        // #367: the finer settings of the Playback tab.
        rules(Category.PLAYBACK, Type.BOOLEAN, "supernova_show_end_time supernova_up_next_card supernova_segment_films");
        rules(Category.PLAYBACK, Type.BOOLEAN,
            "still_watching_enabled still_watching_count_episodes supernova_play_chosen_copy");
        rules(Category.PLAYBACK, Type.INT, "still_watching_episodes still_watching_idle_minutes");
        rules(Category.PLAYBACK, Type.INT, "brightness_saved pref_play_mode_int_key notifications_mode");
        rules(Category.PLAYBACK, Type.BOOLEAN, "pref_lock_rotation");
        rules(Category.STREAMING, Type.BOOLEAN, "streaming_enabled");
        rules(Category.STREAMING, Type.COUNTRY, "streaming_country");
        rules(Category.SUBTITLES, Type.BOOLEAN,
            "supernova_hide_forced_subtitles supernova_subtitles_rise supernova_subtitles_gentle_hdr "
                + "supernova_subtitles_my_style");
        rules(Category.SUBTITLES, Type.CHOICE, "supernova_subtitle_style");
        rules(Category.SUBTITLES, Type.CHOICE, "supernova_subtitle_style_own supernova_subtitle_style_by_hand");
        rules(Category.AUDIO, Type.BOOLEAN, "supernova_main_audio_only");
        rules(Category.AUDIO, Type.CHOICE, "supernova_theme_music");
        rules(Category.SUBTITLES, Type.BOOLEAN,
            "subtitles_hide_default subtitles_show_full_for_local_audio subtitle_use_margins pref_play_subtitle_outline_key subtitle_background supernova_subtitle_discovery supernova_subtitle_season_prefetch");
        rules(Category.SUBTITLES, Type.INT,
            "pref_play_subtitle_color_key pref_play_subtitle_size_key pref_play_subtitle_vpos_key subtitle_bg_opacity");
        rules(Category.SUBTITLES, Type.LANGUAGE, "favSubLang");
        rules(Category.SUBTITLES, Type.LANGUAGES, "languages_list");
        rules(Category.SUBTITLES, Type.CHOICE, "codepage supernova_sdh_subtitles");
        rules(Category.SUBTITLES, Type.BOOLEAN, "supernova_translate_other_languages");
        rules(Category.SUBTITLES, Type.INT,
            "pref_play_subtitle_bg_mode_key pref_play_subtitle_font_size_pt_key subtitle_vertical_position_percent "
                + "pref_play_subtitle_gfx_vpos_key picture_subtitle_size_percent");
        rules(Category.SUBTITLES, Type.FLOAT, "pref_play_subtitle_outline_width_key");
        rules(Category.VIDEO, Type.BOOLEAN,
            "force_software_decoding enable_cutout_mode_short_edges enable_cutout_both_sidesx activate_tv_switch "
                + "supernova_match_frame_rate player_projector_mode_key preferences_advanced_video_enabled");
        rules(Category.VIDEO, Type.CHOICE,
            "dec_choice parser_sync_mode dolby_vision_mode stream_buffer_size stream_max_iframe_size supernova_picture_format supernova_rate_pause");
    }
    /**
     * R386: settings Supernova no longer has. A backup from before they went may hold them; they are left out, and
     * the rest of it is restored.
     */
    private static final Set<String> GONE = Set.of("app_theme", "hide_watched", "smart_recently_rows",
                                                         "enable_tv_refreshrate_switch_mode",
                                                         "player_pref_format_key", "player_pref_auto_format_key");
    private static final Map<String, Set<String>> CHOICES = new HashMap<>();

    private static void choices(String key, String values) {
        CHOICES.put(key, new HashSet<>(Arrays.asList(values.split("\\|", -1))));
    }

    static {
        choices("supernova_pcm_speed_engine", "2|3");
        choices("supernova_coming_days", "3|7|14|30");
        choices("supernova_removed_tell", "stop|nothing|ask");
        choices("supernova_space_saver", "end|care|off");
        choices("dec_choice", "0|4|1|-1");
        choices("audio_interface_choice", "0|1|2");
        choices("audio_decoder_choice", "0|1|2");
        choices("force_audio_passthrough_multiple", "0|1|2|3");
        choices("parser_sync_mode", "0|1");
        choices("dolby_vision_mode", "auto|off|force");
        choices("supernova_screensaver_shows", "films|tv|both");
        choices("supernova_screensaver_every", "10|20|30");
        choices("supernova_copy_keep_free", "5|10|15|20");
        choices("supernova_copy_clear_after", "1|7|30|0");
        choices("supernova_copy_while_watching", "pause|slow|carry_on");
        choices("supernova_copy_full_speed", "-1|22|23|0|1|2");
        choices("supernova_copies_at_once", "1|2|3");
        choices("preview_featured_interval", "8000|12000|20000");
        choices("supernova_resume_choice", "ask|resume|start");
        choices("seek_preview_mode", "off|chapters|frames");
        choices("supernova_start_earlier", "0|5|10|30|60");
        for (String jump : new String[] {"supernova_jump_back", "supernova_jump_forward"})
            choices(jump, "10|15|30|60");
        choices("supernova_which_version", "ask|best|show");
        choices("supernova_watched_at", "85|90|95|credits");
        choices("supernova_up_next_before", "10|20|30|60");
        choices("supernova_subtitle_style", "standard|large|gentle|cinema|own");
        choices("supernova_continue_ok", "plays|details");
        choices("supernova_continue_picture", "still|show");
        choices("supernova_continue_drop", "0|3|6|12");
        choices("supernova_evening_strength", "gentle|medium|strong");
        choices("supernova_theme_music", "off|quiet|normal");
        choices("supernova_rate_pause", "0|1|2|3");
        choices("supernova_picture_format", "0|1|2");
        choices("supernova_diagnostic_keep_weeks", "1|2|4");
        choices("supernova_backup_auto", "off|day|week|month");
        choices("supernova_look_for_new", "3|6|12|24|0");
        choices("supernova_skip_small_mb", "0|50|100|300");
        choices("supernova_sdh_subtitles", "prefer|avoid|either");
        choices("codepage", "0|1250|1251|1252|28606|1253|1254|1255|1256|1257|1258|874|936|950|932|949");
    }

    public static Rule rule(String key) {
        Rule exact = RULES.get(key);
        if (exact != null)
            return exact;
        if (key.matches("streaming_(?:providers|preferred)_[A-Z]{2}")
            && countries().contains(key.substring(key.length() - 2)))
            return new Rule(
                Category.STREAMING, key.startsWith("streaming_providers_") ? Type.PROVIDERS : Type.PROVIDER);
        if (key.matches("preview_columns_(?:movies|tv|custom[2-4]?)_(?:order|shown|sort|ascending)"))
            return new Rule(Category.LIBRARY, key.endsWith("ascending") ? Type.BOOLEAN : Type.COLUMNS);
        if (key.matches("preview_library_[12]_(?:sort|year)"))
            return new Rule(Category.LIBRARY, Type.INT);
        if (key.matches("preview_library_[12]_(?:ascending|list)"))
            return new Rule(Category.LIBRARY, Type.BOOLEAN);
        if (key.matches("preview_library_[12]_(?:genre|years|providers)")
            || key.matches("preview_custom[2-4]?_(?:genres|years|providers)"))
            return new Rule(Category.LIBRARY, Type.CHOICE);
        if (key.matches("supernova_browser_(?:sort|grid)"))
            return new Rule(Category.LIBRARY, key.endsWith("grid") ? Type.BOOLEAN : Type.CHOICE);
        return null;
    }

    private static Set<String> countries() {
        return new HashSet<>(Arrays.asList(Locale.getISOCountries()));
    }

    private static boolean numeric(Object value) {
        return value instanceof Integer || value instanceof Long;
    }

    private static boolean string(Object value, String pattern, int max) {
        return value instanceof String && ((String) value).length() <= max && ((String) value).matches(pattern);
    }

    private static boolean valid(String key, Rule rule, Object value) {
        switch (rule.type) {
            case BOOLEAN:
                return value instanceof Boolean;
            case INT:
                return numeric(value) && ((Number) value).longValue() >= Integer.MIN_VALUE
                    && ((Number) value).longValue() <= Integer.MAX_VALUE
                    && (!key.equals("user_defined_density")
                        || Arrays.asList(-1L, 160L, 240L, 320L, 480L).contains(((Number) value).longValue()));
            case FLOAT:
                if (!(value instanceof Number) || !Float.isFinite(((Number) value).floatValue()))
                    return false;
                float number = ((Number) value).floatValue();
                // An outline of 0 is none; the engine's own checks keep it within what it can draw.
                return key.equals("pref_play_subtitle_outline_width_key") ? number >= 0 && number <= 50
                                                                          : number > 0 && number <= 4;
            case COUNTRY:
                return value instanceof String && countries().contains(value);
            case PROVIDER:
                return string(value, "(?:|[1-9][0-9]{0,8})", 9);
            case NAMES:
                if (!(value instanceof Set))
                    return false;
                for (Object item : (Set<?>) value)
                    if (!string(item, "[^/\\p{Cntrl}]{1,255}", 255))
                        return false;
                return ((Set<?>) value).size() <= 500;
            case PROVIDERS:
            case LANGUAGES:
                if (!(value instanceof Set))
                    return false;
                for (Object item : (Set<?>) value)
                    if (!string(item,
                            rule.type == Type.PROVIDERS ? "[1-9][0-9]{0,8}"
                                                        : "(?:system|none|[A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)",
                            64))
                        return false;
                return ((Set<?>) value).size() <= 300;
            case LANGUAGE:
                // P54d (owner's report, 3 Dec): "Follow the system" for the interface language is stored as "syst".
                return string(value, "(?:|system|syst|none|auto|[A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,8})*)", 64);
            case COLUMNS:
                return string(value,
                    "(?:|(?:TITLE|YEAR|SEASONS|EPISODES|DURATION|RESOLUTION|HDR|AUDIO|SIZE|AVERAGE|ADDED|MODIFIED|CODEC|BITRATE|CONTAINER|PATH)(?:,(?:TITLE|YEAR|SEASONS|EPISODES|DURATION|RESOLUTION|HDR|AUDIO|SIZE|AVERAGE|ADDED|MODIFIED|CODEC|BITRATE|CONTAINER|PATH))*)",
                    500);
            case CHOICE:
                Set<String> choices = CHOICES.get(key);
                if (choices != null)
                    return value instanceof String && choices.contains(value);
                // Clock times; Night mode's may also be empty, for never.
                if (key.equals("supernova_night_mode_from"))
                    return string(value, "|([01][0-9]|2[0-3]):[0-5][0-9]", 5);
                if (key.equals("supernova_evening_from") || key.equals("supernova_evening_until"))
                    return string(value, "([01][0-9]|2[0-3]):[0-5][0-9]", 5);
                if (key.startsWith("supernova_segment_"))
                    return string(value, "NORMAL|PROMPT|COUNT|AUTO|SMART", 6);
                if (key.equals("stream_buffer_size") || key.equals("stream_max_iframe_size"))
                    return string(value, "[0-9]{1,4}", 4);
                return string(value, "[A-Za-z0-9_. ,|+-]{0,500}", 500);
            default:
                return false;
        }
    }

    private static void skipped(String key) {
        try {
            com.archos.mediacenter.video.diagnostics.Diagnostics.event("backup_setting_skipped", "key", key);
        } catch (RuntimeException | LinkageError unavailable) {
            // Diagnostics are optional here (tests, early start-up).
        }
    }

    /** Stored values are intent. Never omit an explicitly stored value merely equal to a default. */
    public static JSONObject export(SharedPreferences prefs, Category category) throws JSONException {
        JSONObject data = new JSONObject();
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            Rule rule = rule(entry.getKey());
            if (rule == null || rule.category != category)
                continue;
            if (!valid(entry.getKey(), rule, entry.getValue()))
            {
                // P54d: one setting with a value the backup doesn't know is left out (and noted), never the whole
                // backup; it used to stop every backup that included Appearance.
                skipped(entry.getKey());
                continue;
            }
            Object value = entry.getValue();
            data.put(entry.getKey(),
                new JSONObject()
                    .put("type", rule.type.name())
                    .put("value", value instanceof Set ? new JSONArray(new TreeSet<>((Set<String>) value)) : value));
        }
        return new JSONObject().put("schema", SCHEMA).put("category", category.name()).put("values", data);
    }

    public static Map<String, Object> validate(JSONObject payload, Category category) throws JSONException {
        if (payload.length() != 3 || !numeric(payload.get("schema"))
            || ((Number) payload.get("schema")).longValue() != SCHEMA || !(payload.get("category") instanceof String)
            || !payload.getString("category").equals(category.name()))
            throw new JSONException("Unsupported settings schema or category");
        JSONObject data = payload.getJSONObject("values");
        Map<String, Object> result = new LinkedHashMap<>();
        for (Iterator<String> keys = data.keys(); keys.hasNext();) {
            String key = keys.next();
            if (GONE.contains(key))
                continue;
            Rule rule = rule(key);
            JSONObject item = data.getJSONObject(key);
            if (rule == null || rule.category != category || item.length() != 2
                || !rule.type.name().equals(item.getString("type")))
                throw new JSONException("Unsupported category-owned setting");
            Object value = item.get("value");
            if (rule.type == Type.PROVIDERS || rule.type == Type.LANGUAGES || rule.type == Type.NAMES) {
                if (!(value instanceof JSONArray))
                    throw new JSONException("Setting set required");
                Set<String> items = new LinkedHashSet<>();
                JSONArray array = (JSONArray) value;
                for (int i = 0; i < array.length(); i++) {
                    Object v = array.get(i);
                    if (!(v instanceof String) || !items.add((String) v))
                        throw new JSONException("Duplicate or invalid setting set");
                }
                value = items;
            }
            if (!valid(key, rule, value))
                throw new JSONException("Invalid portable setting value");
            result.put(key, value);
        }
        return result;
    }

    /** Returns an uncommitted category replacement. External restore journal owns commit/rollback. */
    public static SharedPreferences.Editor replace(SharedPreferences prefs, Category category, JSONObject payload)
        throws JSONException {
        Map<String, Object> data = validate(payload, category);
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            Rule rule = rule(key);
            if (rule != null && rule.category == category)
                editor.remove(key);
        }
        for (Map.Entry<String, Object> item : data.entrySet()) {
            Object value = item.getValue();
            String key = item.getKey();
            switch (rule(key).type) {
                case BOOLEAN:
                    editor.putBoolean(key, (Boolean) value);
                    break;
                case INT:
                    editor.putInt(key, ((Number) value).intValue());
                    break;
                case FLOAT:
                    editor.putFloat(key, ((Number) value).floatValue());
                    break;
                case LANGUAGES:
                case NAMES:
                case PROVIDERS:
                    editor.putStringSet(key, (Set<String>) value);
                    break;
                default:
                    editor.putString(key, (String) value);
            }
        }
        if (data.containsKey("user_defined_density")
            && !Objects.equals(
                prefs.getAll().get("user_defined_density"), ((Number) data.get("user_defined_density")).intValue()))
            editor.putBoolean("user_defined_density_confirmed", false);
        return editor;
    }

    private PortableSettingsRegistry() {
    }
}
