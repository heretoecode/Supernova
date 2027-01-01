package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.PermissionChecker;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.onboarding.FileAccess;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * R464 (#393): Android's question about the videos on this device was answered No. The app showed NOVA's box with Exit
 * in it at every start; now Files says so and leads to where it is allowed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class R464NotAllowedToSeeVideosTest
{
    /** PermissionChecker's own question. */
    private static final int ASKED = 1;
    private static final Uri HERE = Uri.parse("file:///storage/emulated/0/Movies/Glass Garden.mkv");
    private static final Uri THERE = Uri.parse("smb://box/films/Glass Garden.mkv");

    private Activity activity;
    private PermissionChecker checker;

    @Before
    public void start()
    {
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        PreferenceManager.getDefaultSharedPreferences(activity).edit().clear().commit();
        checker = new PermissionChecker(false);
    }

    private static void idle()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60));
    }

    private void saysNo()
    {
        checker.checkAndRequestPermission(activity);
        int[] no = {-1, -1, -1};
        String[] what = {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE,
                         Manifest.permission.RECORD_AUDIO};
        checker.onRequestPermissionsResult(ASKED, what, no, activity);
        idle();
    }

    private void saysYes()
    {
        Shadows.shadowOf((Application) activity.getApplicationContext())
            .grantPermissions(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE);
    }

    private static Dialog box()
    {
        Dialog latest = ShadowDialog.getLatestDialog();
        return latest != null && latest.isShowing() ? latest : null;
    }

    private static <T extends View> T in(Dialog box, String tag)
    {
        return box.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static boolean says(View view, String words)
    {
        if (view instanceof TextView && words.contentEquals(((TextView) view).getText()))
        {
            return true;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            if (says(((ViewGroup) view).getChildAt(i), words))
            {
                return true;
            }
        }
        return false;
    }

    @Test
    public void aNoIsOneBoxThatNeverLeavesTheApp() throws Exception
    {
        saysNo();
        Dialog box = box();
        assertNotNull(box);
        View all = box.getWindow().getDecorView();
        assertTrue(says(all, AccessBox.WORDS));
        assertFalse("no way out of the app", says(all, "Exit"));
        assertEquals("access.allow", box.getCurrentFocus().getTag());
        PreviewPagesTest.capture(all, "r464-the-box");
        box.cancel();
        idle();
        assertNull("Back closes it like any other", box());
        assertFalse("and the page stays", activity.isFinishing());

        new PermissionChecker(false).checkAndRequestPermission(activity);
        idle();
        assertNull("the next start doesn't ask again", box());
    }

    @Test
    public void allowAccessLeadsToAndroidsSettingsAndAYesIsNoticed()
    {
        saysNo();
        in(box(), "access.allow").performClick();
        idle();
        assertNull(box());
        Intent settings = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.getAction());
        assertTrue(FileAccess.refused(activity));
        saysYes();
        assertFalse(FileAccess.refused(activity));
        assertTrue("its videos are read now", FileAccess.allowedSince(activity));
        assertFalse("once", FileAccess.allowedSince(activity));
    }

    @Test
    public void onlyAFilmOnThisDeviceNeedsIt()
    {
        saysNo();
        box().dismiss();
        idle();
        assertTrue("a server's film plays", checker.mayPlay(activity, THERE));
        assertFalse(checker.mayPlay(activity, HERE));
        checker.setListener(() -> { });
        checker.checkToPlay(activity, THERE);
        idle();
        assertNull(box());
        checker.checkToPlay(activity, HERE);
        idle();
        assertNotNull("this one can't", box());
        in(box(), "access.later").performClick();
        idle();
        assertTrue("so the player closes", activity.isFinishing());
    }

    private FilesPage files(AtomicReference<String> opened)
    {
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        List<FilesPage.Device> devices = List.of(
            new FilesPage.Device("This device", "", false, 12, 40_000_000_000L, 64_000_000_000L));
        page.setDevices(devices, device -> opened.set(device.name));
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 1080);
        idle();
        return page;
    }

    /** Health check 38: the access taken away in Android's settings, with no question asked since. */
    @Test
    public void openingThisDeviceWithoutAccessAlwaysSaysSo()
    {
        AtomicReference<String> opened = new AtomicReference<>();
        FilesPage page = files(opened);
        row(page, "This device").performClick();
        idle();
        assertNull("nothing to see there", opened.get());
        assertNotNull(box());
        box().dismiss();
        saysYes();
        row(page, "This device").performClick();
        idle();
        assertEquals("This device", opened.get());
    }

    @Test
    public void filesSaysSoOnThisDevice() throws Exception
    {
        AtomicReference<String> opened = new AtomicReference<>();
        assertFalse("nobody has asked yet", says(files(opened), AccessBox.ROW));
        saysNo();
        box().dismiss();
        FilesPage page = files(opened);
        assertTrue(says(page, AccessBox.ROW));
        PreviewPagesTest.capture(page, "r464-this-device");

        row(page, "This device").performClick();
        idle();
        assertNull("nothing to open yet", opened.get());
        assertNotNull(box());
        box().dismiss();

        saysYes();
        page = files(opened);
        assertFalse(says(page, AccessBox.ROW));
        row(page, "This device").performClick();
        idle();
        assertEquals("This device", opened.get());
    }

    private static View row(View page, String words)
    {
        View found = clickable(page, words);
        assertNotNull(words, found);
        return found;
    }

    private static View clickable(View view, String words)
    {
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View deeper = clickable(((ViewGroup) view).getChildAt(i), words);
            if (deeper != null)
            {
                return deeper;
            }
        }
        return view.hasOnClickListeners() && says(view, words) ? view : null;
    }
}
