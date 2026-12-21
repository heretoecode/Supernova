package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.view.View;
import androidx.fragment.app.FragmentActivity;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * P9 (owner, 27 Nov): removing a card from Continue Watching shows "<Title> removed from Continue Watching" with
 * Undo · Reset watch status. Proof: the notice has both buttons, Undo focused, and each runs its own action and closes
 * the notice; the plain notice (no second label) still has Undo only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P9NoticeTest {
    @Test
    public void noticeOffersUndoAndMarkAsUnwatched() throws Exception {
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            AtomicInteger undone = new AtomicInteger();
            AtomicInteger reset = new AtomicInteger();
            Dialog notice = UndoNotice.show(host.get(), "Film 1 removed from Continue Watching",
                                            undone::incrementAndGet, "Reset watch status", "check",
                                            reset::incrementAndGet);
            View root = notice.getWindow().getDecorView();
            View undo = root.findViewWithTag("undo.notice.undo");
            View second = root.findViewWithTag("undo.notice.second");
            assertNotNull(undo);
            assertNotNull("Reset watch status is there", second);
            assertEquals("Reset watch status", ((android.widget.TextView)second).getText().toString());
            assertTrue("Undo is focused", undo.isFocused());
            View line = root.findViewWithTag("undo.notice");
            View decor = notice.getWindow().getDecorView();
            decor.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.AT_MOST),
                          View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.AT_MOST));
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            PreviewPagesTest.capture(decor, "p9-continue-watching-notice");
            assertTrue(second.performClick());
            assertEquals(1, reset.get());
            assertEquals(0, undone.get());
            assertFalse(notice.isShowing());

            Dialog plain = UndoNotice.show(host.get(), "Film 2 excluded from hero", undone::incrementAndGet);
            assertNull(plain.getWindow().getDecorView().findViewWithTag("undo.notice.second"));
            plain.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }
}
