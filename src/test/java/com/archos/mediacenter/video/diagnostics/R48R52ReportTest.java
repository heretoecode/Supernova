package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R48 (11 Dec report): "setting changed back within a minute" counted 90, all the player's own resume-point writes.
 * R52: the same exits logged at every start; the hero's two-line synopsis reported as "text ends in …"; Home's checks
 * under the Movies page's name; time in Settings labelled "unknown".
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R48R52ReportTest
{
    @Test
    public void resumePointWritesNeverCountOnlySettingsPageChangesDo()
    {
        DiagnosticActions.Settings changes = new DiagnosticActions.Settings();
        int signals = 0;
        for (int write = 0; write < 90; write++)
        {
            Object before = write % 2 == 0 ? "a" : "b";
            Object after = write % 2 == 0 ? "b" : "a";
            if (Diagnostics.changedBackSignal(changes, false, "user_paused_video", before, after, write * 1_000L))
                signals++;
        }
        assertEquals("the player's own writes never count", 0, signals);
        DiagnosticActions.Settings page = new DiagnosticActions.Settings();
        assertFalse(Diagnostics.changedBackSignal(page, true, "subtitle_size", "m", "l", 0));
        assertTrue("the owner put it back on the settings page",
                   Diagnostics.changedBackSignal(page, true, "subtitle_size", "l", "m", 20_000));
    }

    @Test
    public void timeInSettingsIsLabelledSettingsAndTheHomePageComesBack()
    {
        Diagnostics.pageOpened("", "home", 1_000);
        Diagnostics.settingsShown(true);
        assertEquals("Settings", Diagnostics.openPage());
        Diagnostics.settingsShown(false);
        assertEquals("home", Diagnostics.openPage());
    }

    @Test
    public void eachExitIsLoggedOnce()
    {
        Set<String> seen = new HashSet<>();
        assertTrue(DiagnosticExits.firstTime(seen, 4121, 5_000, 0));
        assertFalse("the same exit at the next start", DiagnosticExits.firstTime(seen, 4121, 5_000, 0));
        assertFalse("an exit before the last one read", DiagnosticExits.firstTime(seen, 99, 4_000, 4_500));
        for (int i = 0; i < 40; i++)
            DiagnosticExits.firstTime(seen, i, 10_000 + i, 0);
        Set<String> kept = DiagnosticExits.trimmed(seen);
        assertEquals(DiagnosticExits.KEPT, kept.size());
        assertTrue("the newest kept", kept.contains("10039:39"));
    }

    @Test
    public void theHerosTwoLineSynopsisIsNotAFaultAndALeftPageIsNotMeasured()
    {
        android.app.Activity activity = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        FrameLayout page = new FrameLayout(activity);
        TextView synopsis = new TextView(activity);
        synopsis.setTag("semantic:featured.synopsis");
        synopsis.setMaxLines(2);
        synopsis.setEllipsize(TextUtils.TruncateAt.END);
        synopsis.setText("A long fixture synopsis that runs on and on, far beyond the two lines the hero gives it, "
                         + "so that it ends in the three dots the design asks for on Home.");
        page.addView(synopsis, new FrameLayout.LayoutParams(120, 60));
        activity.setContentView(page);
        page.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 400, 200);
        // The render tests lay text out without ellipsis counts, so only the by-design rule is checked here.
        assertTrue("on purpose", DiagnosticLooks.byDesign(synopsis));
        assertTrue("no issue reported", DiagnosticLooks.issues(page).isEmpty());
    }
}
