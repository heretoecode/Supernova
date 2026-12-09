package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigation;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * P111 (owner's question, screenshots 21:11, 6 Dec): the player's clock was 13 px lower and 6 px further left than the
 * top bar's, white where the bar's was a dim grey, and both in the light weight. Now one clock component, the top
 * bar's: regular weight, the words' size, white, at the bar's exact place, on every page and in the player.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P111OneClockTest
{
    @Test
    public void thePlayersClockIsTheTopBarsClockInTheSamePlace() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity activity = host.get();
            TopNavigation nav = new TopNavigation(activity, new Button(activity), i -> {
            }, () -> true);
            activity.setContentView(nav);
            layout(nav);
            TextView bar = nav.findViewWithTag("preview-default-clock");
            int[] barAt = at(bar);
            int barRight = barAt[0] + bar.getWidth();
            int barCentre = barAt[1] + bar.getHeight() / 2;
            View root = LayoutInflater.from(activity).inflate(R.layout.player_controller_experimental, null);
            activity.setContentView(root);
            TextView clock = TopNavigation.useBarClock(root.findViewById(R.id.clock));
            clock.setVisibility(View.VISIBLE);
            layout(root);
            assertTrue("the same component", clock instanceof TopNavigation.BarClock);
            assertEquals(R.id.clock, clock.getId());
            assertEquals("the same size", bar.getTextSize(), clock.getTextSize(), 0.01f);
            assertEquals("the same colour", bar.getCurrentTextColor(), clock.getCurrentTextColor());
            assertEquals("white", 0xFFFFFFFF, clock.getCurrentTextColor());
            assertEquals("the same weight", bar.getTypeface(), clock.getTypeface());
            int[] playerAt = at(clock);
            assertEquals("the same right edge", barRight, playerAt[0] + clock.getWidth(), 1);
            assertEquals("the same centre line", barCentre, playerAt[1] + clock.getHeight() / 2, 1);
            PreviewPagesTest.capture(root, "p111-player-clock-at-the-bar-place");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void noPageSwapsInTheOldLightClock() throws Exception
    {
        String overlay = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/overlay/Overlay.java")));
        assertFalse("the bar keeps its own clock", overlay.contains("getStatusContainer().addView(clock"));
        String player = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/player/PlayerController.java")));
        assertTrue(player.contains("TopNavigation.useBarClock(mClock)"));
    }

    private static int[] at(View view)
    {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return at;
    }

    private static void layout(View view)
    {
        float density = view.getResources().getDisplayMetrics().density;
        int width = Math.round(960 * density);
        int height = Math.round(540 * density);
        for (int i = 0; i < 2; i++) {
            view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            view.layout(0, 0, width, height);
        }
    }
}
