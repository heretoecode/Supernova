package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.widget.ImageView;
import android.widget.TextView;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** R223 (owner, 18 Dec): Details' subtitles panel said "fre" with a globe; now "French" with its flag. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class R223LanguageNamesTest
{
    @Test
    public void threeLetterCodesAreNamedInWords()
    {
        assertEquals("French", SharedMetadata.languageName("fre"));
        assertEquals("French", SharedMetadata.languageName("fra"));
        assertEquals("German", SharedMetadata.languageName("ger"));
        assertEquals("Dutch", SharedMetadata.languageName("dut"));
        assertEquals("English", SharedMetadata.languageName("eng"));
        assertEquals("fr", PreviewLanguageIcon.twoLetter("fre"));
    }

    @Test
    public void aLanguageRowShowsItsFlag()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FloatingPanel panel = new FloatingPanel(activity, "Subtitles");
        TextView value = panel.opener("subtitles.builtin:French", "language", "French", "In the file", () -> {
        });
        FloatingPanel.flag(value, "fre");
        View mark = ((View) value.getParent()).findViewWithTag("icon");
        assertTrue(mark instanceof ImageView);
        assertTrue("a flag, not the globe", ((ImageView) mark).getDrawable() instanceof PreviewLanguageIcon);
    }
}
