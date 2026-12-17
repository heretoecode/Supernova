package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.archos.mediacenter.video.leanback.PageTabs;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R210 (owner, 17 Dec; measured at 1080p on the 23:14 screenshot): Files' "Scan library" was set larger than the tab
 * words (capitals 6 px taller). It is now the tab words' size and the tabs' 66 px box, so the row reads as one row.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R210ScanLibrarySizeTest
{
    @Test
    public void scanLibraryIsTheTabWordsSize() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        PreviewPagesTest.layout(page);
        TextView control = page.findViewWithTag("files.scan.control");
        assertNotNull(control);
        TextView word = tabWord(page);
        assertNotNull("a tab's word", word);
        assertEquals("the tab words' size (28 px at 1080p)", word.getTextSize(), control.getTextSize(), 0.5f);
        assertEquals(28f, control.getTextSize(), 0.5f);
        assertEquals("the tabs' 66 px box", PageTabs.boxHeight(activity), control.getHeight());
        PreviewPagesTest.capture(page, "r210-files-scan-library");
    }

    private static TextView tabWord(View root)
    {
        View tab = root.findViewWithTag("semantic:tabs.0");
        if (!(tab instanceof ViewGroup))
            return null;
        View box = ((ViewGroup) tab).getChildAt(0);
        return box instanceof ViewGroup ? (TextView) ((ViewGroup) box).getChildAt(0) : null;
    }
}
