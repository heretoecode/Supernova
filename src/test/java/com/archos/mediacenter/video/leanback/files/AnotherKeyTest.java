package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.sftp.SftpHostTrust;

import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** Health check 31: a server that shows another key than before was refused for ever, without a word. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class AnotherKeyTest
{
    private static final long PATIENCE_MS = 30_000;
    private static final byte[] FIRST = {1, 2, 3};
    private static final byte[] SECOND = {4, 5, 6};
    private Activity activity;

    @Before
    public void aPlaceForTheKeys()
    {
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        SftpHostTrust.initialise(activity);
    }

    @Test
    public void theRefusalIsKnownHoweverItIsWrapped()
    {
        Exception refused = new IOException("[HOST_KEY_NOT_VERIFIABLE] Could not verify");
        assertTrue(AnotherKey.shown(refused));
        assertTrue(AnotherKey.shown(new IOException(refused)));
        assertTrue(AnotherKey.shown(new IOException("HostKey has been changed: lantern")));
        assertFalse(AnotherKey.shown(new IOException("[CONNECTION_LOST] Broken")));
        assertFalse(AnotherKey.shown(new IOException("Nothing answered")));
    }

    @Test
    public void onlyThatServersKeyIsForgotten()
    {
        SftpHostTrust.verify("lantern", 22, FIRST);
        SftpHostTrust.verify("lantern", 2022, FIRST);
        assertFalse("another key is refused", SftpHostTrust.verify("lantern", 22, SECOND));
        AnotherKey.trust(Uri.parse("sftp://Lantern/films"));
        assertTrue("the next key is the one it is known by", SftpHostTrust.verify("lantern", 22, SECOND));
        assertFalse("and the first is another now", SftpHostTrust.verify("lantern", 22, FIRST));
        assertFalse("the other server stays as it was", SftpHostTrust.verify("lantern", 2022, SECOND));
    }

    @Test
    public void thePageSaysSoAndTheButtonTrustsIt() throws Exception
    {
        int nobodyThere;
        try (ServerSocket taken = new ServerSocket(0))
        {
            nobodyThere = taken.getLocalPort();
        }
        Uri folder = Uri.parse("sftp://127.0.0.1:" + nobodyThere + "/media");
        SftpHostTrust.verify("127.0.0.1", nobodyThere, FIRST);
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        page.setConnections(List.of(new FilesPage.Connection("Box", folder, true, 3, 0, "")), null);
        page.browse(folder, "Box", (file, inLibrary) -> { });
        FolderBrowser browser = find(page);
        ReflectionHelpers.callInstanceMethod(browser, "showedAnotherKey", ClassParameter.from(Uri.class, folder));
        assertTrue(says(page, "Box doesn't show the key it had before"));
        assertTrue(says(page, AnotherKey.WHY));
        assertFalse(SftpHostTrust.verify("127.0.0.1", nobodyThere, SECOND));
        page.findViewWithTag("files.folder.trust").performClick();
        long end = System.currentTimeMillis() + PATIENCE_MS;
        while (List.of(SftpHostTrust.hosts()).contains("127.0.0.1:" + nobodyThere) && System.currentTimeMillis() < end)
        {
            Thread.sleep(20);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
        assertEquals("no key is known any more", 0, SftpHostTrust.hosts().length);
    }

    private static boolean says(View page, String words)
    {
        ArrayList<View> found = new ArrayList<>();
        page.findViewsWithText(found, words, View.FIND_VIEWS_WITH_TEXT);
        return !found.isEmpty();
    }

    private static FolderBrowser find(View view)
    {
        if (view instanceof FolderBrowser)
        {
            return (FolderBrowser) view;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++)
        {
            View child = group.getChildAt(i);
            FolderBrowser found = child instanceof ViewGroup ? find(child) : null;
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }
}
