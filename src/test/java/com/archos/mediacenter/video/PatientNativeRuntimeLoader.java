package com.archos.mediacenter.video;

import java.lang.reflect.Field;
import javax.annotation.Priority;
import org.robolectric.nativeruntime.DefaultNativeRuntimeLoader;
import org.robolectric.util.TempDirectory;

/**
 * Robolectric unpacks its database engine into a temporary folder and deletes the folder as the test process ends. A
 * start-up thread still loading the engine at that moment took the whole process down with it (0.159.6's first
 * conformance run: "Invalid ICU dat file path", then SIGSEGV, with every test passed). Holding Robolectric's own lock
 * makes the deleting wait for the loading. And it is loaded on a thread of its own (0.161): a worker told to stop while
 * it was the first to need the engine left it half loaded, and every later test in that process failed.
 */
@Priority(1)
public final class PatientNativeRuntimeLoader extends DefaultNativeRuntimeLoader
{
    private volatile boolean ready;

    @Override
    public void ensureLoaded()
    {
        if (ready)
        {
            return;
        }
        Throwable[] failed = {null};
        Thread loading = new Thread(() -> {
            try
            {
                load();
            }
            catch (Throwable broken)
            {
                failed[0] = broken;
            }
        }, "LoadsTheDatabaseEngine");
        loading.setContextClassLoader(Thread.currentThread().getContextClassLoader());
        loading.start();
        if (waitFor(loading))
        {
            Thread.currentThread().interrupt();
        }
        if (failed[0] != null)
        {
            throw new AssertionError("The database engine could not be loaded", failed[0]);
        }
        ready = true;
    }

    private void load()
    {
        synchronized (temporaryFolders())
        {
            super.ensureLoaded();
        }
    }

    /** Waits to the end, whatever happens; true when this thread was told to stop meanwhile. */
    private static boolean waitFor(Thread loading)
    {
        boolean stopped = false;
        while (true)
        {
            try
            {
                loading.join();
                return stopped;
            }
            catch (InterruptedException later)
            {
                stopped = true;
            }
        }
    }

    /** The set that both making a temporary folder and deleting them all lock on. */
    static Object temporaryFolders()
    {
        try
        {
            Field folders = TempDirectory.class.getDeclaredField("tempDirectoriesToDelete");
            folders.setAccessible(true);
            return folders.get(null);
        }
        catch (ReflectiveOperationException changed)
        {
            throw new IllegalStateException("Robolectric keeps its temporary folders elsewhere now", changed);
        }
    }
}
