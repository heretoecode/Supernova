package com.archos.mediacenter.video.leanback.presenter;

import android.app.Application;
import android.net.Uri;
import java.io.File;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * D21 (0.158.12 report: 137 FileNotFoundException on TV Shows posters): a poster whose kept file is gone was asked for
 * again on every bind, and only the first failure was ever recovered. A missing file is known as missing, and once
 * fetched again its replacement is used on every later bind.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D21ArtworkRecoveryTest {
    @Test
    public void aMissingPosterIsReplacedOnEveryLaterBind() throws Exception {
        File gone = new File(RuntimeEnvironment.getApplication().getCacheDir(), "posters/show-gone.jpg");
        Uri missing = Uri.fromFile(gone);
        assertTrue("a kept file that isn't there is known as missing", ArtworkRecovery.missingLocal(missing));
        File fetched = new File(RuntimeEnvironment.getApplication().getCacheDir(), "posters/show-again.jpg");
        fetched.getParentFile().mkdirs();
        assertTrue(fetched.createNewFile() || fetched.isFile());
        Uri again = Uri.fromFile(fetched);
        assertFalse(ArtworkRecovery.missingLocal(again));
        assertEquals("nothing replaced yet", missing, ArtworkRecovery.resolve(missing));
        ArtworkRecovery.remember(missing, again);
        assertEquals("the next bind goes to the fetched copy", again, ArtworkRecovery.resolve(missing));
        assertEquals("and keeps doing so", again, ArtworkRecovery.resolve(missing));
    }

    @Test
    public void webArtworkIsNeverCalledMissing() {
        assertFalse(ArtworkRecovery.missingLocal(Uri.parse("https://image.tmdb.org/t/p/w500/poster.jpg")));
        assertNull(ArtworkRecovery.resolve(null));
    }
}
