package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.leanback.Marquee;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.util.List;
import java.util.Locale;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import org.slf4j.LoggerFactory;
import static org.junit.Assert.*;

/**
 * P79 (owner, 4 Dec; brief F step 1 item 7): every Settings tab and panel rendered beside its approved mock-up
 * (`docs/design/proposals/settings-v3/tv/`), the render on the left, the mock-up on the right, the whole tab top to
 * bottom. A "done" Settings row needs these pairs, not a render alone. The test also checks what P79 found wrong:
 * three or more choices are a stepper with ‹ ›, two are chips, and no line runs under a section's last row.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class SettingsMockupPairsTest {
    static final String MOCKUPS = "docs/design/proposals/settings-v3/tv/";
    /** P120's About frames, reached from MOCKUPS. */
    static final String ABOUT = "../../about-redesign/tv/";
    /** The System tab with its Screensaver group (22 Dec), which replaces `12-system`. */
    static final String SCREENSAVER = "../../screensaver-v2/tv/";
    /** The Library tab with its Shield Home Screen group (22 Dec), which replaces `07-library`. */
    static final String HOME_SCREEN = "../../home-screen-rows-v1/tv/";
    private ActivityController<TopNavigationTest.Host> host;
    private VideoSettingsFragment.PrefsFragment fragment;
    private View root;
    private SettingsWorkspace workspace;

    @Before
    public void setup() {
        Application app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "systemLocale", Locale.getDefault());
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
        fragment = new SettingsPrefsFragment();
        host.get().getSupportFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commitNow();
        root = fragment.requireView();
        workspace = fragment.workspace;
        layout(1080);
    }

    @After
    public void close() throws Exception {
        if (host != null)
            host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    private static int countTagged(View view, String tag) {
        int found = tag.equals(view.getTag()) ? 1 : 0;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                found += countTagged(((ViewGroup)view).getChildAt(i), tag);
        return found;
    }

    private void layout(int height) {
        for (int i = 0; i < 4; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 1920, height);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    /** The seven tabs, each the height of its mock-up so the whole tab shows (CLAUDE.md "Whole picture"). */
    @Test
    public void everyTabBesideItsMockup() throws Exception {
        workspace.open(0, null);
        PreviewPagesTest.capture(pair("01-playback"), "settings-pair-01-playback");
        PreviewPagesTest.capture(pair("20-playback-streaming"), "settings-pair-20-playback-streaming");
        workspace.open(1, null);
        PreviewPagesTest.capture(pair("02-audio"), "settings-pair-02-audio");
        workspace.open(2, null);
        PreviewPagesTest.capture(pair("03-subtitles"), "settings-pair-03-subtitles");
        workspace.open(3, null);
        PreviewPagesTest.capture(pair(HOME_SCREEN + "01-settings-library-shield-home-screen"),
                                 "settings-pair-07-library");
        workspace.open(4, null);
        PreviewPagesTest.capture(pair("09-services"), "settings-pair-09-services");
        workspace.open(5, null);
        PreviewPagesTest.capture(pair(SCREENSAVER + "01-settings-system-screensaver"), "settings-pair-12-system");
        workspace.open(7, null);
        // P120 (11 Dec): About is the two-column page; its frames are paired in p120AboutBesideItsMockups.
        PreviewPagesTest.capture(pair(ABOUT + "05-whats-new"), "settings-pair-16-about");
    }

    /** The panels a row opens, each beside its mock-up. */
    @Test
    public void everyPanelBesideItsMockup() throws Exception {
        workspace.open(2, null);
        PreviewPagesTest.capture(panel("languages_list", "04-subtitle-search-languages"), "settings-pair-04-languages");
        closePanel();
        PreviewPagesTest.capture(panel("subtitle_default_font", "06-font"), "settings-pair-06-font");
        closePanel();
        workspace.open(3, null);
        PreviewPagesTest.capture(panel("supernova_clear_history", "08-clear-viewing-history"),
                                 "settings-pair-08-clear-history");
        closePanel();
        workspace.open(4, null);
        PreviewPagesTest.capture(panel("streaming_providers_{country}", "10-your-services"),
                                 "settings-pair-10-your-services");
        closePanel();
        workspace.open(5, null);
        PreferenceManager.getDefaultSharedPreferences(root.getContext()).edit()
            .putString(BackupFolder.WHAT, "choose").commit();
        workspace.open(5, null);
        PreviewPagesTest.capture(panel(BackupFolder.WHAT, "13-what-to-back-up"), "settings-pair-13-what-to-back-up");
        closePanel();
        PreviewPagesTest.capture(panel(BackupFolder.RESTORE, "14-restore"), "settings-pair-14-restore");
        closePanel();
    }

    /**
     * Scanning rules (owner, approved 4 Dec): Library › Finding Videos beside `scanning-rules/tv/01`, and Skip
     * folders named beside `02` v2 (Sample and one of Your Names ticked).
     */
    @Test
    public void findingVideosBesideTheScanningMockups() throws Exception {
        android.content.SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(root.getContext());
        prefs.edit().putString(com.archos.mediaprovider.video.ScanRules.SKIP_SMALL, "100").commit();
        SkipFoldersPanel.add(prefs, "Making of");
        SkipFoldersPanel.toggle(prefs, "Sample");
        workspace.open(3, null);
        layout(1080);
        assertNotNull(root.findViewWithTag("settings.heading.Finding Videos"));
        for (String key : new String[] {com.archos.mediacenter.video.scanning.LookForNewVideos.KEY,
                                        com.archos.mediaprovider.video.ScanRules.WATCH_DEVICE,
                                        com.archos.mediaprovider.video.ScanRules.SKIP_SMALL,
                                        com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS})
            assertNotNull(key, root.findViewWithTag("settings.preference." + key));
        String skip = com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS;
        View folders = root.findViewWithTag("settings.preference." + skip);
        assertTrue(containsText(folders, "Sample, Making of"));
        Bitmap design = mockup("../../scanning-rules/tv/01-library-finding-videos");
        layout(design.getHeight());
        PreviewPagesTest.capture(beside(root, "../../scanning-rules/tv/01-library-finding-videos"),
                                 "scan-rules-pair-01-finding-videos");
        layout(1080);
        PreviewPagesTest.capture(panel(skip, "../../scanning-rules/tv/02-skip-folders-named"),
                                 "scan-rules-pair-02-skip-folders-named");
        closePanel();
    }

    /**
     * Brief F step 2 item 0a: Subtitles › OpenSubtitles. Signed out, OK on the row opens the sign-in page straight
     * away, the keyboard beside it (`05b`); signed in, the account panel beside the row (`05c`). Made-up account.
     */
    @Test
    public void openSubtitlesBesideItsMockups() throws Exception {
        workspace.open(2, null);
        layout(1080);
        View row = root.findViewWithTag("settings.preference." + InlineOpenSubtitles.KEY);
        assertNotNull("OpenSubtitles is a row of Downloading", row);
        assertTrue(containsText(row, "Not signed in"));
        assertTrue(containsText(row, "Where subtitles are downloaded from"));
        before = ShadowDialog.getLatestDialog();
        row.performClick();
        layout(1080);
        assertSame("no panel first when signed out", before, ShadowDialog.getLatestDialog());
        for (String tag : new String[] {"credential.breadcrumb", "credential.username", "credential.password",
                                        "credential.reveal", "credential.save", "credential.signup",
                                        "credential.keyboard.username", "credential.help"})
            assertNotNull(tag, root.findViewWithTag(tag));
        assertTrue(containsText(root.findViewWithTag("credential.breadcrumb"), "Subtitles › OpenSubtitles › Sign in"));
        assertTrue(containsText(root, "A free account downloads 20 subtitles a day."));
        assertTrue(containsText(root, "No account yet?"));
        assertEquals(View.VISIBLE, root.findViewWithTag("credential.keyboard.username").getVisibility());
        android.view.ViewGroup user = root.findViewWithTag("credential.username");
        ((android.widget.EditText)user.getChildAt(1)).setText("cinephile_42");
        android.view.ViewGroup secret = root.findViewWithTag("credential.password");
        ((android.widget.EditText)secret.getChildAt(1)).setText("made-up-pass");
        assertTrue("the password is hidden until the eye is pressed",
                   ((android.widget.EditText)secret.getChildAt(1)).getTransformationMethod()
                       instanceof android.text.method.PasswordTransformationMethod);
        layout(1080);
        PreviewPagesTest.capture(beside(root, "05b-opensubtitles-sign-in"),
                                 "settings-pair-05b-opensubtitles-sign-in");
        assertTrue(workspace.back());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        root.getContext().getSharedPreferences("opensubtitles_credentials", 0).edit()
            .putString("OPENSUBTITLES_USERNAME", "cinephile_42")
            .putString("OPENSUBTITLES_PASSWORD", "made-up-pass")
            .putInt(com.archos.mediacenter.video.utils.OpenSubtitlesApiHelper.PREF_LAST_REMAINING_DOWNLOADS, 17)
            .putInt(com.archos.mediacenter.video.utils.OpenSubtitlesApiHelper.PREF_LAST_ALLOWED_DOWNLOADS, 20)
            .commit();
        workspace.open(2, null);
        layout(1080);
        row = root.findViewWithTag("settings.preference." + InlineOpenSubtitles.KEY);
        assertTrue("signed in, the row names the account", containsText(row, "cinephile_42"));
        before = ShadowDialog.getLatestDialog();
        row.requestFocus();
        row.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        opened = ShadowDialog.getLatestDialog();
        assertNotSame("signed in, OK opens the account panel", before, opened);
        View panel = opened.getWindow().getDecorView();
        assertTrue(containsText(panel.findViewWithTag("opensubtitles.left"), "17 of 20"));
        assertTrue(containsText(panel, "Signed in to OpenSubtitles"));
        assertTrue(containsText(panel, "Next 20 from"));
        assertNotNull(panel.findViewWithTag("opensubtitles.change"));
        assertTrue("Change account is focused first", panel.findViewWithTag("opensubtitles.change").isFocused());
        PreviewPagesTest.capture(beside(overPage(opened), "05c-opensubtitles-signed-in"),
                                 "settings-pair-05c-opensubtitles-signed-in");
        panel.findViewWithTag("opensubtitles.signout").performClick();
        layout(1080);
        assertFalse(InlineOpenSubtitles.signedIn(root.getContext()));
        row = root.findViewWithTag("settings.preference." + InlineOpenSubtitles.KEY);
        assertTrue("signed out again", containsText(row, "Not signed in"));
    }

    /**
     * Brief F step 2 item 0a: Restore › a backup › In This Backup beside `14b` (what it holds, Restore this backup,
     * which asks first), then the restore's progress and Restart now in the Restore row beside `15`.
     */
    @Test
    public void inThisBackupAndRestoreProgressBesideTheirMockups() throws Exception {
        workspace.open(5, null);
        layout(1080);
        View restoreRow = root.findViewWithTag("settings.preference." + BackupFolder.RESTORE);
        assertNotNull(restoreRow);
        restoreRow.requestFocus();
        java.util.Set<com.archos.mediacenter.video.utils.backup.BackupCategory> everything =
            java.util.EnumSet.allOf(com.archos.mediacenter.video.utils.backup.BackupCategory.class);
        boolean[] restored = {false};
        long when = System.currentTimeMillis() - 60000L;
        Dialog review = InThisBackupPanel.show(root.getContext(), restoreRow,
                                               InThisBackupPanel.heading(when, System.currentTimeMillis()),
                                               InThisBackupPanel.made("0.158.9 · Everything · 4.2 MB"),
                                               InThisBackupPanel.parts(everything), () -> restored[0] = true, null);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View panel = review.getWindow().getDecorView();
        assertTrue(containsText(panel, "Everything · 4.2 MB · made on Supernova 0.158.9"));
        assertTrue(containsText(panel.findViewWithTag("backup.review.part.Settings"), "All tabs"));
        assertTrue(containsText(panel.findViewWithTag("backup.review.part.Subtitle fonts"), "Not in this backup"));
        assertTrue(containsText(panel, "Restoring replaces what is here now with what is in this backup."));
        assertTrue("Restore this backup is focused", panel.findViewWithTag("backup.review.restore").isFocused());
        PreviewPagesTest.capture(beside(overPage(review), "14b-in-this-backup"), "settings-pair-14b-in-this-backup");
        panel.findViewWithTag("backup.review.restore").performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse("it asks first", restored[0]);
        assertTrue("Keep it is focused first", panel.findViewWithTag("backup.review.keep").isFocused());
        View undone = panel.findViewWithTag("backup.review.undone");
        assertEquals(View.INVISIBLE, undone.getVisibility());
        panel.findViewWithTag("backup.review.confirm").requestFocus();
        assertEquals("beside the focused Restore", View.VISIBLE, undone.getVisibility());
        panel.findViewWithTag("backup.review.confirm").performClick();
        assertTrue(restored[0]);
        assertFalse(review.isShowing());
        android.content.SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(root.getContext());
        prefs.edit().putInt(BackupFolder.RESTORE_PROGRESS, 55)
            .putString(BackupFolder.RESTORE_STATUS, "Restoring…").commit();
        workspace.open(5, null);
        layout(1080);
        restoreRow = root.findViewWithTag("settings.preference." + BackupFolder.RESTORE);
        restoreRow.requestFocus();
        layout(1080);
        assertEquals(View.VISIBLE, restoreRow.findViewWithTag("settings.progress").getVisibility());
        assertTrue(containsText(restoreRow, "Restoring…"));
        assertTrue(containsText(restoreRow, "Stop"));
        PreviewPagesTest.capture(beside(root, "15-restore-progress"), "settings-pair-15-restore-progress");
        prefs.edit().putInt(BackupFolder.RESTORE_PROGRESS, -1).putString(BackupFolder.RESTORE_STATUS, "")
            .putLong(BackupFolder.RESTORED_AT, System.currentTimeMillis()).commit();
        workspace.open(5, null);
        layout(1080);
        restoreRow = root.findViewWithTag("settings.preference." + BackupFolder.RESTORE);
        restoreRow.requestFocus();
        layout(1080);
        assertEquals(View.GONE, restoreRow.findViewWithTag("settings.progress").getVisibility());
        assertTrue(containsText(restoreRow, "Done · restart to finish"));
        assertTrue(containsText(restoreRow, "Restart now"));
        assertTrue(containsText(restoreRow, "restored"));
        PreviewPagesTest.capture(beside(root, "15-restore-progress"), "settings-pair-15-restart-now");
        prefs.edit().remove(BackupFolder.RESTORED_AT).commit();
    }

    /**
     * P120 (owner, 11 Dec; SETTINGS.md › About): two columns, no pop-ups. What's New grouped by page (`05`), Earlier
     * versions (`06`), Services opening in place with a white logo and a 128 px QR code (`10`), licences opening in
     * place with Read the licence and "Source <site>" (`11`), and the licence text in the right column (`09`). Before
     * P120 About had two buttons whose lists and pop-ups floated over the page.
     */
    @Test
    public void p120AboutBesideItsMockups() throws Exception {
        workspace.open(7, null);
        layout(1080);
        int before = ShadowDialog.getShownDialogs().size();
        workspace.enter();
        layout(1080);
        View whatsNew = root.findViewWithTag("about.left.whatsnew");
        assertNotNull(whatsNew);
        assertTrue("Down from the tab lands on What's New", whatsNew.hasFocus());
        assertNotNull("the newest version on the right", root.findViewWithTag("about.whatsnew"));
        // 0.162.1's notes start with General.
        assertNotNull("its notes grouped by page", root.findViewWithTag("about.group.General"));
        PreviewPagesTest.capture(beside(root, ABOUT + "05-whats-new"), "p120-about-05-whats-new");
        View earlier = root.findViewWithTag("about.left.earlier");
        assertTrue(earlier.requestFocus());
        layout(1080);
        assertNotNull("Down shows Earlier versions on the right", root.findViewWithTag("about.earlier"));
        assertNotNull("back to 0.133", root.findViewWithTag("about.release.0.133"));
        PreviewPagesTest.capture(beside(root, ABOUT + "06-earlier-versions"), "p120-about-06-earlier-versions");
        View services = root.findViewWithTag("about.left.services");
        assertTrue(services.requestFocus());
        layout(1080);
        View tmdb = root.findViewWithTag("about.service.TMDB");
        assertNotNull(tmdb);
        View trakt = root.findViewWithTag("about.service.Trakt");
        assertNotNull(trakt);
        assertTrue(trakt.requestFocus());
        layout(1080);
        View traktBox = root.findViewWithTag("about.service.Trakt.box");
        View panel = traktBox.findViewWithTag("about.panel");
        assertEquals("the focused service opens in place", View.VISIBLE, panel.getVisibility());
        assertTrue(containsText(panel, "trakt.tv"));
        assertEquals(1, countShown(root, "about.code"));
        PreviewPagesTest.capture(beside(root, ABOUT + "10-services-v2"), "p120-about-10-services");
        assertTrue(tmdb.requestFocus());
        layout(1080);
        assertEquals("moving on closes it", View.GONE, panel.getVisibility());
        assertTrue(containsText(root.findViewWithTag("about.service.TMDB.box"), "not endorsed or certified by TMDB"));
        assertEquals("one QR code on screen", 1, countShown(root, "about.code"));
        View licences = root.findViewWithTag("about.left.licences");
        assertTrue(licences.requestFocus());
        layout(1080);
        View ffmpeg = root.findViewWithTag("about.licence.FFmpeg");
        assertNotNull(ffmpeg);
        View read = root.findViewWithTag("about.read.FFmpeg");
        assertFalse("R264: the name row takes no focus", ffmpeg.isFocusable());
        assertTrue(workspace.findViewWithTag("about.left.licences").dispatchKeyEvent(key(KeyEvent.KEYCODE_DPAD_RIGHT)));
        for (int i = 0; i < 20 && !read.hasFocus(); i++) {
            View was = root.findFocus();
            assertTrue(was.dispatchKeyEvent(key(KeyEvent.KEYCODE_DPAD_DOWN)));
            layout(1080);
            assertTrue("R264: Down lands on the next licence's button",
                       String.valueOf(root.findFocus().getTag()).startsWith("about.read."));
            assertNotSame(was, root.findFocus());
            assertEquals("one card open", 1, countShown(root, "about.panel"));
        }
        assertTrue(read.hasFocus());
        View box = root.findViewWithTag("about.licence.FFmpeg.box");
        TextView name = box.findViewWithTag("about.name");
        assertTrue("R265: the name scrolls while its card is open", Marquee.scrolling(name));
        assertTrue("R266: a plain line", containsText(ffmpeg, "Plays most video and audio formats"));
        assertTrue("R266: the technical notes in the card", containsText(box, "LGPL2.1 build"));
        assertTrue("Read the licence shows", read.isShown());
        assertTrue(root.findViewWithTag("about.source.FFmpeg").isShown());
        PreviewPagesTest.capture(beside(root, ABOUT + "11-licences-v2"), "p120-about-11-licences");
        read.performClick();
        layout(1080);
        assertNotNull("the licence text in the right column", root.findViewWithTag("about.licenceBody"));
        // R139: no Back to the list button; the text holds focus (R273) and the keys turn its pages.
        assertTrue(root.findViewWithTag("about.licenceBody").hasFocus());
        PreviewPagesTest.capture(beside(root, ABOUT + "09-licence-text"), "p120-about-09-licence-text");
        assertTrue("Back returns to the list", workspace.back());
        layout(1080);
        assertNull(root.findViewWithTag("about.licenceBody"));
        assertTrue("on the licence's button", root.findViewWithTag("about.read.FFmpeg").hasFocus());
        assertEquals("no pop-ups anywhere in About", before, ShadowDialog.getShownDialogs().size());
    }

    private static KeyEvent key(int code) {
        return new KeyEvent(KeyEvent.ACTION_DOWN, code);
    }

    private static int countShown(View view, String tag) {
        int found = tag.equals(view.getTag()) && view.isShown() ? 1 : 0;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                found += countShown(((ViewGroup)view).getChildAt(i), tag);
        return found;
    }

    /**
     * Brief F step 2 item 0a: Skip folders named › Add a name is a page with the keyboard beside it
     * (`scanning-rules/tv/03`); Add puts the name in Your Names, ticked, and Skip folders named opens again.
     */
    @Test
    public void addANameBesideItsMockup() throws Exception {
        workspace.open(3, null);
        layout(1080);
        String skip = com.archos.mediaprovider.video.ScanRules.SKIP_FOLDERS;
        View row = root.findViewWithTag("settings.preference." + skip);
        assertNotNull(row);
        row.requestFocus();
        row.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        Dialog list = ShadowDialog.getLatestDialog();
        View add = rowWith(list.getWindow().getDecorView(), SkipFoldersPanel.ADD);
        assertNotNull("the list starts with Add a name", add);
        add.performClick();
        layout(1080);
        assertFalse("the list closes for the page", list.isShowing());
        // The fragment's own workspace now (the one the Skip folders row reaches), and how many are on screen.
        SettingsWorkspace live = fragment.workspace;
        int workspaces = countTagged(root, "settings.workspace");
        Object section = ReflectionHelpers.getField(live, "section");
        assertSame("no keyboard pop-up in place of the page (section " + section + ")", list,
                   ShadowDialog.getLatestDialog());
        assertEquals("the workspace shows Add a name (same as the test's: " + (live == workspace) + ", workspaces "
                         + workspaces + ")", SettingsWorkspace.ADD_NAME_PAGE, section);
        for (String tag : new String[] {"addname.breadcrumb", "addname.field", "addname.add", "addname.keyboard",
                                        "addname.help"})
            assertNotNull(tag, root.findViewWithTag(tag));
        assertTrue(containsText(root.findViewWithTag("addname.breadcrumb"), "Library › Skip folders named › Add a name"));
        AddNamePage page = (AddNamePage)root.findViewWithTag("addname.breadcrumb").getParent();
        page.type("Making of");
        layout(1080);
        PreviewPagesTest.capture(beside(root, "../../scanning-rules/tv/03-add-a-name"),
                                 "scan-rules-pair-03-add-a-name");
        root.findViewWithTag("addname.add").performClick();
        layout(1080);
        android.content.SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(root.getContext());
        assertTrue("the name arrives ticked", SkipFoldersPanel.ticked(prefs, "Making of"));
        Dialog again = ShadowDialog.getLatestDialog();
        assertNotSame("Skip folders named opens again", list, again);
        assertTrue(again.isShowing());
        assertTrue(containsText(again.getWindow().getDecorView(), "Making of"));
        again.dismiss();
    }

    /** The clickable row holding a label that reads exactly {@code name}. */
    private static View rowWith(View view, String name) {
        if (view instanceof android.widget.TextView
            && ((android.widget.TextView)view).getText().toString().equals(name)) {
            for (View at = view; at != null; at = at.getParent() instanceof View ? (View)at.getParent() : null)
                if (at.isClickable())
                    return at;
            return null;
        }
        if (view instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup)view).getChildCount(); i++) {
                View found = rowWith(((android.view.ViewGroup)view).getChildAt(i), name);
                if (found != null)
                    return found;
            }
        return null;
    }

    /** The page with its floating panels drawn where their windows sit, as on the TV, the last in front. */
    private View overPage(Dialog... dialogs) {
        layout(1080);
        View[] shown = new View[dialogs.length];
        int[][] at = new int[dialogs.length][2];
        for (int i = 0; i < dialogs.length; i++) {
            shown[i] = dialogs[i].getWindow().getDecorView();
            android.view.WindowManager.LayoutParams params = dialogs[i].getWindow().getAttributes();
            int width = params.width > 0 ? params.width : 700;
            int height = params.height > 0 ? params.height : 1080;
            shown[i].measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                             View.MeasureSpec.makeMeasureSpec(height, params.height > 0 ? View.MeasureSpec.EXACTLY
                                                                                         : View.MeasureSpec.AT_MOST));
            shown[i].layout(0, 0, shown[i].getMeasuredWidth(), shown[i].getMeasuredHeight());
            boolean fromRight = (params.gravity & android.view.Gravity.RIGHT) == android.view.Gravity.RIGHT;
            at[i][0] = fromRight ? 1920 - params.x - shown[i].getMeasuredWidth() : params.x;
            at[i][1] = params.y;
        }
        View page = new View(root.getContext()) {
            @Override
            protected void onDraw(Canvas canvas) {
                root.draw(canvas);
                for (int i = 0; i < shown.length; i++) {
                    int saved = canvas.save();
                    canvas.translate(at[i][0], at[i][1]);
                    shown[i].draw(canvas);
                    canvas.restoreToCount(saved);
                }
            }
        };
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 1080);
        return page;
    }

    private static boolean containsText(View view, String text) {
        if (view instanceof android.widget.TextView
            && ((android.widget.TextView)view).getText().toString().contains(text))
            return true;
        if (view instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup)view).getChildCount(); i++)
                if (containsText(((android.view.ViewGroup)view).getChildAt(i), text))
                    return true;
        return false;
    }

    /** P79: three or more choices step with ‹ ›; two are chips; no line under a section's last row. */
    @Test
    public void choicesAreSteppersOrChipsAndSectionsEndWithoutALine() {
        workspace.open(0, null);
        layout(2240);
        View started = root.findViewWithTag("settings.preference.supernova_resume_choice");
        assertNotNull(started);
        assertNotNull("three choices: ‹ value ›", started.findViewWithTag("settings.stepper.value"));
        assertNotNull(started.findViewWithTag("settings.stepper.left"));
        assertNotNull(started.findViewWithTag("settings.stepper.right"));
        assertNull("no chips", started.findViewWithTag("settings.segment"));
        View films = root.findViewWithTag(
            "settings.preference." + com.archos.mediacenter.video.player.SegmentSkippingPolicy.FILMS);
        assertNotNull(films);
        assertNull("the last row of Skipping has no line under it", films.getForeground());
        View intro = root.findViewWithTag("settings.preference.supernova_segment_intro");
        assertNotNull("rows between have the line", intro.getForeground());
        assertNotNull("every row has its icon", intro.findViewWithTag("settings.row.icon"));
    }

    /** #287: NOVA's list ("Disabled", "Display mode selection matching video fps") opened over the page. */
    @Test
    public void matchTheVideosFrameRateIsASwitchAndOpensNothing() {
        workspace.open(0, null);
        layout(2240);
        View rate = root.findViewWithTag("settings.preference.supernova_match_frame_rate");
        assertNotNull(rate);
        assertTrue(containsText(rate, "Match the video’s frame rate"));
        assertTrue(containsText(rate, "The TV changes to each film’s frame rate, so camera pans don’t judder"));
        android.content.SharedPreferences kept =
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(root.getContext());
        kept.edit().remove("supernova_match_frame_rate").commit();
        Dialog there = ShadowDialog.getLatestDialog();
        for (boolean on : new boolean[] {true, false}) {
            rate.performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertSame("nothing opens", there, ShadowDialog.getLatestDialog());
            org.junit.Assert.assertEquals(on, kept.getBoolean("supernova_match_frame_rate", !on));
        }
    }

    /** #275: it listed all six services, with no logos. */
    @Test
    public void testStreamingLinksShowsTheChosenServicesWithTheirLogos() throws Exception {
        String country = StreamingRepository.country(root.getContext());
        StreamingRepository.prefs(root.getContext()).edit()
            .putStringSet(StreamingRepository.PROVIDERS + country, new java.util.HashSet<>(List.of("9", "337")))
            .putString("streaming_catalogue_" + country,
                       "[{\"id\":8,\"name\":\"Netflix\"},{\"id\":9,\"name\":\"Amazon Prime Video\"},"
                           + "{\"id\":337,\"name\":\"Disney Plus\"}]")
            .commit();
        PreviewSettings.testStreamingLinks(fragment);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View list = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        assertTrue(containsText(list, "Prime Video · The Boys"));
        assertTrue(containsText(list, "Disney+ · The Mandalorian"));
        org.junit.Assert.assertFalse("not chosen", containsText(list, "Netflix"));
        for (int row = 0; row < 2; row++) {
            android.widget.ImageView logo = (android.widget.ImageView)((ViewGroup)list.findViewWithTag(row)).getChildAt(0);
            assertNotNull(logo.getDrawable());
            org.junit.Assert.assertEquals(true, logo.getTag(com.archos.mediacenter.video.R.id.supernova_keep_colour));
        }
        list.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
        list.layout(0, 0, list.getMeasuredWidth(), list.getMeasuredHeight());
        PreviewPagesTest.capture(list, "settings-streaming-links");
    }

    private Dialog opened;
    private Dialog before;

    private View panel(String key, String mockup) throws Exception {
        layout(1080);
        View row = root.findViewWithTag("settings.preference." + resolved(key));
        assertNotNull(key + " row", row);
        before = ShadowDialog.getLatestDialog();
        row.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        opened = ShadowDialog.getLatestDialog();
        View shown;
        if (opened != null && opened != before && opened.isShowing()) {
            shown = opened.getWindow().getDecorView();
            shown.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.AT_MOST),
                          View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
            shown.layout(0, 0, shown.getMeasuredWidth(), shown.getMeasuredHeight());
        } else {
            layout(1080);
            shown = root;
        }
        return beside(shown, mockup);
    }

    private void closePanel() {
        if (opened != null && opened != before)
            opened.dismiss();
        workspace.back();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private String resolved(String key) {
        if (!key.contains("{country}"))
            return key;
        String country = PreferenceManager.getDefaultSharedPreferences(root.getContext())
            .getString("streaming_country", Locale.getDefault().getCountry());
        View found = findTagStarting(root, "settings.preference.streaming_providers_");
        if (found != null)
            return String.valueOf(found.getTag()).substring("settings.preference.".length());
        return "streaming_providers_" + country;
    }

    private static View findTagStarting(View v, String prefix) {
        if (v.getTag() != null && String.valueOf(v.getTag()).startsWith(prefix))
            return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup)v;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findTagStarting(group.getChildAt(i), prefix);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private View pair(String mockup) throws Exception {
        Bitmap design = mockup(mockup);
        layout(design.getHeight());
        return beside(root, mockup);
    }

    private static Bitmap mockup(String mockup) {
        File file = new File(MOCKUPS + mockup + ".png");
        assertTrue("mock-up " + file, file.isFile());
        Bitmap design = BitmapFactory.decodeFile(file.getPath());
        assertNotNull(design);
        return design;
    }

    /** A view that draws the render on the left and the mock-up on the right, a grey gap between. */
    static View beside(View render, String mockup) {
        Bitmap design = mockup(mockup);
        int gap = 40;
        int width = render.getWidth() + gap + design.getWidth();
        int height = Math.max(render.getHeight(), design.getHeight());
        View pair = new View(render.getContext()) {
            @Override
            protected void onDraw(Canvas canvas) {
                canvas.drawColor(0xFF9AA0A8);
                int saved = canvas.save();
                canvas.clipRect(0, 0, render.getWidth(), render.getHeight());
                render.draw(canvas);
                canvas.restoreToCount(saved);
                Rect at = new Rect(render.getWidth() + gap, 0, width, design.getHeight());
                canvas.drawBitmap(design, null, at, new Paint(Paint.FILTER_BITMAP_FLAG));
            }
        };
        pair.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        pair.layout(0, 0, width, height);
        return pair;
    }
}
