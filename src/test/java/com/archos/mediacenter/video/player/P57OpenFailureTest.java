package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;

import com.archos.mediacenter.video.leanback.PreviewPagesTest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P57 (owner, 4 Dec 2026): a failed open says so in place, "Couldn't open this video · <reason in plain words>", with
 * Try again and Back, never a silent black screen. Before 0.158.19 the player's error dialog was built for one error
 * only ("not allowed"); every other failure, the seedbox's included, showed nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class P57OpenFailureTest
{
    @Test
    public void everyFailureButNotAllowedReachesTheMessage() throws Exception
    {
        String source = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/player/PlayerActivity.java")), StandardCharsets.UTF_8);
        int error = source.indexOf("case DIALOG_ERROR:");
        int next = source.indexOf("case DIALOG_BRIGHTNESS:", error);
        String branch = source.substring(error, next);
        assertTrue("the error branch shows the in-place message", branch.contains("showOpenFailure()"));
        assertTrue("keys go to the message first", source.contains("mOpenFailure.handleKey(event)"));
    }

    @Test
    public void theReasonIsInPlainWordsNeverABareCode()
    {
        assertEquals("The file isn't where the library expects it on the server",
                     OpenFailurePanel.reason(1001, 1000, true));
        assertEquals("The file couldn't be read", OpenFailurePanel.reason(1001, 0, false));
        assertEquals("The connection to the server was lost", OpenFailurePanel.reason(1003, 1000, true));
    }

    @Test
    public void theMessageShowsWithTryAgainAndBackAndAnswersTheRemote() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout screen = new FrameLayout(activity);
        screen.setBackgroundColor(0xFF000000);
        activity.setContentView(screen);
        AtomicInteger tries = new AtomicInteger();
        AtomicInteger backs = new AtomicInteger();
        OpenFailurePanel panel = new OpenFailurePanel(activity, OpenFailurePanel.reason(1001, 1000, true),
                                                      tries::incrementAndGet, backs::incrementAndGet);
        screen.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        panel.note("Looking for it in the connection's other folders…");
        panel.focusFirst();
        screen.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                       View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 960, 540);
        assertEquals("Couldn't open this video", panel.titleText());
        assertTrue(panel.tryAgainButton().isFocused());
        PreviewPagesTest.capture(screen, "p57-open-failed");
        panel.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(panel.backButton().isFocused());
        panel.handleKey(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        assertEquals(1, backs.get());
        panel.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
        panel.handleKey(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        assertEquals(1, tries.get());
        assertTrue("a key never falls through to the player", panel.handleKey(
            new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)));
    }

    @Test
    public void aFailedOpenNamesTheStepItStoppedAt()
    {
        OpenSteps steps = new OpenSteps();
        steps.reached(OpenSteps.Step.STORED_ADDRESS);
        steps.reached(OpenSteps.Step.FOLDER_RECORD);
        assertEquals("the seedbox opens of 4 Dec: the file wasn't there", OpenSteps.Step.FILE_THERE,
                     steps.failedAt());
        steps.reached(OpenSteps.Step.FILE_THERE);
        steps.reached(OpenSteps.Step.CONNECTION_OPENED);
        assertEquals(OpenSteps.Step.FIRST_BYTES, steps.failedAt());
    }
}
