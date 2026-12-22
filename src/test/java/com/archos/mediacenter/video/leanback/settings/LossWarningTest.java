package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.leanback.LossWarning;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.utils.TraktWipeDialogPreference;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

/** R284 (0.160.5): one warning before anything but a file is lost for good (SETTINGS.md round 3; settings-v3/tv/08). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 28, qualifiers = "w960dp-h540dp-xhdpi", application = android.app.Application.class)
public class LossWarningTest
{
    private ActivityController<TopNavigationTest.Host> host;
    private Predicate<Context> trakt;

    @Before public void open()
    {
        trakt = HistoryClearing.trakt;
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After public void close()
    {
        HistoryClearing.trakt = trakt;
        host.pause().stop().destroy();
    }

    @Test public void signedOutOfTraktItAsksAboutThisDeviceOnly()
    {
        Dialog asked = HistoryClearing.ask(host.get());
        assertNotNull(view(asked, HistoryClearing.HERE));
        assertNull(view(asked, HistoryClearing.ON_TRAKT));
        assertEquals("Clear viewing history?", words(asked, "loss.heading"));
        assertEquals("Where you stopped and what you have watched are forgotten. Your library and files are kept.",
                     words(asked, "loss.words"));
    }

    @Test public void keepItIsFocusedFirstAndTheLastWordShowsBesideClearOnly() throws Exception
    {
        signIn();
        Dialog asked = HistoryClearing.ask(host.get());
        assertTrue(view(asked, "loss.keep").isFocused());
        assertEquals(View.INVISIBLE, view(asked, "loss.undone").getVisibility());
        PreviewPagesTest.capture(measured(asked), "clear-history");
        view(asked, "loss.confirm").requestFocus();
        assertEquals(View.VISIBLE, view(asked, "loss.undone").getVisibility());
        PreviewPagesTest.capture(measured(asked), "clear-history-confirm");
        view(asked, HistoryClearing.ON_TRAKT).requestFocus();
        assertEquals(View.INVISIBLE, view(asked, "loss.undone").getVisibility());
        assertEquals("On Trakt too, Off", view(asked, HistoryClearing.ON_TRAKT).getContentDescription());
    }

    @Test public void traktIsLeftAloneUnlessItsSwitchIsOn() throws Exception
    {
        signIn();
        CountDownLatch told = new CountDownLatch(1);
        HistoryClearing.trakt = app -> {
            told.countDown();
            return true;
        };
        view(HistoryClearing.ask(host.get()), "loss.confirm").performClick();
        ViewingHistory.awaitWrites();
        assertEquals("Trakt was told without being asked for", 1, told.getCount());
        Dialog again = HistoryClearing.ask(host.get());
        view(again, HistoryClearing.HERE).performClick();
        view(again, HistoryClearing.ON_TRAKT).performClick();
        view(again, "loss.confirm").performClick();
        assertTrue(told.await(60, TimeUnit.SECONDS));
        assertFalse(again.isShowing());
    }

    @Test public void withEverySwitchOffThereIsNothingToClear()
    {
        Dialog asked = HistoryClearing.ask(host.get());
        view(asked, HistoryClearing.HERE).performClick();
        assertFalse(view(asked, "loss.confirm").isEnabled());
        view(asked, HistoryClearing.HERE).performClick();
        assertTrue(view(asked, "loss.confirm").isEnabled());
    }

    @Test public void removingTraktsDataAsksFirst()
    {
        signIn();
        TraktWipeDialogPreference row = new TraktWipeDialogPreference(host.get(), null);
        ReflectionHelpers.callInstanceMethod(row, "onClick");
        Dialog asked = ShadowDialog.getLatestDialog();
        assertEquals("Remove Supernova's data from Trakt?", words(asked, "loss.heading"));
        assertTrue("nothing has gone yet", signedIn());
        view(asked, "loss.keep").performClick();
        assertTrue(signedIn());
        ReflectionHelpers.callInstanceMethod(row, "onClick");
        view(ShadowDialog.getLatestDialog(), "loss.confirm").performClick();
        assertFalse(signedIn());
    }

    @Test public void aWarningWithoutPlacesHasOnlyItsTwoButtons() throws Exception
    {
        boolean[] cleared = {false};
        Dialog asked = LossWarning.show(host.get(), "Clear diagnostics?",
                                        "Every saved log and report on this device is deleted.", List.of(), "Clear",
                                        none -> cleared[0] = true);
        PreviewPagesTest.capture(measured(asked), "clear-diagnostics");
        assertTrue(view(asked, "loss.confirm").isEnabled());
        view(asked, "loss.confirm").performClick();
        assertTrue(cleared[0]);
    }

    private void signIn()
    {
        PreferenceManager.getDefaultSharedPreferences(host.get())
            .edit()
            .putString(Trakt.KEY_TRAKT_ACCESS_TOKEN, "fixture-access")
            .commit();
    }

    private boolean signedIn()
    {
        return SettingsTraktPage.signedIn(PreferenceManager.getDefaultSharedPreferences(host.get()));
    }

    private static View view(Dialog dialog, String tag)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static String words(Dialog dialog, String tag)
    {
        return ((TextView)view(dialog, tag)).getText().toString();
    }

    private static View measured(Dialog dialog)
    {
        View shown = dialog.findViewById(android.R.id.content);
        int width = dialog.getWindow().getAttributes().width;
        shown.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
        shown.layout(0, 0, shown.getMeasuredWidth(), shown.getMeasuredHeight());
        return shown;
    }
}
