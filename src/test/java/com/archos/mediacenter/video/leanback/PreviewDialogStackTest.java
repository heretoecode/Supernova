package com.archos.mediacenter.video.leanback;

import android.app.*;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.util.Collections;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks nested dialog dismissal and restoration of the correct opener's focus. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewDialogStackTest {
    @Test
    @Config(qualifiers = "w960dp-h540dp")
    public void frequencyChoiceUsesItsOpenerAsAnAnchor() {
        ActivityController<Activity> host =
            Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity activity = host.get();
            FrameLayout root = new FrameLayout(activity);
            Button opener = new Button(activity);
            opener.setFocusableInTouchMode(true);
            FrameLayout.LayoutParams size = new FrameLayout.LayoutParams(180, 50);
            size.leftMargin = 500;
            size.topMargin = 100;
            root.addView(opener, size);
            activity.setContentView(root);
            root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 960, 540);
            opener.requestFocus();
            Shadows.shadowOf(activity).setCurrentFocus(opener);
            Dialog choice = PreviewDialog.choose(activity, "Frequency",
                new String[] {
                    "15 minutes", "30 minutes", "1 hour", "6 hours", "24 hours"
                }, 2, n -> {
                });
            WindowManager.LayoutParams position = choice.getWindow().getAttributes();
            assertEquals(Gravity.TOP | Gravity.LEFT, position.gravity);
            assertTrue(position.x > 0);
            assertTrue(position.y >= 0);
            View selected = choice.getWindow().getDecorView().findViewWithTag("preview-check:2");
            assertEquals(View.VISIBLE, selected.getVisibility());
            choice.dismiss();
            assertTrue(opener.hasFocus());
        } finally {
            host.pause().stop().destroy();
        }
    }

    /**
     * #337: the row a menu was opened from is gone as the menu closes. Its rows share one tag, so the remote went to
     * the page's first row, or to the top bar; now the row that took its place has it, and at the end the last one.
     */
    @Test
    public void theRowThatTookItsPlaceHasTheRemote() {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            assertEquals("row 3", afterRemoving(host.get(), 2));
            assertEquals("row 3", afterRemoving(host.get(), 4));
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static String afterRemoving(Activity activity, int row) {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < 5; i++) {
            Button one = new Button(activity);
            one.setText("row " + i);
            one.setTag("files.row");
            one.setFocusableInTouchMode(true);
            page.addView(one, new LinearLayout.LayoutParams(400, 60));
        }
        activity.setContentView(page);
        settle();
        View opener = page.getChildAt(row);
        opener.requestFocus();
        Shadows.shadowOf(activity).setCurrentFocus(opener);
        Dialog menu = PreviewDialog.choose(activity, "Menu", new String[] {"Remove", "Keep"}, 0, n -> {
        });
        settle();
        page.removeView(opener);
        settle();
        menu.dismiss();
        settle();
        return ((TextView)page.findFocus()).getText().toString();
    }

    private static void settle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    /** R321: a folder whose name begins as a heading does couldn't be pressed. */
    @Test
    public void aNameThatBeginsLikeAHeadingIsStillARow() {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            int[] pressed = {-1};
            String[] rows = {"\u2014 Media Drive", PreviewDialog.name("\u2014 Extras"),
                             PreviewDialog.name("\u2139 Read me"), PreviewDialog.name("Films\tand more")};
            Dialog list = PreviewDialog.choose(host.get(), "Folders", rows, 1, index -> pressed[0] = index);
            View all = list.getWindow().getDecorView();
            assertFalse("a heading", all.findViewWithTag(0).isFocusable());
            for (int row = 1; row < rows.length; row++) {
                assertTrue(rows[row], all.findViewWithTag(row).isFocusable());
            }
            TextView third = all.findViewWithTag("preview-label:3");
            assertEquals("no second column", "Films and more", third.getText().toString());
            all.findViewWithTag(1).performClick();
            assertEquals(1, pressed[0]);
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void anAnswerForAPageThatHasGoneIsNotShown() {
        ActivityController<Activity> host =
            Robolectric.buildActivity(Activity.class).setup().visible();
        Activity activity = host.get();
        FloatingPanel panel = new FloatingPanel(activity, "Late");
        panel.toggle("late.row", "check", "A row", null, true, on -> {
        });
        activity.finish();
        panel.show(null);
        assertFalse("closing already", panel.dialog.isShowing());
        assertFalse(UndoNotice.show(activity, "film", "Too late", () -> {
        }).isShowing());
        host.pause().stop().destroy();
        Dialog read = PreviewDialog.read(activity, "Films", "This folder doesn't answer.");
        assertFalse("and gone", read.isShowing());
        assertNull(PreviewDialog.top(activity));
    }

    @Test
    public void childBackRestoresMoreRowThenParentBackRestoresHero() {
        ActivityController<Activity> host =
            Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity activity = host.get();
            Button hero = new Button(activity);
            hero.setText("More");
            hero.setFocusableInTouchMode(true);
            Button other = new Button(activity);
            other.setText("Other");
            other.setFocusableInTouchMode(true);
            LinearLayout controls = new LinearLayout(activity);
            controls.addView(hero);
            controls.addView(other);
            activity.setContentView(controls);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            hero.requestFocus();
            // ShadowActivity stubs getCurrentFocus with an explicitly supplied field.
            Shadows.shadowOf(activity).setCurrentFocus(hero);
            assertTrue(hero.hasFocus());
            Dialog parent = PreviewDialog.choose(activity, "More", new String[] {
                "Versions", "Artwork"
            }, 0,
                Collections.emptySet(), false, n -> {
                });
            other.requestFocus();
            assertFalse(hero.hasFocus());
            View opener = (View) parent.getWindow().getDecorView().findViewWithTag("preview-label:1").getParent();
            assertTrue(opener.requestFocus());
            Dialog child = PreviewDialog.read(activity, "Artwork", "Fixture");
            child.dismiss();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertTrue(parent.isShowing());
            assertSame(opener, parent.getCurrentFocus());
            parent.dismiss();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertSame(hero, activity.getCurrentFocus());
            assertTrue(hero.hasFocus());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void rebuiltOpenerRestoresSemanticPeerInSameWindow() {
        ActivityController<Activity> host =
            Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity activity = host.get();
            activity.setContentView(new FrameLayout(activity));
            Dialog parent = PreviewDialog.create(activity);
            LinearLayout panel = new LinearLayout(activity);
            Button opener = new Button(activity);
            opener.setTag("semantic:child");
            opener.setFocusableInTouchMode(true);
            panel.addView(opener);
            parent.setContentView(panel);
            parent.show();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            opener.requestFocus();
            assertSame(opener, parent.getCurrentFocus());
            Dialog child = PreviewDialog.read(activity, "Edit", "Fixture");
            panel.removeAllViews();
            Button replacement = new Button(activity);
            replacement.setTag("semantic:child");
            replacement.setFocusableInTouchMode(true);
            panel.addView(replacement);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            child.dismiss();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertSame(replacement, parent.getCurrentFocus());
            parent.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void dismissingCoveredParentDoesNotStealChildFocus() {
        ActivityController<Activity> host =
            Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity activity = host.get();
            Button hero = new Button(activity);
            hero.setFocusableInTouchMode(true);
            activity.setContentView(hero);
            hero.requestFocus();
            Dialog parent = PreviewDialog.choose(activity, "More", new String[] {
                "Artwork"
            }, 0, n -> {
            });
            Dialog child = PreviewDialog.read(activity, "Artwork", "Fixture");
            View focused = child.getCurrentFocus();
            parent.dismiss();
            assertTrue(child.isShowing());
            assertSame(focused, child.getCurrentFocus());
            child.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }
}
