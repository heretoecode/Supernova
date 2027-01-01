package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.medialib.LibAvos;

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

import java.util.concurrent.TimeUnit;

/** #371 (`ai-picks-v1/tv/07`, `08`): "Playing at its best?", with a made-up film. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlayingAtItsBestTest
{
    private static final double MB = 1024 * 1024;

    private final PlayingAtItsBest.Now now = new PlayingAtItsBest.Now();
    private int fixed;
    private int closed;

    @Before
    public void aGoodFilm()
    {
        now.width = 3840;
        now.height = 1608;
        now.codec = "HEVC/h265";
        now.range = "Dolby Vision 8.1";
        now.fps = 24000 / 1001.0;
        now.hz = 23.976;
        now.canMatch = true;
        now.matching = true;
        now.decoder = LibAvos.MP_DECODER_HW_MEDIACODEC;
        now.dropped = 0;
        now.watchedMs = 600_000;
        now.sound = "Dolby TrueHD 7.1";
        now.out = PlayingAtItsBest.Out.UNTOUCHED;
        now.place = "Seedbox";
        now.reads = 18 * MB;
        now.needs = 7 * MB;
        now.aheadMs = 42_000;
        now.aheadStepMs = 60_000;
    }

    private void judders()
    {
        now.hz = 60;
        now.matching = false;
        now.dropped = 212;
    }

    private String value(String tag)
    {
        for (PlayingAtItsBest.Line line : PlayingAtItsBest.of(now).lines)
        {
            if (line.tag.equals(tag))
            {
                return (line.fault ? "! " : "") + line.value;
            }
        }
        return null;
    }

    @Test
    public void allGood()
    {
        PlayingAtItsBest best = PlayingAtItsBest.of(now);
        assertEquals("All good", best.verdict());
        assertEquals("Picture and sound are reaching your TV and amplifier as they are in the file", best.words(now));
        assertNull(best.button);
        assertEquals("4K · HEVC · Dolby Vision 8.1", value("video"));
        assertEquals("23.976 fps · TV at 23.98 Hz", value("rate"));
        assertEquals("Hardware", value("decoder"));
        assertEquals("None", value("dropped"));
        assertEquals("Dolby TrueHD 7.1", value("audio"));
        assertEquals("Untouched (passthrough)", value("amplifier"));
        assertEquals("18 MB/s · film needs 7 MB/s", value("connection"));
        assertEquals("42 s ahead", value("buffer"));
        now.out = PlayingAtItsBest.Out.DECODED;
        assertEquals("Nothing is holding the picture or the sound back", PlayingAtItsBest.of(now).words(now));
    }

    @Test
    public void aFilmThatJuddersIsOneThingToFixWithItsEffect()
    {
        judders();
        PlayingAtItsBest best = PlayingAtItsBest.of(now);
        assertEquals("One thing to fix", best.verdict());
        assertEquals("The TV is showing this 24 fps film at 60 Hz, so movement judders. " +
                         "Turn on Match the video’s frame rate.", best.words(now));
        assertEquals("Turn it on", best.button);
        assertEquals("! 23.976 fps · TV at 60 Hz", value("rate"));
        assertEquals("! 212 in 10 min", value("dropped"));
        now.matching = true;
        assertEquals("Ask it again", PlayingAtItsBest.of(now).button);
    }

    @Test
    public void aTvWithoutTheRateIsNoFaultOfYours()
    {
        now.hz = 60;
        now.canMatch = false;
        assertTrue(PlayingAtItsBest.of(now).allGood());
        assertEquals("23.976 fps · TV at 60 Hz", value("rate"));
    }

    @Test
    public void onlyAWholeNumberOfPicturesFits()
    {
        assertTrue(PlayingAtItsBest.fits(23.976, 23.976));
        assertTrue(PlayingAtItsBest.fits(23.976, 119.88));
        assertTrue(PlayingAtItsBest.fits(25, 50));
        assertTrue(PlayingAtItsBest.fits(29.97, 60));
        assertFalse(PlayingAtItsBest.fits(23.976, 60));
        assertFalse(PlayingAtItsBest.fits(25, 60));
        assertFalse(PlayingAtItsBest.fits(60, 30));
    }

    @Test
    public void slowConnectionAndSoftwareAreTwoThings()
    {
        now.noun = "episode";
        now.reads = 3.5 * MB;
        now.decoder = LibAvos.MP_DECODER_SW;
        PlayingAtItsBest best = PlayingAtItsBest.of(now);
        assertEquals("Two things to fix", best.verdict());
        assertEquals("Seedbox is slower than this episode needs, so it may stop to fill up.\n" +
                         "This device can’t decode this episode in hardware, so it may stutter.", best.words(now));
        assertEquals("! 3.5 MB/s · episode needs 7 MB/s", value("connection"));
        assertEquals("! Software", value("decoder"));
        assertNull(best.button);
    }

    @Test
    public void whatIsNotKnownIsSaidSo()
    {
        PlayingAtItsBest nothing = PlayingAtItsBest.of(new PlayingAtItsBest.Now());
        assertTrue(nothing.allGood());
        for (PlayingAtItsBest.Line line : nothing.lines)
        {
            assertEquals(line.label, "Unknown", line.value);
        }
        now.reads = -1;
        assertEquals("Film needs 7 MB/s", value("connection"));
        now.aheadMs = -1;
        assertNull(value("buffer"));
        now.hasSound = false;
        assertEquals("None", value("audio"));
        assertNull(value("amplifier"));
    }

    @Test
    public void aFewDroppedFramesAreNoFault()
    {
        assertFalse(PlayingAtItsBest.tooMany(20, 60_000, 24));
        assertFalse(PlayingAtItsBest.tooMany(60, 600_000, 24));
        assertTrue(PlayingAtItsBest.tooMany(212, 600_000, 24));
        assertEquals("Under 73 s ahead", PlayingAtItsBest.ahead(0, 72_500));
        assertEquals("3 min ahead", PlayingAtItsBest.ahead(170_000, 72_500));
    }

    @Test
    public void droppedFramesAreCountedWhileItPlays()
    {
        NativeFrameMonitor monitor = new NativeFrameMonitor((name, fields) -> { }, delta -> { });
        assertEquals(-1, monitor.droppedSoFar()[0]);
        long[] first = {1, 18, 0, 4, 0, 1, 0, 0, 0};
        long[] later = {1, 18, 0, 9, 0, 3, 0, 0, 0};
        monitor.playing(true, 1000);
        monitor.sample(first, null, 1000);
        monitor.playing(true, 6000);
        monitor.sample(later, null, 6000);
        monitor.playing(false, 16_000);
        monitor.sample(later, null, 16_000);
        assertEquals(7, monitor.droppedSoFar()[0]);
        assertEquals(5000, monitor.droppedSoFar()[1]);
    }

    private PlayingAtItsBestPanel open()
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        host.windowFocusChanged(true);
        PlayingAtItsBestPanel panel = PlayingAtItsBestPanel.show(host.get(), () -> now, () -> {
            fixed++;
            now.hz = 23.976;
            now.matching = true;
            now.dropped = 0;
        }, () -> closed++);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return panel;
    }

    private static View find(String tag)
    {
        return ShadowDialog.getLatestDialog().getWindow().getDecorView().findViewWithTag(tag);
    }

    private static String shown(String row)
    {
        return ((TextView) ((ViewGroup) find(row)).findViewWithTag("fact")).getText().toString();
    }

    @Test
    public void allGoodOnTheScreen() throws Exception
    {
        PlayingAtItsBestPanel panel = open();
        PlaybackSubtitlePanelTest.capture(ShadowDialog.getLatestDialog(), "ai-picks-07-all-good");
        assertEquals("All good", ((TextView) find("best.says")).getText().toString());
        assertNull(find("best.fix.0"));
        now.aheadMs = 30_000;
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS);
        assertEquals("30 s ahead", shown("best.buffer"));
        panel.panel().dismiss();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(5, TimeUnit.SECONDS);
        assertEquals(1, closed);
    }

    @Test
    public void turnItOnFixesItThereAndThen() throws Exception
    {
        judders();
        open();
        PlaybackSubtitlePanelTest.capture(ShadowDialog.getLatestDialog(), "ai-picks-08-one-thing-to-fix");
        View fix = find("best.fix.0");
        assertTrue(fix.isFocused());
        fix.performClick();
        assertEquals(1, fixed);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(2, TimeUnit.SECONDS);
        assertEquals("All good", ((TextView) find("best.says")).getText().toString());
        assertEquals("23.976 fps · TV at 23.98 Hz", shown("best.rate"));
    }
}
