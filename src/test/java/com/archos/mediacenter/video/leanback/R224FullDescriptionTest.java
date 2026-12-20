package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Activity;
import android.app.Dialog;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R224 (owner, 18 Dec; option 1): Full description has a heading (the title, then its facts in the soft label colour)
 * and the text at 28 px on 46 px lines, in a box about 960 px wide (1080p). Made-up title and text.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R224FullDescriptionTest
{
    @Test
    public void theBoxHasAHeadingAndEasyLines() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog dialog = PreviewDialog.readDescription(host, "The Long Tide", "12 · 2024 · 1 h 55 min · Drama",
            "A lighthouse keeper on a made-up island finds a ship's log that describes the storms of the next ten"
            + " years, one page at a time. Each storm arrives exactly as written, until the last page is torn out.");
        TextView title = dialog.getWindow().getDecorView().findViewWithTag("description.title");
        TextView facts = dialog.getWindow().getDecorView().findViewWithTag("description.facts");
        TextView text = dialog.getWindow().getDecorView().findViewWithTag("description.text");
        assertNotNull(title);
        assertNotNull(facts);
        assertEquals(0xFFC9D3E6, facts.getCurrentTextColor());
        float scale = host.getResources().getDisplayMetrics().widthPixels / 1920f;
        assertEquals("28 px text", 28 * scale, text.getTextSize(), 1);
        assertEquals("46 px lines", 46 * scale, text.getLineHeight(), 1.5f);
        assertEquals("about 960 px wide", 960 * scale, dialog.getWindow().getAttributes().width, 2);
        android.view.View box = ((android.view.ViewGroup) dialog.getWindow().getDecorView()
            .findViewById(android.R.id.content)).getChildAt(0);
        int width = dialog.getWindow().getAttributes().width;
        box.measure(android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
        box.layout(0, 0, width, box.getMeasuredHeight());
        PreviewPagesTest.capture(box, "r224-full-description");
        dialog.dismiss();
    }
}
