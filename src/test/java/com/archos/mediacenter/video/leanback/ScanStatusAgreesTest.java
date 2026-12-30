package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.scanning.ScanEvents;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediaprovider.video.NetworkScannerReceiver;
import com.archos.mediaprovider.video.NetworkScannerServiceVideo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.time.Duration;

/** #324: the words beside Files' tabs and the ring in the top bar give one answer, from the first to the last. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScanStatusAgreesTest
{
    private final Context app = RuntimeEnvironment.getApplication();
    private FilesPage page;
    private TextView words;
    private TopBarSignal ring;

    @Before
    public void open()
    {
        ScanEvents.forget(app);
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        page = new FilesPage(activity);
        ring = new TopBarSignal(activity);
        android.widget.LinearLayout both = new android.widget.LinearLayout(activity);
        both.setOrientation(android.widget.LinearLayout.VERTICAL);
        both.addView(ring, new android.widget.LinearLayout.LayoutParams(20, 20));
        both.addView(page, new android.widget.LinearLayout.LayoutParams(-1, -1));
        activity.setContentView(both);
        words = page.findViewWithTag("files.scan.control");
        aSecond();
    }

    @After
    public void quiet()
    {
        alive(false);
        ScanEvents.forget(app);
    }

    private static void alive(boolean scanning)
    {
        ReflectionHelpers.setStaticField(NetworkScannerServiceVideo.class, "sIsScannerAlive", scanning);
    }

    private static void aSecond()
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1100));
    }

    private void says(String expected, TopBarSignal.State shown)
    {
        aSecond();
        assertEquals(expected, String.valueOf(words.getText()));
        assertSame(shown, ReflectionHelpers.getField(ring, "state"));
    }

    @Test
    public void theyAgreeFromTheStartOfAScanToItsEnd() throws Exception
    {
        says("Scan library", TopBarSignal.State.NONE);
        alive(true);
        says("Looking for new videos…", TopBarSignal.State.RING);
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 1080);
        PreviewPagesTest.capture(page, "files-looking-for-videos");
        // The owner's screenshot: this device's own look was called off while a connection was still being looked in.
        ScanEvents.local(app, "started", null);
        ScanEvents.local(app, "cancelled", null);
        says("Looking for new videos…", TopBarSignal.State.RING);
        alive(false);
        says("Scan library", TopBarSignal.State.NONE);
    }

    @Test
    public void onlyAFailureStaysAndNamesItsPlace()
    {
        ScanEvents.connection(app, "a", "started", null);
        ScanEvents.connection(app, "a", "failed", "ConnectException");
        ScanEvents.connection(app, "b", "started", null);
        ScanEvents.connection(app, "b", "complete", null);
        says("Couldn't look on Seedbox a", TopBarSignal.State.NONE);
    }

    /** The ring's old answer: a place marked as being scanned that never heard the end kept it turning. */
    @Test
    public void anEndThatWasNeverHeardLeavesNoRingTurning()
    {
        new NetworkScannerReceiver().onReceive(
            app, new Intent(ArchosMediaIntent.ACTION_VIDEO_SCANNER_SCAN_STARTED, Uri.parse("sftp://sftp-1/Films/")));
        says("Scan library", TopBarSignal.State.NONE);
    }
}
