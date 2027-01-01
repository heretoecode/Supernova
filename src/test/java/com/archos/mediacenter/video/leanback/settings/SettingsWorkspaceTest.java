package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.widget.SwitchCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.*;
import com.archos.mediacenter.video.player.SubtitleFont;
import com.archos.mediacenter.video.utils.SubtitleFontsFolderSync;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.video.leanback.StandardSwitchDrawable;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
import org.slf4j.LoggerFactory;

/** Checks Settings categories, controls, persisted choices and focus across layouts and recreation. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class SettingsWorkspaceTest {
    private ActivityController<TopNavigationTest.Host> host;
    private VideoSettingsFragment.PrefsFragment fragment;
    private View root;
    private SettingsWorkspace workspace;

    @Before
    public void setup() {
        Application app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class,
                                         "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(CustomApplication.class, "log",
                                         LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        try {
            Picasso.get();
        } catch (IllegalStateException absent) {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        fragment = new VideoSettingsFragment.PrefsFragment();
        host.get().getSupportFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commitNow();
        root = fragment.requireView();
        workspace = fragment.workspace;
        layout();
    }

    @After
    public void close() throws Exception {
        if (host != null)
            host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    private void layout() {
        float density = root.getResources().getDisplayMetrics().density;
        int w = Math.round(root.getResources().getConfiguration().screenWidthDp * density),
            h = Math.round(root.getResources().getConfiguration().screenHeightDp * density);
        for (int i = 0; i < 4; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    /** Words that arrive from a worker. */
    private void waitFor(String words) throws Exception {
        long until = System.nanoTime() + 60_000_000_000L;
        java.util.ArrayList<View> found = new java.util.ArrayList<>();
        while (found.isEmpty() && System.nanoTime() < until) {
            Thread.sleep(5);
            layout();
            root.findViewsWithText(found, words, View.FIND_VIEWS_WITH_TEXT);
        }
        assertFalse(words, found.isEmpty());
    }

    private View tagged(String tag) {
        View v = root.findViewWithTag(tag);
        assertNotNull(tag, v);
        return v;
    }

    private void key(int code) {
        root.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        layout();
    }

    /** #334: a tab's rows were made anew at every visit, and the page laid out anew at every press. */
    @Test
    public void aTabKeepsItsRowsAndAPressMovesOnlyTheFocus() {
        workspace.open(1, null);
        layout();
        View first = workspace.verticalOrder().get(0);
        workspace.open(3, null);
        layout();
        workspace.open(1, null);
        layout();
        java.util.List<View> rows = workspace.verticalOrder();
        assertSame(first, rows.get(0));
        rows.get(0).requestFocus();
        layout();
        rows.get(1).requestFocus();
        assertTrue(rows.get(1).isFocused());
        assertFalse(rows.get(0).isLayoutRequested());
        assertFalse(rows.get(1).isLayoutRequested());
    }

    /** #334 on 0.162.2: rows were made ahead while the remote moved, so that a press waited for them. */
    @Test
    public void rowsAreMadeAheadOnlyWhileTheRemoteIsStill() {
        RemoteIdle.touch();
        int shown = workspace.madeForTest();
        for (int press = 0; press < 10; press++) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200));
            RemoteIdle.touch();
        }
        assertEquals("nothing is made between presses", shown, workspace.madeForTest());
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(60));
        int all = workspace.madeForTest();
        assertTrue(shown + " and then " + all, all > 2 * shown);
        for (int tab : SettingsLayout.TABS)
            workspace.open(tab, null);
        assertEquals("every tab's rows are there", all, workspace.madeForTest());
    }

    /** #419: rows above the text size had been changed, and the page was drawn anew under the remote. */
    @Test
    public void textSizeKeepsTheRemoteWhenThePageIsDrawnAnew() {
        workspace.open(2, null);
        layout();
        View size = tagged("settings.subtitle.size");
        assertTrue(size.requestFocus());
        layout();
        int last = workspace.verticalOrder().size();
        for (int press = 0; press < 3; press++) {
            hideOneMoreRow();
            key(KeyEvent.KEYCODE_DPAD_RIGHT);
            View now = root.findFocus();
            assertNotNull("the remote is somewhere", now);
            assertEquals("settings.subtitle.size", now.getTag());
            assertTrue(now.isAttachedToWindow());
            assertTrue("the page was drawn anew", workspace.verticalOrder().size() < last);
            last = workspace.verticalOrder().size();
        }
        String words = ((TextView)root.findFocus().findViewWithTag("settings.value")).getText().toString();
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertFalse(words, words.contentEquals(
            ((TextView)root.findFocus().findViewWithTag("settings.value")).getText()));
    }

    /** #419: Left on a subtitle row is the value before, never the way to the tab. */
    @Test
    public void leftStepsASubtitleRowBack() {
        workspace.open(2, null);
        layout();
        View size = tagged("settings.subtitle.size");
        assertTrue(size.requestFocus());
        // From "Standard", the presets' own size, onto the three that the row steps through
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        String before = value(root.findFocus());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertFalse(before, before.equals(value(root.findFocus())));
        key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("settings.subtitle.size", root.findFocus().getTag());
        assertEquals(before, value(root.findFocus()));

        assertTrue(tagged("settings.subtitle.style").requestFocus());
        String preset = String.valueOf(root.findFocus().getContentDescription());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        String next = String.valueOf(root.findFocus().getContentDescription());
        assertFalse(preset, preset.equals(next));
        key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("settings.subtitle.style", root.findFocus().getTag());
        assertEquals(preset, String.valueOf(root.findFocus().getContentDescription()));
    }

    private static String value(View row) {
        return ((TextView)row.findViewWithTag("settings.value")).getText().toString();
    }

    private void hideOneMoreRow() {
        for (View row : workspace.verticalOrder()) {
            String tag = String.valueOf(row.getTag());
            if (tag.startsWith("settings.preference.")) {
                fragment.findPreference(tag.substring("settings.preference.".length())).setVisible(false);
                return;
            }
        }
    }

    /** #334: the library is never asked by the screen's own thread. */
    @Test
    public void settingsAsksNothingOfTheLibraryItself() {
        LibraryAsked.onMain.clear();
        Robolectric.buildContentProvider(LibraryAsked.class).create(VideoStore.AUTHORITY);
        for (int tab : SettingsLayout.TABS) {
            workspace.open(tab, null);
            layout();
        }
        assertEquals(java.util.List.of(), LibraryAsked.onMain);
    }

    /** Stands in for the library and writes down what the screen's own thread asks. */
    public static class LibraryAsked extends android.content.ContentProvider {
        static final java.util.List<String> onMain = new java.util.concurrent.CopyOnWriteArrayList<>();

        private void asked(String what) {
            if (Looper.myLooper() == Looper.getMainLooper())
                onMain.add(what);
        }

        @Override
        public boolean onCreate() {
            return true;
        }

        @Override
        public android.database.Cursor query(android.net.Uri uri, String[] columns, String where, String[] values,
                                             String order) {
            asked(uri.toString());
            return null;
        }

        @Override
        public Bundle call(String method, String about, Bundle more) {
            asked(method);
            return null;
        }

        @Override
        public String getType(android.net.Uri uri) {
            return null;
        }

        @Override
        public android.net.Uri insert(android.net.Uri uri, android.content.ContentValues values) {
            return null;
        }

        @Override
        public int delete(android.net.Uri uri, String where, String[] values) {
            return 0;
        }

        @Override
        public int update(android.net.Uri uri, android.content.ContentValues values, String where, String[] more) {
            return 0;
        }
    }

    /** Settings holds these two switches as well: a look in there wrote them down as off (R424). */
    @Test
    public void aLookInSettingsLeavesTheNewerConnectionMethodsOn() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(host.get());
        assertTrue(preferences.getBoolean("pref_smbj", true));
        assertTrue(preferences.getBoolean("pref_sshj", true));
    }

    /** RULES §18b: off until they are turned on. A look in Settings wrote them down as on (R425). */
    @Test
    public void aLookInSettingsTurnsNothingOnForTrakt() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(host.get());
        for (String key : new String[] {"trakt_live_scrobbling", "trakt_sync_collection", "trakt_sync_resume"}) {
            assertFalse(key, preferences.getBoolean(key, false));
        }
        assertFalse(Trakt.isLiveScrobblingEnabled(preferences));
    }

    /** R28 (owner, 10 Dec; RULES §5): section headings are white, 32 px at 1080p, medium weight. */
    @Test
    public void r28HeadingsAreWhite32pxMedium() {
        TextView heading = (TextView)tagged("settings.heading.General");
        assertEquals(android.graphics.Color.WHITE, heading.getCurrentTextColor());
        float density = root.getResources().getDisplayMetrics().density;
        // The Shield's 1080p is 540 dp tall: 32 px there is 16 sp.
        assertEquals(16f, heading.getTextSize() / density, 0.01f);
        assertEquals(com.archos.mediacenter.video.leanback.SupernovaStyle.LABEL, heading.getTypeface());
    }

    /** R29 (owner, 10 Dec): General has the sliders icon (not the cog), Resume the resume arrow (not play). */
    @Test
    public void r29GeneralHasSlidersAndResumeTheResumeArrow() {
        assertEquals("sliders", ReflectionHelpers.callInstanceMethod(workspace, "subsectionIcon",
            ReflectionHelpers.ClassParameter.from(String.class, "General")));
        assertEquals("resume-arrow", ReflectionHelpers.callInstanceMethod(workspace, "subsectionIcon",
            ReflectionHelpers.ClassParameter.from(String.class, "Resume")));
        assertFalse("sliders drawn as its own shape", sameIcon("sliders", "settings.gear"));
        assertFalse("sliders drawn at all", sameIcon("sliders", "no-such-icon"));
        assertFalse("resume arrow is not the play triangle", sameIcon("resume-arrow", "play"));
        assertFalse("resume arrow drawn at all", sameIcon("resume-arrow", "no-such-icon"));
    }

    private static boolean sameIcon(String a, String b) {
        return java.util.Arrays.equals(iconPixels(a), iconPixels(b));
    }

    private static int[] iconPixels(String name) {
        com.archos.mediacenter.video.leanback.PreviewIcon icon =
            new com.archos.mediacenter.video.leanback.PreviewIcon(name);
        icon.setBounds(0, 0, 48, 48);
        Bitmap image = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
        icon.draw(new Canvas(image));
        int[] pixels = new int[48 * 48];
        image.getPixels(pixels, 0, 48, 0, 0, 48, 48);
        return pixels;
    }

    /** R30 (owner, 10 Dec): Start a little earlier reads "5 seconds", not "5 s". */
    @Test
    public void r30StepsReadInFullWords() {
        assertArrayEquals(new String[] {"Off", "5 seconds", "10 seconds", "30 seconds", "60 seconds"},
                          com.archos.mediacenter.video.player.StartEarlier.LABELS);
    }

    /**
     * R31 (owner, 10 Dec): second lines as in settings-v3, never ending in a full stop; Start a little earlier has
     * its second line back; row names are regular weight, lighter than the values.
     */
    @Test
    public void r31SecondLinesHaveNoFullStopsAndNamesAreRegular() {
        java.util.Map<String, String[]> copy = ReflectionHelpers.getStaticField(SettingsLayout.class, "COPY");
        for (java.util.Map.Entry<String, String[]> row : copy.entrySet())
            assertFalse(row.getKey() + ": " + row.getValue()[1], row.getValue()[1].endsWith("."));
        assertEquals("Videos resume a little earlier",
                     SettingsLayout.copy(com.archos.mediacenter.video.player.StartEarlier.KEY)[1]);
        TextView name = (TextView)tagged("settings.row.name");
        assertNotEquals(com.archos.mediacenter.video.leanback.SupernovaStyle.LABEL, name.getTypeface());
        assertFalse(name.getTypeface() != null && name.getTypeface().isBold());
    }

    /** P44 (owner approved, 30 Nov): the focus walker on Settings: no press from any item loses focus. */
    @Test
    public void settingsNeverLosesFocus() throws Exception {
        com.archos.mediacenter.video.leanback.P44FocusWalkerTest.walk(root, "settings");
    }

    /** 0.158 (page sheet SETTINGS.md): no tiles; seven tabs; Settings opens on Playback with focus on its tab. */
    @Test
    public void sevenTabsOpenOnPlaybackAndBackGoesToTheTabThenOut() {
        assertNull(root.findViewWithTag("settings.grid.0"));
        assertTrue(tagged("settings.tab.0").hasFocus());
        ViewGroup tabs = (ViewGroup)tagged("settings.tabs");
        assertEquals(7, tabs.getChildCount());
        String[] names = {"Playback", "Audio", "Subtitles", "Library", "Services", "System", "About"};
        for (int i = 0; i < names.length; i++)
            assertEquals(names[i], ((TextView)tabs.getChildAt(i)).getText().toString());
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("Down goes into the tab's rows", tagged("settings.content").hasFocus());
        assertTrue("Back from the rows goes to the open tab", workspace.back());
        layout();
        assertTrue(tagged("settings.tab.0").hasFocus());
        assertFalse("Back from the tabs leaves for the top bar", workspace.back());
    }

    /**
     * Stage 5 (SETTINGS.md, owner 2 Dec): no Advanced section; its rows sit on Playback › Picture, Playback ›
     * Streaming and Audio › Sound. Library › Your Library has Look for new videos (owner, 26 Nov).
     */
    @Test
    public void advancedRowsLiveOnTheirOwnTabsAndLibraryLooksForNewVideos() {
        workspace.open(5, null);
        layout();
        assertNull("System has no Advanced section", root.findViewWithTag("settings.heading.Advanced"));
        assertNull(root.findViewWithTag("settings.preference.stream_buffer_size"));
        workspace.open(0, null);
        layout();
        assertNotNull(tagged("settings.heading.Picture"));
        assertNotNull(tagged("settings.preference.force_software_decoding"));
        assertNotNull(tagged("settings.preference.supernova_start_earlier"));
        // Stream buffer shows to everyone (owner, 3 Dec; J53); Parser synchronisation waits for the advanced mode.
        assertNotNull(tagged("settings.preference.stream_buffer_size"));
        assertNull(root.findViewWithTag("settings.preference.parser_sync_mode"));
        androidx.preference.TwoStatePreference force = fragment.findPreference("force_software_decoding");
        for (int i = 0; i < 9 && force != null; i++)
            force.performClick();
        workspace.open(0, null);
        layout();
        assertNotNull("Streaming shows in advanced mode", root.findViewWithTag("settings.heading.Streaming"));
        assertNotNull(root.findViewWithTag("settings.preference.stream_buffer_size"));
        Preference quit = fragment.findPreference(VideoPreferencesCommon.KEY_ADVANCED_VIDEO_QUIT);
        if (quit != null)
            quit.performClick();
        workspace.open(1, null);
        layout();
        boolean moved = false;
        for (String key : new String[] {"audio_interface_choice", "supernova_pcm_speed_engine",
                                        "enable_downmix_androidtv", "enable_dynamic_audio_delay"})
            moved |= root.findViewWithTag("settings.preference." + key) != null;
        assertTrue("Advanced's sound rows sit on Audio › Sound", moved);
        workspace.open(3, null);
        layout();
        assertNotNull(tagged("settings.preference.supernova_look_for_new"));
    }

    /**
     * P120 (SETTINGS.md › About; about-redesign/tv/05, 06): two columns. Moving down the left column shows each item
     * on the right; Right goes into it and Left comes back; the left row keeps a grey box while the remote is on
     * the right. Before P120: two buttons, then a list of versions beside their notes.
     */
    @Test
    public void p120AboutIsTwoColumnsAndTheLeftItemShowsOnTheRight() throws Exception {
        workspace.open(7, null);
        layout();
        assertNotNull(tagged("about.version"));
        assertNotNull(tagged("about.mark"));
        workspace.enter();
        layout();
        View whatsNew = tagged("about.left.whatsnew");
        assertTrue("Down from the tab lands on What's New", whatsNew.hasFocus());
        SettingsAboutPage page = (SettingsAboutPage)tagged("about.columns").getParent();
        assertEquals(SettingsAboutPage.WHATS_NEW, page.shown());
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(tagged("about.left.earlier").hasFocus());
        assertEquals("Down shows Earlier versions", SettingsAboutPage.EARLIER, page.shown());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue("Right moves into the right column", tagged("about.earlier").hasFocus());
        assertNotNull("the grey box on the row it came from", tagged("about.path.earlier").getBackground());
        key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue("Left goes back to the row", tagged("about.left.earlier").hasFocus());
        assertNull(tagged("about.path.earlier").getBackground());
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals(SettingsAboutPage.SERVICES, page.shown());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue("into the first service", tagged("about.service.TMDB").hasFocus());
        assertTrue("Back from the right column to its row", workspace.back());
        layout();
        assertTrue(tagged("about.left.services").hasFocus());
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(root, "s5-about");
    }

    /** #399: Android ended the app with the remote on Earlier versions; it came back on What's New. */
    @Test
    public void aboutComesBackOnTheRowItWasLeftOn() {
        workspace.open(7, null);
        layout();
        workspace.enter();
        layout();
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(tagged("about.left.earlier").hasFocus());
        android.os.Bundle kept = new android.os.Bundle();
        workspace.save(kept);
        SettingsWorkspace again = new SettingsWorkspace(fragment, kept);
        host.get().setContentView(again);
        root = again;
        layout();
        assertTrue(tagged("about.left.earlier").hasFocus());
        SettingsAboutPage page = (SettingsAboutPage)tagged("about.columns").getParent();
        assertEquals(SettingsAboutPage.EARLIER, page.shown());
    }

    /** P120: QR codes in About are 128 px at 1080p; a service with no single-colour mark gets a monogram. */
    @Test
    public void p120AboutCodesAre128pxAndLogosAreWhite() throws Exception {
        assertEquals(128, SettingsAboutPage.aboutCodeSide(1080));
        assertEquals(170, SettingsAboutPage.codeSide(1080));
        assertEquals("OS", SettingsAboutPage.monogram("OpenSubtitles"));
        assertEquals("JW", SettingsAboutPage.monogram("JustWatch"));
        assertEquals("TI", SettingsAboutPage.monogram("TheIntroDB"));
        assertTrue(SettingsAboutPage.logoId("TMDB") != 0);
        assertTrue(SettingsAboutPage.logoId("Trakt") != 0);
        // Brief H 31b: OpenSubtitles and TheIntroDB now have their own white marks; JustWatch keeps its monogram.
        assertTrue(SettingsAboutPage.logoId("OpenSubtitles") != 0);
        assertTrue(SettingsAboutPage.logoId("TheIntroDB") != 0);
        assertEquals(0, SettingsAboutPage.logoId("JustWatch"));
        assertEquals("Walkthrough fixes", SettingsAboutPage.sentence("walkthrough fixes"));
        java.util.List<com.archos.mediacenter.video.about.AboutCredits.Entry> rows =
            SettingsAboutPage.components(com.archos.mediacenter.video.about.AboutCredits.load(host.get()));
        int androidx = 0;
        for (com.archos.mediacenter.video.about.AboutCredits.Entry row : rows)
            if (row.name.equals("AndroidX"))
                androidx++;
        assertEquals("the AndroidX libraries are one row", 1, androidx);
        assertEquals("Player components first", "Player", AboutLists.group(rows.get(0)));
    }

    /** P120: notes grouped by page with "### Page"; every version keeps a date; parts of one version are one. */
    @Test
    public void p120VersionsAreGroupedByPageAndDated() throws Exception {
        org.json.JSONObject history = new org.json.JSONObject(
            "{\"current\":{\"version\":\"0.3.2\",\"date\":\"2026-12-11\",\"notes\":["
            + "\"## 0.3.2 (11 Dec 2026): fixes\",\"### Home\",\"One\",\"### Files\",\"Two\","
            + "\"## 0.3.1 (9 Dec 2026): first\",\"Three\",\"## 0.3.1: more\",\"Four\"]},"
            + "\"history\":[{\"version\":\"0.2\",\"date\":\"2026-11-19\",\"notes\":[\"Five\"]}]}");
        java.util.List<AboutHistory.Release> releases = AboutHistory.releases(history);
        assertEquals(3, releases.size());
        AboutHistory.Release newest = releases.get(0);
        assertEquals("0.3.2", newest.version);
        assertEquals("11 Dec 2026", newest.date);
        assertEquals("fixes", newest.summary);
        assertEquals(java.util.Arrays.asList("Home", "Files"), newest.pages());
        assertEquals(java.util.Arrays.asList("One"), newest.groups.get("Home"));
        assertEquals("0.3.1", releases.get(1).version);
        assertEquals(java.util.Arrays.asList("Three", "Four"), releases.get(1).allNotes());
        assertEquals("first, more", releases.get(1).summary);
        assertEquals("19 Nov 2026", releases.get(2).date);
        assertEquals("home", AboutHistory.iconOf("Home"));
        // The shipped history: every version has a date and it starts at 0.133 (P119).
        java.io.InputStream in = host.get().getAssets().open("foundation/release-history.json");
        String json = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A").next();
        java.util.List<AboutHistory.Release> shipped =
            AboutHistory.releases(new org.json.JSONObject(json));
        for (AboutHistory.Release release : shipped)
            assertFalse("a date for " + release.version, release.date.isEmpty());
        assertEquals("0.133", shipped.get(shipped.size() - 1).version);
    }

    /**
     * SETTINGS.md › System › Backup (owner, 27 Nov): four rows, no Android file picker; Restore lists every backup in
     * the backups folder, newest first, with the plain line about other devices at the foot.
     */
    @Test
    public void backupIsFourRowsAndRestoreListsTheFolder() throws Exception {
        // The usual folder, so the list names Download › Supernova › Backups and not this test's own random one.
        java.io.File folder = BackupFolder.folder(host.get());
        assertTrue(folder.mkdirs() || folder.isDirectory());
        java.io.File older = new java.io.File(folder, "Supernova backup 2026-12-01 0900.zip");
        java.io.File newer = new java.io.File(folder, "copied from another device.zip");
        java.nio.file.Files.write(older.toPath(), new byte[2048]);
        java.nio.file.Files.write(newer.toPath(), new byte[4096]);
        assertTrue(older.setLastModified(1_000_000_000_000L));
        assertTrue(newer.setLastModified(2_000_000_000_000L));
        workspace.open(5, null);
        layout();
        for (String key : new String[] {"supernova_backup_what", "supernova_backups_folder", "supernova_backup_now",
                                        "supernova_restore"})
            assertNotNull(tagged("settings.preference." + key));
        assertNotNull(tagged("settings.heading.Backup"));
        assertNull("the old Back up and restore screen is gone", root.findViewWithTag("settings.link.Backup & restore"));
        java.util.List<java.io.File> found = BackupFolder.backups(folder);
        assertEquals(newer, found.get(0));
        assertEquals("2 backups", BackupFolder.count(found.size()));
        // R292: the folder is counted on a worker, so a drive that has to wake up doesn't hold the page
        waitFor("2 backups");
        save("s5-backup");
        tagged("settings.preference.supernova_restore").performClick();
        Dialog list = ShadowDialog.getLatestDialog();
        java.util.ArrayList<View> foot = new java.util.ArrayList<>();
        list.getWindow().getDecorView().findViewsWithText(foot, "Backups from another device",
                                                          View.FIND_VIEWS_WITH_TEXT);
        assertFalse("the plain line at the foot", foot.isEmpty());
        assertTrue("the foot line is plain text that wraps, not a heading",
                   ((TextView)foot.get(0)).getText().toString().startsWith("Backups from another device: copy"));
        assertNull("no Android file picker opens",
                   org.robolectric.Shadows.shadowOf(host.get()).getNextStartedActivity());
        com.archos.mediacenter.video.leanback.PreviewPagesTest.captureMenu(list, "s5-restore-list");
    }

    /** "Choose" groups: Settings only holds no library data; Everything leaves private categories out. */
    @Test
    public void whatToBackUpChoosesTheGroups() {
        android.content.SharedPreferences prefs =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.get());
        prefs.edit().putString(BackupFolder.WHAT, "settings").commit();
        for (com.archos.mediacenter.video.utils.backup.BackupCategory c : BackupFolder.selected(prefs))
            assertEquals(0, BackupFolder.group(c));
        prefs.edit().putString(BackupFolder.WHAT, "everything").commit();
        for (com.archos.mediacenter.video.utils.backup.BackupCategory c : BackupFolder.selected(prefs))
            assertFalse(c.isPrivate());
        prefs.edit().putString(BackupFolder.WHAT, "choose")
            .putStringSet(BackupFolder.GROUPS, java.util.Set.of("4")).commit();
        assertTrue(BackupFolder.selected(prefs).contains(
            com.archos.mediacenter.video.utils.backup.BackupCategory.SOURCES));
        assertEquals("Download › Supernova › Backups", BackupFolder.label(BackupFolder.defaultFolder()));
    }

    /** Services › Trakt is a page (owner, 27 Nov; `11a`, `11b`): OK on the row opens it; Back returns to the rows. */
    @Test
    public void traktOpensAsAPageSignedOutAndSignedIn() throws Exception {
        android.content.SharedPreferences prefs =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.get());
        prefs.edit().putBoolean("supernova_integration_trakt", true).commit();
        com.archos.mediacenter.utils.trakt.Trakt.setAccessToken(prefs, null);
        workspace.open(4, null);
        layout();
        assertNotNull("Services has the Trakt row", root.findViewWithTag("settings.preference.trakt_signin"));
        root.findViewWithTag("settings.preference.trakt_signin").performClick();
        layout();
        // R133 (owner, 12 Dec): signed out, Trakt is a pop-up over the blurred page, New code focused.
        Dialog signIn = ShadowDialog.getLatestDialog();
        assertNotNull("the sign-in pop-up", signIn);
        View popUp = signIn.getWindow().getDecorView();
        assertNotNull(popUp.findViewWithTag("trakt.code"));
        View qr = popUp.findViewWithTag("trakt.qr");
        assertEquals(SettingsAboutPage.codeSide(host.get().getResources().getDisplayMetrics().heightPixels),
                     qr.getLayoutParams().width);
        assertTrue("New code is focused", popUp.findViewWithTag("trakt.newcode").hasFocus());
        assertEquals("https://trakt.tv/activate/ABCD1234", SettingsTraktPage.activateLink("ABCD1234"));
        assertEquals("Signed in to Trakt as fixture-viewer", TraktSignIn.signedInLine("fixture-viewer"));
        // The pop-up is as big as its content (no fixed window size), so it is measured for the render.
        popUp.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
                      View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
        popUp.layout(0, 0, popUp.getMeasuredWidth(), popUp.getMeasuredHeight());
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(popUp, "r133-trakt-sign-in");
        signIn.dismiss();
        layout();
        View again = root.findViewWithTag("settings.preference.trakt_signin");
        if (again == null) {
            // Back leaves the page for the tab's rows; open the tab afresh if they are still being drawn.
            workspace.open(4, null);
            layout();
            again = root.findViewWithTag("settings.preference.trakt_signin");
        }
        assertNotNull("the Services rows after Back", again);
        com.archos.mediacenter.utils.trakt.Trakt.setAccessToken(prefs, "fixture-token");
        prefs.edit().putString(com.archos.mediacenter.utils.trakt.Trakt.KEY_TRAKT_USER, "fixture-viewer")
            .putLong("trakt_last_sync", 1_780_000_000L).commit();
        layout();
        View signedInRow = root.findViewWithTag("settings.preference.trakt_signin");
        if (signedInRow == null) {
            workspace.open(4, null);
            layout();
            signedInRow = root.findViewWithTag("settings.preference.trakt_signin");
        }
        assertNotNull("the Trakt row while signed in", signedInRow);
        signedInRow.performClick();
        layout();
        for (String tag : new String[] {"trakt.sync", "trakt.change", "trakt.signout"})
            assertNotNull(tagged(tag));
        java.util.ArrayList<View> account = new java.util.ArrayList<>();
        root.findViewsWithText(account, "Signed in as fixture-viewer", View.FIND_VIEWS_WITH_TEXT);
        assertEquals(1, account.size());
        assertTrue(((TextView)tagged("trakt.synced")).getText().toString().startsWith("Last synced "));
        save("s5-trakt-signed-in");
        com.archos.mediacenter.utils.trakt.Trakt.setAccessToken(prefs, null);
    }

    @Test
    public void everyPointReleaseIsItsOwnVersion() throws Exception {
        org.json.JSONObject history = new org.json.JSONObject(
            "{\"current\":{\"version\":\"0.2.2\",\"notes\":[\"## 0.2.2: Fixes\",\"One\",\"## 0.2.1: First\","
            + "\"Two\"]},\"history\":[{\"version\":\"0.1\",\"notes\":[\"Three\"]}]}");
        java.util.List<String[]> versions = SettingsAboutPage.versions(history);
        assertEquals(3, versions.size());
        assertEquals("0.2.2", versions.get(0)[0]);
        assertEquals("• One", versions.get(0)[1]);
        assertEquals("0.2.1", versions.get(1)[0]);
        assertEquals("0.1", versions.get(2)[0]);
        // A version written in parts is one row, its parts one after another (About showed 0.158.13 twice).
        org.json.JSONObject parts = new org.json.JSONObject(
            "{\"current\":{\"version\":\"0.3\",\"notes\":[\"## 0.3: A\",\"One\",\"## 0.3: B\",\"Two\"]}}");
        java.util.List<String[]> merged = SettingsAboutPage.versions(parts);
        assertEquals(1, merged.size());
        assertEquals("• One\n• Two", merged.get(0)[1]);
    }

    /** 0.156 page pattern (mock-ups settings/03–05): tabs in the header, rows below, values level with titles. */
    /** Moving along the tabs switches the page at once (RULES §4); a tab's sections stack with their headings. */
    @Test
    public void tabsSwitchAtOnceAndRowsKeepTheirValueLevelWithTheTitle() {
        workspace.open(0, null);
        layout();
        View first = tagged("settings.tab.0"), second = tagged("settings.tab.1");
        assertSame("tabs live in one row", tagged("settings.tabs"), first.getParent());
        assertTrue(first.requestFocus());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue("Right moves to the next tab", second.hasFocus());
        assertNotNull("the focused tab opens its rows", tagged("settings.preference.favAudioLang"));
        key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertTrue(first.hasFocus());
        for (String heading : new String[] {"General", "Resume", "Skipping", "Picture"})
            assertNotNull(tagged("settings.heading." + heading));
        key(KeyEvent.KEYCODE_DPAD_DOWN);
        View row = root.findFocus();
        assertNotNull(row);
        assertTrue(String.valueOf(row.getTag()).startsWith("settings.preference."));
        key(KeyEvent.KEYCODE_DPAD_UP);
        assertTrue("Up from the first row returns to the open tab", first.hasFocus());
        // PL7: Seek previews sit in Playback › General.
        assertNotNull(tagged("settings.preference.seek_preview_mode"));
        ViewGroup hide = (ViewGroup)tagged("settings.preference.hide_controls_on_pause");
        View toggle = hide.findViewWithTag("settings.switch");
        // Everything in a row sits on the row's centre line (RULES; 0.157 Shield review #2).
        int[] rowAt = new int[2], toggleAt = new int[2];
        hide.getLocationInWindow(rowAt);
        toggle.getLocationInWindow(toggleAt);
        float rowCentre = rowAt[1] + hide.getHeight() / 2f, toggleCentre = toggleAt[1] + toggle.getHeight() / 2f;
        assertTrue("the switch is on the row's centre line", Math.abs(rowCentre - toggleCentre) <= 2);
    }

    /** Owner rule: up to ~5 short choices sit inline and Left/Right changes them straight away. */
    @Test
    public void shortChoicesAreInlineAndLeftRightSavesThem() {
        workspace.open(1, null);
        layout();
        ListPreference level = fragment.findPreference("supernova_pcm_speed_engine");
        assertNotNull(level);
        assertTrue(SettingsWorkspace.inline(level));
        View row = tagged("settings.preference.supernova_pcm_speed_engine");
        assertTrue(row.requestFocus());
        layout();
        View segments = row.findViewWithTag("settings.segments");
        assertEquals(View.VISIBLE, segments.getVisibility());
        int before = level.findIndexOfValue(level.getValue());
        int direction = before == 0 ? 1 : -1;
        key(direction > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(before + direction, level.findIndexOfValue(level.getValue()));
        assertTrue("focus stays on the row", row.hasFocus());
    }

    /** Stream buffer (owner, 3 Dec; settings-v3/tv/20): Standard · Large · Extra large on a stepper, for everyone. */
    @Test
    public void streamBufferIsAThreeSizeStepper() {
        workspace.open(0, null);
        layout();
        ListPreference buffer = fragment.findPreference("stream_buffer_size");
        assertNotNull(buffer);
        assertTrue(SettingsWorkspace.stepper(buffer));
        assertEquals("24", buffer.getValue());
        assertEquals("Standard", buffer.getEntry().toString());
        View row = tagged("settings.preference.stream_buffer_size");
        assertNotNull(row.findViewWithTag("settings.stepper.value"));
        assertTrue(row.requestFocus());
        layout();
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("48", buffer.getValue());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("96", buffer.getValue());
        assertEquals("Extra large", buffer.getEntry().toString());
    }

    /** A size typed into NOVA's old box moves to the nearest of the three; nothing larger than 96 MB. */
    @Test
    public void anOldTypedSizeMovesToTheNearestStep() {
        assertEquals("24", com.archos.mediacenter.video.utils.StreamBuffer.snap("30"));
        assertEquals("48", com.archos.mediacenter.video.utils.StreamBuffer.snap("50"));
        assertEquals("96", com.archos.mediacenter.video.utils.StreamBuffer.snap("400"));
        assertEquals("24", com.archos.mediacenter.video.utils.StreamBuffer.snap("not a size"));
    }

    @Test
    public void switchTrackRemainsDistinctWithWhiteAndBlackCustomAccents() {
        var prefs = PreferenceManager.getDefaultSharedPreferences(host.get());
        for (int accent : new int[] {Color.WHITE, Color.BLACK, 0xff62bbf3}) {
            prefs.edit().putInt("preview_accent41", accent).commit();
            SwitchCompat toggle = new SwitchCompat(host.get());
            PreviewSettings.styleSwitch(toggle);
            toggle.setBackground(null);
            toggle.setChecked(true);
            PreviewSettings.styleSwitch(toggle);
            assertArrayEquals("Restyling preserves native checked/enabled state", toggle.getDrawableState(),
                              toggle.getTrackDrawable().getState());
            toggle.jumpDrawablesToCurrentState();
            toggle.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
                           View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY));
            toggle.layout(0, 0, 200, 100);
            Bitmap image =
                Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888);
            toggle.draw(new Canvas(image));
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < 100; y++)
                for (int x = 0; x < 200; x++)
                    colours.add(image.getPixel(x, y));
            // No blue (RULES; player v10): on = white track with a dark knob, whatever the accent.
            assertTrue("White track visible", colours.contains(StandardSwitchDrawable.ON_TRACK));
            assertTrue("Dark knob visible", colours.contains(StandardSwitchDrawable.KNOB_ON));
            assertNotEquals(Color.WHITE, PreviewAccent.switchTrack(host.get()));
            assertNotEquals(Color.BLACK, PreviewAccent.switchTrack(host.get()));
            if (accent == 0xff62bbf3)
                assertEquals(accent, PreviewAccent.switchTrack(host.get()));
        }
    }

    @Test
    public void legacySwitchRetainsSeparateTrackAndThumbColours() {
        CheckBox box = new CheckBox(host.get());
        box.setButtonTintList(ColorStateList.valueOf(Color.WHITE));
        PreviewSettings.tintSwitches(box);
        assertNull(box.getButtonTintList());
        for (boolean checked : new boolean[] {false, true}) {
            box.setEnabled(true);
            box.setChecked(checked);
            Drawable icon = box.getButtonDrawable();
            icon.setBounds(0, 0, 60, 32);
            Bitmap image =
                Bitmap.createBitmap(60, 32, Bitmap.Config.ARGB_8888);
            icon.draw(new Canvas(image));
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < 32; y++)
                for (int x = 0; x < 60; x++)
                    if (Color.alpha(image.getPixel(x, y)) > 240)
                        colours.add(image.getPixel(x, y));
            // No blue (RULES; player v10): on = white track, dark knob; off = dark track, dim knob (R32).
            if (checked) {
                assertTrue(colours.contains(StandardSwitchDrawable.ON_TRACK));
                assertTrue(colours.contains(StandardSwitchDrawable.KNOB_ON));
            } else {
                assertTrue(colours.contains(StandardSwitchDrawable.KNOB_OFF));
                assertFalse("R32: no bright knob on an off switch", colours.contains(Color.WHITE));
                assertTrue(colours.contains(StandardSwitchDrawable.OFF));
            }
            box.setEnabled(false);
            image.eraseColor(Color.TRANSPARENT);
            icon = box.getButtonDrawable();
            icon.setBounds(0, 0, 60, 32);
            icon.draw(new Canvas(image));
            int maximumAlpha = 0;
            for (int y = 0; y < 32; y++)
                for (int x = 0; x < 60; x++)
                    maximumAlpha = Math.max(maximumAlpha, Color.alpha(image.getPixel(x, y)));
            assertTrue("Disabled switch remains visible but distinct", maximumAlpha > 0 && maximumAlpha < 255);
        }
    }

    @Test
    public void togglePersistsWithoutMovingFocusAndHiddenRowsRemainAbsent() {
        workspace.open(0, null);
        layout();
        View row = tagged("settings.preference.hide_controls_on_pause");
        row.requestFocus();
        boolean before = ((TwoStatePreference)fragment.findPreference("hide_controls_on_pause")).isChecked();
        row.performClick();
        layout();
        assertEquals(!before,
                     PreferenceManager.getDefaultSharedPreferences(host.get()).getBoolean("hide_controls_on_pause", true));
        assertTrue(row.hasFocus());
        workspace.back();
        workspace.open(0, null);
        layout();
        assertEquals(!before, ((TwoStatePreference)fragment.findPreference("hide_controls_on_pause")).isChecked());
    }

    @Test
    public void toggleStatesAreExplicitAndUnavailableRowsKeepFocusOutline() {
        workspace.open(0, null);
        layout();
        TwoStatePreference preference = fragment.findPreference("hide_controls_on_pause");
        for (boolean checked : new boolean[] {false, true}) {
            preference.setChecked(checked);
            layout();
            ViewGroup row = (ViewGroup)tagged("settings.preference.hide_controls_on_pause");
            assertEquals(View.GONE, row.findViewWithTag("settings.value").getVisibility());
            assertTrue(row.getContentDescription().toString().endsWith(checked ? "On" : "Off"));
        }
        preference.setEnabled(false);
        layout();
        ViewGroup row = (ViewGroup)tagged("settings.preference.hide_controls_on_pause");
        assertEquals(View.GONE, row.findViewWithTag("settings.value").getVisibility());
        assertFalse(row.findViewWithTag("settings.switch").isEnabled());
        assertEquals(1f, row.getAlpha(), 0f);
        assertTrue(row.requestFocus());
        assertTrue(row.hasFocus());
        boolean before = preference.isChecked();
        row.performClick();
        assertEquals(before, preference.isChecked());
    }

    @Test
    public void regionalLanguageChoicesBindBundledFlagsAndKeepNeutralFallback() {
        for (String key : new String[] {"favAudioLang", "favSubLang"}) {
            ListPreference p = new ListPreference(host.get());
            p.setPersistent(false);
            p.setKey(key);
            p.setTitle("Language");
            p.setEntries(new String[] {"English UK", "English US", "English", "Unknown"});
            p.setEntryValues(new String[] {"en-GB", "en-US", "en", "xx"});
            p.setValue("en");
            Dialog dialog = SettingsChoiceDialog.show(host.get(), p);
            for (int n = 0; n < 4; n++) {
                ViewGroup row = dialog.getWindow().getDecorView().findViewWithTag(n);
                Drawable icon = ((ImageView)row.getChildAt(0)).getDrawable();
                assertTrue(icon instanceof PreviewLanguageIcon);
                Object flag = ReflectionHelpers.getField(icon, "flag");
                if (n < 3)
                    assertNotNull(flag);
                else
                    assertNull(flag);
                assertTrue(row.requestFocus());
            }
            dialog.dismiss();
        }
    }

    @Test
    public void providerNamesBindLogosWithoutCatalogueAndHaveNoDoneRow() {
        MultiSelectListPreference p = new MultiSelectListPreference(host.get());
        p.setPersistent(false);
        p.setKey("streaming_providers_GB");
        p.setTitle("Providers");
        p.setEntries(new String[] {"Netflix", "Unknown provider"});
        p.setEntryValues(new String[] {"8", "999999"});
        p.setValues(Set.of("8"));
        PreviewPreferenceDialogs.show(fragment, p);
        Dialog dialog = ShadowDialog.getLatestDialog();
        View decor = dialog.getWindow().getDecorView();
        View label = decor.findViewWithTag("preview-label:1");
        ImageView netflix = (ImageView)((ViewGroup)label.getParent()).getChildAt(0);
        assertFalse(netflix.getDrawable() instanceof PreviewIcon);
        // R132 (owner, 12 Dec): the list has no Done row; ticks save as they are pressed.
        assertNull("no Done row", decor.findViewWithTag("preview-label:4"));
        dialog.dismiss();
    }

    @Test
    public void positiveSubtitleProxyImmediatelyUpdatesNativeLanguageDependency() {
        workspace.open(2, null);
        layout();
        ListPreference shown = fragment.findPreference("preview_subtitles_by_default");
        assertEquals("always", shown.getValue());
        View row = tagged("settings.preference.preview_subtitles_by_default");
        // #367: Off · Forced only · Always, with Left and Right; Off leaves the forced ones out too.
        press(row, KeyEvent.KEYCODE_DPAD_LEFT);
        press(row, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("off", shown.getValue());
        assertTrue(PreferenceManager.getDefaultSharedPreferences(host.get())
                       .getBoolean("supernova_hide_forced_subtitles", false));
        press(row, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("forced", shown.getValue());
        assertFalse(PreferenceManager.getDefaultSharedPreferences(host.get())
                       .getBoolean("supernova_hide_forced_subtitles", true));
        assertTrue(((TwoStatePreference)fragment.findPreference("subtitles_hide_default")).isChecked());
        assertFalse(fragment.findPreference("favSubLang").isEnabled());
        assertFalse(fragment.findPreference("subtitles_show_full_for_local_audio").isEnabled());
        press(row, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(fragment.findPreference("favSubLang").isEnabled());
        assertTrue(fragment.findPreference("subtitles_show_full_for_local_audio").isEnabled());
        // 0.158: the fonts rows sit in Subtitles › Default Appearance, after the live sample and style controls.
        assertNotNull(tagged("settings.preference.subtitle_fonts_folder_uri"));
        assertNotNull(tagged("settings.preference.subtitle_default_font"));
        assertNotNull(tagged("settings.subtitle.sample"));
        assertNotNull(tagged("settings.subtitle.position"));
        assertNotNull(tagged("settings.heading.Default Appearance"));
    }

    @Test
    public void mapAccountsForBaselineAndNativeSubtitleExtensionWithoutResurrectingHiddenState() {
        SettingsRegistry registry = new SettingsRegistry(host.get());
        assertEquals(252, registry.entries.size());
        assertEquals(22, registry.entries.stream().filter(e -> e.id.startsWith("N158")).count());
        assertEquals(1, registry.entries.stream().filter(e -> e.id.startsWith("N151") && !e.nested()).count());
        assertEquals(165, registry.entries.stream().filter(e -> e.id.startsWith("S")).count());
        assertEquals(5, registry.entries.stream().filter(e -> e.id.startsWith("N146") && !e.nested()).count());
        Set<String> ids = new HashSet<>();
        for (SettingsRegistry.Entry e : registry.entries) {
            assertTrue(ids.add(e.id));
            assertFalse(e.disposition.isEmpty());
            if (e.excluded())
                assertFalse(e.integration());
        }
        for (int i : SettingsLayout.TABS) {
            workspace.open(i, null);
            layout();
            assertEquals("tabs, the line under them, content", 3, ((ViewGroup)tagged("settings.category")).getChildCount());
        }
    }

    /** Owner, 19 Nov 2026: the skip rows use the sheet's words, as chips, values unchanged. */
    @Test
    public void skipRowsUseTheSheetsWords() {
        workspace.open(0, null);
        layout();
        ListPreference intro = fragment.findPreference("supernova_segment_intro");
        assertNotNull(intro);
        View row = tagged("settings.preference.supernova_segment_intro");
        assertNotNull(row);
        assertEquals(java.util.Arrays.asList("Off", "Show button", "Skip after 5 seconds", "Skip",
                                             "Skip when binge-watching"),
                     java.util.Arrays.asList(java.util.Arrays.stream(intro.getEntries())
                                                 .map(CharSequence::toString).toArray(String[]::new)));
        assertEquals(java.util.Arrays.asList("NORMAL", "PROMPT", "COUNT", "AUTO", "SMART"),
                     java.util.Arrays.asList(java.util.Arrays.stream(intro.getEntryValues())
                                                 .map(CharSequence::toString).toArray(String[]::new)));
        assertTrue(SettingsWorkspace.inline(intro));
        assertFalse("No NOVA words", containsText(row, "Play Normally"));
    }

    /** Owner question 2 Nov 2026: the OMDb key must be reachable; 0.158: Settings › Services › Ratings. */
    @Test
    public void ratingsKeyIsVisibleUnderLibraryAndMetadata() {
        workspace.open(4, null);
        layout();
        View row = tagged("settings.preference.omdb_api_key");
        assertTrue("row is shown", row.isShown());
        assertTrue("row is reachable with the remote", row.isFocusable());
        assertTrue("row is titled for the owner", containsText(row, "OMDb ratings key"));
    }

    private void press(View row, int key) {
        row.requestFocus();
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        layout();
    }

    private static boolean containsText(View view, String text) {
        if (view instanceof android.widget.TextView &&
            ((android.widget.TextView)view).getText().toString().contains(text))
            return true;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                if (containsText(((ViewGroup)view).getChildAt(i), text))
                    return true;
        return false;
    }

    @Test
    public void navigationStateSurvivesRecreationWithoutReplayingAnAction() {
        workspace.open(5, null);
        layout();
        View row = tagged("settings.preference.supernova_diagnostic_logging");
        row.requestFocus();
        Bundle state = new Bundle();
        fragment.onSaveInstanceState(state);
        SettingsWorkspace copy = new SettingsWorkspace(fragment, state);
        assertNotNull(copy.findViewWithTag("settings.heading.Diagnostics"));
        ViewGroup place = (ViewGroup)workspace.getParent();
        place.removeView(workspace);
        place.addView(copy);
        layout();
        View back = copy.findFocus();
        assertEquals("the remote is on its row", row.getTag(), back == null ? null : back.getTag());
        copy.dispose();
    }

    @Test
    public void choiceCancelAndAcceptedSelectionRestoreOpenerAndRespectVeto() {
        workspace.open(1, null);
        layout();
        View opener = tagged("settings.preference.supernova_pcm_speed_engine");
        ListPreference level = fragment.findPreference("supernova_pcm_speed_engine");
        assertNotNull(level);
        opener.requestFocus();
        Dialog dialog = SettingsChoiceDialog.show(host.get(), level);
        assertNotNull(dialog);
        dialog.getWindow().getDecorView().findViewWithTag(0).requestFocus();
        String original = level.getValue();
        // The shared choice list has no Cancel button: Back closes it.
        dialog.onBackPressed();
        layout();
        assertEquals(original, level.getValue());
        assertTrue(opener.hasFocus());
        level.setOnPreferenceChangeListener((p, value) -> false);
        dialog = SettingsChoiceDialog.show(host.get(), level);
        dialog.getWindow().getDecorView().findViewWithTag(0).performClick();
        assertTrue(dialog.isShowing());
        assertEquals(original, level.getValue());
        dialog.dismiss();
        level.setOnPreferenceChangeListener((p, value) -> true);
        dialog = SettingsChoiceDialog.show(host.get(), level);
        dialog.getWindow().getDecorView().findViewWithTag(0).performClick();
        layout();
        assertFalse(dialog.isShowing());
        assertEquals(level.getEntryValues()[0].toString(), level.getValue());
        assertTrue(opener.hasFocus());
    }

    /** "Look up skip times online" off hides the skipping choices but never itself, so it can be turned back on. */
    @Test
    public void integrationDisableAndReenableRetainsPolicyAndReconcilesChildren() {
        String master = SegmentSkippingPolicy.MASTER;
        workspace.open(0, null);
        layout();
        String child = null;
        SettingsRegistry registry = new SettingsRegistry(host.get());
        for (SettingsRegistry.Entry e : registry.in(0, "Skipping"))
            if (!e.key.equals(master) && root.findViewWithTag("settings.preference." + e.key) != null) {
                child = e.key;
                break;
            }
        assertNotNull(child);
        Preference policy = fragment.findPreference(child);
        assertNotNull(policy);
        String value = ((ListPreference)policy).getValue();
        tagged("settings.preference." + master).performClick();
        layout();
        assertNull(root.findViewWithTag("settings.preference." + child));
        assertNotNull("the switch itself stays", root.findViewWithTag("settings.preference." + master));
        tagged("settings.preference." + master).performClick();
        layout();
        assertNotNull(root.findViewWithTag("settings.preference." + child));
        assertEquals(value, ((ListPreference)fragment.findPreference(child)).getValue());
    }

    @Test
    public void advancedUnlockReparentsNativePreferencesWithoutResettingSavedValues() {
        workspace.open(0, null);
        layout();
        View original = tagged("settings.preference.force_software_decoding");
        original.requestFocus();
        androidx.preference.TwoStatePreference force = fragment.findPreference("force_software_decoding");
        assertNotNull(force);
        for (int i = 0; i < 9; i++)
            force.performClick();
        layout();
        assertTrue(PreferenceManager.getDefaultSharedPreferences(host.get())
                       .getBoolean(VideoPreferencesCommon.KEY_ADVANCED_VIDEO_ENABLED,
                                   false));
        assertNotNull(fragment.findPreference("dec_choice"));
        assertNull("Basic decoder control must leave the model after advanced unlock",
                   fragment.findPreference("force_software_decoding"));
        assertNotNull(root.findFocus());
        assertTrue(String.valueOf(root.findFocus().getTag()).startsWith("settings.preference."));
        Preference quit =
            fragment.findPreference(VideoPreferencesCommon.KEY_ADVANCED_VIDEO_QUIT);
        assertNotNull(quit);
        quit.performClick();
        layout();
        assertFalse(
            PreferenceManager.getDefaultSharedPreferences(host.get())
                .getBoolean(VideoPreferencesCommon.KEY_ADVANCED_VIDEO_ENABLED,
                            true));
        assertNull(fragment.findPreference("dec_choice"));
        assertNotNull(fragment.findPreference("force_software_decoding"));
        assertNotNull(root.findFocus());
    }

    @Test
    public void externalRestoreReconcilesNativeValuesWithoutReplayingActions() {
        workspace.open(0, null);
        layout();
        View row = tagged("settings.preference.hide_controls_on_pause");
        row.requestFocus();
        TwoStatePreference nativeValue = fragment.findPreference("hide_controls_on_pause");
        final int[] called = {0};
        nativeValue.setOnPreferenceChangeListener((p, v) -> {
            called[0]++;
            return true;
        });
        boolean updated = !nativeValue.isChecked();
        PreferenceManager.getDefaultSharedPreferences(host.get())
            .edit()
            .putBoolean("hide_controls_on_pause", updated)
            .putBoolean("subtitles_hide_default", true)
            .commit();
        layout();
        assertEquals(updated, nativeValue.isChecked());
        assertTrue(row.hasFocus());
        assertEquals(0, called[0]);
        workspace.open(2, null);
        layout();
        assertEquals("forced", ((ListPreference)fragment.findPreference("preview_subtitles_by_default")).getValue());
        assertFalse(fragment.findPreference("favSubLang").isEnabled());
    }

    @Test
    public void allTabsRenderTheirRealContent() throws Exception {
        for (int i : SettingsLayout.TABS) {
            workspace.open(i, null);
            layout();
            save("tab-" + i);
            assertTrue(tagged("settings.tab." + i).isShown());
        }
        workspace.open(5, "Backup");
        layout();
        save("backup");
        workspace.open(2, "OpenSubtitles");
        layout();
        save("opensubtitles");
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    public void render720p() throws Exception {
        render("720p");
    }

    @Test
    public void render1080p() throws Exception {
        render("1080p");
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-xxxhdpi")
    public void render4k() throws Exception {
        render("4k");
    }

    @Test
    public void renderEnlargedText() throws Exception {
        RuntimeEnvironment.setFontScale(1.5f);
        try {
            workspace.open(0, null);
            layout();
            render("large");
        } finally {
            RuntimeEnvironment.setFontScale(1f);
        }
    }

    private void render(String name) throws Exception {
        layout();
        // Every tab's word fits its box, unclipped, at every size (0.158 page sheet).
        ViewGroup tabs = (ViewGroup)tagged("settings.tabs");
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView t = (TextView)tabs.getChildAt(i);
            assertNotNull(t.getLayout());
            assertEquals(name + " tab " + i + " not cut", 0, t.getLayout().getEllipsisCount(0));
        }
        save(name + "-playback");
        workspace.open(5, null);
        layout();
        save(name + "-system");
    }

    private void save(String name) throws Exception {
        Bitmap image = Bitmap.createBitmap(root.getWidth(), root.getHeight(),
                                                                             Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));
        File file = new File("build/reports/settings-0143/" + name + ".png");
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file)) {
            image.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        image.recycle();
    }

    @Test
    public void audioTabUsesPurposeSpecificCopy() {
        workspace.open(1, null);
        layout();
        assertNotNull(tagged("settings.heading.Language"));
        assertNotNull(tagged("settings.heading.Sound"));
        View preferred = tagged("settings.preference.favAudioLang");
        assertTrue(containsText(preferred, "Preferred audio language"));
    }

    @Test
    public void switchThumbStaysCircularWhenCompatAssignsTallTrackBounds() {
        SettingsSwitchThumb thumb = new SettingsSwitchThumb(host.get());
        int diameter = thumb.getIntrinsicWidth();
        Bitmap image =
            Bitmap.createBitmap(diameter, diameter * 2, Bitmap.Config.ARGB_8888);
        thumb.setBounds(0, 0, diameter, diameter * 2);
        thumb.draw(new Canvas(image));
        assertEquals(0, Color.alpha(image.getPixel(diameter / 2, 0)));
        assertEquals(255, Color.alpha(image.getPixel(diameter / 2, diameter)));
        assertEquals(0, Color.alpha(image.getPixel(diameter / 2, diameter * 2 - 1)));
        image.recycle();
    }

    @Test
    public void sharedNavigationReachesEveryTabFromTheTopBar() throws Exception {
        ViewGroup old = (ViewGroup)root.getParent();
        old.removeView(root);
        TopNavigation nav = new TopNavigation(host.get(), root, index -> {}, workspace::atNavigationBoundary);
        nav.selectTab(4);
        host.get().setContentView(nav);
        nav.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        nav.layout(0, 0, 1920, 1080);
        for (int n : SettingsLayout.TABS) {
            workspace.open(n, null);
            layout();
            assertTrue(workspace.atNavigationBoundary());
            nav.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
            assertTrue(nav.findViewWithTag("semantic:topnav.settings").hasFocus());
            nav.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN));
            assertTrue(workspace.atNavigationBoundary());
        }
    }

    private void invalidateAll(View view) {
        view.invalidate();
        if (view instanceof ViewGroup)
            for (int n = 0; n < ((ViewGroup)view).getChildCount(); n++)
                invalidateAll(((ViewGroup)view).getChildAt(n));
    }

    @Test
    public void productionActivityRendersTheSharedHeaderOnGridAndCategory() throws Exception {
        // As in existing production-Activity fixtures, model AndroidX's installed signature permission.
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        var activity = Robolectric.buildActivity(VideoSettingsActivity.class).setup().visible();
        try {
            activity.get().getSupportFragmentManager().executePendingTransactions();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            View nav = ((ViewGroup)activity.get().findViewById(android.R.id.content)).getChildAt(0);
            assertTrue(nav instanceof TopNavigation);
            for (int n = 0; n < 4; n++) {
                nav.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
                nav.layout(0, 0, 1920, 1080);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
            }
            invalidateAll(nav);
            PreviewPagesTest.capture(nav, "0147-settings-global-grid");
            Bitmap pixels =
                BitmapFactory.decodeFile("build/reports/preview-ui/0147-settings-global-grid.png");
            int bright = 0;
            for (int y = 35; y < 76; y++)
                for (int x = 52; x < 266; x++) {
                    int colour = pixels.getPixel(x, y);
                    if (Color.red(colour) > 180 && Color.green(colour) > 180 &&
                        Color.blue(colour) > 180)
                        bright++;
                }
            assertTrue("Rendered SUPERNOVA brand remains visible", bright > 100);
            assertNotNull(nav.findViewWithTag("semantic:topnav.home"));
            assertNotNull(nav.findViewWithTag("semantic:topnav.network"));
            var actual =
                (VideoSettingsFragment.PrefsFragment)activity.get().getSupportFragmentManager().findFragmentById(
                    com.archos.mediacenter.video.R.id.settingsFragment);
            actual.workspace.open(1, null);
            for (int n = 0; n < 3; n++) {
                nav.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
                nav.layout(0, 0, 1920, 1080);
                Shadows.shadowOf(Looper.getMainLooper()).idle();
            }
            invalidateAll(nav);
            PreviewPagesTest.capture(nav, "0147-settings-global-category");
            assertNotNull(nav.findViewWithTag("semantic:topnav.settings"));
        } finally {
            activity.pause().stop().destroy();
        }
    }

    /**
     * B1 and D5 (0.158.8): Down walks every row of every tab in order, the Backup row on System included (it was
     * skipped from General to Diagnostics), and each focused row is wholly on screen.
     */
    @Test
    public void downReachesEveryRowOfEveryTabInOrderAndEachFocusedRowIsOnScreen() {
        for (int category : new int[] {0, 1, 2, 3, 4, 5}) {
            workspace.open(category, null);
            layout();
            assertTrue(tagged("settings.tab." + category).requestFocus());
            key(KeyEvent.KEYCODE_DPAD_DOWN);
            List<View> order = workspace.verticalOrder();
            assertFalse("tab " + category + " has rows", order.isEmpty());
            for (int i = 0; i < order.size(); i++) {
                View expected = order.get(i);
                View focused = root.findFocus();
                assertNotNull("tab " + category + " row " + i + " holds focus", focused);
                assertTrue("tab " + category + ": Down reaches " + expected.getTag() + " in order, not " +
                               focused.getTag(),
                           focused == expected || isInside(focused, expected));
                assertOnScreen(category, expected);
                if (expected instanceof SubtitleStyleBlock)
                    break; // the style block's own rows move with the standard focus search
                if (i < order.size() - 1)
                    key(KeyEvent.KEYCODE_DPAD_DOWN);
            }
        }
        workspace.open(5, null);
        layout();
        List<Object> tags = new java.util.ArrayList<>();
        for (View row : workspace.verticalOrder())
            tags.add(row.getTag());
        int backupRow = tags.indexOf("settings.preference.supernova_backup_what");
        assertTrue("System lists the Backup rows", backupRow > 0);
        assertTrue("Backup comes after General's row and before Diagnostics",
                   backupRow < tags.indexOf("settings.preference.supernova_diagnostic_logging"));
    }

    private static boolean isInside(View child, View parent) {
        for (android.view.ViewParent p = child.getParent(); p != null; p = p.getParent())
            if (p == parent)
                return true;
        return false;
    }

    private void assertOnScreen(int category, View row) {
        View scroll = row;
        while (scroll != null && !(scroll instanceof android.widget.ScrollView))
            scroll = scroll.getParent() instanceof View ? (View) scroll.getParent() : null;
        if (scroll == null)
            return;
        int[] rowAt = new int[2], scrollAt = new int[2];
        row.getLocationInWindow(rowAt);
        scroll.getLocationInWindow(scrollAt);
        assertTrue("tab " + category + ": " + row.getTag() + " starts on screen", rowAt[1] >= scrollAt[1] - 1);
        if (row.getHeight() > scroll.getHeight())
            return; // a block taller than the screen (the subtitle style block) starts on screen; its rows scroll
        assertTrue("tab " + category + ": " + row.getTag() + " ends on screen",
                   rowAt[1] + row.getHeight() <= scrollAt[1] + scroll.getHeight() + 1);
    }

    /** The audit's loose end: the sample was in the usual font whatever was chosen above it. */
    @Test
    public void theSubtitleSampleIsInTheChosenFont() throws Exception {
        workspace.open(2, null);
        layout();
        TextView sample = (TextView) tagged("settings.subtitle.sample");
        assertSame(SubtitleFont.USUAL, sample.getTypeface());
        File store = SubtitleFontsFolderSync.getFontsStoreDir(host.get());
        store.mkdirs();
        try (InputStream font = getClass().getResourceAsStream("/subtitle-font/blocks.ttf")) {
            Files.copy(font, new File(store, "blocks.ttf").toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        float usual = sample.getPaint().measureText("iiii");
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(host.get());
        prefs.edit().putString(VideoPreferencesCommon.KEY_SUBTITLE_FONTS_FOLDER_URI, "/storage/Fonts").commit();
        float step = sample.getTextSize() / 2;
        prefs.edit().putString(VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT, "blocks.ttf").commit();
        inFont(sample, 4 * step);
        assertTrue("another width than the usual font's", Math.abs(usual - 4 * step) > 4);
        sample.requestRectangleOnScreen(new Rect(0, 0, sample.getWidth(), sample.getHeight()), true);
        layout();
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(root, "subtitle-sample-chosen-font");
        prefs.edit().putString(VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT, "blocks.ttf#0.2").commit();
        inFont(sample, 8 * step);
        prefs.edit().putString(VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT, "gone.ttf").commit();
        inFont(sample, usual);
    }

    /** The test's letters are half their size wide, and as wide as their size in its second style; whole pixels each. */
    private void inFont(TextView sample, float wide) throws Exception {
        long until = System.nanoTime() + 20_000_000_000L;
        while (Math.abs(sample.getPaint().measureText("iiii") - wide) > 4) {
            assertTrue(wide + " but " + sample.getPaint().measureText("iiii"), System.nanoTime() < until);
            Thread.sleep(5);
            layout();
        }
    }

    /** R130 + R141 + R142 (owner, 12 Dec): Default appearance as standard rows; sentence case; plain wording. */
    @Test
    public void r130r140r142DefaultAppearanceRowsAndPlainWording() throws Exception {
        workspace.open(2, null);
        layout();
        TextView heading = (TextView)tagged("settings.heading.Default Appearance");
        assertEquals("Default appearance", heading.getText().toString());
        View outline = tagged("settings.subtitle.outline");
        assertNotNull("Outline is a switch", outline.findViewWithTag("settings.switch"));
        assertNotNull("each row has its icon", outline.findViewWithTag("settings.row.icon"));
        assertNotNull(tagged("settings.subtitle.background").findViewWithTag("settings.switch"));
        assertEquals("Sign in to Trakt first", SettingsLayout.unavailable("trakt_live_scrobbling"));
        assertEquals("Not used while Surround sound is on",
                     SettingsLayout.unavailable("player_spatialization_enabled"));
        assertEquals("Default", SettingsLayout.notChosen("subtitle_default_font"));
        assertEquals("When to show", SettingsLayout.sentenceCase("When To Show"));
        assertEquals("Search languages",
                     com.archos.mediacenter.video.leanback.ChoiceListSearch.prompt("Audio preferred languages"));
        assertEquals("Everything, settings only, or pick the parts", SettingsLayout.copy("supernova_backup_what")[1]);
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(root, "r130-default-appearance");
    }

    /** R135 (owner, 12 Dec): JustWatch is a plain credit line under Where to watch, not a row that goes nowhere. */
    @Test
    public void r135JustWatchIsAPlainLine() throws Exception {
        android.content.SharedPreferences prefs =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.get());
        prefs.edit().putBoolean("streaming_enabled", true).commit();
        workspace.open(4, null);
        layout();
        View credit = root.findViewWithTag("settings.credit.justwatch");
        if (credit != null) {
            assertFalse("not focusable", credit.isFocusable());
            assertEquals("Streaming availability from JustWatch", ((TextView)credit).getText().toString());
        }
        assertNull("no JustWatch row", root.findViewWithTag("settings.preference.(JustWatch)"));
        com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(root, "r135-where-to-watch");
    }

    /** R137 (owner, 12 Dec): Backups folder › Change opens the one folder picker, never a keyboard. */
    @Test
    public void r137ChangeOpensTheFolderPicker() throws Exception {
        workspace.open(5, null);
        layout();
        tagged("settings.preference.supernova_backups_folder").performClick();
        layout();
        Dialog picker = ShadowDialog.getLatestDialog();
        assertNotNull(picker);
        java.util.ArrayList<View> heading = new java.util.ArrayList<>();
        // Pop-up menus carry no visible title (RULES, 2 Nov 2026); the task is named on the panel.
        picker.getWindow().getDecorView().findViewsWithText(heading, FolderChooser.BACKUPS,
                                                            View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        assertFalse("the picker's heading states the task", heading.isEmpty());
        View focused = picker.getWindow().getDecorView().findFocus();
        assertNotNull("focus is in the picker", focused);
        java.util.ArrayList<View> use = new java.util.ArrayList<>();
        focused.findViewsWithText(use, "Use this folder", View.FIND_VIEWS_WITH_TEXT);
        assertFalse("focus starts on Use this folder, not New folder", use.isEmpty());
        com.archos.mediacenter.video.leanback.PreviewPagesTest.captureMenu(picker, "r137-backups-folder-picker");
        picker.dismiss();
    }

    /** R138 + R139 + R143: dots before notes; licence text reflowed; QR codes kept once made, never drawn on build. */
    @Test
    public void r138r139r143AboutNotesLicenceAndCodes() throws Exception {
        assertEquals("\u2022  Search finds titles faster", SettingsAboutPage.dotted("Search finds titles faster"));
        List<String> paragraphs = AboutLists.paragraphs(
            "Permission is hereby granted, free of charge,\nto any person obtaining a copy.\n\n"
                + "1. The above copyright notice\nshall be included.\n- A list item\n");
        assertEquals(3, paragraphs.size());
        assertEquals("Permission is hereby granted, free of charge, to any person obtaining a copy.",
                     paragraphs.get(0));
        assertEquals("1. The above copyright notice shall be included.", paragraphs.get(1));
        assertEquals("Back returns to the list · Up and Down scroll a page at a time", SettingsAboutPage.LICENCE_KEYS);
        Bitmap made = SettingsAboutPage.qr("https://example.org");
        assertSame(made, SettingsAboutPage.keep("https://example.org", made));
        assertSame("kept once made", made, SettingsAboutPage.kept("https://example.org"));
        String source = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(
            "src/main/java/com/archos/mediacenter/video/leanback/settings/SettingsAboutPage.java")), "UTF-8");
        assertFalse("no code drawn while the page is built", source.contains("code.setImageBitmap(qr("));
    }

    /** R346: a visit to About ends when it is left: the window goes on telling only what is on screen. */
    @Test
    public void r346AboutIsForgottenOnceLeft() {
        int told = toldOfTheFocus();
        for (int visit = 0; visit < 5; visit++) {
            workspace.open(7, null);
            layout();
            assertNotNull(tagged("about.columns"));
            workspace.open(0, null);
            layout();
        }
        assertEquals(told, toldOfTheFocus());
    }

    private int toldOfTheFocus() {
        java.util.List<?> told = ReflectionHelpers.getField(root.getViewTreeObserver(), "mOnGlobalFocusListeners");
        return told == null ? 0 : told.size();
    }
}
