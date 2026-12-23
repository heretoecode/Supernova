package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.view.View;
import android.widget.TextView;

import androidx.leanback.widget.Action;
import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.leanback.details.VideoActionAdapter;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.UserSwitchAccess;
import com.archos.mediacenter.video.transfers.FollowedSeries;
import com.archos.mediacenter.video.transfers.TransferScenes;
import com.archos.mediacenter.video.transfers.Transfers;
import com.archos.mediascraper.ShowTags;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/** Details › More on a series: "Bring new episodes to this device" (TRANSFERS.md, `transfers-v6/tv/07`). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SeriesCopiesTest
{
    private static final long HARBOUR = 500;
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private Transfers queue;
    private ActivityController<TopNavigationTest.Host> host;
    private TopNavigation nav;
    private PreviewMoviePage page;

    @Before public void open() throws Exception
    {
        queue = TransferScenes.empty(RuntimeEnvironment.getApplication(), folder.getRoot());
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After public void close()
    {
        host.pause().stop().destroy();
        TransferScenes.none();
    }

    private void series(long online) throws Exception
    {
        ArrayObjectAdapter actions = new ArrayObjectAdapter();
        actions.add(new Action(VideoActionAdapter.ACTION_RESUME, "Resume"));
        actions.add(new Action(VideoActionAdapter.ACTION_MARK_AS_WATCHED, "Mark Watched"));
        actions.add(new Action(VideoActionAdapter.ACTION_UNINDEX, "Remove From Library"));
        page = new PreviewMoviePage(host.get(), () -> actions, a -> { }, () -> { }, uri -> { });
        nav = new TopNavigation(host.get(), page, i -> { }, page::atTop);
        nav.selectTab(2);
        host.get().setContentView(nav);
        page.bindShow(new Tvshow(8, "Harbour Lights", null, 1, 6, 0, "/fixture"), () -> { });
        ShowTags tags = new ShowTags();
        tags.setTitle("Harbour Lights");
        tags.setOnlineId(online);
        PreviewLibraryLoader.Entry entry = new PreviewLibraryLoader.Entry(
            new Tvshow(8, "Harbour Lights", null, 1, 6, 0, "/fixture"), 1, 8, "Drama");
        entry.onlineId = online;
        PreviewLibraryLoader.Snapshot snapshot = new PreviewLibraryLoader.Snapshot();
        snapshot.shows.add(entry);
        page.setSnapshot(snapshot);
        Review01572FilesTest.settle(nav);
    }

    private Dialog more() throws Exception
    {
        View more = page.findViewWithTag("action:More");
        assertNotNull(more);
        more.requestFocus();
        more.performClick();
        Review01572FilesTest.settle(nav);
        return ShadowDialog.getLatestDialog();
    }

    private static List<String> rows(Dialog menu)
    {
        List<String> rows = new ArrayList<>();
        for (int index = 0; index < 40; index++)
        {
            View label = menu.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
            View second = menu.getWindow().getDecorView().findViewWithTag("preview-second:" + index);
            if (label instanceof TextView)
            {
                rows.add(((TextView) label).getText().toString());
            }
            if (second instanceof TextView)
            {
                rows.add(((TextView) second).getText().toString());
            }
        }
        return rows;
    }

    private static void press(Dialog menu, String words)
    {
        for (int index = 0; index < 40; index++)
        {
            View label = menu.getWindow().getDecorView().findViewWithTag("preview-label:" + index);
            if (label instanceof TextView && ((TextView) label).getText().toString().startsWith(words))
            {
                View row = (View) label.getParent();
                while (!row.isClickable())
                {
                    row = (View) row.getParent();
                }
                row.requestFocus();
                row.performClick();
                return;
            }
        }
        throw new AssertionError(words + " isn't in " + rows(menu));
    }

    /** R329: Guest changes nothing. */
    @Test public void guestCannotBringASeriesHere() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        People.reread();
        UserSwitchAccess.now(app, People.of(app).guest().id);
        try
        {
            series(HARBOUR);
            press(more(), "Bring new episodes");
            assertFalse("nothing is copied here for Guest", queue.follows(HARBOUR));
            assertNotNull(host.get().findViewById(android.R.id.content).findViewWithTag("guest.notice"));
        }
        finally
        {
            UserSwitchAccess.now(app, Person.FIRST);
            People.reread();
        }
    }

    @Test public void theRowIsFirstUnderFilesAndMediaAndSaysWhatItDoes() throws Exception
    {
        series(HARBOUR);
        Dialog menu = more();
        String all = String.join("|", rows(menu));
        assertTrue(all, all.contains("Bring new episodes to this device"));
        assertTrue(all, all.contains("Each new episode is copied and checked"));
        Review01572FilesTest.saveWithMenu(nav, "transfers-07-details-more");
    }

    @Test public void itFlipsOnceTheSeriesIsFollowedAndCanBeUndone() throws Exception
    {
        FollowedSeries following = new FollowedSeries(HARBOUR, "Harbour Lights", "");
        queue.follow(following);
        series(HARBOUR);
        Dialog menu = more();
        String all = String.join("|", rows(menu));
        assertFalse(all, all.contains("Bring new episodes"));
        press(menu, "Stop bringing new episodes");
        Review01572FilesTest.settle(nav);
        assertEquals(List.of(), queue.followed());
        View undo = ShadowDialog.getLatestDialog().getWindow().getDecorView().findViewWithTag("undo.notice.undo");
        assertNotNull("the notice offers Undo", undo);
        undo.performClick();
        Review01572FilesTest.settle(nav);
        assertTrue(queue.follows(HARBOUR));
    }

    @Test public void aSeriesWithNoMatchIsNotOffered() throws Exception
    {
        series(0);
        String all = String.join("|", rows(more()));
        assertFalse(all, all.contains("new episodes"));
    }
}
