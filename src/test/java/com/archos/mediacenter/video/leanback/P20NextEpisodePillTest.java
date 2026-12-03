package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.graphics.Paint;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** P20 (owner, 27 Nov): "New episode every Sunday" sits on the pill's middle line, not off to one side. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class P20NextEpisodePillTest {
    @Test
    public void theWordsAreCentredInThePill() {
        TextView label = NextEpisodeLabel.create(RuntimeEnvironment.getApplication());
        label.setText("New episode every Sunday");
        label.setVisibility(View.VISIBLE);
        int height = Math.round(NextEpisodeLabel.LABEL_DP
                                * RuntimeEnvironment.getApplication().getResources().getDisplayMetrics().density);
        label.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        label.layout(0, 0, label.getMeasuredWidth(), height);
        assertFalse("no font padding pushes the words off centre", label.getIncludeFontPadding());
        Paint.FontMetrics metrics = label.getPaint().getFontMetrics();
        // The baseline inside the view: the centring offset (total padding top) plus the line's own baseline.
        float baseline = label.getTotalPaddingTop() + label.getLayout().getLineBaseline(0);
        float glyphTop = baseline + metrics.ascent;
        float glyphBottom = baseline + metrics.descent;
        float middle = (glyphTop + glyphBottom) / 2f;
        assertEquals("the words' middle is the pill's middle", height / 2f, middle, 1.5f);
    }
}
