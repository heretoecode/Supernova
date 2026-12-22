package com.archos.mediacenter.video.player;

import android.app.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;
import java.io.File;
import java.io.FileOutputStream;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.robolectric.shadows.ShadowDialog;

/**
 * The approved Playback Settings side panel (docs/design/PLAYBACK_SETTINGS_SIDE_PANEL_APPROVED_2026-11-02.md).
 * 1920×1080 screen; captures are compared by eye with docs/design/approved-mockups/playback-settings/.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlaybackSubtitlePanelTest {
    private ActivityController<PreviewPlaybackMenusTest.TopNavigationTestHost> host;
    private Dialog main;
    private PlaybackSubtitlePanel panel;
    private Model model;

    static final class Model implements PlaybackSubtitlePanel.Backend {
        final Map<String, Integer> values =
            new HashMap<>(Map.of("enabled", 1, "size", 50, "colour", 0xffffc93c, "position", 0, "outline", 1,
                                 "background", 0, "opacity", 255, "delay", 0));
        final Map<String, Boolean> options =
            new HashMap<>(Map.of("boost", false, "night", false, "spatial", true, "skip", true));
        final Map<String, List<String>> modes =
            new HashMap<>(Map.of("format", List.of("Original", "Fullscreen", "Stretched"), "s3d",
                                 List.of("Off", "Side by side", "Top and bottom"), "playmode",
                                 List.of("Single", "Folder", "Repeat single", "Repeat folder", "Binge watching")));
        final Map<String, Integer> modeSelected = new HashMap<>(Map.of("format", 0, "s3d", 0, "playmode", 4));
        int selected = 1, audio = 0, downloads, trackCount = 15, disabledTrack = -1, audioDelay = 0, pip;
        int subtitleWrites, optionWrites;
        float speed = 1f;

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public int get(String key) {
            return values.get(key);
        }

        @Override
        public void set(String key, int value) {
            subtitleWrites++;
            values.put(key, value);
        }

        @Override
        public void download() {
            downloads++;
        }

        /** R216: null = a source that holds no files; false = none beside the video. */
        Boolean filesBeside;

        @Override
        public Boolean subtitleFilesBeside() {
            return filesBeside;
        }

        boolean appearance;
        int samples;
        boolean pictures;

        @Override
        public boolean pictureSubtitles() {
            return pictures;
        }

        @Override
        public void appearancePreview(boolean shown) {
            appearance = shown;
        }

        @Override
        public android.graphics.Bitmap appearanceSample(String text, int width, int height) {
            samples++;
            return appearance ? android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
                              : null;
        }

        @Override
        public List<PlaybackSubtitlePanel.Track> tracks() {
            List<PlaybackSubtitlePanel.Track> out = new ArrayList<>();
            for (int i = 0; i < trackCount; i++) {
                final int n = i;
                out.add(new PlaybackSubtitlePanel.Track(i == 0   ? "English (SDH)"
                                                        : i == 1 ? "English"
                                                                 : "Track " + i,
                                                        i == 0   ? "en-GB"
                                                        : i == 1 ? "en"
                                                                 : "fr",
                                                        selected == i, i != disabledTrack, () -> selected = n));
            }
            return out;
        }

        @Override
        public List<PlaybackSubtitlePanel.Track> audioTracks() {
            List<PlaybackSubtitlePanel.Track> out = new ArrayList<>();
            String[] names = {"English · 5.1", "French · Stereo", "German · Stereo"};
            String[] codes = {"eng", "fre", "ger"};
            for (int i = 0; i < 3; i++) {
                final int n = i;
                out.add(new PlaybackSubtitlePanel.Track(names[i], codes[i], audio == i, true, () -> audio = n));
            }
            return out;
        }

        @Override
        public Integer audioDelay() {
            return audioDelay;
        }

        @Override
        public void stepAudioDelay(int direction) {
            audioDelay += direction * 50;
        }

        @Override
        public Boolean option(String key) {
            return options.get(key);
        }

        @Override
        public void toggleOption(String key) {
            optionWrites++;
            options.put(key, !options.get(key));
        }

        @Override
        public List<PlaybackSubtitlePanel.Choice> choices(String key) {
            List<PlaybackSubtitlePanel.Choice> out = new ArrayList<>();
            List<String> labels = modes.get(key);
            if (labels == null)
                return out;
            for (int i = 0; i < labels.size(); i++) {
                final int n = i;
                out.add(new PlaybackSubtitlePanel.Choice(labels.get(i), modeSelected.get(key) == i, true,
                                                         () -> modeSelected.put(key, n)));
            }
            return out;
        }

        @Override
        public Float speed() {
            return speed;
        }

        @Override
        public void setSpeed(float value) {
            speed = Math.round(value * 100f) / 100f;
        }

        @Override
        public Runnable pictureInPicture() {
            return () -> pip++;
        }
    }

    @Before
    public void setup() {
        host = Robolectric.buildActivity(PreviewPlaybackMenusTest.TopNavigationTestHost.class).setup().visible();
        model = new Model();
        open(PlaybackSubtitlePanel.TAB_SUBTITLES);
    }

    private void open(int tab) {
        if (panel != null) {
            panel.close();
            main.dismiss();
        }
        panel = new PlaybackSubtitlePanel(host.get(), model, tab);
        main = new Dialog(host.get());
        main.requestWindowFeature(Window.FEATURE_NO_TITLE);
        main.setContentView(panel);
        main.show();
        main.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        panel.place(main.getWindow());
        layout(main);
        panel.focusTab();
        layout(main);
    }

    /** P44 (owner, 30 Nov): the player's Playback Settings never lose focus, on any tab, in any direction. */
    @Test
    public void playbackSettingsNeverLoseFocus() throws Exception {
        for (int tab : new int[] {PlaybackSubtitlePanel.TAB_SUBTITLES, PlaybackSubtitlePanel.TAB_AUDIO,
                                  PlaybackSubtitlePanel.TAB_PLAYBACK}) {
            open(tab);
            com.archos.mediacenter.video.leanback.P44FocusWalkerTest.walk(main.getWindow().getDecorView(),
                                                                          "Playback Settings tab " + tab);
        }
    }

    @After
    public void close() {
        panel.close();
        main.dismiss();
        host.pause().stop().destroy();
    }

    static void layout(Dialog dialog) {
        View decor = dialog.getWindow().getDecorView();
        WindowManager.LayoutParams a = dialog.getWindow().getAttributes();
        int screen = dialog.getContext().getResources().getDisplayMetrics().heightPixels;
        for (int n = 0; n < 3; n++) {
            int h = a.height > 0 ? View.MeasureSpec.makeMeasureSpec(a.height, View.MeasureSpec.EXACTLY)
                                 : View.MeasureSpec.makeMeasureSpec(screen, View.MeasureSpec.AT_MOST);
            decor.measure(View.MeasureSpec.makeMeasureSpec(a.width, View.MeasureSpec.EXACTLY), h);
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private View row(String key) {
        return panel.findViewWithTag("subtitles.row." + key);
    }

    private View tagged(String tag) {
        return panel.findViewWithTag(tag);
    }

    private void key(View row, int code) {
        assertTrue(row.requestFocus());
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        layout(main);
    }

    private static String value(View row) {
        return ((TextView)row.findViewWithTag("value")).getText().toString();
    }

    /** P23 (owner, 27 Nov): every value ends at the same right edge as the switches; delays step with ‹ ›. */
    @Test
    public void valuesEndAtOneRightEdgeAndDelaysUseChevrons() throws Exception {
        for (int tab : new int[] {PlaybackSubtitlePanel.TAB_AUDIO, PlaybackSubtitlePanel.TAB_SUBTITLES}) {
            open(tab);
            java.util.List<View> rows = new java.util.ArrayList<>();
            collectRows(panel, rows);
            assertFalse("rows on tab " + tab, rows.isEmpty());
            java.util.Set<Integer> edges = new java.util.TreeSet<>();
            for (View row : rows) {
                if (!(row instanceof ViewGroup) || ((ViewGroup)row).getChildCount() == 0 || !row.isShown())
                    continue;
                View last = ((ViewGroup)row).getChildAt(((ViewGroup)row).getChildCount() - 1);
                int[] at = new int[2];
                last.getLocationInWindow(at);
                int marginRight = last.getLayoutParams() instanceof ViewGroup.MarginLayoutParams
                    ? ((ViewGroup.MarginLayoutParams)last.getLayoutParams()).rightMargin : 0;
                edges.add(at[0] + last.getWidth() + marginRight);
                assertNull("no − on " + row.getTag(), findText(row, "−"));
            }
            int spread = ((java.util.TreeSet<Integer>)edges).last() - ((java.util.TreeSet<Integer>)edges).first();
            assertTrue("values on tab " + tab + " end at one edge: " + edges, spread <= 2);
            capture(main, tab == PlaybackSubtitlePanel.TAB_AUDIO ? "p23-audio-values" : "p23-subtitle-values");
        }
    }

    private static void collectRows(View view, java.util.List<View> rows) {
        if (view.getTag() instanceof String && ((String)view.getTag()).contains(".row.") && view instanceof LinearLayout) {
            rows.add(view);
            return;
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                collectRows(((ViewGroup)view).getChildAt(i), rows);
    }

    private static View findText(View view, String text) {
        if (view instanceof TextView && ((TextView)view).getText().toString().equals(text))
            return view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++) {
                View found = findText(((ViewGroup)view).getChildAt(i), text);
                if (found != null)
                    return found;
            }
        return null;
    }

    @Test
    public void goingBackIntoATabReturnsToItsLastRow() {
        View size = panel.findViewWithTag("subtitles.row.position");
        org.junit.Assert.assertNotNull(size);
        org.junit.Assert.assertTrue(size.requestFocus());
        panel.showTab(PlaybackSubtitlePanel.TAB_AUDIO);
        layout(main);
        panel.showTab(PlaybackSubtitlePanel.TAB_SUBTITLES);
        layout(main);
        panel.focusTab();
        View tab = panel.findFocus();
        tab.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,
                                                       android.view.KeyEvent.KEYCODE_DPAD_DOWN));
        org.junit.Assert.assertEquals("subtitles.row.position", panel.findFocus().getTag());
    }

    @Test
    public void switchDirectionsSetTheStateWithoutTogglingAgain() {
        model.values.put("enabled", 0);
        panel.refresh();
        View subtitles = row("enabled");
        int writes = model.subtitleWrites;
        key(subtitles, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(1, model.get("enabled"));
        assertEquals(writes + 1, model.subtitleWrites);
        key(subtitles, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(1, model.get("enabled"));
        assertEquals("Already On does not write again", writes + 1, model.subtitleWrites);
        assertTrue(subtitles.hasFocus());
        key(subtitles, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(0, model.get("enabled"));
        key(subtitles, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Already Off does not write again", writes + 2, model.subtitleWrites);
        assertTrue(subtitles.hasFocus());
        subtitles.performClick();
        assertEquals("OK still flips", 1, model.get("enabled"));

        open(PlaybackSubtitlePanel.TAB_AUDIO);
        View boost = tagged("audio.row.boost");
        writes = model.optionWrites;
        key(boost, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(model.options.get("boost"));
        key(boost, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(model.options.get("boost"));
        assertEquals("Already On does not toggle the backend", writes + 1, model.optionWrites);
        assertTrue(boost.hasFocus());
        key(boost, KeyEvent.KEYCODE_DPAD_LEFT);
        assertFalse(model.options.get("boost"));
        key(boost, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Already Off does not toggle the backend", writes + 2, model.optionWrites);
        assertTrue(boost.hasFocus());
        boost.performClick();
        assertTrue("OK still flips", model.options.get("boost"));
    }

    @Test
    public void sidePanelIsOneThirdWideTopRightAndFittedToItsRows() throws Exception {
        WindowManager.LayoutParams a = main.getWindow().getAttributes();
        // One size for every tab: about 700 px at 1080p (PLAYER.md, player-v16).
        assertEquals(PlaybackSubtitlePanel.PANEL_WIDTH_1080P, a.width);
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, a.height);
        assertEquals(Gravity.TOP | Gravity.END, a.gravity);
        assertEquals(40, a.x);
        assertEquals(40, a.y);
        assertEquals("No full-screen dim: the film stays visible", 0,
                     a.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        int height = main.getWindow().getDecorView().getHeight();
        assertTrue("Fitted, not full height: " + height, height <= 1000 && height > 700);
        capture(main, "playback-subtitles-tab");
    }

    @Test
    public void threeTabsInApprovedOrderAndSubtitlesRowsInOrder() {
        ViewGroup tabs = (ViewGroup)tagged("playback.tab:1").getParent();
        assertEquals(3, tabs.getChildCount());
        assertEquals("playback.tab:1", tabs.getChildAt(0).getTag());
        assertEquals("playback.tab:0", tabs.getChildAt(1).getTag());
        assertEquals("playback.tab:2", tabs.getChildAt(2).getTag());
        // PS11 (approved 18 Nov 2026): Subtitle delay sits in Subtitle Selection.
        String[] keys = {"enabled",  "track",   "download",   "delay",    "size",
                         "colour", "position", "outline", "background", "opacity"};
        int previous = -1;
        for (String key : keys) {
            View v = row(key);
            assertNotNull(key, v);
            assertTrue(key, v.getTop() > previous);
            previous = v.getTop();
            assertTrue(v.isFocusable());
            // At the mock-up's text size the panel scrolls: bring the row into view as the remote would.
            v.requestRectangleOnScreen(new Rect(0, 0, v.getWidth(), v.getHeight()), true);
            layout(main);
            Rect visible = new Rect();
            assertTrue(key, v.getGlobalVisibleRect(visible));
            assertEquals("Whole row visible " + key, v.getHeight(), visible.height());
        }
        key(tagged("playback.tab:1"), KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(row("enabled").hasFocus());
        key(row("enabled"), KeyEvent.KEYCODE_DPAD_UP);
        assertTrue(tagged("playback.tab:1").hasFocus());
    }

    /** 0.159.6 (Brief B item 10): a picture track has two appearance rows, and they move the real subtitles. */
    @Test
    public void aPictureTrackShowsVerticalPositionAndSizeInPlaceOfTheTextRows() throws Exception {
        model.values.put("pictureposition", 0);
        model.values.put("picturesize", 100);
        assertTrue(row("track").requestFocus());
        model.pictures = true;
        panel.refresh();
        layout(main);
        assertTrue("Focus stays on the track just chosen", row("track").hasFocus());
        for (String text : new String[] {"size", "colour", "position", "outline", "background", "opacity"})
            assertNull(text, row(text));
        View position = row("pictureposition");
        assertEquals("Original", value(position));
        assertTrue(position.requestFocus());
        assertFalse("The real subtitles stay on screen", model.appearance);
        key(position, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Raised 5%", value(position));
        key(position, KeyEvent.KEYCODE_DPAD_LEFT);
        key(position, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Lowered 5%", value(position));
        View size = row("picturesize");
        assertTrue(size.requestFocus());
        key(size, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(125, model.get("picturesize"));
        assertTrue(size.hasFocus());
        capture(main, "picture-subtitle-rows");
        model.pictures = false;
        panel.refresh();
        layout(main);
        assertNotNull(row("size"));
        assertNull(row("picturesize"));
        assertNotNull("Focus never leaves the panel", main.getWindow().getDecorView().findFocus());
    }

    /** Owner's preview rule (#35): the appearance rows swap the real subtitles for one sample line. */
    @Test
    public void appearanceRowsShowTheSampleAndDelayBringsRealSubtitlesBack() {
        assertTrue(row("size").requestFocus());
        assertTrue(model.appearance);
        assertTrue(panel.appearanceShown());
        assertTrue(row("position").requestFocus());
        assertTrue(model.appearance);
        assertTrue(row("delay").requestFocus());
        assertFalse(model.appearance);
        assertFalse(panel.appearanceShown());
        assertTrue(row("colour").requestFocus());
        assertTrue(model.appearance);
        panel.close();
        assertFalse(model.appearance);
    }

    @Test
    public void everyInlineControlUsesRealValues() {
        row("enabled").performClick();
        assertEquals(0, model.get("enabled"));
        row("enabled").performClick();
        key(row("size"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(75, model.get("size"));
        key(row("size"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(50, model.get("size"));
        key(row("colour"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(PlaybackSubtitlePanel.COLOURS[2], model.get("colour"));
        key(row("position"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(5, model.get("position"));
        key(row("position"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(10, model.get("position"));
        key(row("position"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(5, model.get("position"));
        assertEquals("Bottom", PlaybackSubtitlePanel.positionLabel(0));
        assertEquals("Raised 30%", PlaybackSubtitlePanel.positionLabel(30));
        assertEquals("Top", PlaybackSubtitlePanel.positionLabel(90));
        row("outline").performClick();
        assertEquals(0, model.get("outline"));
        row("background").performClick();
        assertEquals(1, model.get("background"));
        key(row("opacity"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(191, model.get("opacity"));
        assertEquals("75%", value(row("opacity")));
        key(row("delay"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals(-100, model.get("delay"));
        key(row("delay"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(0, model.get("delay"));
        row("download").performClick();
        assertEquals(1, model.downloads);
    }

    @Test
    public void chosenColourRingIsWholeWithADarkGap() {
        ViewGroup colour = (ViewGroup)row("colour");
        ImageView chosen = null;
        for (int i = 0; i < colour.getChildCount(); i++) {
            View child = colour.getChildAt(i);
            if (child instanceof ImageView && ((ImageView)child).getDrawable() != null) {
                Bitmap probe = draw((ImageView)child);
                // the chosen swatch is the one with the dark gap between its dot and the ring
                if (hasDarkGap(probe))
                    chosen = (ImageView)child;
                probe.recycle();
            }
        }
        assertNotNull("one swatch shows the chosen ring", chosen);
        Bitmap image = draw(chosen);
        int w = image.getWidth();
        int h = image.getHeight();
        for (int x = 0; x < w; x++) {
            assertEquals("nothing touches the top edge", 0, Color.alpha(image.getPixel(x, 0)));
            assertEquals("nothing touches the bottom edge", 0, Color.alpha(image.getPixel(x, h - 1)));
        }
        for (int y = 0; y < h; y++) {
            assertEquals("nothing touches the left edge", 0, Color.alpha(image.getPixel(0, y)));
            assertEquals("nothing touches the right edge", 0, Color.alpha(image.getPixel(w - 1, y)));
        }
        image.recycle();
    }

    private static Bitmap draw(ImageView view) {
        int w = Math.max(1, view.getWidth());
        int h = Math.max(1, view.getHeight());
        Bitmap image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        view.getDrawable().setBounds(0, 0, w, h);
        view.getDrawable().draw(new Canvas(image));
        return image;
    }

    private static boolean hasDarkGap(Bitmap image) {
        int cy = image.getHeight() / 2;
        for (int x = 0; x < image.getWidth() / 2; x++)
            if (image.getPixel(x, cy) == 0xFF16181C)
                return true;
        return false;
    }

    @Test
    public void opacityIsDimmedWhileBackgroundIsOff() {
        assertEquals(0, model.get("background"));
        assertFalse(row("opacity").isEnabled());
        assertTrue(row("opacity").getAlpha() < .5f);
        assertFalse("A dimmed row is skipped by the remote", row("opacity").requestFocus());
        row("opacity").dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT));
        assertEquals("Dimmed stepper does not change", 255, model.get("opacity"));
        row("background").performClick();
        assertTrue(row("opacity").isEnabled());
        assertEquals(1f, row("opacity").getAlpha(), .001f);
    }

    /** P67 (REVIEW_0158_18): the flag and the language share one centre line (the flag hung lower). */
    @Test
    public void p67FlagAndLanguageShareOneCentreLine() throws Exception {
        TextView value = (TextView)row("track").findViewWithTag("value");
        assertNotNull(value.getLayout());
        float letters = value.getTotalPaddingTop()
            + (value.getLayout().getLineTop(0) + value.getLayout().getLineBottom(0)) / 2f;
        int space = value.getHeight() - value.getCompoundPaddingTop() - value.getCompoundPaddingBottom();
        float flag = value.getCompoundPaddingTop() + space / 2f;
        assertEquals("flag and word on one centre line", flag, letters, 1.5f);
        capture(main, "p67-flag-and-language");
    }

    /** P68 (REVIEW_0158_18; RULES §11): the panel has the white outline at 70% and the dark shadow, about 760 px. */
    @Test
    public void p68PanelHasTheOutlineAndShadow() {
        assertEquals(760, PlaybackSubtitlePanel.PANEL_WIDTH_1080P);
        Object surface = panel.getBackground();
        assertEquals(com.archos.mediacenter.video.leanback.SupernovaStyle.PANEL_EDGE,
                     (int)org.robolectric.util.ReflectionHelpers.getField(surface, "border"));
        assertTrue("a dark shadow", (int)org.robolectric.util.ReflectionHelpers.getField(surface, "glow") != 0);
        assertTrue("an outline", (int)org.robolectric.util.ReflectionHelpers.getField(surface, "stroke") > 0);
    }

    /** P87 (REVIEW_0158_18): row labels in sentence case ("Subtitle track", "Text size"), as the design. */
    @Test
    public void p87RowLabelsInSentenceCase() {
        assertEquals("Subtitle track", PlaybackSubtitlePanel.sentence("Subtitle Track"));
        assertEquals("Remember for this show", PlaybackSubtitlePanel.sentence("Remember For This Show"));
        assertEquals("Original SDH", PlaybackSubtitlePanel.sentence("Original SDH"));
        for (String key : new String[] {"track", "download", "delay", "size", "position", "colour", "opacity"}) {
            View row = row(key);
            if (row == null)
                continue;
            String label = row.getContentDescription().toString().split(",", 2)[0];
            String[] words = label.split("[ .]+");
            for (int i = 1; i < words.length && i < 3; i++)
                assertFalse(label + ": " + words[i], words[i].length() > 1
                    && Character.isUpperCase(words[i].charAt(0)) && !words[i].equals(words[i].toUpperCase()));
        }
    }

    /** P122 + R57/R58 (owner, 11 Dec): a list from the player is sized to its rows, with the §11 outline. */
    @Test
    public void p122TrackListIsSizedToItsRowsWithTheOutline() throws Exception {
        model.trackCount = 2;
        row("track").performClick();
        layout(main);
        layout(main);
        View last = tagged("subtitles.track.1");
        int[] at = new int[2];
        int[] origin = new int[2];
        last.getLocationInWindow(at);
        panel.getLocationInWindow(origin);
        int lastBottom = at[1] - origin[1] + last.getHeight();
        int card = panel.stackedCardBottom();
        assertTrue("the card ends under its last row (" + card + " vs " + lastBottom + ")", card >= lastBottom);
        assertTrue("and not much lower: standard padding only (" + card + " vs " + lastBottom + ")",
                   card - lastBottom <= 120);
        assertTrue("never as tall as the panel behind it", card < panel.getHeight() - 100);
        capture(main, "p122-track-list-sized");
        Bitmap shot = Bitmap.createBitmap(panel.getWidth(), panel.getHeight(), Bitmap.Config.ARGB_8888);
        panel.draw(new Canvas(shot));
        int edge = shot.getPixel(panel.getWidth() / 2, card - 1);
        assertTrue("the white outline along the card's foot", Color.red(edge) > 120);
    }

    /** R60 (owner, 11 Dec): "Off" is not a language: no tile, just the word. */
    @Test
    public void r60OffShowsNoTile() {
        model.selected = -1;
        panel.refresh();
        layout(main);
        TextView value = (TextView) row("track").findViewWithTag("value");
        assertEquals("Off", value.getText().toString());
        assertNull("no tile before Off", value.getCompoundDrawables()[0]);
        model.selected = 1;
        panel.refresh();
        layout(main);
        assertTrue("a chosen track keeps its flag",
                   value.getCompoundDrawables()[0] instanceof PreviewLanguageIcon);
    }

    /** P123: a cut-short track name scrolls while its row has focus, "…" when it hasn't. */
    @Test
    public void p123CutShortTrackNamesScrollOnFocus() {
        row("track").performClick();
        layout(main);
        ViewGroup focused = (ViewGroup) tagged("subtitles.track.1");
        ViewGroup other = (ViewGroup) tagged("subtitles.track.2");
        assertTrue(focused.hasFocus() || focused.requestFocus());
        TextView focusedName = firstText(focused);
        TextView otherName = firstText(other);
        assertTrue("the focused row scrolls", Marquee.scrolling(focusedName));
        assertFalse("the others end in …", Marquee.scrolling(otherName));
        assertEquals(android.text.TextUtils.TruncateAt.END, otherName.getEllipsize());
    }

    private static TextView firstText(ViewGroup row) {
        for (int i = 0; i < row.getChildCount(); i++)
            if (row.getChildAt(i) instanceof TextView)
                return (TextView) row.getChildAt(i);
        throw new AssertionError("no words in the row");
    }

    @Test
    public void subtitleTrackIsAStepperWithItsFlag() {
        assertEquals("English", value(row("track")));
        assertTrue(((TextView)row("track").findViewWithTag("value")).getCompoundDrawables()[0] instanceof
                   PreviewLanguageIcon);
        key(row("track"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(2, model.selected);
        assertEquals("Track 2", value(row("track")));
        model.disabledTrack = 1;
        key(row("track"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Skips a disabled track", 0, model.selected);
        key(row("track"), KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Stops at the first track", 0, model.selected);
    }

    @Test
    public void okOpensTheTrackListInsideThePanelAndBackReturns() throws Exception {
        Dialog before = ShadowDialog.getLatestDialog();
        row("track").performClick();
        layout(main);
        assertSame("No second pop-up", before, ShadowDialog.getLatestDialog());
        assertTrue(panel.pageOpen());
        assertFalse("Tabs hidden on the list page", tagged("playback.tab:1").isShown());
        assertFalse("No back header on the list (0.157)", tagged("playback.page.back").isShown());
        View selected = tagged("subtitles.track.1");
        assertTrue("Opens on the current track", selected.hasFocus());
        assertEquals(View.VISIBLE, ((ViewGroup)selected).getChildAt(2).getVisibility());
        TextView more = (TextView)tagged("playback.list.more");
        assertEquals(View.VISIBLE, more.getVisibility());
        assertTrue(more.getText().toString().matches("▾ \\d+ more"));
        capture(main, "playback-subtitle-track-list");
        assertTrue(panel.dismissPopup());
        layout(main);
        assertFalse(panel.pageOpen());
        assertTrue(row("track").hasFocus());
        assertFalse(panel.dismissPopup());
        row("track").performClick();
        layout(main);
        View third = tagged("subtitles.track.3");
        third.requestFocus();
        third.performClick();
        layout(main);
        assertEquals(3, model.selected);
        assertFalse("Choosing a track returns to the tab", panel.pageOpen());
        assertTrue(row("track").hasFocus());
    }

    @Test
    public void trackListFollowsReenumerationWithoutClosing() {
        row("track").performClick();
        layout(main);
        tagged("subtitles.track.0").requestFocus();
        model.trackCount = 3;
        model.selected = 2;
        panel.refresh();
        layout(main);
        assertTrue(panel.pageOpen());
        assertNull(tagged("subtitles.track.3"));
        ViewGroup selected = (ViewGroup)tagged("subtitles.track.2");
        assertEquals(View.VISIBLE, selected.getChildAt(2).getVisibility());
        assertTrue(tagged("subtitles.track.0").hasFocus());
        model.disabledTrack = 1;
        panel.refresh();
        assertFalse(tagged("subtitles.track.1").isFocusable());
        model.disabledTrack = -1;
        panel.refresh();
        assertTrue(tagged("subtitles.track.1").isFocusable());
    }

    @Test
    public void audioTabRowsAndControls() throws Exception {
        open(PlaybackSubtitlePanel.TAB_AUDIO);
        String[] tags = {"audio.row.track", "audio.row.delay", "audio.row.boost", "audio.row.night",
                         "audio.row.spatial"};
        int previous = -1;
        for (String tag : tags) {
            View v = tagged(tag);
            assertNotNull(tag, v);
            assertTrue(tag, v.getTop() > previous);
            previous = v.getTop();
        }
        assertEquals("English · 5.1", value(tagged("audio.row.track")));
        capture(main, "playback-audio-tab");
        key(tagged("audio.row.track"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(1, model.audio);
        key(tagged("audio.row.delay"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(50, model.audioDelay);
        assertEquals("50 ms", value(tagged("audio.row.delay")));
        tagged("audio.row.boost").performClick();
        assertTrue(model.options.get("boost"));
        tagged("audio.row.track").performClick();
        layout(main);
        assertTrue(panel.pageOpen());
        assertNotNull(tagged("audio.track.2"));
        assertTrue(panel.dismissPopup());
        assertTrue(tagged("audio.row.track").hasFocus());
    }

    @Test
    public void playbackTabRowsAndControls() throws Exception {
        open(PlaybackSubtitlePanel.TAB_PLAYBACK);
        String[] tags = {"playback.row.format", "playback.row.s3d",      "playback.row.pip",
                         "playback.row.speed",  "playback.row.playmode", "playback.row.skip"};
        int previous = -1;
        for (String tag : tags) {
            View v = tagged(tag);
            assertNotNull(tag, v);
            assertTrue(tag, v.getTop() > previous);
            previous = v.getTop();
        }
        assertEquals("1×", value(tagged("playback.row.speed")));
        assertEquals("Binge watching", value(tagged("playback.row.playmode")));
        capture(main, "playback-playback-tab");
        key(tagged("playback.row.format"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(1, (int)model.modeSelected.get("format"));
        assertEquals("Fullscreen", value(tagged("playback.row.format")));
        key(tagged("playback.row.speed"), KeyEvent.KEYCODE_DPAD_RIGHT);
        // Speed is five chips (player v10): Right from 1× goes to 1.25×.
        assertEquals(1.25f, model.speed, .001f);
        assertEquals("1.25×", value(tagged("playback.row.speed")));
        key(tagged("playback.row.playmode"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Last mode stays", 4, (int)model.modeSelected.get("playmode"));
        tagged("playback.row.skip").performClick();
        assertFalse(model.options.get("skip"));
        tagged("playback.row.pip").performClick();
        assertEquals(1, model.pip);
    }

    @Test
    public void unavailableRowsAreNotShown() {
        model.options.remove("spatial");
        model.modes.remove("s3d");
        open(PlaybackSubtitlePanel.TAB_AUDIO);
        assertNull(tagged("audio.row.spatial"));
        assertNotNull(tagged("audio.row.night"));
        open(PlaybackSubtitlePanel.TAB_PLAYBACK);
        assertNull(tagged("playback.row.s3d"));
        assertNotNull(tagged("playback.row.format"));
    }

    @Test
    public void tabRowSwitchesTabsWithLeftRight() {
        key(tagged("playback.tab:1"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(tagged("playback.tab:0").hasFocus());
        assertEquals(PlaybackSubtitlePanel.TAB_AUDIO, panel.currentTab());
        assertNotNull(tagged("audio.row.track"));
        key(tagged("playback.tab:0"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(PlaybackSubtitlePanel.TAB_PLAYBACK, panel.currentTab());
        key(tagged("playback.tab:2"), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue("Right stops at the last tab", tagged("playback.tab:2").hasFocus());
        key(tagged("playback.tab:2"), KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue(tagged("playback.row.format").hasFocus());
    }

    @Test
    public void roundTwoStepsInPlaceWithSoftArrowsAtRest() {
        // Owner, 19 Nov 2026 (player/33-v15), R206 (17 Dec; RULES §8): ‹ › always, soft at rest, full on focus.
        View size = row("size");
        View arrow = size.findViewWithTag(PlaybackSubtitlePanel.ARROW_TAG);
        assertNotNull(arrow);
        assertEquals(.45f, arrow.getAlpha(), .001f);
        assertTrue(size.requestFocus());
        layout(main);
        assertEquals(1f, arrow.getAlpha(), .001f);
        assertEquals("Medium", value(size));
        size.performClick();
        assertEquals("OK steps on", 75, model.get("size"));
        size.performClick();
        size.performClick();
        assertEquals("OK after the last goes round to the first", 25, model.get("size"));
        assertTrue(row("colour").requestFocus());
        layout(main);
        assertEquals(.45f, arrow.getAlpha(), .001f);
    }

    /** R206 (owner, 17 Dec; 23:03:25): Text size and Background opacity showed no ‹ › at rest; every tab checked. */
    @Test
    public void everySteppedValueShowsItsArrowsAtRest() throws Exception {
        for (int tab : new int[] {PlaybackSubtitlePanel.TAB_SUBTITLES, PlaybackSubtitlePanel.TAB_AUDIO,
                                  PlaybackSubtitlePanel.TAB_PLAYBACK}) {
            open(tab);
            layout(main);
            java.util.List<View> arrows = new java.util.ArrayList<>();
            collectArrows(main.getWindow().getDecorView(), arrows);
            for (View arrow : arrows) {
                if (arrow.getParent() instanceof View && ((View) arrow.getParent()).hasFocus())
                    continue;
                assertEquals("‹ › soft at rest on tab " + tab, .45f, arrow.getAlpha(), .001f);
            }
            if (tab == PlaybackSubtitlePanel.TAB_SUBTITLES) {
                assertNotNull(row("size").findViewWithTag(PlaybackSubtitlePanel.ARROW_TAG));
                assertNotNull(row("opacity").findViewWithTag(PlaybackSubtitlePanel.ARROW_TAG));
                capture(main, "r206-subtitle-arrows-at-rest");
            }
        }
    }

    private static void collectArrows(View view, java.util.List<View> arrows) {
        Object tag = view.getTag();
        if (PlaybackSubtitlePanel.ARROW_TAG.equals(tag) || "delay.less".equals(tag) || "delay.more".equals(tag))
            arrows.add(view);
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                collectArrows(((ViewGroup) view).getChildAt(i), arrows);
    }

    @Test
    public void roundTwoEveryTabFitsWithoutScrolling() {
        for (int tab : new int[] {PlaybackSubtitlePanel.TAB_SUBTITLES, PlaybackSubtitlePanel.TAB_AUDIO,
                                  PlaybackSubtitlePanel.TAB_PLAYBACK}) {
            open(tab);
            android.widget.ScrollView scroll = findScroll(panel);
            assertNotNull(scroll);
            assertFalse("No scrolling on tab " + tab, scroll.canScrollVertically(1));
        }
    }

    private static android.widget.ScrollView findScroll(View view) {
        if (view instanceof android.widget.ScrollView)
            return (android.widget.ScrollView)view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++) {
                android.widget.ScrollView found = findScroll(((ViewGroup)view).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    @Test
    public void speedLabels() {
        assertEquals("1.0×", PlaybackSubtitlePanel.formatSpeed(1f));
        assertEquals("1.25×", PlaybackSubtitlePanel.formatSpeed(1.25f));
        assertEquals("0.5×", PlaybackSubtitlePanel.formatSpeed(.5f));
        assertEquals("2.0×", PlaybackSubtitlePanel.formatSpeed(2f));
    }

    @Test
    public void downloadResultsUseTheSidePanelWithOnlyProviderData() throws Exception {
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            OpenSubtitlesSearchResult r = new OpenSubtitlesSearchResult(
                "fixture" + i,
                i == 0 ? "Dune.Part.Two.2024.English.SDH.with.a.long.provider.filename.for.ellipsis.srt"
                       : "Provider result " + i,
                "en-GB");
            r.setHearingImpaired(i == 0);
            results.add(r);
        }
        Dialog popup = SubtitleResultsPanel.show(host.get(), results, r -> {});
        layout(popup);
        // P69 (0.158.20): the list sits over Playback Settings, top-right, wider than the side panel.
        assertEquals(Gravity.TOP | Gravity.END, popup.getWindow().getAttributes().gravity);
        ViewGroup row = popup.getWindow().getDecorView().findViewWithTag("subtitles.result.0");
        assertTrue(row.hasFocus());
        TextView title = row.findViewWithTag("subtitles.result.title");
        assertEquals(1, title.getLineCount());
        assertNotNull(title.getEllipsize());
        assertFalse("No invented size label", row.getContentDescription().toString().contains("Size"));
        assertTrue(row.getContentDescription().toString(), row.getContentDescription().toString().contains("SDH"));
        ViewGroup second = popup.getWindow().getDecorView().findViewWithTag("subtitles.result.1");
        assertFalse(second.getContentDescription().toString().contains("SDH"));
        capture(popup, "playback-download-subtitles");
        popup.dismiss();
    }

    static void capture(Dialog dialog, String name) throws Exception {
        View v = dialog.getWindow().getDecorView();
        Bitmap bitmap = Bitmap.createBitmap(
            Math.max(1, v.getWidth()), Math.max(1, v.getHeight()), Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(0xff3d4f7a);
        v.draw(new Canvas(bitmap));
        for (File file : new File[] {new File("build/reports/subtitles-ui/" + name + ".png"),
                                                     new File("build/reports/preview-ui/" + name + ".png")}) {
            file.getParentFile().mkdirs();
            try (FileOutputStream out = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
        }
        bitmap.recycle();
    }

    /**
     * R215 (owner, 0.159.2 walkthrough): the panel behind a list keeps its place and size (dimmed once), and the
     * list sits just below the row it came from, so Subtitle track stays in sight.
     */
    @Test
    public void r215TheListSitsBelowItsRowAndThePanelBehindKeepsItsSize() throws Exception {
        model.trackCount = 3;
        View origin = row("track");
        int[] at = new int[2];
        int[] panelAt = new int[2];
        origin.getLocationInWindow(at);
        panel.getLocationInWindow(panelAt);
        int rowBottom = at[1] - panelAt[1] + origin.getHeight();
        origin.performClick();
        layout(main);
        assertEquals("the list starts at the row's foot", rowBottom, panel.stackedCardTop(), 2);
        assertEquals("the panel behind is not pushed back", 1f, panel.stackedBehindScale(), 0.0001f);
        capture(main, "r215-list-below-its-row");
    }

    /** R215: the same for Audio track. */
    @Test
    public void r215TheAudioListSitsBelowItsRowToo() throws Exception {
        open(PlaybackSubtitlePanel.TAB_AUDIO);
        View origin = tagged("audio.row.track");
        int[] at = new int[2];
        int[] panelAt = new int[2];
        origin.getLocationInWindow(at);
        panel.getLocationInWindow(panelAt);
        int rowBottom = at[1] - panelAt[1] + origin.getHeight();
        origin.performClick();
        layout(main);
        assertEquals("the list starts at the row's foot", rowBottom, panel.stackedCardTop(), 2);
    }

    /** R216 (owner, 11:18:49): no subtitle files: the list says so in a row; nothing opens; no "…". */
    @Test
    public void r216NoFilesBesideTheVideoIsSaidInTheList() throws Exception {
        model.filesBeside = false;
        row("track").performClick();
        layout(main);
        View none = tagged(PlaybackSubtitlePanel.FILES_NONE_TAG);
        assertNotNull("the Subtitle files row", none);
        TextView value = (TextView) none.findViewWithTag("subtitles.files.none.value");
        assertEquals(PlaybackSubtitlePanel.NONE_BESIDE, value.getText().toString());
        assertFalse("no …", none.getContentDescription().toString().contains("…"));
        int dialogs = org.robolectric.shadows.ShadowDialog.getShownDialogs().size();
        none.performClick();
        layout(main);
        assertEquals("pressing it opens nothing", dialogs, org.robolectric.shadows.ShadowDialog.getShownDialogs().size());
        capture(main, "r216-none-beside-the-video");
    }

    /** R216: with files beside the video (or a stream) there is no chooser row: the files are rows of the list. */
    @Test
    public void r216NoChooserRowWhenFilesAreListed() throws Exception {
        model.filesBeside = true;
        row("track").performClick();
        layout(main);
        assertNull(tagged(PlaybackSubtitlePanel.FILES_NONE_TAG));
        assertNull(tagged("subtitles.choose.file"));
    }
}
