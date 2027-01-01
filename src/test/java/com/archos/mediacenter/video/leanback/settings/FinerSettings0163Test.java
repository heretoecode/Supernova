package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.EveningMode;
import com.archos.mediacenter.video.leanback.LibraryChoices;
import com.archos.mediacenter.video.leanback.PosterMarks;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.leanback.details.ThemeTune;
import com.archos.mediacenter.video.player.MainAudio;
import com.archos.mediacenter.video.player.PlayerChoices;
import com.archos.mediacenter.video.player.SegmentSkippingPolicy;
import com.archos.mediacenter.video.player.ShowSubtitles;
import com.archos.mediacenter.video.player.SubtitleManager;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.SQLiteMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;
import org.slf4j.LoggerFactory;


/** #367: the finer settings on their tabs, each drawn whole, and what their rows do (FINER_SETTINGS.md). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@SuppressWarnings("deprecation") // the annotation above
public class FinerSettings0163Test
{
    private ActivityController<TopNavigationTest.Host> host;
    private View root;
    private SettingsWorkspace workspace;
    private SharedPreferences prefs;

    @Before
    public void setUp()
    {
        Application app = RuntimeEnvironment.getApplication();
        Shadows.shadowOf(app.getPackageManager()).setSystemFeature("android.software.leanback", true);
        PreviewAsyncFixtures.offlineTransport();
        ReflectionHelpers.setStaticField(ViewModelProvider.AndroidViewModelFactory.class, "_instance", null);
        ReflectionHelpers.setStaticField(CustomApplication.class, "mContext", app);
        ReflectionHelpers.setStaticField(CustomApplication.class, "log",
                                         LoggerFactory.getLogger(CustomApplication.class));
        ArchosUtils.setGlobalContext(app);
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException absent)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        VideoSettingsFragment.PrefsFragment fragment = new SettingsPrefsFragment();
        host.get().getSupportFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commitNow();
        root = fragment.requireView();
        workspace = fragment.workspace;
        layout(1080);
    }

    @After
    public void tearDown() throws Exception
    {
        host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    private void layout(int height)
    {
        for (int i = 0; i < 4; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 1920, height);
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    /** Health check 36: an old backup's value of another kind closed the app as Settings opened. */
    @Test
    public void aValueOfAnotherKindDoesNotKeepSettingsFromOpening()
    {
        host.pause().stop().destroy();
        prefs.edit().putBoolean(ShowSubtitles.ROW, true).putBoolean(PlayerChoices.JUMP_BACK, true)
            .putString(PlayerChoices.END_TIME, "yes").commit();
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        SettingsPrefsFragment fragment = new SettingsPrefsFragment();
        host.get().getSupportFragmentManager().beginTransaction().replace(android.R.id.content, fragment).commitNow();
        assertNotNull(fragment.workspace);
        assertFalse(prefs.getAll().get(PlayerChoices.JUMP_BACK) instanceof Boolean);
        assertFalse(prefs.getAll().get(PlayerChoices.END_TIME) instanceof String);
    }

    private View row(String key)
    {
        View row = root.findViewWithTag("settings.preference." + key);
        assertNotNull(key, row);
        return row;
    }

    private void picture(int tab, String focused, int height, String picture) throws Exception
    {
        workspace.open(tab, null);
        layout(height);
        row(focused).requestFocus();
        layout(height);
        PreviewPagesTest.capture(root, picture);
    }

    private void press(View row, int key)
    {
        row.requestFocus();
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        layout(1080);
    }

    private static boolean says(View view, String words)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(words))
        {
            return true;
        }
        if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                if (says(((ViewGroup) view).getChildAt(i), words))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /** Frame `01`. */
    @Test
    public void thePlaybackTab() throws Exception
    {
        picture(0, PlayerChoices.JUMP_BACK, 4300, "finer-playback");
        press(row(PlayerChoices.JUMP_BACK), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue(Integer.parseInt(prefs.getString(PlayerChoices.JUMP_BACK, "0")) > 10);
        assertNull("a film's own choices come with its switch", root.findViewWithTag(
            "settings.preference." + SegmentSkippingPolicy.filmKey(
                com.archos.mediacenter.utils.introdb.IntroSegments.Type.INTRO)));
    }

    /** Frame `02`. */
    @Test
    public void theAudioTab() throws Exception
    {
        picture(1, MainAudio.KEY, 1500, "finer-audio");
        row(MainAudio.KEY).performClick();
        assertFalse(prefs.getBoolean(MainAudio.KEY, true));
        press(row(ThemeTune.KEY), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals(ThemeTune.QUIET, prefs.getString(ThemeTune.KEY, ""));
    }

    /** Frame `03`, and the looks of `arr-space-night` i10. */
    @Test
    public void theSubtitlesTab() throws Exception
    {
        picture(2, SubtitleManager.KEY_RISE, 3300, "finer-subtitles");
        View looks = root.findViewWithTag("settings.subtitle.style");
        assertNotNull(looks);
        looks.requestFocus();
        press(looks, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("large", prefs.getString(SubtitlePresets.CHOSEN, ""));
        assertEquals(75, prefs.getInt(com.archos.mediacenter.video.player.PlayerActivity.KEY_SUBTITLE_SIZE, -1));
        press(looks, KeyEvent.KEYCODE_DPAD_RIGHT);
        press(looks, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("cinema", prefs.getString(SubtitlePresets.CHOSEN, ""));
        press(looks, KeyEvent.KEYCODE_DPAD_LEFT);
        press(looks, KeyEvent.KEYCODE_DPAD_LEFT);
        press(looks, KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("standard", prefs.getString(SubtitlePresets.CHOSEN, ""));
    }

    /** Frame `11`: the whole screen, and a step there is a step on the tab. */
    @Test
    public void thePreviewOfSubtitles() throws Exception
    {
        workspace.open(2, null);
        layout(3000);
        View opens = root.findViewWithTag("settings.subtitle.preview");
        assertNotNull(opens);
        opens.requestFocus();
        opens.performClick();
        layout(1080);
        Dialog shown = ShadowDialog.getLatestDialog();
        assertTrue(shown.isShowing());
        View page = shown.getWindow().getDecorView();
        draw(page);
        PreviewPagesTest.capture(page, "finer-subtitle-preview");
        TextView line = page.findViewWithTag(SubtitlePreview.LINE);
        float before = line.getTextSize();
        View size = page.findViewWithTag("settings.subtitle.preview.size");
        assertTrue(size.isFocused());
        size.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        draw(page);
        assertTrue("bigger at once", line.getTextSize() > before);
        View hdr = page.findViewWithTag("settings.subtitle.preview.hdr");
        hdr.performClick();
        assertFalse("softer white over HDR", line.getCurrentTextColor() == Color.WHITE);
        shown.dismiss();
        layout(3000);
        assertTrue("Back returns to the row", opens.isFocused() || opens.hasFocus());
    }

    private static void draw(View page)
    {
        for (int i = 0; i < 3; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 1920, 1080);
        }
    }

    /** Frame `04`. */
    @Test
    public void theLibraryTab() throws Exception
    {
        prefs.edit().putBoolean(EveningMode.KEY, true).commit();
        picture(3, PosterMarks.ROW, 3900, "finer-library");
        View from = row(EveningMode.FROM);
        assertTrue(says(from, "21:00"));
        press(from, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("21:30", prefs.getString(EveningMode.FROM, ""));
        press(row(LibraryChoices.CONTINUE_DROP), KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("3", prefs.getString(LibraryChoices.CONTINUE_DROP, ""));
        row(EveningMode.KEY).performClick();
        layout(1080);
        assertTrue(says(row(EveningMode.FROM), "Used while Evening mode is on"));
    }

    /** Frame `05`. */
    @Test
    public void theMarksOnPostersPanel() throws Exception
    {
        workspace.open(3, null);
        layout(1080);
        View row = row(PosterMarks.ROW);
        assertTrue(says(row, "3 of 3"));
        assertTrue(says(row, "Unwatched corner · Watched tick · Episodes left"));
        row.requestFocus();
        row.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        Dialog panel = ShadowDialog.getLatestDialog();
        View decor = panel.getWindow().getDecorView();
        View first = decor.findViewWithTag(PosterMarks.UNWATCHED);
        assertTrue(first.isFocused());
        decor.measure(View.MeasureSpec.makeMeasureSpec(760, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        PreviewPagesTest.capture(decor, "finer-marks-panel");
        first.performClick();
        assertFalse(prefs.getBoolean(PosterMarks.UNWATCHED, true));
        panel.dismiss();
        layout(1080);
        assertTrue(says(row(PosterMarks.ROW), "2 of 3"));
        assertTrue(says(row(PosterMarks.ROW), "Watched tick · Episodes left"));
    }
}
