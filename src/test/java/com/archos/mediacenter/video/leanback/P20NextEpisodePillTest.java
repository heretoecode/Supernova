package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** P20 (owner, 27 Nov): "New episode every Sunday" sits on the pill's middle line, not off to one side. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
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
        android.graphics.Bitmap bitmap =
            android.graphics.Bitmap.createBitmap(label.getWidth(), height, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        canvas.drawColor(android.graphics.Color.BLACK);
        label.setBackground(null);
        label.setShadowLayer(0, 0, 0, 0);
        label.draw(canvas);
        int top = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++)
            for (int x = 0; x < bitmap.getWidth(); x++)
                if (android.graphics.Color.red(bitmap.getPixel(x, y)) > 128) {
                    if (top < 0)
                        top = y;
                    bottom = y;
                    break;
                }
        assertTrue("the words are drawn", top >= 0);
        assertEquals("the drawn words sit on the pill's middle line", (height - 1) / 2f, (top + bottom) / 2f, 2.5f);
    }

    /**
     * RULES §14d: the pill sits 22 px (at 1080p) above the title's visible top, not above its padded box. The name is
     * drawn at the foot of a tall box; the gap is measured from the pill's foot to the first drawn row of the name.
     */
    @Test
    public void thePillSits22pxAboveTheVisibleTitle() throws Exception {
        android.content.Context c = RuntimeEnvironment.getApplication();
        android.widget.FrameLayout card = new android.widget.FrameLayout(c);
        HeroText block = new HeroText(c, card);
        TextView label = NextEpisodeLabel.create(c);
        label.setText("New episode every Sunday");
        label.setVisibility(View.VISIBLE);
        label.setBackground(null);
        label.setTextColor(android.graphics.Color.BLACK);
        float density = c.getResources().getDisplayMetrics().density;
        block.label(label, Math.round(NextEpisodeLabel.LABEL_DP * density));
        TextView title = new TextView(c);
        title.setText("Fixture Title");
        title.setTextSize(34);
        title.setTextColor(android.graphics.Color.WHITE);
        title.setIncludeFontPadding(false);
        title.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.START);
        int box = Math.round(120 * density);
        block.logo(title, Math.round(430 * density), box);
        int width = Math.round(960 * density);
        int height = Math.round(410 * density);
        for (int pass = 0; pass < 3; pass++) {
            card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            card.layout(0, 0, width, height);
            block.copy.getViewTreeObserver().dispatchOnPreDraw();
        }
        assertTrue("the name has a box (" + title.getWidth() + " x " + title.getHeight() + ")",
                   title.getWidth() > 0 && title.getHeight() > 0);
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(
            title.getWidth(), title.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
        title.draw(new android.graphics.Canvas(bitmap));
        int inside = -1;
        for (int y = 0; y < bitmap.getHeight() && inside < 0; y++)
            for (int x = 0; x < bitmap.getWidth(); x++)
                if (android.graphics.Color.alpha(bitmap.getPixel(x, y)) > 128) {
                    inside = y;
                    break;
                }
        int[] origin = new int[2];
        card.getLocationInWindow(origin);
        int[] at = new int[2];
        title.getLocationInWindow(at);
        int drawnTop = inside < 0 ? -1 : at[1] - origin[1] + inside;
        assertTrue("the name is drawn", drawnTop >= 0);
        int[] labelAt = new int[2];
        label.getLocationInWindow(labelAt);
        int labelFoot = labelAt[1] - origin[1] + label.getHeight();
        float expected = 22 / 2f * density;
        android.widget.LinearLayout.LayoutParams labelSize =
            (android.widget.LinearLayout.LayoutParams) label.getLayoutParams();
        String detail = " (inset " + OfficialTitleArtwork.visibleTop(title) + ", margin " + labelSize.bottomMargin
                        + ", label visible " + (label.getVisibility() == View.VISIBLE) + ", layout "
                        + (title.getLayout() != null) + ", title " + title.getHeight() + ", drawn " + inside + ")";
        assertEquals("pill foot to the name's visible top" + detail, expected, drawnTop - labelFoot, 3 * density);
    }
}
