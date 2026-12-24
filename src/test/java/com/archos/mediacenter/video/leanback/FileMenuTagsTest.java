package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.archos.mediacenter.video.people.People;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.util.List;

/** R330: Tags belong to a title, so a file that is matched to none has no row for them (USERS_TAGS.md). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class FileMenuTagsTest
{
    private static final String MATCHED = "Quiet Shore (2021).mkv";
    private static final String UNMATCHED = "holiday-0043.mkv";
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private ActivityController<TopNavigationTest.Host> host;
    private FolderBrowser browser;

    @Before
    public void aFolderOfTwo() throws Exception
    {
        People.reread();
        File matched = folder.newFile(MATCHED);
        File unmatched = folder.newFile(UNMATCHED);
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        browser = new FolderBrowser(host.get(), (file, inLibrary) -> {
        }, () -> {
        });
        browser.setLibrary(List.of(
            new Movie(1, matched.getPath(), "Quiet Shore", 1, "A film.", 2021, 7, "", null, 100000, 0, 0, 0, false,
                      false, false, false, 1, 77, 1920, 1080, null, null, null, null, 0, 1, 1000, 0),
            new Video(2, unmatched.getPath(), UNMATCHED, null, 100000, 0, 0, 0, false, false, false, false, 0, 1000)));
        host.get().setContentView(browser);
        browser.start(android.net.Uri.fromFile(folder.getRoot()), "Holiday stick");
        long until = System.currentTimeMillis() + 60_000;
        while (browser.findViewWithTag(FolderBrowser.itemTag(UNMATCHED)) == null
               && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            Review01572FilesTest.settle(browser);
        }
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private boolean menuSays(String file, String words)
    {
        View row = browser.findViewWithTag(FolderBrowser.itemTag(file));
        assertNotNull(file, row);
        row.requestFocus();
        assertTrue(row.performLongClick());
        Review01572FilesTest.settle(browser);
        View menu = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        assertNotNull(file + " is in the library", Review0158Fixture.anyText(menu, "Fix match"));
        boolean said = Review0158Fixture.anyText(menu, words) != null;
        ShadowDialog.getLatestDialog().dismiss();
        return said;
    }

    @Test
    public void onlyAFileMatchedToATitleHasTags()
    {
        assertTrue("a film", menuSays(MATCHED, "Tags"));
        assertFalse("a file nobody has matched", menuSays(UNMATCHED, "Tags"));
    }
}
