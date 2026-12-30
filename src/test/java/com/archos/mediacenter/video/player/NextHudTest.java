package com.archos.mediacenter.video.player;

import android.app.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.utils.VideoMetadata;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import org.junit.*;
import org.junit.rules.TestName;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/** Actual HUD layout, timing and focus contracts. No physical playback claim. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NextHudTest {
    @Test
    public void ordinaryPlaybackSwitchHasNoRedundantStateText() {
        ReflectionHelpers.setStaticField(PreviewPlaybackMenus.class, "owner", host.get());
        PreferenceManager.getDefaultSharedPreferences(host.get())
            .edit()
            .putInt("preview_accent41", Color.WHITE)
            .commit();
        try {
            for (boolean on : new boolean[] {false, true}) {
                TextView row = new TextView(host.get());
                ReflectionHelpers.callStaticMethod(PreviewPlaybackMenus.class, "switchState",
                                                   ReflectionHelpers.ClassParameter.from(TextView.class, row),
                                                   ReflectionHelpers.ClassParameter.from(String.class, "Night mode"),
                                                   ReflectionHelpers.ClassParameter.from(boolean.class, on));
                assertEquals("Night mode", row.getText().toString());
                assertEquals("Night mode, " + (on ? "On" : "Off"), row.getContentDescription().toString());
                assertNotNull(row.getCompoundDrawables()[2]);
                assertEquals(1f, row.getAlpha(), 0f);
                row.setEnabled(false);
                ReflectionHelpers.callStaticMethod(PreviewPlaybackMenus.class, "switchState",
                                                   ReflectionHelpers.ClassParameter.from(TextView.class, row),
                                                   ReflectionHelpers.ClassParameter.from(String.class, "Night mode"),
                                                   ReflectionHelpers.ClassParameter.from(boolean.class, on));
                assertEquals(.4f, row.getAlpha(), 0f);
            }
        } finally {
            ReflectionHelpers.setStaticField(PreviewPlaybackMenus.class, "owner", null);
        }
    }

    @Rule public TestName testName = new TestName();
    private Player previous, player;
    private PlayerService previousService;
    private ActivityController<Activity> host;
    private View root;
    private PlayerController controller;

    @Before
    public void setup() {
        RuntimeEnvironment.setFontScale(testName.getMethodName().contains("LargeText") ? 1.5f : 1f);
        previous = Player.sPlayer;
        previousService = PlayerService.sPlayerService;
        PlayerService.sPlayerService = null;
        player = mock(Player.class);
        Player.sPlayer = player;
        when(player.getDuration()).thenReturn(7200000);
        when(player.getCurrentPosition()).thenReturn(1800000);
        when(player.isPlaying()).thenReturn(true);
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity a = host.get();
        PreferenceManager.getDefaultSharedPreferences(a)
            .edit()
            .putString("uimode", "2")
            .commit();
        root = LayoutInflater.from(a).inflate(R.layout.player_controller_experimental, null);
        a.setContentView(root);
        root.findViewById(R.id.control_bar).setVisibility(View.VISIBLE);
        ((ProgressBar)root.findViewById(R.id.seek_progress)).setMax(1000);
        ((ProgressBar)root.findViewById(R.id.seek_progress)).setProgress(250);
        controller = mock(PlayerController.class, CALLS_REAL_METHODS);
        ReflectionHelpers.setField(controller, "mContext", a);
        ReflectionHelpers.setField(controller, "mControllerViewLeft", root);
        ReflectionHelpers.setField(controller, "mControlBar", root.findViewById(R.id.control_bar));
        ReflectionHelpers.setField(controller, "mProgress", root.findViewById(R.id.seek_progress));
        ReflectionHelpers.setField(controller, "mPauseButton", root.findViewById(R.id.pause));
        ReflectionHelpers.setField(controller, "mCurrentTime", root.findViewById(R.id.time_current));
        ReflectionHelpers.setField(controller, "mEndTime", root.findViewById(R.id.time));
        ReflectionHelpers.setField(controller, "mClock", root.findViewById(R.id.clock));
        ReflectionHelpers.setField(controller, "mNextSeek", -1);
        ReflectionHelpers.callInstanceMethod(controller, "configurePreviewTransport");
    }

    @After
    public void close() {
        Player.sPlayer = previous;
        PlayerService.sPlayerService = previousService;
        host.pause().stop().destroy();
        RuntimeEnvironment.setFontScale(1f);
    }

    private void layout() {
        var c = root.getResources().getConfiguration();
        float d = root.getResources().getDisplayMetrics().density;
        for (int i = 0; i < 3; i++) {
            int w = Math.round(c.screenWidthDp * d), h = Math.round(c.screenHeightDp * d);
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private int centre(View v) {
        int[] p = new int[2];
        v.getLocationInWindow(p);
        return p[1] + v.getHeight() / 2;
    }

    private void render() throws Exception {
        ReflectionHelpers.callInstanceMethod(controller, "updatePausePlay");
        controller.updateClock();
        ((TextView)root.findViewById(R.id.preview_playback_title)).setText("Source title fallback");
        root.findViewById(R.id.preview_playback_title).setVisibility(View.VISIBLE);
        layout();
        View seek = root.findViewById(R.id.seek_progress);
        assertTrue("Flexible seek retains usable width",
                   seek.getWidth() > 40 * root.getResources().getDisplayMetrics().density);
        for (int id : new int[] {R.id.preview_pause_group, R.id.time, R.id.preview_end_time, R.id.preview_more_group})
            assertEquals("Shared transport centre " + id, centre(seek), centre(root.findViewById(id)), 2);
        TextView total = root.findViewById(R.id.time), finish = root.findViewById(R.id.preview_end_time);
        assertEquals("30:00 / 2:00:00", total.getText().toString());
        assertTrue("Finishing time has distinct separation",
                   finish.getLeft() - total.getRight() >= 24 * root.getResources().getDisplayMetrics().density);
        assertTrue(finish.getText().toString().startsWith("Ends "));
        for (TextView label : new TextView[] {total, finish})
            assertTrue(label.getLayout().getLineWidth(0) <= label.getWidth() + 1);
        root.findViewById(R.id.preview_more).requestFocus();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        assertEquals(View.VISIBLE, root.findViewById(R.id.preview_scrub_time).getVisibility());
        TextView bubble = root.findViewById(R.id.preview_scrub_time);
        assertEquals("30:00", bubble.getText().toString());
        assertNotNull(bubble.getLayout());
        assertEquals("Timestamp must actually fit its painted text layout", 0, bubble.getLayout().getEllipsisCount(0));
        assertTrue(bubble.getWidth() > bubble.getCompoundPaddingLeft() + bubble.getCompoundPaddingRight());
        // Lay out the time card added by the first pass, then draw over a dark scene so white text shows.
        layout();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        layout();
        root.setBackgroundColor(0xFF202428);
        Bitmap image = Bitmap.createBitmap(root.getWidth(), root.getHeight(),
                                                                             Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(image));
        File out = new File("build/reports/preview-ui/next-hud-" + root.getWidth() + "-" +
                                            root.getResources().getConfiguration().fontScale + ".png");
        out.getParentFile().mkdirs();
        try (FileOutputStream f = new FileOutputStream(out)) {
            image.compress(Bitmap.CompressFormat.PNG, 100, f);
        }
        image.recycle();
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    public void rowAt720p() throws Exception {
        render();
    }

    @Test
    public void rowAt1080p() throws Exception {
        render();
    }

    @Test
    @Config(qualifiers = "w960dp-h540dp-land-xxxhdpi")
    public void rowAt4k() throws Exception {
        render();
    }

    @Test
    public void rowAtLargeText() throws Exception {
        render();
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land-xhdpi")
    public void rowAt720pLargeTextWithChapters() throws Exception {
        TextView title = root.findViewById(R.id.preview_playback_title);
        title.setText("A long actual-title fallback for the constrained viewport");
        title.setVisibility(View.VISIBLE);
        TextView episode = root.findViewById(R.id.preview_playback_episode);
        episode.setText("S01 E01 · Indexed episode metadata");
        episode.setVisibility(View.VISIBLE);
        VideoMetadata metadata =
            mock(VideoMetadata.class);
        when(metadata.getChapters())
            .thenReturn(List.of(new PlaybackChapters.Chapter(0, "A long embedded opening chapter name")));
        when(player.getVideoMetadata()).thenReturn(metadata);
        when(player.getCurrentPosition()).thenReturn(0);
        ((ProgressBar)root.findViewById(R.id.seek_progress)).setProgress(0);
        controller.updateClock();
        layout();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        layout();
        View bubble = root.findViewById(R.id.preview_scrub_time);
        int[] ep = new int[2], tip = new int[2];
        episode.getLocationInWindow(ep);
        bubble.getLocationInWindow(tip);
        assertTrue("Title metadata stays above the chapter bubble", ep[1] + episode.getHeight() <= tip[1]);
        assertEquals(0, ((TextView)bubble).getLayout().getEllipsisCount(0));
        assertTrue("Fallback title fits its measured box",
                   title.getLayout().getLineBottom(title.getLineCount() - 1) <= title.getHeight());
    }

    private android.os.Handler controllersOwn() throws Exception {
        for (int i = 1; i < 60; i++) {
            Class<?> inner = Class.forName(PlayerController.class.getName() + "$" + i);
            if (android.os.Handler.class.isAssignableFrom(inner)) {
                var make = inner.getDeclaredConstructor(PlayerController.class, android.os.Looper.class);
                make.setAccessible(true);
                return (android.os.Handler)make.newInstance(controller, android.os.Looper.getMainLooper());
            }
        }
        throw new AssertionError("the controls have no handler");
    }

    /** #292: paused, the controls never looked again, so tabs and ticks read in the background never came. */
    @Test
    public void theControlsGoOnLookingWhilePaused() throws Exception {
        android.os.Handler own = controllersOwn();
        ReflectionHelpers.setField(controller, "mHandler", own);
        StringBuilder time = new StringBuilder();
        ReflectionHelpers.setField(controller, "mFormatBuilder", time);
        ReflectionHelpers.setField(controller, "mFormatter", new java.util.Formatter(time));
        ReflectionHelpers.setStaticField(PlayerController.class, "mControlBarShowing", true);
        when(player.isPlaying()).thenReturn(false);
        try {
            own.sendEmptyMessage(ReflectionHelpers.<Integer>getStaticField(PlayerController.class,
                                                                          "MSG_SHOW_PROGRESS"));
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100));
            org.mockito.Mockito.clearInvocations(player);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(4));
            org.mockito.Mockito.verify(player, org.mockito.Mockito.atLeast(3)).getCurrentPosition();
        } finally {
            ReflectionHelpers.setStaticField(PlayerController.class, "mControlBarShowing", false);
            own.removeCallbacksAndMessages(null);
        }
    }

    private View skipButton(PreviewUpNext prompt) {
        PlayerService service = mock(PlayerService.class);
        when(service.segmentSkippingEnabled()).thenReturn(true);
        when(service.segmentPrompt()).thenReturn(new PlayerService.SegmentPrompt(
            com.archos.mediacenter.utils.introdb.IntroSegments.Type.INTRO, 1700000, 1900000));
        ReflectionHelpers.callInstanceMethod(prompt, "segmentPill",
                                             ReflectionHelpers.ClassParameter.from(PlayerService.class, service));
        return host.get().findViewById(android.R.id.content).findViewWithTag("playback.segment.skip");
    }

    private void arrange() {
        View content = host.get().findViewById(android.R.id.content);
        var metrics = root.getResources().getDisplayMetrics();
        for (int i = 0; i < 3; i++) {
            content.measure(View.MeasureSpec.makeMeasureSpec(metrics.widthPixels, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(metrics.heightPixels, View.MeasureSpec.EXACTLY));
            content.layout(0, 0, metrics.widthPixels, metrics.heightPixels);
            content.getViewTreeObserver().dispatchOnPreDraw();
        }
    }

    private static int[] box(View v) {
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        return new int[] {at[0], at[1], at[0] + v.getWidth(), at[1] + v.getHeight()};
    }

    /** #303 (owner, 25 Dec): the Skip button jumped 240 px when the controls came up, and was twice their size. */
    @Test
    public void theSkipButtonStandsOnTheControlsLineWhetherTheyShowOrNot() throws Exception {
        ReflectionHelpers.setField(controller, "mHandler", new android.os.Handler(android.os.Looper.getMainLooper()));
        PreviewUpNext prompt = new PreviewUpNext(host.get(), controller::controlsLine);
        try {
            arrange();
            int[] cogAlone = box(root.findViewById(R.id.preview_more_group));
            root.findViewById(R.id.control_bar).setVisibility(View.GONE);
            ReflectionHelpers.setStaticField(PlayerController.class, "mControlBarShowing", false);
            arrange();
            View skip = skipButton(prompt);
            arrange();
            int[] resting = box(skip);
            assertTrue("selected, so OK skips", skip.hasFocus());
            assertEquals("as tall as the cog", cogAlone[3] - cogAlone[1], resting[3] - resting[1]);
            root.findViewById(R.id.control_bar).setVisibility(View.VISIBLE);
            ReflectionHelpers.setStaticField(PlayerController.class, "mControlBarShowing", true);
            arrange();
            skipButton(prompt);
            arrange();
            int[] shown = box(skip);
            assertEquals("no jump", resting[1], shown[1], 1);
            assertEquals("the same right edge", resting[2], shown[2]);
            assertEquals("where the cog's right edge was", cogAlone[2], shown[2]);
            int[] cog = box(root.findViewById(R.id.preview_more_group));
            assertEquals("on the cog's line", cog[1], shown[1], 1);
            float density = root.getResources().getDisplayMetrics().density;
            assertEquals("Settings moves in beside it", shown[0] - 12 * density, cog[2], 1);
            assertTrue("still selected", skip.hasFocus());
            assertTrue(prompt.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT), () -> {}));
            assertTrue("Left goes to Settings", root.findViewById(R.id.preview_more).hasFocus());
            assertTrue(prompt.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT), () -> {}));
            assertTrue("Right comes back: the last stop", skip.hasFocus());
            assertFalse("Back is the controls' own",
                        prompt.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK), () -> {}));
            root.setBackgroundColor(0xFF202428);
            com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(
                host.get().findViewById(android.R.id.content), "player-skip-with-controls");
        } finally {
            prompt.stop();
            ReflectionHelpers.setStaticField(PlayerController.class, "mControlBarShowing", false);
        }
        arrange();
        assertEquals("the line has its room back", 0, root.findViewById(R.id.preview_transport).getPaddingRight());
    }

    /** Owner report 2 Nov 2026: the controls appeared low on the first press and jumped up on the next. */
    @Test
    public void controlsStartAtTheirFinalBottomInset() {
        View bar = root.findViewById(R.id.control_bar);
        int initial = ((ViewGroup.MarginLayoutParams)bar.getLayoutParams()).bottomMargin;
        assertTrue("inset present before the first show", initial > 0);
        layout();
        ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
        controller.updateClock();
        layout();
        assertEquals("no jump after the first update", initial,
                     ((ViewGroup.MarginLayoutParams)bar.getLayoutParams()).bottomMargin);
    }

    /**
     * P117 (owner, 11 Dec; RULES §19; player-buttons/tv/01 option 3): pause / play and Settings are round glass
     * buttons, 60 px at 1080p: white 16% with a 25% edge at rest, solid white with a black icon on focus. Settings
     * is the cog alone. Before P117 they were the 52 px small box with "Settings" in words.
     */
    @Test
    public void p117PauseAndSettingsAreRoundGlassButtons() throws Exception {
        layout();
        float density = root.getResources().getDisplayMetrics().density;
        int size = Math.round(GlassCircle.SIZE_DP * density);
        for (int id : new int[] {R.id.preview_pause_group, R.id.preview_more_group}) {
            View group = root.findViewById(id);
            assertTrue("glass circle behind " + group, group.getBackground() instanceof GlassCircle);
            assertEquals("60 px wide", size, group.getWidth());
            assertEquals("60 px tall", size, group.getHeight());
            GlassCircle glass = (GlassCircle)group.getBackground();
            assertFalse(glass.focused());
            assertEquals(GlassCircle.REST_FILL, glass.fillColour());
        }
        assertEquals(41, Color.alpha(GlassCircle.REST_FILL));
        assertEquals(64, Color.alpha(GlassCircle.REST_EDGE));
        assertEquals("Settings is the cog alone", View.GONE, root.findViewById(R.id.preview_more_label).getVisibility());
        PreviewPagesTest.capture(root, "p117-player-buttons-rest");
        assertTrue(root.findViewById(R.id.pause).requestFocus());
        layout();
        GlassCircle pause = (GlassCircle)root.findViewById(R.id.preview_pause_group).getBackground();
        assertTrue("the focused pause turns solid white", pause.focused());
        assertEquals(Color.WHITE, pause.fillColour());
        assertTrue("lifted for the soft shadow", root.findViewById(R.id.preview_pause_group).getTranslationZ() > 0f);
        ImageButton icon = root.findViewById(R.id.pause);
        int ink = icon.getImageTintList().getColorForState(icon.getDrawableState(), Color.WHITE);
        assertEquals("the shared focus ink (near-black) on white", SupernovaStyle.FOCUS_TEXT, ink | 0xFF000000);
        PreviewPagesTest.capture(root, "p117-player-buttons-pause-focused");
        assertTrue(root.findViewById(R.id.preview_more).requestFocus());
        layout();
        assertTrue(((GlassCircle)root.findViewById(R.id.preview_more_group).getBackground()).focused());
        assertFalse(pause.focused());
        assertEquals(0f, root.findViewById(R.id.preview_pause_group).getTranslationZ(), 0.01f);
        PreviewPagesTest.capture(root, "p117-player-buttons-settings-focused");
    }

    /** Approved 0.156 HUD: the time large above a grey chapter name in the bubble. */
    @Test
    public void theBubbleShowsALargeTimeOverTheChapter() {
        CharSequence label = PlayerController.scrubLabel("00:17:16", "Chapter 2");
        assertEquals("00:17:16\nChapter 2", label.toString());
        android.text.Spanned spanned = (android.text.Spanned)label;
        android.text.style.RelativeSizeSpan[] sizes =
            spanned.getSpans(0, 8, android.text.style.RelativeSizeSpan.class);
        assertEquals(1, sizes.length);
        assertTrue(sizes[0].getSizeChange() > 1.5f);
        android.text.style.ForegroundColorSpan[] grey =
            spanned.getSpans(9, label.length(), android.text.style.ForegroundColorSpan.class);
        assertEquals(1, grey.length);
        assertEquals(SupernovaStyle.TEXT_SECONDARY, grey[0].getForegroundColor());
        assertEquals("00:17:16", PlayerController.scrubLabel("00:17:16", "").toString());
    }

    /** "12:06 / 46:12 · Ends 22:14" (PLAYER.md; first decided 2 Nov 2026) with a middle dot that follows Ends. */
    @Test
    public void middleDotSeparatesTotalRuntimeFromEndsAt() {
        controller.updateClock();
        layout();
        TextView total = root.findViewById(R.id.time);
        TextView dot = root.findViewById(R.id.preview_end_separator);
        TextView finish = root.findViewById(R.id.preview_end_time);
        assertEquals("·", dot.getText().toString());
        assertEquals(View.VISIBLE, dot.getVisibility());
        assertTrue("dot sits after total runtime", dot.getLeft() >= total.getRight());
        assertTrue("dot sits before Ends at", dot.getRight() <= finish.getLeft());
        assertEquals("dot shares the transport centre line", centre(finish), centre(dot), 2);
        when(player.getDuration()).thenReturn(0);
        controller.updateClock();
        assertEquals(View.GONE, finish.getVisibility());
        assertEquals("no orphan dot without Ends at", View.GONE, dot.getVisibility());
    }

    @Test
    public void pausedKnownDurationKeepsFinishAndUnknownDurationHidesIt() {
        controller.updateClock();
        when(player.isPlaying()).thenReturn(false);
        ReflectionHelpers.callInstanceMethod(controller, "updatePausePlay");
        assertEquals(View.VISIBLE, root.findViewById(R.id.preview_end_time).getVisibility());
        assertTrue(((TextView)root.findViewById(R.id.preview_end_time)).getText().toString().startsWith("Ends "));
        assertEquals("30:00 / 2:00:00", ((TextView)root.findViewById(R.id.time)).getText());
        when(player.isPlaying()).thenReturn(true);
        when(player.getDuration()).thenReturn(0);
        controller.updateClock();
        assertEquals("—", ((TextView)root.findViewById(R.id.time)).getText());
        assertEquals(View.GONE, root.findViewById(R.id.preview_end_time).getVisibility());
    }

    @Test
    public void actualControllerFollowsTheApprovedRemoteScheme() {
        layout();
        ReflectionHelpers.setField(controller, "mControlBarShowing", true);
        ReflectionHelpers.setField(controller, "mLastTouchEventTime", -1L);
        ReflectionHelpers.setField(controller, "mHandler", mock(Handler.class));
        View seek = root.findViewById(R.id.seek_progress);
        View settings = root.findViewById(R.id.preview_more);
        View pause = root.findViewById(R.id.pause);
        int[] stripOpened = {
            0
        };
        controller.setStrip(new PlayerController.Strip() {
            @Override
            public boolean open() {
                stripOpened[0]++;
                return true;
            }

            @Override
            public boolean contains(View focused) {
                return false;
            }

            @Override
            public void vertical(boolean up, View focused) {
            }

            @Override
            public boolean back() {
                return false;
            }

            @Override
            public void collapse() {
            }
        });
        seek.requestFocus();
        controller.onKey(KeyEvent.KEYCODE_DPAD_UP,
                         new KeyEvent(100, 100, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP, 0));
        assertTrue("Up from the bar lands on Settings", settings.hasFocus());
        controller.onKey(KeyEvent.KEYCODE_DPAD_UP,
                         new KeyEvent(101, 101, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP, 0));
        assertTrue("Up from the buttons goes nowhere", settings.hasFocus());
        controller.onKey(KeyEvent.KEYCODE_DPAD_DOWN,
                         new KeyEvent(102, 102, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, 0));
        assertTrue("Down from Settings returns to the bar", seek.hasFocus());
        controller.onKey(KeyEvent.KEYCODE_DPAD_DOWN,
                         new KeyEvent(103, 103, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, 0));
        assertTrue("Down from the bar keeps the bar focused", seek.hasFocus());
        assertEquals("Down from the bar opens Chapters and Episodes", 1, stripOpened[0]);
        pause.requestFocus();
        controller.onKey(KeyEvent.KEYCODE_DPAD_DOWN,
                         new KeyEvent(104, 104, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, 0));
        assertTrue("Down from Play/Pause returns to the bar", seek.hasFocus());
    }

    @Test
    public void chapterBubbleTracksCandidateAndStaysInsideSeekAtBothEnds() {
        VideoMetadata metadata =
            mock(VideoMetadata.class);
        when(metadata.getChapters())
            .thenReturn(List.of(
                new PlaybackChapters.Chapter(0, "Opening"),
                new PlaybackChapters.Chapter(6000000, "Final sequence with a long real chapter label")));
        when(player.getVideoMetadata()).thenReturn(metadata);
        controller.updateClock();
        layout();
        for (int at : new int[] {0, 7199999}) {
            ReflectionHelpers.setField(controller, "mNextSeek", at);
            ((ProgressBar)root.findViewById(R.id.seek_progress)).setProgress((int)(at * 1000L / 7200000));
            ReflectionHelpers.callInstanceMethod(controller, "updatePreviewScrubber");
            layout();
            TextView bubble = root.findViewById(R.id.preview_scrub_time);
            View seek = root.findViewById(R.id.seek_progress);
            assertTrue(bubble.getX() >= 0);
            assertTrue(bubble.getX() + bubble.getMeasuredWidth() <= seek.getWidth() + 1);
            assertTrue(bubble.getText().toString().startsWith(PreviewHudTiming.clock(at)));
        }
        assertTrue(
            ((TextView)root.findViewById(R.id.preview_scrub_time)).getText().toString().contains("Final sequence"));
    }

    @Test
    public void graphKeepsSeekingSeparateFromButtonReachability() {
        assertEquals(R.id.preview_more, root.findViewById(R.id.seek_progress).getNextFocusUpId());
        assertEquals(R.id.seek_progress, root.findViewById(R.id.seek_progress).getNextFocusDownId());
        assertEquals(R.id.pause, root.findViewById(R.id.pause).getNextFocusUpId());
        assertEquals(R.id.seek_progress, root.findViewById(R.id.preview_more).getNextFocusDownId());
        assertEquals(R.id.preview_more, root.findViewById(R.id.pause).getNextFocusRightId());
        assertEquals(R.id.pause, root.findViewById(R.id.preview_more).getNextFocusLeftId());
        assertEquals(R.id.preview_more, root.findViewById(R.id.preview_more).getNextFocusRightId());
    }
}
