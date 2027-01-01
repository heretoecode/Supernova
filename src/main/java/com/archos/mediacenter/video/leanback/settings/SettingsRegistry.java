package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.text.TextUtils;
import androidx.preference.*;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;
import org.json.*;

/** Audit IDs are stable; runtime values and capability gates remain owned by native preferences. */
final class SettingsRegistry {
    static final String[] CATEGORIES = {"Playback & Video",      "Audio & Subtitles", "Library & Home",
                                        "Streaming & Providers", "Appearance",        "Connections & Integrations",
                                        "System & Maintenance",  "About Supernova"};
    /** What the user sees (approved 2 Nov 2026: every title on one line). CATEGORIES stay as the internal keys of the settings maps. */
    static final String[] LABELS = SettingsLayout.LABELS;
    static final String[] DESCRIPTIONS = SettingsLayout.DESCRIPTIONS;
    static final String[] ICONS = {"play", "audio", "film", "cloud", "tv", "settings.nodes", "settings.gear", "info"};

    static final class Entry {
        final String id, key, category, section, disposition;

        Entry(JSONObject value) {
            id = value.optString("id");
            key = value.optString("key");
            category = value.optString("destination");
            section = value.optString("subsection");
            disposition = value.optString("disposition");
        }

        boolean nested() {
            return id.startsWith("S") && id.compareTo("S140") >= 0;
        }

        boolean excluded() {
            return category.equals("REVIEW / NON-EXPOSED") ||
                Arrays.asList("S052", "S070", "S091", "S106", "S107").contains(id);
        }

        boolean integration() {
            return Arrays.asList("S108", "S109", "S110").contains(id);
        }

        String actualKey(Context context) {
            // Every row asks: the country is looked up only for the rows that are kept by country.
            return key.contains("{country}") ? key.replace("{country}", StreamingRepository.country(context)) : key;
        }

        Preference resolve(PreferenceGroup root) {
            String actual = actualKey(root.getContext());
            return key.equals("(JustWatch)") ? findTitle(root, "JustWatch") : root.findPreference(actual);
        }
    }

    final List<Entry> entries = new ArrayList<>();

    SettingsRegistry(Context context) {
        Set<String> ids = new HashSet<>();
        read(context, "foundation/settings-map.json", ids);
        if (entries.size() != 165)
            throw new IllegalStateException("Incomplete baseline settings definition map");
        read(context, "foundation/settings-map-0146.json", ids);
        if (entries.size() != 170)
            throw new IllegalStateException("Incomplete native subtitle settings extension");
        read(context, "foundation/settings-map-0151.json", ids);
        if (entries.size() != 171)
            throw new IllegalStateException("Incomplete 0.151 ratings-key settings extension");
        read(context, "foundation/settings-map-0158.json", ids);
        // 0.158: Seek previews, Clear diagnostics; then Because you watched, Change every, Keep diagnostics for and
        // When a video was started (part B continued); Keep and Clear search history (part C).
        // Look for new videos (owner, 26 Nov; Settings › Library); Start a little earlier (owner, 27 Nov; Playback).
        // Scanning rules (owner, 4 Dec): Watch this device, Skip files smaller than, Skip folders named.
        // The OpenSubtitles row in Subtitles › Downloading (`settings-v3/tv/05b`, `05c`).
        // 0.160.2: Subtitles for the hard of hearing; Hide spoilers.
        if (entries.size() != 193)
            throw new IllegalStateException("Incomplete 0.158 Settings page extension");
        // 0.161: the four Screensaver rows, Test streaming links (R154), which was never listed (R297), Backup's
        // Users and tags, and the four rows of Shield Home Screen.
        read(context, "foundation/settings-map-0161.json", ids);
        if (entries.size() != 203)
            throw new IllegalStateException("Incomplete 0.161 Settings page extension");
        // 0.163: Requests, Coming to your library, Sonarr and Radarr (#363); the finer settings (#367).
        read(context, "foundation/settings-map-0163.json", ids);
        if (entries.size() != 252)
            throw new IllegalStateException("Incomplete 0.163 Settings page extension");
    }

    private void read(Context context, String asset, Set<String> ids) {
        try (InputStream stream = context.getAssets().open(asset)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = stream.read(buffer)) != -1)
                bytes.write(buffer, 0, n);
            JSONArray rows = new JSONObject(bytes.toString("UTF-8")).getJSONArray("rows");
            for (int i = 0; i < rows.length(); i++) {
                Entry e = new Entry(rows.getJSONObject(i));
                if (e.id.isEmpty() || e.key.isEmpty() || !ids.add(e.id))
                    throw new IllegalStateException("Invalid or duplicate settings definition");
                entries.add(e);
            }
        } catch (Exception error) {
            throw new IllegalStateException("Settings definition map unavailable: " + asset, error);
        }
    }

    List<String> sections(int category) {
        if (category == 7)
            return Arrays.asList("App information", "Release Notes", "Open-source Licences",
                                 "Credits & Acknowledgements", "Technical Information");
        if (SettingsLayout.has(category))
            return SettingsLayout.sections(category);
        LinkedHashSet<String> values = new LinkedHashSet<>();
        if (category == 5)
            values.addAll(Arrays.asList("Service integrations", "OpenSubtitles", "Trakt"));
        if (category == 0)
            values.addAll(Arrays.asList("Playback", "Video & Display", "Resume & Progress"));
        for (Entry e : entries)
            if (e.category.equals(CATEGORIES[category]) && !e.excluded())
                values.add(e.nested() || e.id.equals("S086") || e.id.equals("S087") ? "Backup & restore" : e.section);
        return new ArrayList<>(values);
    }

    List<Entry> in(int category, String section) {
        List<Entry> values = new ArrayList<>();
        if (SettingsLayout.has(category)) {
            for (String key : SettingsLayout.keys(category, section))
                for (Entry e : entries)
                    if (e.key.equals(key) && !e.nested()) {
                        values.add(e);
                        break;
                    }
            return values;
        }
        for (Entry e : entries)
            if (e.category.equals(CATEGORIES[category]) && e.section.equals(section) && !e.excluded() && !e.nested())
                values.add(e);
        return values;
    }

    private static Preference findTitle(PreferenceGroup group, String title) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference p = group.getPreference(i);
            if (TextUtils.equals(title, p.getTitle()))
                return p;
            if (p instanceof PreferenceGroup) {
                Preference match = findTitle((PreferenceGroup)p, title);
                if (match != null)
                    return match;
            }
        }
        return null;
    }

    static boolean visible(Preference preference, boolean mirror) {
        if (preference == null)
            return false;
        if (mirror)
            return true;
        for (Preference p = preference; p != null; p = p.getParent())
            if (!p.isVisible())
                return false;
        return true;
    }
}
