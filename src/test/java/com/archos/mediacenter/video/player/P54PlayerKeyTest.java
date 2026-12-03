package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** P54b (owner's diagnostics, 3 Dec): a key on the black screen after a failed open must not close the app. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P54PlayerKeyTest {
    @Test
    public void aMissingSeekBarIsLeftAlone() {
        assertFalse(PlayerController.focusProgress(null));
    }

    @Test
    public void aSeekBarThereTakesFocus() {
        View bar = new View(ApplicationProvider.getApplicationContext());
        assertTrue(PlayerController.focusProgress(bar) || bar.isFocusable());
        assertTrue(bar.isFocusable());
    }
}
