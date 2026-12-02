package com.archos.mediacenter.video.diagnostics;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** D22: the offline events are information, never errors in the report. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D22OfflineSeverityTest {
    @Test
    public void waitingForTheNetworkIsNotAnError() {
        assertEquals("INFO", Diagnostics.severity("metadata_waiting_for_network"));
        assertEquals("INFO", Diagnostics.severity("metadata_network_offline"));
        assertEquals("INFO", Diagnostics.severity("metadata_network_back"));
    }
}
