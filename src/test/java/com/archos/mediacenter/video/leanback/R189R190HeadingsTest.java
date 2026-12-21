package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R189's heading look was replaced by R204 (owner, 17 Dec). R190: in the year list icons go only where they tell
 * items apart.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class R189R190HeadingsTest
{
    /** R204 (owner, 17 Dec) replaces R189's look: see R204HeadingLinesTest. The sentence-case helper stays. */
    @Test
    public void theSentenceCaseHelperKeepsCapitals()
    {
        assertEquals("Shown on TV", SupernovaStyle.sentence("Shown On TV"));
    }
}
