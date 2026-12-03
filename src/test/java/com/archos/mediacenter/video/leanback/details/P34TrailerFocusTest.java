package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.os.Looper;
import android.view.View;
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
            LinearLayout row = new LinearLayout(a);
            Button first = new Button(a);
            Button played = new Button(a);
            first.setFocusableInTouchMode(true);
            played.setFocusableInTouchMode(true);
            row.addView(first);
            row.addView(played);
            a.setContentView(row);
            played.requestFocus();
            View cameFrom = a.getCurrentFocus();
            first.requestFocus();
            first.clearFocus();
            PreviewTrailer.returnFocus(cameFrom);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertSame(played, a.getCurrentFocus());
        } finally {
            host.pause().stop().destroy();
        }
    }
}
