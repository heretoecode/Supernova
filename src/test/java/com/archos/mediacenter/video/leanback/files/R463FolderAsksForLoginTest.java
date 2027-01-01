package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.AuthenticationException;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.player.LoginCheck;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.List;

import javax.crypto.spec.SecretKeySpec;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/** R463 (#392): a connection whose password isn't kept asks for it, and then opens what was asked for. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class R463FolderAsksForLoginTest
{
    private static final long PATIENCE_MS = 30_000;
    private static final String LOG_IN = "files.folder.log-in";
    /** Where a connection's folders are opened. */
    private static final int CONNECTIONS = 1;
    private Uri folder;
    private Activity activity;
    private FilesPage page;

    @Before
    public void aConnectionWithoutItsPassword() throws Exception
    {
        int nobodyThere;
        try (ServerSocket taken = new ServerSocket(0))
        {
            nobodyThere = taken.getLocalPort();
        }
        folder = Uri.parse("webdav://127.0.0.1:" + nobodyThere + "/media");
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        PreferenceManager.getDefaultSharedPreferences(activity).edit().clear().commit();
        ReflectionHelpers.setStaticField(NetworkCredentialsDatabase.class, "networkDatabase", null);
        NetworkCredentialsDatabase.getInstance().loadCredentials(activity);
        page = new FilesPage(activity);
        activity.setContentView(page);
        page.setConnections(List.of(new FilesPage.Connection("Box", folder, true, 3, 0, "")), null);
    }

    @After
    public void noKeys()
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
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

    private void open(String until) throws Exception
    {
        page.findViewWithTag("semantic:tabs." + CONNECTIONS).requestFocus();
        settle();
        page.browse(folder, "Box", (file, inLibrary) -> { });
        long end = System.currentTimeMillis() + PATIENCE_MS;
        while (!says(page, until) && System.currentTimeMillis() < end)
        {
            Thread.sleep(20);
            settle();
        }
        assertTrue(until, says(page, until));
    }

    /** R486 (#415): a folder opened before, whose server is away by now, threw Files back to This Device. */
    @Test
    public void aServerThatIsAwayByNowSaysSoWhereTheRemoteIs() throws Exception
    {
        NetworkCredentialsDatabase.getInstance().saveCredential(
            new NetworkCredentialsDatabase.Credential("ada", "made up", folder.toString(), "", true));
        java.util.Map<String, List<com.archos.filecorelibrary.MetaFile2>> seen =
            ReflectionHelpers.getStaticField(FolderBrowser.class, "LISTINGS");
        java.io.File film = new java.io.File(activity.getCacheDir(), "The Salt Road.mkv");
        assertTrue(film.exists() || film.createNewFile());
        seen.put(folder.toString(), new java.util.ArrayList<>(List.of(
            new com.archos.filecorelibrary.localstorage.JavaFile2(film))));
        page.findViewWithTag("semantic:tabs." + CONNECTIONS).requestFocus();
        settle();
        page.browse(folder, "Box", (file, inLibrary) -> { });
        assertTrue("the remote is in the folder",
                   page.findViewWithTag(FolderBrowser.itemTag("The Salt Road.mkv")).requestFocus());
        long end = System.currentTimeMillis() + PATIENCE_MS;
        while (!says(page, "This folder can't be opened right now") && System.currentTimeMillis() < end)
        {
            Thread.sleep(20);
            settle();
        }
        assertTrue(says(page, "This folder can't be opened right now"));
        assertFalse("nor on the tabs", String.valueOf(page.findFocus().getTag()).startsWith("semantic:tabs"));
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

    private static String all(View view)
    {
        StringBuilder found = new StringBuilder(view instanceof TextView ? "[" + ((TextView) view).getText() + "]" : "");
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            found.append(all(((ViewGroup) view).getChildAt(i)));
        }
        return found.toString();
    }

    private void press(String tag)
    {
        View view = page.findViewWithTag(tag);
        assertNotNull(tag, view);
        view.performClick();
        settle();
    }

    private String focused()
    {
        return String.valueOf(page.findFocus() == null ? null : page.findFocus().getTag());
    }

    private void login(boolean keep)
    {
        NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
        NetworkCredentialsDatabase.Credential login =
            new NetworkCredentialsDatabase.Credential("anna", "harbour", folder.toString(), "", !keep);
        logins.saveCredential(login);
    }

    @Test
    public void itAsksAndLeadsToTheLogin() throws Exception
    {
        open("Log in again to Box");
        assertEquals("the remote stands on the way in", LOG_IN, focused());
        PreviewPagesTest.capture(page, "r463-log-in-again");

        press(LOG_IN);
        assertTrue(all(page), says(page, "Connections  ›  Log in again to Box"));
        assertEquals("files.form.field:Username", focused());
        PreviewPagesTest.capture(page, "r463-the-login");

        press("files.form.button:Sign in and browse");
        assertNull("the form has gone", page.findViewWithTag("files.form.field:Username"));
        assertTrue("and the folder is being opened", says(page, "Box"));
    }

    @Test
    public void aServerThatIsAwayIsNotALogin() throws Exception
    {
        login(true);
        open("This folder can't be opened right now");
        assertNull(page.findViewWithTag(LOG_IN));
    }

    @Test
    public void aRefusalCountsOnlyAtTheTop()
    {
        login(true);
        Exception refused = new AuthenticationException();
        assertTrue(LoginCheck.wanted(activity, folder, true, refused));
        assertFalse("a folder of somebody else's", LoginCheck.wanted(activity, folder, false, refused));
        assertFalse(LoginCheck.wanted(activity, folder, true, new IOException("no route")));
        assertFalse(LoginCheck.wanted(activity, Uri.parse("file:///storage/films"), true, refused));
    }

    @Test
    public void askingAgainDoesNotQuietlyKeepThePassword()
    {
        ConnectionFormPage form = new ConnectionFormPage(activity, (saved, name) -> { });
        form.startEdit(folder, "Box");
        ((View) form.findViewWithTag("files.form.switch:Remember password")).performClick();
        ((View) form.findViewWithTag("files.form.button:Save and browse")).performClick();
        ReflectionHelpers.setStaticField(NetworkCredentialsDatabase.class, "networkDatabase", null);
        NetworkCredentialsDatabase.getInstance().loadCredentials(activity);

        ConnectionFormPage later = new ConnectionFormPage(activity, (saved, name) -> { });
        later.startEdit(folder, "Box");
        SwitchCompat remember = later.findViewWithTag("files.form.switch.state:Remember password");
        assertFalse(remember.isChecked());
    }
}
