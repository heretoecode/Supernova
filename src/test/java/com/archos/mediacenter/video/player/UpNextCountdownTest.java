package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.archos.mediacenter.utils.introdb.IntroSegments;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.util.ReflectionHelpers;

/** The last seconds of an episode, and the Skip button, as the remote meets them (0.160.5: neither had a test). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class UpNextCountdownTest
{
    private static final int LENGTH = 1_800_000;

    private final PlayerService service = mock(PlayerService.class);
    private final Player player = mock(Player.class);
    private ActivityController<Activity> host;
    private TextView controls;
    private PreviewUpNext prompt;
    private int hudShown;

    @Before public void anEpisodePlaysWithAnotherAfterIt()
    {
        // An animation takes its real time, instead of the clock running to its end.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        host = Robolectric.buildActivity(Activity.class).setup();
        controls = new TextView(host.get());
        controls.setFocusableInTouchMode(true);
        FrameLayout page = new FrameLayout(host.get());
        page.addView(controls);
        host.get().setContentView(page);
        assertTrue(controls.requestFocus());
        Shadows.shadowOf(host.get()).setCurrentFocus(controls);
        VideoDbInfo playing = new VideoDbInfo(Uri.parse("file:///fixture/Made Up Show S01E02.mkv"));
        playing.id = 2;
        Episode next = mock(Episode.class);
        when(next.getSeasonNumber()).thenReturn(1);
        when(next.getEpisodeNumber()).thenReturn(3);
        when(next.getEpisodeName()).thenReturn("The Third One");
        when(service.getVideoInfo()).thenReturn(playing);
        when(service.previewAdjacentEpisode(1)).thenReturn(next);
        when(service.previewAutoNextEnabled()).thenReturn(true);
        when(service.segmentSkippingEnabled()).thenReturn(true);
        when(player.getDuration()).thenReturn(LENGTH);
        when(player.isPlaying()).thenReturn(true);
        ReflectionHelpers.setStaticField(PlayerService.class, "sPlayerService", service);
        ReflectionHelpers.setStaticField(Player.class, "sPlayer", player);
        prompt = new PreviewUpNext(host.get());
    }

    @After public void nothingPlaysAfterwards()
    {
        prompt.stop();
        ReflectionHelpers.setStaticField(PlayerService.class, "sPlayerService", null);
        ReflectionHelpers.setStaticField(Player.class, "sPlayer", null);
        host.pause().stop().destroy();
    }

    @Test public void theNextEpisodeStartsWhenTheCountdownEnds()
    {
        at(LENGTH - 60_000);
        assertNull("nothing before the last five seconds", panel());
        at(LENGTH - 5_000);
        assertNotNull(panel());
        assertTrue(words().contains("S1 E3 · The Third One"));
        assertTrue(words().contains("Starting in 5s"));
        assertTrue("the picture keeps the remote", controls.hasFocus());
        wait(4_000);
        verify(service, never()).previewNavigateEpisode(anyInt());
        wait(1_500);
        verify(service).previewNavigateEpisode(1);
        assertNull(panel());
    }

    @Test public void pausingHoldsTheCountdown()
    {
        at(LENGTH - 5_000);
        wait(1_500);
        String before = words();
        when(player.isPlaying()).thenReturn(false);
        wait(60_000);
        assertEquals(before, words());
        verify(service, never()).previewNavigateEpisode(anyInt());
        when(player.isPlaying()).thenReturn(true);
        wait(5_000);
        verify(service).previewNavigateEpisode(1);
    }

    @Test public void playNowIsOneUpAndOneOk()
    {
        at(LENGTH - 5_000);
        press(KeyEvent.KEYCODE_DPAD_UP);
        assertTrue("Up goes into the card", panel().hasFocus());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        verify(service).previewNavigateEpisode(1);
        assertNull(panel());
        assertTrue("and the remote is back where it was", controls.hasFocus());
    }

    @Test public void backKeepsThisEpisodeAndDoesNotAskAgain()
    {
        at(LENGTH - 5_000);
        press(KeyEvent.KEYCODE_DPAD_UP);
        press(KeyEvent.KEYCODE_BACK);
        verify(service).previewCancelAutoNext();
        assertNull(panel());
        wait(10_000);
        assertNull(panel());
        verify(service, never()).previewNavigateEpisode(anyInt());
    }

    @Test public void downLeavesTheCardForTheControls()
    {
        at(LENGTH - 5_000);
        press(KeyEvent.KEYCODE_DPAD_UP);
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(controls.hasFocus());
        assertEquals(1, hudShown);
        assertNotNull("the card stays", panel());
    }

    @Test public void rewindingTakesTheCardAway()
    {
        at(LENGTH - 5_000);
        assertNotNull(panel());
        at(LENGTH - 120_000);
        assertNull(panel());
    }

    @Test public void withAutoNextOffNothingAppears()
    {
        when(service.previewAutoNextEnabled()).thenReturn(false);
        at(LENGTH - 2_000);
        assertNull(panel());
    }

    @Test public void theLastEpisodeHasNoCard()
    {
        when(service.previewAdjacentEpisode(1)).thenReturn(null);
        at(LENGTH - 2_000);
        assertNull(panel());
    }

    @Test public void oneOkSkipsTheIntro()
    {
        intro();
        at(12_000);
        assertNotNull(skip());
        assertTrue("selected as it appears", skip().hasFocus());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        verify(player).seekTo(90_000);
        assertNull(skip());
        assertTrue(controls.hasFocus());
    }

    @Test public void theSkipButtonGoesAfterTenSecondsOrWhenTheIntroEnds()
    {
        intro();
        at(12_000);
        wait(9_000);
        assertNotNull(skip());
        wait(1_500);
        assertNull("ten seconds are up", skip());
        at(5_000);
        at(12_000);
        assertNotNull("rewound to the intro: offered again", skip());
        at(90_000);
        assertNull(skip());
        verify(player, never()).seekTo(anyInt());
    }

    @Test public void backPutsTheSkipButtonAwayAndTheIntroPlays()
    {
        intro();
        at(12_000);
        press(KeyEvent.KEYCODE_BACK);
        assertNull(skip());
        assertTrue(controls.hasFocus());
        wait(3_000);
        assertNull(skip());
        verify(player, never()).seekTo(anyInt());
    }

    @Test public void withoutACardOrAButtonEveryKeyIsThePlayers()
    {
        at(60_000);
        KeyEvent up = new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP);
        assertFalse(prompt.handleKey(up, () -> hudShown++));
    }

    private void intro()
    {
        PlayerService.SegmentPrompt intro =
            new PlayerService.SegmentPrompt(IntroSegments.Type.INTRO, 10_000, 90_000);
        when(service.segmentPrompt()).thenReturn(intro);
    }

    private void at(int position)
    {
        when(player.getCurrentPosition()).thenReturn(position);
        wait(500);
    }

    private static void wait(int milliseconds)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(milliseconds, TimeUnit.MILLISECONDS);
    }

    /** A press and its release: both are the card's, so the player neither pauses nor closes. */
    private void press(int key)
    {
        assertTrue(prompt.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, key), () -> hudShown++));
        assertTrue(prompt.handleKey(new KeyEvent(KeyEvent.ACTION_UP, key), () -> hudShown++));
    }

    private View panel()
    {
        return ReflectionHelpers.getField(prompt, "panel");
    }

    private View skip()
    {
        return host.get().findViewById(android.R.id.content).findViewWithTag("playback.segment.skip");
    }

    private String words()
    {
        StringBuilder found = new StringBuilder();
        ViewGroup card = (ViewGroup) panel();
        for (int i = 0; i < card.getChildCount(); i++)
        {
            if (card.getChildAt(i) instanceof TextView)
            {
                found.append(((TextView) card.getChildAt(i)).getText()).append('\n');
            }
        }
        return found.toString();
    }
}
