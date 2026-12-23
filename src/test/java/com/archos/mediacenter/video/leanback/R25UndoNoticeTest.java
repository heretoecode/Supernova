package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.view.View;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * R25 (owner, 0.158.20 walkthrough): with a long title the Undo notice cut "Reset watch status" in half. Proof: a
 * 60-character title leaves every button whole, keeps "removed from Continue Watching" whole, shortens only the title
 * with "…", and the notice stays inside 90% of the screen width.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R25UndoNoticeTest {
    static final String TITLE = "The Extraordinarily Long Adventures of Somebody Quite Ordinary";

    @Test
    public void splitKeepsTheEndingWhole() {
        String[] parts = UndoNotice.split("Film 1 removed from Continue Watching");
        assertEquals("Film 1", parts[0]);
        assertEquals(" removed from Continue Watching", parts[1]);
        assertEquals("Plain words", UndoNotice.split("Plain words")[0]);
        assertEquals("", UndoNotice.split("Plain words")[1]);
    }

    @Test
    public void longTitleLeavesEveryButtonWhole() throws Exception {
        assertTrue("the title is at least 60 characters", TITLE.length() >= 60);
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            Dialog notice = UndoNotice.offering(host.get(), "film", TITLE + " removed from Continue Watching", () -> {
            }, "Reset watch status", "check", () -> {
            });
            View decor = notice.getWindow().getDecorView();
            decor.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.AT_MOST),
                          View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.AT_MOST));
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            View line = decor.findViewWithTag("undo.notice");
            TextView title = decor.findViewWithTag("undo.notice.title");
            TextView ending = decor.findViewWithTag("undo.notice.ending");
            TextView understood = decor.findViewWithTag("undo.notice.understood");
            TextView undo = decor.findViewWithTag("undo.notice.undo");
            TextView second = decor.findViewWithTag("undo.notice.second");
            assertTrue("inside 90% of the screen: " + line.getWidth(), line.getWidth() <= 864);
            assertWhole(understood, line);
            assertWhole(undo, line);
            assertWhole(second, line);
            assertWhole(ending, line);
            assertEquals(" removed from Continue Watching", ending.getText().toString());
            assertNotNull(title.getLayout());
            assertTrue("the title is shortened with …", title.getLayout().getEllipsisCount(0) > 0);
            PreviewPagesTest.capture(decor, "r25-undo-notice-long-title");
            notice.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }

    static void assertWhole(TextView view, View line) {
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        TextView copy = new TextView(view.getContext());
        copy.setText(view.getText());
        copy.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, view.getTextSize());
        copy.setTypeface(view.getTypeface());
        copy.setLetterSpacing(view.getLetterSpacing());
        copy.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), view.getPaddingBottom());
        copy.setCompoundDrawables(view.getCompoundDrawables()[0], null, null, null);
        copy.setCompoundDrawablePadding(view.getCompoundDrawablePadding());
        copy.setSingleLine(true);
        copy.measure(free, free);
        assertTrue(view.getText() + " is whole: " + view.getWidth() + " of " + copy.getMeasuredWidth(),
                   view.getWidth() >= copy.getMeasuredWidth());
        if (view.getLayout() != null) {
            assertEquals(view.getText() + " is not cut", 0, view.getLayout().getEllipsisCount(0));
        }
        assertTrue(view.getText() + " ends inside the notice", view.getRight() <= line.getWidth());
    }
}
