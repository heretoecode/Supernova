package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.utils.VideoMetadata;
import java.util.List;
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
import org.robolectric.util.ReflectionHelpers;

/**
 * P105 (owner, 5–6 Dec, photos 22:42 and screenshots 02:44): with Seek preview on Video frames the box kept its
 * one-line height while the frame was pushed in below the time and cut off. Now one box: the picture at the top
 * inside it, only when ready, the time (over the chapter name) under it, the box whole both times. Also the small
 * items under "Screenshots 21:11": "7:41 / 46:30 · Ends 21:50", and no leading hour under an hour.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P105SeekBoxTest
{
    private Player previous;
    private PlayerService previousService;
    private ActivityController<Activity> host;
    private View root;
    private PlayerController controller;
    private SeekThumbnails engine;

    @Before
    public void setup()
    {
        previous = Player.sPlayer;
        previousService = PlayerService.sPlayerService;
        Player player = mock(Player.class);
        Player.sPlayer = player;
        when(player.getDuration()).thenReturn(7200000);
        when(player.getCurrentPosition()).thenReturn(772000);
        when(player.isPlaying()).thenReturn(true);
        VideoMetadata metadata = mock(VideoMetadata.class);
        when(metadata.getChapters()).thenReturn(List.of(
            new PlaybackChapters.Chapter(0, "Opening"),
            new PlaybackChapters.Chapter(600000, "The long road home through the hills")));
        when(player.getVideoMetadata()).thenReturn(metadata);
        engine = mock(SeekThumbnails.class);
        PlayerService service = mock(PlayerService.class);
        when(service.seekThumbnails()).thenReturn(engine);
        PlayerService.sPlayerService = service;
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity a = host.get();
        PreferenceManager.getDefaultSharedPreferences(a).edit()
            .putBoolean("try_new_ui", true)
            .putString("uimode", "2")
            .putString(SeekThumbnailPreferences.MODE_KEY, SeekThumbnailPreferences.FRAMES)
            .commit();
        root = LayoutInflater.from(a).inflate(R.layout.player_controller_experimental, null);
        a.setContentView(root);
        root.findViewById(R.id.control_bar).setVisibility(View.VISIBLE);
        ((ProgressBar) root.findViewById(R.id.seek_progress)).setMax(1000);
        ((ProgressBar) root.findViewById(R.id.seek_progress)).setProgress(107);
        controller = mock(PlayerController.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(controller, "mContext", a);
        ReflectionHelpers.setField(controller, "mControllerViewLeft", root);
        ReflectionHelpers.setField(controller, "mControlBar", root.findViewById(R.id.control_bar));
        ReflectionHelpers.setField(controller, "mProgress", root.findViewById(R.id.seek_progress));
        ReflectionHelpers.setField(controller, "mPauseButton", root.findViewById(R.id.pause));
        ReflectionHelpers.setField(controller, "mCurrentTime", root.findViewById(R.id.time_current));
        ReflectionHelpers.setField(controller, "mEndTime", root.findViewById(R.id.time));
        ReflectionHelpers.setField(controller, "mClock", root.findViewById(R.id.clock));
        ReflectionHelpers.setField(controller, "mNextSeek", 772000);
        ReflectionHelpers.callInstanceMethod(controller, "configurePreviewTransport");
    }

    @After
    public void close()
    {
        Player.sPlayer = previous;
        PlayerService.sPlayerService = previousService;
        host.pause().stop().destroy();
    }

    @Test
    public void aReadyFrameSitsAboveTheTimeInsideTheBoxWhole() throws Exception
    {
        Bitmap frame = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888);
        frame.eraseColor(Color.rgb(70, 110, 150));
        when(engine.nearest(anyLong())).thenReturn(frame);
        TextView box = seek();
        View picture = root.findViewWithTag(PlayerController.SEEK_PICTURE_TAG);
        assertEquals(View.VISIBLE, picture.getVisibility());
        float boxTop = box.getY();
        float boxBottom = boxTop + box.getMeasuredHeight();
        assertTrue("the picture starts inside the box", picture.getY() >= boxTop);
        float pictureBottom = picture.getY() + picture.getHeight();
        assertTrue("the picture sits above the time", pictureBottom <= boxTop + box.getPaddingTop());
        assertTrue("the picture inside the box's sides", picture.getX() >= box.getX()
                   && picture.getX() + picture.getWidth() <= box.getX() + box.getMeasuredWidth());
        assertTextWhole(box, boxBottom);
        assertEquals("time over the chapter name", 2, box.getLayout().getLineCount());
        PreviewPagesTest.capture(root, "p105-seek-box-frame-ready");
    }

    @Test
    public void beforeTheFrameIsReadyTheTimeShowsAloneInItsSmallBox() throws Exception
    {
        when(engine.nearest(anyLong())).thenReturn(null);
        TextView box = seek();
        View picture = root.findViewWithTag(PlayerController.SEEK_PICTURE_TAG);
        assertTrue("no picture, no grey box", picture == null || picture.getVisibility() == View.GONE);
        float density = root.getResources().getDisplayMetrics().density;
        float pictureHeight = PlayerController.SEEK_PICTURE_HEIGHT_DP * density;
        assertTrue("no room kept for a picture", box.getPaddingTop() < pictureHeight);
        assertTextWhole(box, box.getY() + box.getMeasuredHeight());
        PreviewPagesTest.capture(root, "p105-seek-box-frame-not-ready");
    }

    @Test
    public void timesHaveNoLeadingZerosAndTheLineReadsPositionLengthEnds()
    {
        assertEquals("7:41", PreviewHudTiming.clock(461000));
        assertEquals("46:30", PreviewHudTiming.clock(2790000));
        assertEquals("1:02:26", PreviewHudTiming.clock(3746000));
        assertEquals("7:41 / 46:30", PreviewHudTiming.positionAndLength(461000, 2790000));
        TextView box = seek();
        assertTrue(box.getText().toString().startsWith("12:52\n"));
        controller.updateClock();
        assertEquals("12:52 / 2:00:00", ((TextView) root.findViewById(R.id.time)).getText().toString());
        assertTrue(((TextView) root.findViewById(R.id.preview_end_time)).getText().toString().startsWith("Ends "));
    }

    private TextView seek()
    {
        layout();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        layout();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        return root.findViewById(R.id.preview_scrub_time);
    }

    private static void assertTextWhole(TextView box, float boxBottom)
    {
        int inner = box.getMeasuredHeight() - box.getPaddingTop() - box.getPaddingBottom();
        assertTrue("every line of the time box fits (" + box.getLayout().getHeight() + " in " + inner + ")",
                   box.getLayout().getHeight() <= inner + 1);
        // On the screen, in the player's own coordinates (the box sits in the control bar, raised above the bar).
        int[] at = new int[2];
        int[] screen = new int[2];
        box.getLocationInWindow(at);
        View player = box.getRootView();
        player.getLocationInWindow(screen);
        int top = at[1] - screen[1];
        int bottom = top + box.getMeasuredHeight();
        assertTrue("the box is on the screen (" + top + " to " + bottom + " in " + player.getHeight() + ")",
                   top >= 0 && bottom <= player.getHeight());
    }

    private void layout()
    {
        var c = root.getResources().getConfiguration();
        float d = root.getResources().getDisplayMetrics().density;
        for (int i = 0; i < 3; i++) {
            int w = Math.round(c.screenWidthDp * d);
            int h = Math.round(c.screenHeightDp * d);
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }
}
