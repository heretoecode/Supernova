package com.archos.mediacenter.video.leanback;

/**
 * How long this thread has really worked, for a test that something is quick. A shared build machine that is busy with
 * other work can stop it for a while: that time is not in here, as it would be on a clock (0.161.1).
 */
public final class WorkDone
{
    private WorkDone()
    {
    }

    /** In nanoseconds, from some moment on. By name: Android has no such class. */
    public static long nanos()
    {
        try
        {
            Object threads = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean")
                .invoke(null);
            return (long) Class.forName("java.lang.management.ThreadMXBean").getMethod("getCurrentThreadCpuTime")
                .invoke(threads);
        }
        catch (ReflectiveOperationException e)
        {
            throw new AssertionError(e);
        }
    }
}
