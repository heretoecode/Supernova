package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Context;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowService;

/** The job that keeps copies going starts and stops without breaking its word to Android (#390). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = Application.class)
public final class TransferServiceTest
{
    private static final long PATIENCE_MS = 10_000;

    private final Context context = RuntimeEnvironment.getApplication();
    private ServiceController<TransferService> controller;
    private ShadowService service;

    @Before public void aCopyBegins()
    {
        TransferService.keep(context, true, 0);
        assertNotNull(shadowOf(RuntimeEnvironment.getApplication()).getNextStartedService());
        controller = Robolectric.buildService(TransferService.class).create();
        service = shadowOf(controller.get());
    }

    @After public void allGone()
    {
        TransferService.keep(context, false, 0);
        controller.destroy();
    }

    @Test public void aCopyThatStopsAsItBeginsDoesNotEndTheApp() throws Exception
    {
        TransferService.keep(context, false, 0);
        assertFalse("Android was promised a notification first", service.isStoppedBySelf());

        controller.startCommand(0, 1);
        assertNotNull(service.getLastForegroundNotification());
        long until = System.currentTimeMillis() + PATIENCE_MS;
        while (!service.isStoppedBySelf() && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
        }
        assertTrue("nothing to copy, so it goes again by itself", service.isStoppedBySelf());
    }

    @Test public void onlyTheStartsItHasSeenAreStopped()
    {
        controller.startCommand(0, 7);
        TransferService.keep(context, true, 0);
        TransferService.keep(context, false, 0);
        assertTrue(service.isStoppedBySelf());
        // Named by its number, Android lets a start that is still on its way go ahead.
        assertEquals(7, service.getStopSelfId());
    }
}
