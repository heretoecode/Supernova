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
        android.app.Activity c = org.robolectric.Robolectric.buildActivity(android.app.Activity.class).setup().get();
        android.widget.FrameLayout card = new android.widget.FrameLayout(c);
        // The pill is put in its place before each picture of the window the hero is in.
        c.setContentView(card);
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
        // Both sit in the hero's one text block: measure in its coordinates.
        assertTrue("the name is drawn", inside >= 0);
        int drawnTop = title.getTop() + inside;
        int labelFoot = label.getBottom();
        float expected = 22 / 2f * density;
        android.widget.LinearLayout.LayoutParams labelSize =
            (android.widget.LinearLayout.LayoutParams) label.getLayoutParams();
        String detail = " (label " + label.getTop() + ".." + label.getBottom() + ", title top " + title.getTop()
                        + ", inset " + OfficialTitleArtwork.visibleTop(title) + ", margin " + labelSize.bottomMargin
                        + ", label visible " + (label.getVisibility() == View.VISIBLE) + ", layout "
                        + (title.getLayout() != null) + ", title " + title.getHeight() + ", drawn " + inside + ")";
        assertEquals("pill foot to the name's visible top" + detail, expected, drawnTop - labelFoot, 3 * density);
    }

    /**
     * P20 (owner, 3 Dec): a logo whose file has empty rows above its letters is measured from the first drawn row,
     * so the pill sits 22 px above what you see, not above the file's edge.
     */
    @Test
    public void aLogoIsMeasuredFromItsFirstDrawnRow() {
        android.content.Context c = RuntimeEnvironment.getApplication();
        TextView title = new TextView(c);
        title.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.START);
        int width = 430;
        int height = 120;
        title.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        title.layout(0, 0, width, height);
        android.graphics.Bitmap full = android.graphics.Bitmap.createBitmap(400, 200,
                                                                            android.graphics.Bitmap.Config.ARGB_8888);
        full.eraseColor(android.graphics.Color.WHITE);
        OfficialTitleArtwork.showLogo(title, full);
        int solid = OfficialTitleArtwork.visibleTop(title);
        android.graphics.Bitmap airy = android.graphics.Bitmap.createBitmap(400, 200,
                                                                            android.graphics.Bitmap.Config.ARGB_8888);
        airy.eraseColor(android.graphics.Color.TRANSPARENT);
        for (int y = 50; y < 200; y++)
            for (int x = 0; x < 400; x++)
                airy.setPixel(x, y, android.graphics.Color.WHITE);
        OfficialTitleArtwork.showLogo(title, airy);
        assertEquals(50, OfficialTitleArtwork.opaqueTop(airy));
        float[] size = OfficialTitleArtwork.placement(400, 200, width, height);
        assertEquals("the empty quarter above the letters is left out", solid + Math.round(size[1] / 4f),
                     OfficialTitleArtwork.visibleTop(title), 1);
    }
}
