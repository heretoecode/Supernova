package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.HideSpoilers;
import com.archos.mediacenter.video.leanback.PlayWhichCopy;
import com.archos.mediacenter.video.leanback.PosterMarks;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver;
import com.archos.mediacenter.video.player.ForeignPartsOverlay;
import com.archos.mediacenter.video.player.HearingSubtitles;
import com.archos.mediacenter.video.player.PlaybackLimits;
import com.archos.mediacenter.video.player.PlayerChoices;
import com.archos.mediacenter.video.player.SeekThumbnailPreferences;
import com.archos.mediacenter.video.player.StartEarlier;
import com.archos.mediacenter.video.player.SubtitleManager;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.scanning.LookForNewVideos;
import com.archos.mediacenter.video.utils.PlayUtils;
import com.archos.mediacenter.video.utils.backup.PortableSettingsRegistry;
import com.archos.mediacenter.video.utils.backup.PortableSettingsRegistry.Category;
import com.archos.mediaprovider.video.ScanRules;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** R296: every setting in Settings is in a backup, or is on the list here with its reason. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class SettingsInBackupsTest
{
    /** Rows that do something, or open something, and hold no setting of their own. */
    private static final Set<String> ACTIONS = Set.of(
        "export_manual_prefkey", "supernova_clear_history", "supernova_clear_search_history", "(JustWatch)",
        "trakt_getfull", "trakt_force_push", "trakt_force_pull", "trakt_wipe", "supernova_backup_what",
        "supernova_backup_now", "supernova_restore", "export_diagnostic_report", "supernova_diagnostic_clear",
        "supernova_streaming_links_test", Screensaver.OPEN, PosterMarks.ROW,
        // #370: your pages are kept in a backup as a whole, not as these rows.
        "supernova_library_page_1", "supernova_library_page_2", "supernova_library_page_3",
        "supernova_library_page_4", "supernova_library_page_add");
    /** The switch shown is the other way round of {@code subtitles_hide_default}, which is the one kept. */
    private static final Set<String> SHOWN_THE_OTHER_WAY = Set.of("preview_subtitles_by_default",
                                                                         PlayerChoices.NEXT_BY_ITSELF);
    /** Sign-ins and keys: never in the settings part of a backup. */
    private static final Set<String> SIGN_INS = Set.of("trakt_signin", InlineOpenSubtitles.KEY, "omdb_api_key",
                                                       Requests.SEERR, Requests.SONARR, Requests.RADARR);
    /** #363: removes files by itself, so a restore never switches it on. */
    private static final Set<String> BY_HAND = Set.of(Requests.REMOVE_WATCHED);
    /** Folders and files of this one device. */
    private static final Set<String> THIS_DEVICE = Set.of("subtitle_default_font", "subtitle_fonts_folder_uri",
                                                          "supernova_backups_folder");
    /** Rows of this one device's own home screen: another device's Android has not been asked about them. */
    private static final Set<String> THIS_HOME_SCREEN = Set.of(HomeScreen.ROWS, HomeScreen.FOR);

    private static SharedPreferences prefs(String name)
    {
        SharedPreferences prefs = RuntimeEnvironment.getApplication().getSharedPreferences(name, 0);
        prefs.edit().clear().commit();
        return prefs;
    }

    @Test
    public void everyRowIsInABackupOrOnTheListOfThoseThatArent()
    {
        List<String> missing = new ArrayList<>();
        for (int tab : SettingsLayout.TABS)
        {
            for (String section : SettingsLayout.sections(tab))
            {
                for (String row : SettingsLayout.keys(tab, section))
                {
                    boolean known = ACTIONS.contains(row) || SHOWN_THE_OTHER_WAY.contains(row)
                        || SIGN_INS.contains(row) || THIS_DEVICE.contains(row)
                        || THIS_HOME_SCREEN.contains(row) || BY_HAND.contains(row);
                    String key = row.replace("{country}", "GB");
                    if (!known && PortableSettingsRegistry.rule(key) == null)
                    {
                        missing.add(section + " › " + row);
                    }
                }
            }
        }
        assertEquals("Settings no backup would hold", List.of(), missing);
        assertNotNull(PortableSettingsRegistry.rule("subtitles_hide_default"));
        for (String mark : PosterMarks.KEYS)
        {
            assertNotNull(mark, PortableSettingsRegistry.rule(mark));
        }
    }

    /** #367, #369: clock times have a colon, which a backup's words may not: they were left out without a word. */
    @Test
    public void clockTimesAreInABackup() throws Exception
    {
        android.content.SharedPreferences prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(
            org.robolectric.RuntimeEnvironment.getApplication());
        prefs.edit().putString("supernova_evening_from", "21:30").putString("supernova_evening_until", "06:30")
            .putString("supernova_night_mode_from", "22:00").commit();
        String library = PortableSettingsRegistry.export(prefs, PortableSettingsRegistry.Category.LIBRARY).toString();
        assertTrue(library, library.contains("21:30") && library.contains("06:30"));
        String audio = PortableSettingsRegistry.export(prefs, PortableSettingsRegistry.Category.AUDIO).toString();
        assertTrue(audio, audio.contains("22:00"));
    }

    /** R297: a row the page lists but its map doesn't know is silently left out: two were, for a week and more. */
    @Test
    public void everyRowThePageListsIsReallyThere()
    {
        SettingsRegistry registry = new SettingsRegistry(RuntimeEnvironment.getApplication());
        for (int tab : SettingsLayout.TABS)
        {
            for (String section : SettingsLayout.sections(tab))
            {
                List<String> shown = new ArrayList<>();
                registry.in(tab, section).forEach(entry -> shown.add(entry.key));
                assertEquals(section, SettingsLayout.keys(tab, section), shown);
            }
        }
    }

    /** Puts one value in a made-up device's settings, and takes it through a backup to another's. */
    private static void there(String key, Object value) throws Exception
    {
        SharedPreferences from = prefs("from");
        SharedPreferences to = prefs("to");
        SharedPreferences.Editor edit = from.edit();
        if (value instanceof Boolean)
        {
            edit.putBoolean(key, (Boolean) value);
        }
        else if (value instanceof Integer)
        {
            edit.putInt(key, (Integer) value);
        }
        else if (value instanceof Float)
        {
            edit.putFloat(key, (Float) value);
        }
        else if (value instanceof Set)
        {
            Set<String> texts = new HashSet<>();
            for (Object one : (Set<?>) value)
            {
                texts.add((String) one);
            }
            edit.putStringSet(key, texts);
        }
        else
        {
            edit.putString(key, (String) value);
        }
        edit.commit();
        Category category = PortableSettingsRegistry.rule(key).category;
        JSONObject backup = new JSONObject(PortableSettingsRegistry.export(from, category).toString());
        assertTrue(key + " = " + value + " is not in the backup", backup.getJSONObject("values").has(key));
        assertTrue(PortableSettingsRegistry.replace(to, category, backup).commit());
        assertEquals(from.getAll(), to.getAll());
    }

    private static void each(String key, String... values) throws Exception
    {
        for (String value : values)
        {
            there(key, value);
        }
    }

    @Test
    public void everyChoiceOfTheOnesThatWereMissingComesBack() throws Exception
    {
        each(PlayUtils.RESUME_CHOICE, "ask", "resume", "start");
        each(PreviewSettings.HERO_INTERVAL, "8000", "12000", "20000");
        each(SeekThumbnailPreferences.MODE_KEY, SeekThumbnailPreferences.OFF, SeekThumbnailPreferences.CHAPTERS,
             SeekThumbnailPreferences.FRAMES);
        each(StartEarlier.KEY, StartEarlier.VALUES);
        each(LookForNewVideos.KEY, LookForNewVideos.VALUES);
        each(ScanRules.SKIP_SMALL, ScanRules.SKIP_SMALL_VALUES);
        each(HearingSubtitles.KEY, HearingSubtitles.VALUES);
        each(AutoBackup.KEY, AutoBackup.VALUES);
        each(Diagnostics.KEEP_WEEKS, "1", "2", "4");
        each(Screensaver.SHOWS, Screensaver.SHOWS_VALUES);
        each(Screensaver.EVERY, Screensaver.EVERY_VALUES);
        there(Screensaver.WORDS, false);
        there(ForeignPartsOverlay.KEY, false);
        there(HideSpoilers.KEY, true);
        there(ScanRules.WATCH_DEVICE, false);
        there(ScanRules.SKIP_FOLDERS, new HashSet<>(Arrays.asList("Samples", "Behind the Scenes")));
        there(ScanRules.OWN_NAMES, new HashSet<>(Arrays.asList("Grandad's cine reels (1974)", "Für später")));
    }

    @Test
    public void whatIsChosenInThePlayerComesBackToo() throws Exception
    {
        there(PlaybackLimits.KEY_STILL_WATCHING, true);
        there(PlaybackLimits.KEY_COUNT_EPISODES, false);
        there(PlaybackLimits.KEY_EPISODES, 4);
        there(PlaybackLimits.KEY_IDLE_MINUTES, 120);
        there(PlayWhichCopy.ALWAYS, true);
        there(SubtitleManager.KEY_FONT_SIZE_PT, 22);
        there(SubtitleManager.KEY_BG_MODE, 1);
        there(SubtitleManager.KEY_OUTLINE_WIDTH, 0f);
        there(SubtitleManager.KEY_OUTLINE_WIDTH, 2.5f);
        there("subtitle_vertical_position_percent", 15);
        there("pref_play_subtitle_gfx_vpos_key", 10);
        there("picture_subtitle_size_percent", 80);
    }
}
