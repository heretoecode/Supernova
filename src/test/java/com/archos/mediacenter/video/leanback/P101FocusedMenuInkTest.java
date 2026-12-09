package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * P101 (owner's video IMG_5836, 5 Dec): in the hero's More menu the focused "Details" looked grey on the white fill.
 * RULES §3: the focused item's text and icon are the ink colour, black. The video's colours can't be trusted (owner,
 * 5 Dec: judge colours from Hold-Home screenshots only), so this checks the menu itself: every focused row of the
 * hero's More menu, text and icon, in ink; white again at rest.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P101FocusedMenuInkTest
{
    @Test
    public void theHeroMenusFocusedRowIsInkTextAndIcon() throws Exception
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        View anchor = new View(activity);
        LibraryItemMenu.Spec spec = new LibraryItemMenu.Spec();
        spec.title = "The Long Field";
        spec.play = () -> { };
        spec.details = () -> { };
        spec.markWatched = () -> { };
        spec.excludeFromHero = () -> { };
        LibraryItemMenu.show(activity, anchor, spec);
        Dialog menu = ShadowDialog.getLatestDialog();
        assertNotNull(menu);
        TextView details = (TextView) find(menu.getWindow().getDecorView(), "Details");
        assertNotNull("the menu has Details", details);
        ViewGroup row = (ViewGroup) details.getParent();
        row.requestFocus();
        assertTrue(row.isFocused());
        assertEquals("black text on the white fill", SupernovaStyle.FOCUS_TEXT, details.getCurrentTextColor());
        ImageView icon = (ImageView) row.getChildAt(0);
        PorterDuffColorFilter ink = new PorterDuffColorFilter(SupernovaStyle.FOCUS_TEXT, PorterDuff.Mode.SRC_IN);
        assertEquals("a black icon too", ink, icon.getColorFilter());
        View play = (View) find(menu.getWindow().getDecorView(), "Play").getParent();
        play.requestFocus();
        assertEquals("white again at rest", 0xFFFFFFFF, details.getCurrentTextColor());
        row.requestFocus();
        PreviewPagesTest.captureMenu(menu, "p101-hero-menu-focused-details");
    }

    private static View find(View view, String words)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().equals(words))
            return view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View found = find(((ViewGroup) view).getChildAt(i), words);
                if (found != null)
                    return found;
            }
        return null;
    }
}
