package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.medialib.SealedText;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * R318 (the deep audit's check 6): Trakt's sign-in and the OpenSubtitles password were kept as plain text in the app's
 * settings, where the network logins have been sealed under a key of the Android Keystore since 0.159.1.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 33)
public class SealedLogInsTest
{
    private static final String PASSWORD = OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD;
    private Context app;
    private SharedPreferences settings;
    private SharedPreferences subtitles;

    @Before
    public void aKeyOfOurOwn() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        settings = PreferenceManager.getDefaultSharedPreferences(app);
        subtitles = app.getSharedPreferences(OpenSubtitlesApiHelper.OS_PREFS_NAME, Context.MODE_PRIVATE);
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);
        SecretKey key = generator.generateKey();
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
    }

    @After
    public void noKeyOfOurOwn()
    {
        NetworkCredentialsDatabase.setKeysForTest(null);
        SealedText.startedAgain();
    }

    @Test
    public void nothingOfASignInCanBeReadInTheSettings()
    {
        Trakt.accessToken token = new Trakt.accessToken();
        token.access_token = "made-up-access";
        token.refresh_token = "made-up-refresh";
        Trakt.completeSignIn(app, token);
        subtitles.edit().putString(PASSWORD, SealedText.seal("made-up-pass")).commit();
        assertFalse(settings.getAll().toString().contains("made-up"));
        assertFalse(subtitles.getAll().toString().contains("made-up"));
        SealedText.startedAgain();
        assertEquals("made-up-access", Trakt.getAccessTokenFromPreferences(settings));
        assertEquals("made-up-pass", OnlineSubtitles.password(subtitles));
    }

    @Test
    public void thoseFromBeforeAreSealedAsTheAppStarts()
    {
        settings.edit().putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "made-up-access")
            .putString(Trakt.KEY_TRAKT_REFRESH_TOKEN, "made-up-refresh").commit();
        subtitles.edit().putString(PASSWORD, "made-up-pass").commit();
        assertEquals("they work until then", "made-up-access", Trakt.getAccessTokenFromPreferences(settings));
        CustomApplication.logInsReady(app);
        assertFalse(settings.getAll().toString().contains("made-up"));
        assertFalse(subtitles.getAll().toString().contains("made-up"));
        SealedText.startedAgain();
        assertTrue(Trakt.isTraktV2Enabled(app, settings));
        assertEquals("made-up-access", Trakt.getAccessTokenFromPreferences(settings));
        assertEquals("made-up-pass", OnlineSubtitles.password(subtitles));
    }

    @Test
    public void nobodySignedInStaysSo()
    {
        CustomApplication.logInsReady(app);
        assertFalse(Trakt.isTraktV2Enabled(app, settings));
        assertFalse(settings.contains(Trakt.KEY_TRAKT_ACCESS_TOKEN));
        assertEquals("", OnlineSubtitles.password(subtitles));
    }
}
