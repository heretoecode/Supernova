package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;
import androidx.test.core.app.ApplicationProvider;

import com.archos.mediacenter.utils.trakt.Trakt;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Brief H step 5, item 40 (NOVA 8576e38): signing in stores the tokens with a playback account of its own, signing
 * out removes them all, and a refreshed token is the same account: Settings no longer wipes the sync state for it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 33)
public class TraktTokensTest
{
    private static final String DIR = "src/main/java/com/archos/mediacenter/video/";

    @Test
    public void signingInKeepsTokensAndAPlaybackAccountAndSigningOutRemovesThem()
    {
        Application app = ApplicationProvider.getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(app);
        Trakt.accessToken token = new Trakt.accessToken();
        token.access_token = "fixture-access";
        token.refresh_token = "fixture-refresh";
        Trakt.completeSignIn(app, token);
        assertEquals("fixture-access", Trakt.getAccessTokenFromPreferences(prefs));
        assertNotNull("viewings are tied to this sign-in", Trakt.playbackAccount(prefs));
        assertFalse("collection sync stays off", prefs.getBoolean("trakt_sync_collection", true));
        Trakt.wipePreferences(prefs, false);
        assertNull(Trakt.getAccessTokenFromPreferences(prefs));
        assertNull(prefs.getString("trakt_refresh_token", null));
    }

    @Test
    public void aRefreshedTokenIsNotANewAccount() throws Exception
    {
        String settings = new String(Files.readAllBytes(Paths.get(DIR + "utils/VideoPreferencesCommon.java")),
                                     StandardCharsets.UTF_8);
        assertFalse("no comparing tokens as if they were users", settings.contains("mLastTraktUser"));
        assertTrue(settings.contains(
                "if (mTraktSignedIn == Trakt.isTraktV2Enabled(getActivity(), sharedPreferences))"));
        String signIn = new String(Files.readAllBytes(Paths.get(DIR + "leanback/settings/TraktSignIn.java")),
                                   StandardCharsets.UTF_8);
        assertTrue(signIn.contains("Trakt.completeSignIn(context, token);"));
    }
}
