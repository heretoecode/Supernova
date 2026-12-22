package com.archos.mediacenter.video;

import java.lang.reflect.Field;
import javax.annotation.Priority;
import org.robolectric.nativeruntime.DefaultNativeRuntimeLoader;
import org.robolectric.util.TempDirectory;

/**
 * Robolectric unpacks its database engine into a temporary folder and deletes the folder as the test process ends. A
 * start-up thread still loading the engine at that moment took the whole process down with it (0.159.6's first
 * conformance run: "Invalid ICU dat file path", then SIGSEGV, with every test passed). Holding Robolectric's own lock
 * makes the deleting wait for the loading.
 */
@Priority(1)
public final class PatientNativeRuntimeLoader extends DefaultNativeRuntimeLoader
{
    @Override
    public void ensureLoaded()
    {
        synchronized (temporaryFolders())
        {
            super.ensureLoaded();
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
