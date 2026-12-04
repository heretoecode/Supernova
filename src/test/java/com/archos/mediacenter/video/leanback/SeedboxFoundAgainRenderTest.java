package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FolderRelink;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertNotNull;

/**
 * BRIEF_0158_D §1 (owner, 4 Dec 2026): after the self-repair has found the seedbox titles again and tidied the empty
 * folder, Library Care says so once, under Library Health, in plain words.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class SeedboxFoundAgainRenderTest
{
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void libraryCareSaysOnceThatTitlesWereFoundAgain() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        String said = FolderRelink.careLine("Seedbox", 1, 23);
        activity.getSharedPreferences("files_library_care", 0).edit().putString("self_repair_line", said).commit();
        FilesPage page = new FilesPage(activity);
        activity.setContentView(page);
        PageTabs tabs = Review0157RenderTest.find(page, PageTabs.class);
        tabs.select(FilesPage.LIBRARY_CARE);
        page.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 960, 540);
        assertNotNull("The line shows in Library Care", text(page, "Seedbox: an empty folder was tidied up · 23 titles "
                                                                   + "found again"));
        PreviewPagesTest.capture(page, "0158d-library-care-found-again");
    }

    private static TextView text(View view, String words)
    {
        if (view instanceof TextView && words.contentEquals(((TextView) view).getText()))
            return (TextView) view;
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                TextView found = text(group.getChildAt(i), words);
                if (found != null)
                    return found;
            }
        }
        return null;
    }
}
