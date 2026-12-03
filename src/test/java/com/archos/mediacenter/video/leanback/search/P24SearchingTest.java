package com.archos.mediacenter.video.leanback.search;

import android.widget.EditText;
import android.widget.TextView;
import com.archos.mediacenter.video.CustomApplication;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * P24 (owner, 27 Nov: "June" took about 30 seconds with no sign of life): from the first letter Search says
 * "Searching…" beside the loading ring, until the results arrive.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P24SearchingTest {
    @Test
    public void theFirstLetterShowsSearching() {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            EditText query = ReflectionHelpers.getField(search, "query");
            query.setText("J");
            TextView status = ReflectionHelpers.getField(search, "status");
            assertEquals("Searching…", status.getText().toString());
            assertNotNull("with the loading ring", status.getCompoundDrawablesRelative()[0]);
            search.searching(false);
            assertNull("the ring goes once results arrive", status.getCompoundDrawablesRelative()[0]);
        } finally {
            host.pause().stop().destroy();
        }
    }
}
