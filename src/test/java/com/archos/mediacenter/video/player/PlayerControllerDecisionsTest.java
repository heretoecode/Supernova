package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import java.util.Formatter;
import java.util.Locale;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** #388: where the bar stands, what the button says, where Up and Down go, and when a seek picture may be shown. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class PlayerControllerDecisionsTest
{
    private Player previous;
    private PlayerService previousService;
    private ActivityController<Activity> host;
    private View root;
    private SeekBar bar;
    private PlayerController controller;
    private SeekThumbnails engine;

    @Before
    public void setup()
    {
        previous = Player.sPlayer;
        previousService = PlayerService.sPlayerService;
        Player.sPlayer = mock(Player.class);
        when(Player.sPlayer.getDuration()).thenReturn(7200000);
        when(Player.sPlayer.getCurrentPosition()).thenReturn(1800000);
        when(Player.sPlayer.isLocalVideo()).thenReturn(true);
        engine = mock(SeekThumbnails.class);
        PlayerService.sPlayerService = mock(PlayerService.class);
        when(PlayerService.sPlayerService.seekThumbnails()).thenReturn(engine);
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity activity = host.get();
        PreferenceManager.getDefaultSharedPreferences(activity).edit()
            .putString("uimode", "2")
            .putString(SeekThumbnailPreferences.MODE_KEY, SeekThumbnailPreferences.FRAMES)
            .commit();
        root = LayoutInflater.from(activity).inflate(R.layout.player_controller_experimental, null);
        activity.setContentView(root);
        root.findViewById(R.id.control_bar).setVisibility(View.VISIBLE);
        bar = root.findViewById(R.id.seek_progress);
        bar.setMax(1000);
        controller = mock(PlayerController.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(controller, "mContext", activity);
        ReflectionHelpers.setField(controller, "mHandler", new Handler(Looper.getMainLooper()));
        ReflectionHelpers.setField(controller, "mControllerViewLeft", root);
        ReflectionHelpers.setField(controller, "mControlBar", root.findViewById(R.id.control_bar));
        ReflectionHelpers.setField(controller, "mProgress", bar);
        ReflectionHelpers.setField(controller, "mPauseButton", root.findViewById(R.id.pause));
        ReflectionHelpers.setField(controller, "mCurrentTime", root.findViewById(R.id.time_current));
        ReflectionHelpers.setField(controller, "mEndTime", root.findViewById(R.id.time));
        ReflectionHelpers.setField(controller, "mClock", root.findViewById(R.id.clock));
        StringBuilder words = new StringBuilder();
        ReflectionHelpers.setField(controller, "mFormatBuilder", words);
        ReflectionHelpers.setField(controller, "mFormatter", new Formatter(words, Locale.ROOT));
        ReflectionHelpers.setField(controller, "mNextSeek", -1);
        ReflectionHelpers.setField(controller, "mLastRelativePosition", -1);
        ReflectionHelpers.setField(controller, "mSeekComplete", true);
        ReflectionHelpers.setField(controller, "mControlBarShowing", true);
        ReflectionHelpers.callInstanceMethod(controller, "configurePreviewTransport");
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 1080);
    }

    @After
    public void close()
    {
        Player.sPlayer = previous;
        PlayerService.sPlayerService = previousService;
        host.pause().stop().destroy();
    }

    private int showProgress()
    {
        return ReflectionHelpers.callInstanceMethod(controller, "setProgress");
    }

    @Test
    public void theBarStandsWhereTheFilmIs()
    {
        assertEquals(1800000, showProgress());
        assertEquals("half an hour of two", 250, bar.getProgress());
        when(Player.sPlayer.getCurrentPosition()).thenReturn(-1);
        assertEquals("not known yet is the start", 0, showProgress());
        assertEquals(0, bar.getProgress());
        when(Player.sPlayer.getCurrentPosition()).thenReturn(7200000);
        showProgress();
        assertEquals(1000, bar.getProgress());
    }

    @Test
    public void whileAJumpIsChosenTheBarStandsThere()
    {
        ReflectionHelpers.setField(controller, "mNextSeek", 3600000);
        assertEquals(3600000, showProgress());
        assertEquals(500, bar.getProgress());
        ReflectionHelpers.setField(controller, "mIsStopped", true);
        ReflectionHelpers.setField(controller, "mNextSeek", 7200000);
        assertEquals("a stopped player moves nothing", 0, showProgress());
        assertEquals(500, bar.getProgress());
    }

    @Test
    public void withoutALengthTheBarGoesByTheShareOfTheFile()
    {
        when(Player.sPlayer.getDuration()).thenReturn(0);
        when(Player.sPlayer.getRelativePosition()).thenReturn(420);
        showProgress();
        assertEquals(420, bar.getProgress());
        when(Player.sPlayer.getRelativePosition()).thenReturn(-1);
        showProgress();
        assertEquals("not known: it stays", 420, bar.getProgress());
    }

    @Test
    public void onlyAFilmFromTheNetworkShowsWhatIsReadAhead()
    {
        when(Player.sPlayer.getBufferPosition()).thenReturn(640);
        showProgress();
        assertEquals("a local file has nothing to read ahead", 0, bar.getSecondaryProgress());
        when(Player.sPlayer.isLocalVideo()).thenReturn(false);
        showProgress();
        assertEquals(640, bar.getSecondaryProgress());
        when(Player.sPlayer.getBufferPosition()).thenReturn(-1);
        showProgress();
        assertEquals("not known: it stays", 640, bar.getSecondaryProgress());
    }

    private String pauseLabel()
    {
        ReflectionHelpers.callInstanceMethod(controller, "updatePausePlay");
        return ((TextView) root.findViewById(R.id.preview_pause_label)).getText().toString();
    }

    @Test
    public void theButtonSaysWhatItWillDo()
    {
        when(Player.sPlayer.isPlaying()).thenReturn(true);
        assertEquals("Pause", pauseLabel());
        when(Player.sPlayer.isPlaying()).thenReturn(false);
        assertEquals("Play", pauseLabel());
        ReflectionHelpers.setField(controller, "mSeekWasPlaying", true);
        assertEquals("a film paused only for its jump is still playing", "Pause", pauseLabel());
    }

    private boolean press(int key)
    {
        return controller.onKey(key, new KeyEvent(1000, 1000, KeyEvent.ACTION_DOWN, key, 0));
    }

    @Test
    public void upGoesToTheButtonsAndDownBackToTheBar()
    {
        View more = root.findViewById(R.id.preview_more);
        assertTrue(bar.requestFocus());
        assertTrue(press(KeyEvent.KEYCODE_DPAD_UP));
        assertTrue("Up from the bar is Settings", more.hasFocus());
        assertTrue(press(KeyEvent.KEYCODE_DPAD_UP));
        assertTrue("there is nothing above it", more.hasFocus());
        assertTrue(press(KeyEvent.KEYCODE_DPAD_DOWN));
        assertTrue("Down is the bar again", bar.hasFocus());
    }

    @Test
    public void onlyDownFromTheBarOpensWhatLiesBelowIt()
    {
        PlayerPartsStrip strip = mock(PlayerPartsStrip.class);
        ReflectionHelpers.setField(controller, "strip", strip);
        root.findViewById(R.id.preview_more).requestFocus();
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        verify(strip, never()).open();
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        verify(strip).open();
    }

    @Test
    public void insideTheStripUpAndDownAreItsOwn()
    {
        PlayerPartsStrip strip = mock(PlayerPartsStrip.class);
        when(strip.contains(any())).thenReturn(true);
        ReflectionHelpers.setField(controller, "strip", strip);
        bar.requestFocus();
        press(KeyEvent.KEYCODE_DPAD_UP);
        verify(strip).vertical(true, bar);
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        verify(strip).vertical(false, bar);
        assertTrue("the remote is where the strip left it", bar.hasFocus());
        verify(strip, never()).open();
    }

    private Bitmap seekFrame(TextView box)
    {
        return ReflectionHelpers.callInstanceMethod(controller, "seekFrame",
                                                    ClassParameter.from(TextView.class, box),
                                                    ClassParameter.from(long.class, 3600000L));
    }

    @Test
    public void aSeekPictureIsOnlyForAJumpWithItsBoxOnTheScreen()
    {
        Bitmap picture = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
        when(engine.nearest(anyLong())).thenReturn(picture);
        TextView box = new TextView(host.get());
        assertNull("nothing is being looked for", seekFrame(box));
        ReflectionHelpers.setField(controller, "mNextSeek", 3600000);
        assertSame(picture, seekFrame(box));
        ReflectionHelpers.setField(controller, "mNextSeek", -1);
        ReflectionHelpers.setField(controller, "mPreviewKeySeeking", true);
        assertSame("held down counts too", picture, seekFrame(box));
        box.setVisibility(View.INVISIBLE);
        assertNull("no box, no picture", seekFrame(box));
        box.setVisibility(View.VISIBLE);
        when(PlayerService.sPlayerService.seekThumbnails()).thenReturn(null);
        assertNull("nothing makes pictures", seekFrame(box));
        when(PlayerService.sPlayerService.seekThumbnails()).thenReturn(engine);
        PreferenceManager.getDefaultSharedPreferences(host.get()).edit()
            .putString(SeekThumbnailPreferences.MODE_KEY, SeekThumbnailPreferences.OFF).commit();
        assertNull("the owner turned them off", seekFrame(box));
    }

    @Test
    public void theTimeBoxGrowsForItsPictureAndOnlyThen()
    {
        TextView box = new TextView(host.get());
        PlayerController.shapeTimeBox(box, true, 2f);
        int wide = 2 * (PlayerController.SEEK_PICTURE_WIDTH_DP + 2 * PlayerController.SEEK_BOX_PAD_DP);
        assertEquals(wide, box.getMinWidth());
        assertEquals(wide, box.getMaxWidth());
        assertEquals("the time stands under the picture",
                     2 * (PlayerController.SEEK_PICTURE_HEIGHT_DP + 2 * PlayerController.SEEK_BOX_PAD_DP),
                     box.getPaddingTop());
        assertEquals(Gravity.BOTTOM, box.getGravity() & Gravity.VERTICAL_GRAVITY_MASK);
        PlayerController.shapeTimeBox(box, false, 2f);
        assertEquals(0, box.getMinWidth());
        assertEquals(2 * PlayerController.TIME_BOX_WIDEST_DP, box.getMaxWidth());
        assertEquals(12, box.getPaddingTop());
    }

    @Test
    public void aLockedPlayerMovesNothing()
    {
        ReflectionHelpers.setField(controller, "mIsLocked", true);
        org.mockito.Mockito.doNothing().when(controller).showUnlockInstructions(anyBoolean());
        bar.requestFocus();
        assertTrue(press(KeyEvent.KEYCODE_DPAD_UP));
        assertTrue("the remote stays", bar.hasFocus());
        assertFalse(root.findViewById(R.id.preview_more).hasFocus());
    }
}
