package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.os.Looper;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewDialogPushBackTest
{
    @Test
    public void thePanelBehindAListIsDarkenedUntilTheListCloses()
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            Activity activity = host.get();
            activity.setContentView(new FrameLayout(activity));
            Dialog panel = PreviewDialog.choose(activity, "Panel", new String[] {"One", "Two"}, 0, index -> { });
            Dialog list = PreviewDialog.choose(activity, "List", new String[] {"A", "B"}, 0, index -> { });
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            // R82: the shade sits on the panel itself, inside its rounded shape, not on its square window.
            assertNotNull(shade(panel));
            assertNull(shade(list));
            list.dismiss();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertNull(shade(panel));
            panel.dismiss();
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static android.graphics.drawable.Drawable shade(Dialog dialog)
    {
        android.view.View root = dialog.getWindow().getDecorView();
        android.view.View content = root.findViewById(android.R.id.content);
        android.view.View panel = content instanceof android.view.ViewGroup
            && ((android.view.ViewGroup) content).getChildCount() > 0
            ? ((android.view.ViewGroup) content).getChildAt(0) : root;
        return panel.getForeground() != null ? panel.getForeground() : root.getForeground();
    }
}
