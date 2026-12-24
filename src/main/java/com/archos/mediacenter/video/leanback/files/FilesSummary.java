package com.archos.mediacenter.video.leanback.files;

/** How long ago something was, in words. */
public final class FilesSummary
{
    private FilesSummary()
    {
    }

    /** "Just now", "12 min ago", "3 hours ago", "2 days ago", or "Not scanned yet". */
    public static String ago(long thenMs, long nowMs)
    {
        if (thenMs <= 0)
        {
            return "Not scanned yet";
        }
        long minutes = Math.max(0, (nowMs - thenMs) / 60000);
        if (minutes < 1)
        {
            return "Just now";
        }
        if (minutes < 60)
        {
            return minutes + " min ago";
        }
        long hours = minutes / 60;
        if (hours < 24)
        {
            return hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        long days = hours / 24;
        return days + (days == 1 ? " day ago" : " days ago");
    }
}
