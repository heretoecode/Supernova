package com.archos.mediacenter.video.leanback;

import java.util.Locale;

/**
 * R195 (13 Dec report): an SFTP scan stopped because the app went to the background was logged as scan_failed and
 * scan_batch_failed with an incident (SftpException caused by InterruptedIOException). A scan that was stopped is
 * cancelled, not broken.
 */
final class ScanStopped
{
    private ScanStopped()
    {
    }

    /** True when the failure's class, message or trace shows the scan was interrupted, not that it failed. */
    static boolean interrupted(String failureClass, String message, String trace)
    {
        String evidence = (String.valueOf(failureClass) + " " + message + " " + trace).toLowerCase(Locale.ROOT);
        return evidence.contains("interruptedioexception") || evidence.contains("interruptedexception")
            || evidence.contains("closedbyinterruptexception") || evidence.contains("operationcanceledexception")
            || evidence.contains("cancellationexception");
    }
}
