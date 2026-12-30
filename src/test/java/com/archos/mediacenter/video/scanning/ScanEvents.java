package com.archos.mediacenter.video.scanning;

import android.content.Context;
import android.content.Intent;

import org.robolectric.util.ReflectionHelpers;

/** Tests in other packages: what the scanner tells the app, one step at a time. */
public final class ScanEvents
{
    private ScanEvents()
    {
    }

    public static void forget(Context app)
    {
        ReflectionHelpers.setStaticField(LibraryScanController.class, "tracker", new ScanProgressTracker(scan -> {
        }));
    }

    public static void local(Context app, String phase, String failure)
    {
        step("local", "local", phase, failure);
    }

    /** A connection called "Seedbox a" and so on. */
    public static void connection(Context app, String name, String phase, String failure)
    {
        String source = name.repeat(24);
        LibraryScanController.sourceName(source, "Seedbox " + name);
        step("network", source, phase, failure);
    }

    private static void step(String kind, String source, String phase, String failure)
    {
        LibraryScanController.accept(new Intent("test")
                                         .putExtra("batch_id", "batch-1")
                                         .putExtra("source_id", source)
                                         .putExtra("source_kind", kind)
                                         .putExtra("phase", phase)
                                         .putExtra("failure_class", failure));
    }
}
