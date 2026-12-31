package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.utils.ShortcutDbAdapter;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.Transfers;

import java.time.Duration;
import java.util.Arrays;

import javax.crypto.spec.SecretKeySpec;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

/** #349: a connection's saved password goes with it once Undo has run out, unless a folder of its server is left. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public class RemovedConnectionLoginTest
{
    private static final Uri MEDIA = Uri.parse("sshj://box.example/media");
    private static final Uri MEDIA2 = Uri.parse("sshj://box.example/media2");
    private static final Uri OTHER = Uri.parse("sshj://other.example/films");
    private Activity activity;
    private FilesPage page;

    @Before
    public void twoServersWithTheirPasswordsSaved()
    {
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        ShortcutDbAdapter.VIDEO.close();
        ReflectionHelpers.setField(ShortcutDbAdapter.VIDEO, "mDbHelper", null);
        activity.deleteDatabase("shortcuts_db");
        PreferenceManager.getDefaultSharedPreferences(activity).edit().clear().commit();
        ReflectionHelpers.setStaticField(NetworkCredentialsDatabase.class, "networkDatabase", null);
        ReflectionHelpers.setStaticField(Transfers.class, "instance", null);
        NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
        logins.loadCredentials(activity);
        for (Uri folder : Arrays.asList(MEDIA, MEDIA2, OTHER))
        {
            logins.saveCredential(
                new NetworkCredentialsDatabase.Credential("anna", "harbour", folder.toString(), "", false));
        }
        LibraryChanges.apply(activity, selection -> {
            selection.include(MEDIA);
            selection.include(MEDIA2);
            selection.include(OTHER);
        });
        page = new FilesPage(activity);
        activity.setContentView(page);
        page.setConnections(FilesPageData.byServer(Arrays.asList(
            new FilesPage.Connection("Box", MEDIA, true, 3, 0, "anna"),
            new FilesPage.Connection("Box", MEDIA2, true, 0, 0, "anna"),
            new FilesPage.Connection("Other", OTHER, true, 5, 0, "anna"))), null);
        ((PageTabs) find(page, null)).select(FilesPage.CONNECTIONS);
        settle();
    }

    @After
    public void noKeys()
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
        ReflectionHelpers.setStaticField(Transfers.class, "instance", null);
    }

    private static View find(View view, String description)
    {
        if (description == null ? view instanceof PageTabs
                                : String.valueOf(view.getContentDescription()).startsWith(description))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = find(((ViewGroup) view).getChildAt(i), description);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private void settle()
    {
        for (int i = 0; i < 4; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
            page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 1920, 1080);
        }
    }

    /** The moment after Remove: letting the screen idle runs the notice's time out as well. */
    private Dialog remove(String name)
    {
        find(page, "More, " + name).performClick();
        settle();
        MorePress.item(page, "Remove").performClick();
        Dialog notice = ShadowDialog.getLatestDialog();
        assertNotNull(notice.getWindow().getDecorView().findViewWithTag("undo.notice"));
        return notice;
    }

    /** The saved password as the app finds it once it has been started afresh; null when it is gone. */
    private String saved(Uri folder)
    {
        NetworkCredentialsDatabase fresh = new NetworkCredentialsDatabase();
        fresh.loadCredentials(activity);
        NetworkCredentialsDatabase.Credential login = fresh.getCredential(folder.toString());
        return login == null ? null : login.getPassword();
    }

    /** What is forgotten is forgotten in the background. */
    private void gone(Uri folder) throws Exception
    {
        for (int i = 0; i < 80 && saved(folder) != null; i++)
        {
            settle();
            Thread.sleep(25);
        }
        assertNull(folder.toString(), saved(folder));
        assertNull("nor is it still in use", NetworkCredentialsDatabase.getInstance().getCredential(folder.toString()));
    }

    /** Long enough for anything in the background to have done its worst; no time passes on the screen. */
    private void kept(Uri folder) throws Exception
    {
        Thread.sleep(300);
        assertEquals(folder.toString(), "harbour", saved(folder));
    }

    @Test
    public void itGoesOnceUndoHasRunOut() throws Exception
    {
        Dialog notice = remove("Box");
        kept(MEDIA);
        notice.dismiss();
        gone(MEDIA);
        gone(MEDIA2);
        kept(OTHER);
    }

    @Test
    public void undoKeepsIt() throws Exception
    {
        remove("Box").getWindow().getDecorView().findViewWithTag("undo.notice.undo").performClick();
        settle();
        kept(MEDIA);
        kept(MEDIA2);
        assertEquals("nothing left to look at", 0, RemovedLogins.waiting(activity).size());
    }

    @Test
    public void anotherFolderOfThatServerKeepsIt() throws Exception
    {
        find(page, "Open, Box").performClick();
        settle();
        remove("media2").dismiss();
        settle();
        kept(MEDIA);
        kept(MEDIA2);
    }

    /** Check 14: the connection now names another server, and nothing is left that uses the old one's password. */
    @Test
    public void aConnectionMovedToAnotherServerTakesItAlong() throws Exception
    {
        ConnectionFormPage form = new ConnectionFormPage(activity, (saved, name) -> {
        });
        activity.setContentView(form);
        form.startEdit(OTHER, "Other");
        String[] values = ReflectionHelpers.getField(form, "values");
        int address = ReflectionHelpers.getStaticField(ConnectionFormPage.class, "ADDRESS");
        values[address] = "new.example";
        form.findViewWithTag("files.form.button:Save and browse").performClick();
        assertEquals("harbour", saved(Uri.parse("sshj://new.example/films")));
        gone(OTHER);
        kept(MEDIA);
    }

    @Test
    public void anotherSpellingOfTheServerIsThatServer() throws Exception
    {
        LibraryChanges.apply(activity, selection -> selection.include(Uri.parse("sftp://box.example:22/photos")));
        remove("Box").dismiss();
        settle();
        kept(MEDIA);
    }

    /** What was going when the app closed is finished off the next time. */
    @Test
    public void aNoticeCutShortIsNoWayRound() throws Exception
    {
        remove("Box");
        RemovedLogins.settle(activity);
        kept(MEDIA);
        ((java.util.Set<?>) ReflectionHelpers.getStaticField(RemovedLogins.class, "UNDO")).clear();
        RemovedLogins.settle(activity);
        gone(MEDIA);
    }

    @Test
    public void aCopyStillToBeMadeKeepsItUntilItIsOffTheList() throws Exception
    {
        Transfers copies = Transfers.of(activity);
        copies.add(new Transfer("one", MEDIA + "/salt.mkv", "The Salt Road", "Box", false, "", "salt.mkv", 1, "", false,
                                0));
        remove("Box").dismiss();
        settle();
        kept(MEDIA);
        copies.cancel("one");
        RemovedLogins.settle(activity);
        gone(MEDIA);
    }
}
