package com.archos.mediacenter.video.foundation;

import com.archos.mediacenter.video.about.NovaBase;
import android.app.Application;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.archos.mediacenter.video.BuildConfig;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks that the About activity shows the actual application identity after recreation. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class FoundationAboutActivityTest {
    @Test
    public void classicAboutHostUsesActualIdentityAndSurvivesRecreation() {
        ActivityController<FoundationAboutActivity> controller =
            Robolectric.buildActivity(FoundationAboutActivity.class).setup();
        if (!BuildConfig.FOUNDATION) {
            assertTrue(controller.get().isFinishing());
            return;
        }
        String before = text(controller.get().findViewById(android.R.id.content));
        assertTrue(before.contains("Based on NOVA Video Player " + NovaBase.VERSION));
        assertFalse(before.contains("SUPERNOVA Preview"));
        controller.recreate();
        String after = text(controller.get().findViewById(android.R.id.content));
        assertTrue(after.contains("Based on NOVA Video Player " + NovaBase.VERSION));
        controller.pause().stop().destroy();
    }

    private String text(View view) {
        StringBuilder out = new StringBuilder();
        if (view instanceof TextView)
            out.append(((TextView) view).getText());
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                out.append(text(group.getChildAt(i)));
        }
        return out.toString();
    }
}
