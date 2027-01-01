package com.archos.mediacenter.video.leanback;
import android.view.*;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.mediacenter.video.CustomApplication;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * R2 (BRIEF_0158_C item 12; owner 19 Nov, 27 Nov, 2 Dec): on the own library page a solid bar sat under the top bar
 * when scrolling. TopNavigation decided once, in its constructor, whether the page runs behind the bar, before the
 * own page's PreviewPages existed, and only looked through FrameLayouts. The own page's stage must be laid out from
 * y = 0 with the bar's inset on its PreviewPages, exactly like Movies.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R2OwnPageTopBarTest {
    @Before
    public void offline() {
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .remove(CustomLibraryPage.KEY)
            .commit();
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void ownPageRunsBehindTheTopBarLikeMovies() throws Exception {
        CustomLibraryPage page = new CustomLibraryPage();
        page.name = "Documentaries";
        assertTrue(page.save(RuntimeEnvironment.getApplication()));
        var host = Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible();
        try {
            View root = host.get().findViewById(android.R.id.content);
            PreviewPagesTest.layout(root);
            TopNavigation navigation = ReflectionHelpers.getField(host.get(), "navigation");
            Object workspace = ReflectionHelpers.getField(host.get(), "workspace");
            PreviewPages pages = ReflectionHelpers.getField(workspace, "sharedLibrary");
            int barHeight = navigation.getChildAt(0).getHeight();
            assertTrue("the top bar has a height", barHeight > 0);
            assertTrue("the own page scrolls behind the bar",
                       (boolean)ReflectionHelpers.getField(navigation, "scrollingContent"));
            int[] at = new int[2];
            pages.getLocationInWindow(at);
            int[] rootAt = new int[2];
            root.getLocationInWindow(rootAt);
            assertEquals("the own page's stage starts at the top of the screen, not under a solid bar",
                         rootAt[1], at[1]);
            RecyclerView list = (RecyclerView)pages.getChildAt(0);
            assertTrue("the bar's inset sits on the page's list (" + list.getPaddingTop() + " < " + barHeight + ")",
                       list.getPaddingTop() >= barHeight);
            assertFalse("the list does not clip its padding, so scrolled cards travel behind the bar",
                        list.getClipToPadding());
            list.scrollBy(0, Math.round(200 * root.getResources().getDisplayMetrics().density));
            PreviewPagesTest.layout(root);
            PreviewPagesTest.capture(root, "r2-own-page-scrolled");
            // Rebuilding the content (Customise page, delete, undo) keeps it behind the bar.
            ReflectionHelpers.callInstanceMethod(workspace, "render");
            PreviewPagesTest.layout(root);
            pages.getLocationInWindow(at);
            assertEquals("still from the top after the page is rebuilt", rootAt[1], at[1]);
            assertTrue(((RecyclerView)pages.getChildAt(0)).getPaddingTop() >= barHeight);
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** R491 (#420, RULES §16): Back closed your own page and the one before it stood there, out of the blue. */
    @Test
    public void backGoesToThePagesNameAndOnlyFromThereAway() throws Exception {
        CustomLibraryPage page = new CustomLibraryPage();
        page.name = "Documentaries";
        assertTrue(page.save(RuntimeEnvironment.getApplication()));
        var host = Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible();
        try {
            View root = host.get().findViewById(android.R.id.content);
            PreviewPagesTest.layout(root);
            TopNavigation navigation = ReflectionHelpers.getField(host.get(), "navigation");
            Object workspace = ReflectionHelpers.getField(host.get(), "workspace");
            PreviewPages pages = ReflectionHelpers.getField(workspace, "sharedLibrary");
            pages.focusFromNavigation();
            assertTrue("the remote is on the page", pages.hasFocus());
            host.get().getOnBackPressedDispatcher().onBackPressed();
            assertFalse("the page stays", host.get().isFinishing());
            assertFalse(pages.hasFocus());
            assertEquals("Documentaries", String.valueOf(((TextView)navigation.findFocus()).getText()));
            host.get().getOnBackPressedDispatcher().onBackPressed();
            assertTrue("from its name Back leaves", host.get().isFinishing());
            // The page that stands there then has the remote, not the name it was sent from.
            TextView own = ReflectionHelpers.<TextView[]>getField(navigation, "tabs")[TopNavigation.OWN];
            navigation.selectTab(2);
            assertTrue(own.requestFocus());
            navigation.standOnTheOpenPage();
            assertEquals("TV Shows", String.valueOf(((TextView)navigation.findFocus()).getText()));
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** The Movies structure (PreviewPages straight in a FrameLayout) for the side-by-side render. */
    @Test
    public void moviesStructureRendersScrolledForComparison() throws Exception {
        var host = Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible();
        try {
            FrameLayout holder = new FrameLayout(host.get());
            PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(movies, new FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, movies::atTop);
            host.get().setContentView(navigation);
            movies.setTab(1);
            PreviewPagesTest.layout(navigation);
            int[] at = new int[2];
            movies.getLocationInWindow(at);
            int[] navAt = new int[2];
            navigation.getLocationInWindow(navAt);
            assertEquals("Movies starts at the top of the screen", navAt[1], at[1]);
            ((RecyclerView)movies.getChildAt(0)).scrollBy(0, 400);
            PreviewPagesTest.layout(navigation);
            PreviewPagesTest.capture(navigation, "r2-movies-scrolled");
        } finally {
            host.pause().stop().destroy();
        }
    }
}
