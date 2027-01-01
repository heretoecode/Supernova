package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.SeekBar;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * #400 (R471): the first Right puts the remote on the seek bar; the second was the bar's own, a twentieth of the film
 * (six minutes of two hours). Now the bar hands Left and Right to the player, pressed, held and let go.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R471SeekBarStepsTest
{
    private Player previous;
    private ActivityController<Activity> host;
    private SeekBar bar;
    private final List<String> heard = new ArrayList<>();
    private boolean playerTakesIt = true;

    @Before
    public void setup()
    {
        previous = Player.sPlayer;
        Player.sPlayer = mock(Player.class);
        when(Player.sPlayer.getDuration()).thenReturn(7200000);
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity activity = host.get();
        PreferenceManager.getDefaultSharedPreferences(activity).edit().putString("uimode", "2").commit();
        View root = LayoutInflater.from(activity).inflate(R.layout.player_controller_experimental, null);
        activity.setContentView(root);
        root.findViewById(R.id.control_bar).setVisibility(View.VISIBLE);
        bar = root.findViewById(R.id.seek_progress);
        bar.setMax(1000);
        bar.setProgress(500);
        PlayerController controller = mock(PlayerController.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(controller, "mContext", activity);
        ReflectionHelpers.setField(controller, "mControllerViewLeft", root);
        ReflectionHelpers.setField(controller, "mControlBar", root.findViewById(R.id.control_bar));
        ReflectionHelpers.setField(controller, "mProgress", bar);
        ReflectionHelpers.setField(controller, "mPauseButton", root.findViewById(R.id.pause));
        ReflectionHelpers.setField(controller, "mCurrentTime", root.findViewById(R.id.time_current));
        ReflectionHelpers.setField(controller, "mEndTime", root.findViewById(R.id.time));
        ReflectionHelpers.setField(controller, "mClock", root.findViewById(R.id.clock));
        ReflectionHelpers.callInstanceMethod(controller, "configurePreviewTransport");
        doAnswer(call -> {
            KeyEvent event = call.getArgument(1);
            String way = call.getArgument(0).equals(KeyEvent.KEYCODE_DPAD_RIGHT) ? "right" : "left";
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            heard.add(way + (down ? " down " + event.getRepeatCount() : " up"));
            return playerTakesIt;
        }).when(controller).onKey(anyInt(), any());
        // A view without a size is given no keys.
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 1080);
        assertTrue(bar.requestFocus());
    }

    @After
    public void close()
    {
        Player.sPlayer = previous;
        host.pause().stop().destroy();
    }

    private void press(int key, int held)
    {
        for (int repeat = 0; repeat <= held; repeat++)
        {
            bar.getRootView().dispatchKeyEvent(
                new KeyEvent(1000, 1000 + repeat * 50L, KeyEvent.ACTION_DOWN, key, repeat));
        }
        bar.getRootView().dispatchKeyEvent(new KeyEvent(1000, 2000, KeyEvent.ACTION_UP, key, 0));
    }

    @Test
    public void rightAndLeftOnTheBarAreThePlayersToStep()
    {
        press(KeyEvent.KEYCODE_DPAD_RIGHT, 0);
        assertEquals("the bar goes nowhere by itself", 500, bar.getProgress());
        press(KeyEvent.KEYCODE_DPAD_LEFT, 0);
        assertEquals("nor backwards", 500, bar.getProgress());
        assertEquals(List.of("right down 0", "right up", "left down 0", "left up"), heard);
        assertTrue("the remote stays on the bar", bar.hasFocus());
    }

    @Test
    public void heldItIsStillThePlayers()
    {
        press(KeyEvent.KEYCODE_DPAD_RIGHT, 5);
        assertEquals(500, bar.getProgress());
        assertEquals(7, heard.size());
    }

    @Test
    public void whereThePlayerCannotGoTheBarDoesNotGoAlone()
    {
        playerTakesIt = false;
        press(KeyEvent.KEYCODE_DPAD_RIGHT, 0);
        assertEquals(500, bar.getProgress());
        assertTrue(bar.hasFocus());
    }
}
