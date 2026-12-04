package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.os.SystemClock;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSystemClock;
import static org.junit.Assert.*;

/**
 * P8 (owner, 27 Nov: built in 0.158.10, never filled on the Shield): the current carousel dot fills over the time to
 * the next hero. The fill follows the clock, so it works even with the device's animations turned off.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P8CarouselDotTest {
    @Test
    public void theDotFillsWithTheClock() {
        PreviewFeaturedIndicators dots = new PreviewFeaturedIndicators(RuntimeEnvironment.getApplication());
        dots.setPosition(5, 0);
        assertEquals(0f, dots.fill(), 0.001f);
        dots.fillOver(12_000);
        ShadowSystemClock.advanceBy(Duration.ofMillis(6_000));
        assertEquals("half full half way", 0.5f, dots.fill(), 0.02f);
        dots.pauseFill();
        ShadowSystemClock.advanceBy(Duration.ofMillis(3_000));
        assertEquals("paused where it was", 0.5f, dots.fill(), 0.02f);
        dots.fillOver(6_000);
        ShadowSystemClock.advanceBy(Duration.ofMillis(6_000));
        assertEquals("full when the hero changes", 1f, dots.fill(), 0.001f);
        dots.resetFill();
        assertEquals("a new hero starts empty", 0f, dots.fill(), 0.001f);
    }
}
