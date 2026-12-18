package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;

import androidx.test.core.app.ApplicationProvider;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.files.FilesPage;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R212 (owner, 17 Dec 2026): at 23:10 two plays from the seedbox failed as "file unreadable" and a scan failed to sign
 * in, before the owner logged in again: the real reason was the missing login. A connection with no saved login now
 * fails to play with "Log in again to <connection>" and a Log in button that opens the connection's login on Files.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "w960dp-h540dp-land-mdpi")
public class R212LoginMissingTest
{
    private static final Uri FILM = Uri.parse("sftp://seedbox.example:22/Films/Some%20Film%20(2021).mkv");
    /** Never given a login in any test, so the shared saved logins can't hold one for it. */
    private static final Uri NEVER = Uri.parse("sftp://fresh-box.example:22/Films/Another%20Film.mkv");

    @Before
    public void setUp() throws Exception
    {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key = generator.generateKey();
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
    }

    @After
    public void tearDown()
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
    }

    @Test
    public void aConnectionWithNoSavedPasswordFailsToPlayWithThatMessage() throws Exception
    {
        Context context = ApplicationProvider.getApplicationContext();
        NetworkCredentialsDatabase saved = NetworkCredentialsDatabase.getInstance();
        saved.loadCredentials(context);
        NetworkCredentialsDatabase.Credential none = saved.getCredential(NEVER.toString());
        assertTrue("no login saved for this connection", LoginCheck.missing(NEVER, none));
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout screen = new FrameLayout(activity);
        screen.setBackgroundColor(0xFF000000);
        activity.setContentView(screen);
        AtomicInteger logins = new AtomicInteger();
        AtomicInteger tries = new AtomicInteger();
        OpenFailurePanel panel = new OpenFailurePanel(activity, OpenFailurePanel.reason(1001, 1000, true),
                                                      tries::incrementAndGet, () -> { });
        screen.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        panel.login(LoginCheck.words("Seedbox"), logins::incrementAndGet);
        panel.focusFirst();
        screen.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                       View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 960, 540);
        PreviewPagesTest.capture(screen, "r212-log-in-again");
        assertEquals("Couldn't open this video", panel.titleText());
        assertEquals("Log in again to Seedbox", panel.reasonText());
        assertFalse("not the file's fault", panel.reasonText().contains("file"));
        assertEquals("Log in", panel.tryAgainButton().getText().toString());
        assertTrue(panel.tryAgainButton().isFocused());
        panel.handleKey(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        assertEquals("OK on Log in opens the login", 1, logins.get());
        assertEquals("not Try again", 0, tries.get());
    }

    @Test
    public void aSavedLoginKeepsTheUsualMessage()
    {
        Context context = ApplicationProvider.getApplicationContext();
        NetworkCredentialsDatabase saved = NetworkCredentialsDatabase.getInstance();
        saved.loadCredentials(context);
        saved.saveCredential(new NetworkCredentialsDatabase.Credential("alex", "Correct-Horse-7",
                                                                       "sftp://seedbox.example:22/Films/", "", false));
        assertFalse(LoginCheck.missing(FILM, saved.getCredential(FILM.toString())));
        assertFalse("a local file never asks for a login",
                    LoginCheck.missing(Uri.parse("file:///storage/emulated/0/Movies/a.mkv"), null));
        assertEquals("Log in again to the server", LoginCheck.words(" "));
    }

    @Test
    public void logInOpensTheConnectionsOwnLogin() throws Exception
    {
        FilesPage.Connection films = new FilesPage.Connection(
            "Seedbox", Uri.parse("sftp://seedbox.example:22/Films/"), true, 12, 0);
        FilesPage.Connection shows = new FilesPage.Connection(
            "Seedbox shows", Uri.parse("sftp://seedbox.example:22/Shows/"), true, 4, 0);
        FilesPage.Connection nas = new FilesPage.Connection(
            "Living-room NAS", Uri.parse("smb://nas.example/Films/"), true, 30, 0);
        assertEquals(films, FilesPage.loginConnection(Arrays.asList(nas, shows, films), FILM));
        FilesPage.Connection other = FilesPage.loginConnection(
            Arrays.asList(nas, shows), FILM);
        assertNotNull("the same server, when the folder isn't listed", other);
        assertEquals(shows, other);
        String player = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/player/PlayerActivity.java")), StandardCharsets.UTF_8);
        assertTrue(player.contains("FilesPage.askLogin(address)"));
        assertTrue(player.contains(".putExtra(\"preview_tab\", 3)"));
    }
}
