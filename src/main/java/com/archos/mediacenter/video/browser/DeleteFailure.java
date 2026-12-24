package com.archos.mediacenter.video.browser;

import android.net.Uri;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.ServerAnswer;
import com.archos.filecorelibrary.localstorage.LocalStorageFileEditor;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import java.util.Locale;

/**
 * Why a file wasn't deleted: in plain words for the notice (RULES §7b) and by name for the diagnostics. A server that
 * said no is never called one that can't be reached (0.161.1).
 */
public final class DeleteFailure
{
    enum Reason
    {
        /** It wasn't there any more: only its place in the library was left. */
        GONE("not_found"),
        /** Its connection was removed, so nobody can say; it leaves the library too. */
        CONNECTION_REMOVED("connection_removed"),
        REFUSED("server_refused"),
        SERVER("server_error"),
        NETWORK("network"),
        /** Nothing can be deleted over this kind of connection. */
        NEVER("connection_never_deletes"),
        NO_PERMISSION("android_permission_declined"),
        STILL_THERE("file_still_there_after_delete"),
        SAID_NO("source_answered_no"),
        UNKNOWN("unknown");

        private final String name;

        Reason(String name)
        {
            this.name = name;
        }
    }

    final Reason reason;
    /** The number a web server answered with, or -1. */
    final int httpStatus;
    final String failureClass;

    DeleteFailure(Reason reason)
    {
        this(reason, -1, "none");
    }

    private DeleteFailure(Reason reason, int httpStatus, String failureClass)
    {
        this.reason = reason;
        this.httpStatus = httpStatus;
        this.failureClass = failureClass;
    }

    /** Said where this file can't be deleted whatever is answered. */
    public static String never(PlaceName places, Uri file)
    {
        return new DeleteFailure(Reason.NEVER).words(places, file, false);
    }

    static DeleteFailure of(Throwable failure)
    {
        return new DeleteFailure(meant(failure), ServerAnswer.httpStatus(failure), failure.getClass().getSimpleName());
    }

    private static Reason meant(Throwable failure)
    {
        if (failure instanceof LocalStorageFileEditor.DeleteFailException)
        {
            return FileUtils.canManageExternalStorage() ? Reason.STILL_THERE : Reason.NO_PERMISSION;
        }
        switch (ServerAnswer.of(failure))
        {
            case GONE:
                return Reason.GONE;
            case REFUSED:
                return Reason.REFUSED;
            case NO:
                return Reason.SERVER;
            default:
                return ServerAnswer.unreached(failure) ? Reason.NETWORK : Reason.UNKNOWN;
        }
    }

    /**
     * Whether a look for a file, or for its folder, was answered with "no such file" (or found nothing without any
     * failure). A lost connection never means that.
     */
    public static boolean alreadyGone(Exception lookUp)
    {
        if (lookUp == null || ServerAnswer.of(lookUp) == ServerAnswer.GONE)
        {
            return true;
        }
        // The player's own look is made in another process, and only the words of its failure come back
        String words = String.valueOf(lookUp.getMessage()).toLowerCase(Locale.ROOT);
        return words.contains("no such file") || words.contains("object_name_not_found")
            || words.contains("object_path_not_found");
    }

    /** Whether the file is out of the library, though it wasn't deleted here. */
    boolean leftTheLibrary()
    {
        return reason == Reason.GONE || reason == Reason.CONNECTION_REMOVED;
    }

    /** What the diagnostics call it. */
    String name()
    {
        return reason == Reason.UNKNOWN ? "unexpected_" + failureClass : reason.name;
    }

    /** What the notice says of this file, or of several with the same fault. */
    String words(PlaceName places, Uri file, boolean several)
    {
        String these = several ? "these files" : "this file";
        switch (reason)
        {
            case GONE:
                return (several ? "These files were" : "This file was") + " already gone from " + places.within(file)
                    + (several ? ", so they've" : ", so it's") + " been removed from your library.";
            case CONNECTION_REMOVED:
                return "The connection to " + places.within(file) + " was removed, so "
                    + (several ? "these copies can't be reached. They've" : "this copy can't be reached. It's")
                    + " been removed from your library.";
            case NEVER:
                return places.opening(file) + " doesn't allow deleting files over this connection.";
            case REFUSED:
                return places.opening(file) + (httpStatus == 405 ? " doesn't allow deleting files over this connection."
                                                                 : " didn't allow " + these + " to be deleted.");
            case SERVER:
                return places.opening(file) + " couldn't delete " + these
                    + (httpStatus > 0 ? " (error " + httpStatus + ")." : ".");
            case NETWORK:
                return "Couldn't reach " + places.within(file) + " to delete " + these
                    + ". Check the connection and try again.";
            case NO_PERMISSION:
                return "Android didn't give permission to delete " + these + ".";
            case STILL_THERE:
                return (several ? "The files are" : "The file is") + " still on " + places.within(file)
                    + " after deleting. Try again.";
            case SAID_NO:
                return places.opening(file) + " didn't delete " + these + ".";
            default:
                return "Couldn't delete the file" + (several ? "s." : ".");
        }
    }
}
