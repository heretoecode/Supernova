package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import java.lang.reflect.Field;
import java.time.Duration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** P108 (FILES.md, RULES §7): Videos only / All files keeps one width, and each state has its own icon. */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P108FilterButtonTest
{
    private static FolderBrowser browser(boolean allFiles)
    {
        Context context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putBoolean("files_browse_all", allFiles).commit();
        FolderBrowser browser = new FolderBrowser(context, (file, inLibrary) -> { }, () -> { });
        browser.setBackgroundColor(Color.parseColor("#16181C"));
        for (int i = 0; i < 3; i++)
        {
            browser.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
            browser.layout(0, 0, 960, 540);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60));
        }
        return browser;
    }

    private static TextView filter(FolderBrowser browser) throws Exception
    {
        Field field = FolderBrowser.class.getDeclaredField("filterButton");
        field.setAccessible(true);
        return (TextView) field.get(browser);
    }

    @Test
    public void theButtonKeepsOneWidthInBothStates() throws Exception
    {
        FolderBrowser videos = browser(false);
        TextView videosButton = filter(videos);
        assertEquals("Videos only", videosButton.getText().toString());
        PreviewPagesTest.capture(videos, "p108-filter-videos-only");
        FolderBrowser all = browser(true);
        TextView allButton = filter(all);
        assertEquals("All files", allButton.getText().toString());
        PreviewPagesTest.capture(all, "p108-filter-all-files");
        assertTrue("The button has a width", videosButton.getWidth() > 0);
        assertEquals("Switching never changes the button's width", videosButton.getWidth(), allButton.getWidth());
        assertEquals("Nothing beside it moves", videosButton.getLeft(), allButton.getLeft());
    }

    @Test
    public void eachStateHasItsOwnIconAndNoFunnel() throws Exception
    {
        assertEquals("film", iconKind(filter(browser(false))));
        assertEquals("files-stack", iconKind(filter(browser(true))));
    }

    private static String iconKind(TextView button) throws Exception
    {
        Object icon = button.getCompoundDrawablesRelative()[0];
        if (icon == null)
            icon = button.getCompoundDrawables()[0];
        if (icon instanceof SupernovaStyle.StateIcon)
            icon = ((SupernovaStyle.StateIcon) icon).icon();
        Field kind = icon.getClass().getDeclaredField("kind");
        kind.setAccessible(true);
        return (String) kind.get(icon);
    }
}
