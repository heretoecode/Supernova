package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class SeekThumbnailPolicyTest
{
    @Test public void aSlowPictureNeverBacksOffOnlyAStutterDoesCappedAtTwoMinutes()
    {
        SeekThumbnailPolicy local = new SeekThumbnailPolicy(false);
        SeekThumbnailPolicy network = new SeekThumbnailPolicy(true);
        assertEquals(10000, local.intervalMs());
        assertEquals(45000, network.intervalMs());
        // R61 (owner, 11 Dec): each picture took 1.2-1.8 s on the Shield and the build backed off to one per play.
        local.extracted(1800);
        assertEquals(10000, local.intervalMs());
        local.stuttered();
        assertEquals(20000, local.intervalMs());
        network.stuttered();
        assertEquals(90000, network.intervalMs());
        network.stuttered();
        assertEquals(120000, network.intervalMs());
    }

    @Test public void allPauseReasonsGateEvenPriorityRequestsButPauseAndOffDoNot()
    {
        SeekThumbnailPolicy policy = new SeekThumbnailPolicy(false);
        policy.state(true, true, false, true, false, true);
        assertEquals("buffering", policy.skipReason(true));
        policy.state(true, false, true, true, false, true);
        assertEquals("seeking", policy.skipReason(true));
        policy.state(true, false, false, false, false, true);
        assertEquals("background", policy.skipReason(true));
        policy.state(true, false, false, true, true, true);
        assertEquals("pip", policy.skipReason(true));
        // R61: pictures keep being made while paused.
        policy.state(true, false, false, true, false, false);
        assertEquals("", policy.skipReason(false));
        assertEquals("", policy.skipReason(true));
        // P124: with seek preview off the background build stops, but chapter cards still get their pictures.
        policy.state(false, false, false, true, false, true);
        assertEquals("disabled", policy.skipReason(false));
        assertEquals("", policy.skipReason(true));
    }
}
