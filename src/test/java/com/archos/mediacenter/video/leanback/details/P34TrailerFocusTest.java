package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** P34 (owner, 27 Nov): after a trailer, Back returns focus to the card that was played, never to nothing. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class P34TrailerFocusTest {
    @Test
    public void focusComesBackToThePlayedCard() {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            Activity a = host.get();
            boolean[] asked = {false};
            Button played = new Button(a) {
                @Override
                public boolean requestFocus(int direction, android.graphics.Rect previous) {
                    asked[0] = true;
                    return super.requestFocus(direction, previous);
                }
            };
            LinearLayout row = new LinearLayout(a);
            row.addView(played);
            a.setContentView(row);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            asked[0] = false;
            PreviewTrailer.returnFocus(played);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertTrue("Back from the trailer asks the played card for focus", asked[0]);
            PreviewTrailer.returnFocus(null);
        } finally {
            host.pause().stop().destroy();
        }
    }
}
