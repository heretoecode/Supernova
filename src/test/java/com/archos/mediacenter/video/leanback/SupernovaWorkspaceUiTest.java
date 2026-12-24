package com.archos.mediacenter.video.leanback;
import android.app.*;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import org.junit.*;
import org.junit.After;
import org.junit.Before;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** Checks shared workspace geometry, focus, draft handling, provider marks and library health states. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SupernovaWorkspaceUiTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void providerConsumersShareTransparentMarksWithoutOpaqueColourTiles() {
        ImageView icon = new ImageView(RuntimeEnvironment.getApplication());
        PreviewProviderIcons.bind(icon, null, 0, "provider.choice");
        assertNull(icon.getColorFilter());
        assertNotNull(icon.getDrawable());
        PreviewProviderIcons.bind(icon, null, 0, "details.related");
        assertNull(icon.getColorFilter());
        assertNull(icon.getBackground());
    }
}
