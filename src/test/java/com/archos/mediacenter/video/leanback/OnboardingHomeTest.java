package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.onboarding.Onboarding;
import com.archos.mediacenter.video.leanback.onboarding.OnboardingTestAccess;
import com.archos.mediacenter.video.leanback.settings.BackupFolder;
import com.archos.mediacenter.video.leanback.settings.BackupRows;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.nio.file.Files;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

/** Every onboarding screen and where each press leads (ONBOARDING.md), on the real Home in the real app frame. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OnboardingHomeTest
{
    @Rule
    public final TemporaryFolder temporary = new TemporaryFolder();

    private Application app;
    private SharedPreferences preferences;
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewPages pages;
    private TopNavigation navigation;

    @Before
    public void freshInstall()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        preferences = PreferenceManager.getDefaultSharedPreferences(app);
        preferences.edit().clear().commit();
        PreviewAsyncFixtures.offlineTransport();
        OnboardingTestAccess.appStarted();
        People.reread();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException none)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
    }

    @After
    public void close() throws Exception
    {
        if (host != null)
        {
            host.pause().stop().destroy();
        }
        // Finish asks for a scan; one that never begins is given up after 15 seconds. Until then the ring beside Files
        // would turn in the next test's pictures too.
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(20));
        assertFalse("A scan is still asked for", PreviewLibraryScan.active());
        PreviewAsyncFixtures.drain();
        OnboardingTestAccess.appStarted();
    }

    private void open()
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (holder, item) -> {
        });
        navigation = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
        host.get().setContentView(navigation);
        pages.setDiscovery(new PreviewDiscovery());
        pages.setSnapshot(new PreviewLibraryLoader.Snapshot());
        pages.setFiles(List.of(new Box(Box.ID.FOLDERS, "Internal storage", 0),
                               new Box(Box.ID.NETWORK, "Network", 0)));
        settle();
        assertTrue("First launch starts on the page", pages.focusSetUp());
        settle();
    }

    private void allowAccess()
    {
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_EXTERNAL_STORAGE,
                                               Manifest.permission.WRITE_EXTERNAL_STORAGE);
    }

    private void settle()
    {
        Review0157RenderTest.settle(navigation);
    }

    private void press(String tag)
    {
        View view = pages.findViewWithTag(tag);
        assertNotNull(tag + " is on the page", view);
        assertTrue(tag + " takes the remote", view.requestFocus());
        assertTrue(view.performClick());
        settle();
    }

    private void waitFor(String heading) throws Exception
    {
        long until = System.currentTimeMillis() + 60_000;
        while (!heading.equals(heading()) && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            settle();
        }
        assertEquals(heading, heading());
    }

    private String heading()
    {
        return words("onboarding.heading");
    }

    private String words(String tag)
    {
        TextView view = pages.findViewWithTag(tag);
        return view == null ? null : view.getText().toString();
    }

    private String focused()
    {
        View focus = pages.findFocus();
        return focus == null ? null : (String) focus.getTag();
    }

    private void picture(String name) throws Exception
    {
        Review0157RenderTest.save(navigation, name);
    }

    @Test
    public void welcomeStandsInPlaceOfTheHeroAndRowsAndNothingPopsUp() throws Exception
    {
        open();
        assertNotNull(PreviewPagesTest.findText(pages, "Welcome to Supernova"));
        assertNull("No hero", pages.findViewWithTag("hero:info"));
        assertNull("No old welcome pop-up", ShadowDialog.getLatestDialog());
        assertEquals("start", focused());
        assertTrue("Up reaches the top bar", pages.atTop());
        picture("onboarding-01-welcome");
    }

    @Test
    public void withoutAccessEveryStepStillCarriesOn() throws Exception
    {
        open();
        press("start");
        assertEquals("Access to your files", heading());
        assertEquals("Step 1 of 4", words("onboarding.step"));
        assertEquals("allow", focused());
        picture("onboarding-02-access");
        press("not_now");
        assertEquals("Add your videos", heading());
        assertNotNull(PreviewPagesTest.findText(pages, "Needs access to your files first"));
        picture("onboarding-10-add-videos-no-access");
        press("continue");
        assertEquals("Who’s watching?", heading());
        press("skip");
        assertEquals("Languages", heading());
        press("finish");
        assertNotNull("Nothing chosen: back to the welcome",
                      PreviewPagesTest.findText(pages, "Welcome to Supernova"));
        assertFalse(SupernovaLibraryPolicy.configured(app));
    }

    @Test
    public void aFolderChosenIsTickedAndFinishStartsTheScanning() throws Exception
    {
        allowAccess();
        open();
        press("start");
        assertEquals("With access there already, Step 1 is skipped", "Add your videos", heading());
        assertTrue(OnboardingTestAccess.addFolder(app, temporary.newFolder("Movies")));
        assertTrue("Nothing is scanned yet", Onboarding.holdsScanning());
        assertFalse(SupernovaLibraryPolicy.configured(app));
        press("continue");
        press("continue");
        picture("onboarding-04-languages");
        assertTrue(pages.browserBack());
        settle();
        assertEquals("Back is the step before", "Who’s watching?", heading());
        assertTrue(pages.browserBack());
        settle();
        assertEquals("Back is the step before", "Add your videos", heading());
        assertNotNull(pages.findViewWithTag("onboarding.tick"));
        picture("onboarding-03-add-videos");
        press("continue");
        press("continue");
        press("finish");
        assertTrue(SupernovaLibraryPolicy.configured(app));
        assertFalse(Onboarding.holdsScanning());
        assertNotNull(pages.findViewWithTag("onboarding.finding"));
        assertNull("The remote is in the top bar", pages.findFocus());
        picture("onboarding-05-finding");
    }

    @Test
    public void foldersOnThisDeviceAreTickedInTheOnePicker() throws Exception
    {
        allowAccess();
        File device = android.os.Environment.getExternalStorageDirectory();
        assertTrue(new File(device, "Films").mkdirs());
        assertTrue(new File(device, "TV Shows").mkdirs());
        open();
        press("start");
        press("device");
        Dialog picker = pickerOpened();
        assertNull("The whole of this device is never offered",
                   PreviewPagesTest.findText(picker.getWindow().getDecorView(), "Use the whole drive"));
        tick(picker, "Films   ›");
        tick(picker, "TV Shows   ›");
        Review0158Fixture.saveWithDialog(navigation, "onboarding-03-folders");
        tick(picker, "Add 2 folders");
        settle();
        assertFalse(picker.isShowing());
        assertEquals("Back on the same row", "device", focused());
        View row = pages.findViewWithTag("device");
        assertNotNull(PreviewPagesTest.findText(row, "2 folders"));
        assertNotNull(row.findViewWithTag("onboarding.tick"));
        assertTrue("Nothing is scanned until Finish", Onboarding.holdsScanning());
        assertFalse(SupernovaLibraryPolicy.configured(app));
    }

    private Dialog pickerOpened() throws Exception
    {
        long until = System.currentTimeMillis() + 60_000;
        while (System.currentTimeMillis() < until)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Dialog latest = ShadowDialog.getLatestDialog();
            if (latest != null && latest.isShowing()
                && PreviewPagesTest.findText(latest.getWindow().getDecorView(), "Add") != null)
            {
                return latest;
            }
            Thread.sleep(10);
        }
        throw new AssertionError("The folder picker never opened");
    }

    private static void tick(Dialog picker, String words)
    {
        View found = PreviewPagesTest.findText(picker.getWindow().getDecorView(), words);
        assertNotNull(words, found);
        View row = found.isFocusable() ? found : (View) found.getParent();
        assertTrue(words, row.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void backOnWelcomeLeavesItToHome()
    {
        open();
        assertFalse(pages.browserBack());
        press("start");
        assertTrue(pages.browserBack());
        settle();
        assertNotNull(PreviewPagesTest.findText(pages, "Welcome to Supernova"));
    }

    private void toPage(String tab)
    {
        View word = navigation.findViewWithTag("semantic:topnav." + tab);
        assertTrue(word.requestFocus());
        assertTrue(word.performClick());
        settle();
    }

    /** R331 (LIBRARY.md › Empty pages): the empty page's button leads to Home's own step while setting up. */
    @Test
    public void addYourVideosOnAnEmptyPageLeadsToTheStep() throws Exception
    {
        allowAccess();
        open();
        toPage("movies");
        assertNotNull(PreviewPagesTest.findText(pages, "No movies yet"));
        press("library.empty.action");
        assertEquals("From Welcome, access given: the step itself", "Add your videos", heading());
        assertEquals("The remote is on its first row", "device", focused());
        assertTrue(navigation.findViewWithTag("semantic:topnav.home").isSelected());
        press("continue");
        press("continue");
        assertEquals("Languages", heading());
        toPage("tv");
        assertNotNull(PreviewPagesTest.findText(pages, "No TV shows yet"));
        press("library.empty.action");
        assertEquals("From a later step, back to it", "Add your videos", heading());
        toPage("movies");
        press("library.empty.action");
        assertEquals("On the step already, it is simply shown", "Add your videos", heading());
    }

    /** The same before access to the files was ever asked for: that comes first, and Not now still leads on. */
    @Test
    public void addYourVideosAsksForAccessFirst() throws Exception
    {
        open();
        toPage("movies");
        press("library.empty.action");
        assertEquals("Access to your files", heading());
        assertEquals("allow", focused());
        toPage("movies");
        press("library.empty.action");
        assertEquals("It isn't passed over", "Access to your files", heading());
        press("not_now");
        assertEquals("Add your videos", heading());
    }

    /** users-tags-v8/tv/18: optional, Guest off to begin with, and somebody added is there at once. */
    @Test
    public void whoIsWatchingIsAnOptionalStep() throws Exception
    {
        allowAccess();
        open();
        press("start");
        press("continue");
        assertEquals("Step 3 of 4 · optional", words("onboarding.step"));
        assertEquals("The remote is on Me", "user:1", focused());
        People people = People.of(app);
        assertNull("Guest is off until switched on", people.guest());
        picture("onboarding-18-whos-watching");
        press("guest");
        assertNotNull(people.guest());
        press("guest");
        assertNull(people.guest());
        press("add_person");
        Dialog keyboard = ShadowDialog.getLatestDialog();
        assertTrue("A name comes first", keyboard.isShowing());
        for (Dialog open : ShadowDialog.getShownDialogs())
        {
            open.dismiss();
        }
        settle();
        assertEquals("Nobody is made without a name", 1, people.users().size());
        people.addPerson("Alex", "Rocket");
        press("continue");
        assertEquals("Languages", heading());
        assertTrue(pages.browserBack());
        settle();
        assertNotNull("Alex is on the list", PreviewPagesTest.findText(pages, "Alex"));
        picture("onboarding-18-with-alex");
    }

    @Test
    public void aLanguageChosenHereIsTicked() throws Exception
    {
        allowAccess();
        open();
        press("start");
        press("continue");
        press("continue");
        press("favSubLang");
        Dialog list = ShadowDialog.getLatestDialog();
        assertNotNull("The shared choice list opens", list);
        View french = PreviewPagesTest.findText(list.getWindow().getDecorView(), "French");
        while (!french.isClickable())
        {
            french = (View) french.getParent();
        }
        french.performClick();
        settle();
        assertEquals("fr", preferences.getString("favSubLang", "").substring(0, 2));
        assertEquals("favSubLang", focused());
        View row = pages.findViewWithTag("favSubLang");
        assertNotNull(row.findViewWithTag("onboarding.tick"));
        assertNull("It was not set in Settings", PreviewPagesTest.findText(row, "Set in Settings"));
        View audio = pages.findViewWithTag("favAudioLang");
        assertNull("Left as it is: no tick", audio.findViewWithTag("onboarding.tick"));
    }

    @Test
    public void aBackupCopiedInAppearsByItselfAndIsRestored() throws Exception
    {
        allowAccess();
        File folder = temporary.newFolder("Backups");
        BackupFolder.use(app, folder);
        open();
        press("restore");
        waitFor("No backups found yet");
        picture("onboarding-06b-no-backups");
        preferences.edit().putString("favAudioLang", "fra").commit();
        File made = LogicalBackupExporter.preparePrivate(app, EnumSet.allOf(BackupCategory.class), () -> false);
        Files.copy(made.toPath(), new File(folder, "Supernova backup 2026-12-21 2110.zip").toPath());
        preferences.edit().remove("favAudioLang").commit();
        waitFor("Choose a backup");
        picture("onboarding-06-choose-backup");
        press("backup:Supernova backup 2026-12-21 2110.zip");
        long until = System.currentTimeMillis() + 60_000;
        while (pages.findViewWithTag("restore_this") == null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            settle();
        }
        assertNotNull("In this backup", pages.findViewWithTag("restore_this"));
        assertNotNull(PreviewPagesTest.findText(pages, "Fixed matches and hidden titles"));
        picture("onboarding-07-in-this-backup");
        press("restore_this");
        waitFor("Restored");
        picture("onboarding-09-restored");
        assertEquals("fra", preferences.getString("favAudioLang", ""));
        boolean[] ended = {false};
        BackupRows.endForTest(() -> ended[0] = true);
        press("restart");
        assertTrue("Supernova starts again with what was restored", ended[0]);
        assertTrue(SupernovaLibraryPolicy.configured(app));
    }

    /** Check 14: the list of drives is asked again by its place in it, and a drive pulled out had left it by then. */
    @Test
    public void aDrivePulledOutWhileAskedWhichDriveIsNotTheEnd() throws Exception
    {
        allowAccess();
        BackupFolder.use(app, temporary.newFolder("Backups"));
        Box first = new Box(Box.ID.USB, "First drive", 0, temporary.newFolder("first").getPath());
        Box second = new Box(Box.ID.USB, "Second drive", 0, temporary.newFolder("second").getPath());
        open();
        pages.setFiles(List.of(first, second));
        settle();
        press("restore");
        waitFor("No backups found yet");
        press("usb");
        Dialog which = ShadowDialog.getLatestDialog();
        assertNotNull("It asks which", PreviewPagesTest.findText(which.getWindow().getDecorView(), "Second drive"));
        pages.setFiles(List.of(first));
        settle();
        tick(which, "Second drive");
        settle();
        assertEquals("No backups found yet", heading());
    }

    /** R323: "Restoring" stood there for ever, with nothing the remote could press. */
    @Test
    public void aRestoreCutShortByClosingHomeLeadsBackToTheBackups() throws Exception
    {
        allowAccess();
        BackupFolder.use(app, temporary.newFolder("Backups"));
        OnboardingTestAccess.at(app, "RESTORE", "RESTORING");
        open();
        waitFor("No backups found yet");
        assertNotNull(PreviewPagesTest.findText(pages, "The restore was cut short. Choose the backup again."));
        assertNotNull("The remote has somewhere to be", focused());
    }

    /** R323: the page still asked for access that had been given on Android's own page. */
    @Test
    public void accessGivenWhileHomeWasClosedIsNoticed()
    {
        OnboardingTestAccess.at(app, "FRESH", "ACCESS");
        allowAccess();
        open();
        assertEquals("Add your videos", heading());
    }

    @Test
    public void theOldWelcomeAndFolderQuestionAreGone()
    {
        open();
        for (Dialog dialog : ShadowDialog.getShownDialogs())
        {
            assertFalse(dialog.isShowing());
        }
        assertEquals(Collections.emptySet(), preferences.getStringSet("supernova_library_roots", Collections.emptySet()));
    }
}
