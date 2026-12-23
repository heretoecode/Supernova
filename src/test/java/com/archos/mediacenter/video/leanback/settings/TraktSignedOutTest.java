package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;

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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowSystemClock;

import java.time.Duration;
import java.util.ArrayList;

/**
 * R333: when Trakt ends the sign-in, the page that is open says so in Supernova's own question box and leads to
 * Supernova's own sign-in. It was an Android pop-up that led to NOVA's sign-in page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TraktSignedOutTest
{
    /** Any of Supernova's pages. */
    public static final class Page extends LeanbackActivity
    {
    }

    private ActivityController<Page> page;

    @Before
    public void aPageInFront()
    {
        TraktCodeFixture.answering("7E2D91BC");
        TraktSignedOut.forgetForTest();
        page = Robolectric.buildActivity(Page.class);
        page.get().setTheme(androidx.appcompat.R.style.Theme_AppCompat);
        page.setup().visible();
    }

    @After
    public void close()
    {
        page.pause().stop().destroy();
        TraktCodeFixture.forget();
        TraktSignedOut.forgetForTest();
    }

    private static void signedOut()
    {
        Application app = RuntimeEnvironment.getApplication();
        app.sendBroadcast(new Intent(Trakt.TRAKT_ISSUE_REFRESH_TOKEN).setPackage(app.getPackageName()));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static View shown(String tag)
    {
        Dialog dialog = ShadowDialog.getLatestDialog();
        return dialog == null || !dialog.isShowing() ? null : dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static TextView words(View box, String words)
    {
        ArrayList<View> found = new ArrayList<>();
        box.findViewsWithText(found, words, View.FIND_VIEWS_WITH_TEXT);
        return found.isEmpty() ? null : (TextView)found.get(0);
    }

    @Test
    public void thePageSaysSoAndLeadsToSupernovasOwnSignIn() throws Exception
    {
        signedOut();
        View box = shown("trakt.signedout");
        assertNotNull("in Supernova's own box", box);
        assertNotNull(words(box, "Trakt has signed you out"));
        View again = shown("trakt.signin.again");
        assertTrue("the remote is on Sign in", again.isFocused());
        PreviewPagesTest.capture(ShadowDialog.getLatestDialog().getWindow().getDecorView(), "r333-trakt-signed-out");
        assertTrue(again.performClick());
        assertNotNull("the approved pop-up with the code", shown("trakt.signin"));
        ShadowDialog.getLatestDialog().dismiss();
    }

    @Test
    public void notNowIsRespectedForSixHours()
    {
        signedOut();
        assertTrue(shown("trakt.signin.later").performClick());
        assertFalse(ShadowDialog.getLatestDialog().isShowing());
        ShadowSystemClock.advanceBy(Duration.ofHours(5));
        signedOut();
        assertNull(shown("trakt.signedout"));
        ShadowSystemClock.advanceBy(Duration.ofHours(2));
        signedOut();
        assertNotNull(shown("trakt.signedout"));
        ShadowDialog.getLatestDialog().dismiss();
    }

    @Test
    public void behindAnotherAppNothingIsAsked()
    {
        page.pause();
        signedOut();
        assertNull(shown("trakt.signedout"));
        page.resume();
        assertEquals("nor kept for later", 0, ShadowDialog.getShownDialogs().size());
    }
}
