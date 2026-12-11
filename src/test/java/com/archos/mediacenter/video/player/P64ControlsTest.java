package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.ArrayList;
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

/**
 * P64 (REVIEW_0158_18; BRIEF_0158_E §3; mock-ups `refine-0158-19/tv/01`, `02`). The control row sat well up the
 * picture and its buttons were too big. At rest the control line sits near the foot (about 900 px at 1080p) with the
 * Chapters · Episodes tabs waiting under it; Pause and Settings are 52 px small boxes; Down opens the strip and the
 * controls ride up with it. Fails before (88 dp row, 44 dp buttons, the strip's line and gap at rest); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P64ControlsTest
{
    private ActivityController<Activity> host;
    private View root;
    private PlayerPartsStrip strip;

    private static PlaybackEpisodes.Item episode(long id, int number)
    {
        Episode episode = mock(Episode.class);
        when(episode.getId()).thenReturn(id);
        when(episode.getEpisodeNumber()).thenReturn(number);
        when(episode.getEpisodeName()).thenReturn("Episode " + number);
        when(episode.getFileUri()).thenReturn(Uri.parse("file:///made-up/e" + number + ".mkv"));
        when(episode.getDurationMs()).thenReturn(50 * 60000);
        return new PlaybackEpisodes.Item(episode);
    }

    @Before
    public void setUp()
    {
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity activity = host.get();
        root = LayoutInflater.from(activity).inflate(R.layout.player_controller_experimental, null);
        activity.setContentView(root);
        LinearLayout bar = root.findViewById(R.id.control_bar);
        bar.setVisibility(View.VISIBLE);
        ((ViewGroup.MarginLayoutParams)bar.getLayoutParams()).bottomMargin = Math.round(24 * density());
        ProgressBar seek = root.findViewById(R.id.seek_progress);
        seek.setMax(1000);
        seek.setProgress(280);
        List<PlaybackEpisodes.Item> episodes = new ArrayList<>();
        for (int n = 25; n <= 29; n++)
            episodes.add(episode(n, n));
        PlayerPartsStrip.Source source = new PlayerPartsStrip.Source() {
            public PlaybackParts parts()
            {
                return null;
            }

            public List<PlaybackEpisodes.Item> episodes()
            {
                return episodes;
            }

            public long positionMs()
            {
                return 887000;
            }

            public long currentEpisodeId()
            {
                return 27;
            }

            public PartPictures.FrameSource frames()
            {
                return null;
            }

            public void seekTo(long positionMs)
            {
            }

            public void playEpisode(PlaybackEpisodes.Item item)
            {
            }
        };
        strip = new PlayerPartsStrip(activity, source, seek, (start, end) -> {
        }, () -> {
        }, null);
        LinearLayout.LayoutParams stripSize = new LinearLayout.LayoutParams(-1, -2);
        stripSize.bottomMargin = -Math.round(8 * density());
        bar.addView(strip.view(), stripSize);
        root.setBackgroundColor(0xFF2A2622);
    }

    @After
    public void tearDown()
    {
        host.pause().stop().destroy();
    }

    private float density()
    {
        return host.get().getResources().getDisplayMetrics().density;
    }

    private void layout()
    {
        int w = Math.round(960 * density());
        int h = Math.round(540 * density());
        for (int i = 0; i < 3; i++)
        {
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private static int centre(View view)
    {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return at[1] + view.getHeight() / 2;
    }

    @Test
    public void controlsSitNearTheFootWithSmallBoxes() throws Exception
    {
        layout();
        int height = root.getHeight();
        View seek = root.findViewById(R.id.seek_progress);
        float at = centre(seek) / (float)height;
        assertTrue("the control line near the foot (mock-up 928 of 1080 = 0.86): " + at, at >= 0.83f);
        int small = Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP * density());
        int glass = Math.round(GlassCircle.SIZE_DP * density());
        // P117 (11 Dec): pause and Settings are the 60 px round glass buttons; the tabs keep the small box.
        assertEquals("Pause is the 60 px glass circle", glass, root.findViewById(R.id.preview_pause_group).getHeight());
        assertEquals("Settings is the 60 px glass circle", glass, root.findViewById(R.id.preview_more_group).getHeight());
        View tab = strip.tabView(PlayerPartsStrip.EPISODES);
        assertEquals("the Episodes tab is the small box", small, tab.getHeight());
        assertTrue("the tabs wait under the controls", centre(tab) > centre(seek));
        PreviewPagesTest.capture(root, "p64-controls-rest");
        // Down opens the strip; the controls ride up with it.
        assertTrue(strip.open());
        layout();
        assertTrue("the controls rode up", centre(seek) / (float)height < at - 0.1f);
        PreviewPagesTest.capture(root, "p64-controls-episodes-open");
    }
}
