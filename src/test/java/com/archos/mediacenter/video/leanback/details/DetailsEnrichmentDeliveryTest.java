package com.archos.mediacenter.video.leanback.details;
import android.app.Application;
import android.os.SystemClock;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;
/** Checks Details enrichment merges current sections and rejects obsolete title deliveries. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class DetailsEnrichmentDeliveryTest {
    @Test
    public void firstColdDeliveryDoesNotRequireAnExistingOptionalPackage() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {});
            host.get().setContentView(page);
            PreviewDetailsData.Result incoming = new PreviewDetailsData.Result();
            incoming.details = new JSONObject("{title:'Current',overview:'Known synopsis'}");
            ReflectionHelpers.callInstanceMethod(page, "applyEnrichment",
                ReflectionHelpers.ClassParameter.from(PreviewDetailsData.Result.class, incoming),
                ReflectionHelpers.ClassParameter.from(int.class, 0));
            PreviewDetailsData.Result actual = ReflectionHelpers.getField(page, "enrichment");
            assertEquals("Current", actual.details.getString("title"));
            assertTrue(actual.extras.isEmpty());
            assertTrue(actual.related.isEmpty());
        } finally {
            host.pause().stop().destroy();
        }
    }
    @Test
    public void sameFrameSectionsMergeAndObsoleteTitleCannotOverwriteThem() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page =
                new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {});
            host.get().setContentView(page);
            PreviewDetailsData.Result first = new PreviewDetailsData.Result();
            first.details = new JSONObject("{title:'Current'}");
            PreviewDetailsData.Result second = new PreviewDetailsData.Result();
            second.credits = new JSONObject("{cast:[]}");
            enqueue(page, first, 0);
            enqueue(page, second, 0);
            PreviewDetailsData.Result pending = ReflectionHelpers.getField(page, "pendingEnrichment");
            assertEquals("Current", pending.details.getString("title"));
            assertNotNull(pending.credits);
            assertNull(ReflectionHelpers.getField(page, "enrichment"));
            PreviewDetailsData.Result old = new PreviewDetailsData.Result();
            old.details = new JSONObject("{title:'Old'}");
            enqueue(page, old, -1);
            pending = ReflectionHelpers.getField(page, "pendingEnrichment");
            assertEquals("Current", pending.details.getString("title"));
            host.pause().stop().destroy();
            assertNull(ReflectionHelpers.getField(page, "pendingEnrichment"));
        } finally {
            if (!host.get().isDestroyed())
                host.pause().stop().destroy();
        }
    }
    /** R430: the facts first and the extras later, as they come: the remote waits on Extras until those are in. */
    @Test
    public void aTabWaitsForItsOwnHelping() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {});
        host.get().setContentView(page);
        ReflectionHelpers.setField(page, "openedAt", SystemClock.elapsedRealtime());
        ReflectionHelpers.callInstanceMethod(page, "rebuildTabs");
        page.findViewWithTag("section:Extras").requestFocus();
        PreviewDetailsData.Result facts = new PreviewDetailsData.Result();
        facts.details = new JSONObject("{title:'Lantern Bay'}");
        facts.credits = new JSONObject("{cast:[]}");
        apply(page, facts);
        ReflectionHelpers.callInstanceMethod(page, "rebuildTabs");
        assertEquals("the facts alone take no tab away", "section:Extras", page.findFocus().getTag());
        assertNotNull(page.findViewWithTag("section:More Like This"));
        PreviewDetailsData.Result none = new PreviewDetailsData.Result();
        none.extrasLoaded = true;
        apply(page, none);
        assertNull("no extras, no tab", page.findViewWithTag("section:Extras"));
        assertNotNull("still coming", page.findViewWithTag("section:More Like This"));
        host.pause().stop().destroy();
    }

    private void apply(PreviewMoviePage page, PreviewDetailsData.Result result)
    {
        ReflectionHelpers.callInstanceMethod(page, "applyEnrichment",
            ReflectionHelpers.ClassParameter.from(PreviewDetailsData.Result.class, result),
            ReflectionHelpers.ClassParameter.from(int.class, 0));
    }

    private void enqueue(PreviewMoviePage page, PreviewDetailsData.Result result, int generation) {
        ReflectionHelpers.callInstanceMethod(page, "enqueueEnrichment",
            ReflectionHelpers.ClassParameter.from(PreviewDetailsData.Result.class, result),
            ReflectionHelpers.ClassParameter.from(int.class, generation));
    }
}
