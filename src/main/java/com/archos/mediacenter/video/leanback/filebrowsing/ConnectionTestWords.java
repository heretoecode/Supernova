package com.archos.mediacenter.video.leanback.filebrowsing;

import com.archos.filecorelibrary.connections.DraftConnectionTest;

import java.util.Locale;

/** Plain words for a Test connection result (mock-ups add-connection/03 and 04). */
public final class ConnectionTestWords
{
    private ConnectionTestWords()
    {
    }

    public static final String OFF = "\nSwitched off, so Supernova isn't looking in it";

    /** {@code off}: the connection is switched off in Supernova; the server still answers, so both are said. */
    public static String message(DraftConnectionTest.Result result, boolean off)
    {
        return message(result.cancelled, result.field, result.reason, result.folders, result.videos, result.whole)
            + (off && result.succeeded() ? OFF : "");
    }

    /** What one of several folders holds: "179 videos", "empty, nothing to play", or its folders while none is known. */
    public static String holds(DraftConnectionTest.Result result)
    {
        if (result.videos == 0)
            return result.whole ? "empty, nothing to play" : count(result.folders, "folder");
        return videos(result.videos, result.whole).substring(" · ".length());
    }

    static String message(boolean cancelled, DraftConnectionTest.Field field, String reason, int folders, int videos,
                          boolean whole)
    {
        if (cancelled)
            return "Test stopped.";
        if (field == null || field == DraftConnectionTest.Field.NONE)
            return "Connected · " + count(folders, "folder") + videos(videos, whole);
        String detail = reason == null || reason.isEmpty() ? "" : sentence(reason);
        // #328: the reason says all there is to say about a port.
        if (field == DraftConnectionTest.Field.PORT && !detail.isEmpty())
            return detail;
        return check(field) + (detail.isEmpty() ? "" : " " + detail);
    }

    /** #326: " · 1,200+ videos" when the look stopped early, and no "0 videos" unless every folder was looked in. */
    private static String videos(int videos, boolean whole)
    {
        if (whole)
            return " · " + count(videos, "video");
        if (videos == 0)
            return "";
        int round = videos >= 1000 ? 100 : videos >= 100 ? 10 : 1;
        return " · " + String.format(Locale.UK, "%,d+ videos", videos / round * round);
    }

    private static String check(DraftConnectionTest.Field field)
    {
        switch (field) {
            case PORT:
                return "Check the port.";
            case SIGN_IN:
                return "Check the user name and password.";
            case FOLDER:
                return "Check the folder.";
            case CERTIFICATE:
                return "The server's certificate was not accepted.";
            default:
                return "Check the address.";
        }
    }

    static String count(int n, String word)
    {
        return String.format(Locale.UK, "%,d", n) + " " + word + (n == 1 ? "" : "s");
    }

    private static String sentence(String reason)
    {
        String trimmed = reason.trim();
        if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?"))
            return trimmed;
        return trimmed + ".";
    }
}
