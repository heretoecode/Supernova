package com.archos.mediacenter.video.diagnostics;

import org.junit.Test;
import static org.junit.Assert.*;

/** D22: the offline events are information, never errors in the report. */
public class D22OfflineSeverityTest {
    @Test
    public void waitingForTheNetworkIsNotAnError() {
        assertEquals("INFO", Diagnostics.severity("metadata_waiting_for_network"));
        assertEquals("INFO", Diagnostics.severity("metadata_network_offline"));
        assertEquals("INFO", Diagnostics.severity("metadata_network_back"));
    }
}
