package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import com.archos.mediacenter.video.utils.OpenSubtitlesApiHelper;
import com.archos.mediacenter.video.utils.OpenSubtitlesCredentialsDialog;
import java.net.Proxy;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** R354: signing out of OpenSubtitles ends the sign-in there as well, and nothing of the account stays here. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R354SignOutTest
{
    private static final long SOON_S = 20;
    private final Context context = RuntimeEnvironment.getApplication();
    private MockWebServer server;
    private OkHttpClient client;

    @Before
    public void signIn() throws Exception
    {
        server = new MockWebServer();
        server.start();
        new OpenSubtitlesApiHelper();
        client = new OkHttpClient.Builder().proxy(Proxy.NO_PROXY).callTimeout(2, TimeUnit.SECONDS).build();
        ReflectionHelpers.setStaticField(OpenSubtitlesApiHelper.class, "httpClient", client);
        OpenSubtitlesApiHelper.setBaseUrl(server.url("/").toString());
        server.enqueue(new MockResponse().setBody("{\"token\":\"a-pass\",\"user\":{\"allowed_downloads\":20}}"));
        assertTrue(OpenSubtitlesApiHelper.login("app-key", "ada", "a-secret"));
        assertEquals("/login", server.takeRequest(SOON_S, TimeUnit.SECONDS).getPath());
        OpenSubtitlesApiHelper.setBaseUrl(server.url("/").toString());
        account().edit()
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_USERNAME, "ada")
            .putString(OpenSubtitlesCredentialsDialog.OPENSUBTITLES_PASSWORD, "a-secret")
            .putInt(OpenSubtitlesApiHelper.PREF_LAST_REMAINING_DOWNLOADS, 7)
            .commit();
    }

    @After
    public void close() throws Exception
    {
        server.close();
        client.connectionPool().evictAll();
        client.dispatcher().executorService().shutdownNow();
    }

    private android.content.SharedPreferences account()
    {
        return context.getSharedPreferences(OpenSubtitlesApiHelper.OS_PREFS_NAME, 0);
    }

    private static void waitForSignedOut() throws Exception
    {
        long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(SOON_S);
        while (OpenSubtitlesApiHelper.getAuthToken() != null && System.nanoTime() < until)
        {
            Thread.sleep(10);
        }
        assertNull(OpenSubtitlesApiHelper.getAuthToken());
        assertFalse(OpenSubtitlesApiHelper.isAuthenticated());
    }

    @Test
    public void openSubtitlesIsToldAndTheAccountIsForgotten() throws Exception
    {
        server.enqueue(new MockResponse().setBody("{\"message\":\"token successfully destroyed\",\"status\":200}"));
        InlineOpenSubtitles.signOut(context);
        assertTrue(account().getAll().isEmpty());
        RecordedRequest told = server.takeRequest(SOON_S, TimeUnit.SECONDS);
        assertNotNull("OpenSubtitles was never told", told);
        assertEquals("DELETE /logout", told.getMethod() + " " + told.getPath());
        assertEquals("Bearer a-pass", told.getHeader("Authorization"));
        assertEquals("app-key", told.getHeader("Api-Key"));
        waitForSignedOut();
    }

    @Test
    public void theAccountGoesAlsoWhenOpenSubtitlesCannotBeReached() throws Exception
    {
        server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START));
        InlineOpenSubtitles.signOut(context);
        waitForSignedOut();
        assertEquals("", ReflectionHelpers.getStaticField(OpenSubtitlesApiHelper.class, "username"));
        assertEquals("", ReflectionHelpers.getStaticField(OpenSubtitlesApiHelper.class, "password"));
        // A search afterwards goes on without an account, and never with the old one.
        assertFalse(OpenSubtitlesApiHelper.login("app-key", "", ""));
    }

    @Test
    public void nobodyIsToldWhenNobodyWasSignedIn() throws Exception
    {
        assertFalse(OpenSubtitlesApiHelper.login("app-key", "", ""));
        OpenSubtitlesApiHelper.logout();
        assertNull(server.takeRequest(200, TimeUnit.MILLISECONDS));
        waitForSignedOut();
    }
}
