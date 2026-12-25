package com.archos.mediacenter.video.transfers;

import java.io.File;
import java.io.InputStream;

/** Everything a copy needs from the world round it, so the queue can be tested without a network, a drive or a TV. */
interface Surroundings
{
    /** A file on its connection. */
    interface Remote
    {
        long size();

        long modified();

        InputStream open(long from) throws Exception;

        /** Brings what belongs to the file (its subtitles) and puts it beside the copy; false when that failed. */
        boolean bringCompanions(File copy);
    }

    /** The room on the drive a folder is on. */
    record Drive(long free, long total)
    {
    }

    /** What the library made of a finished copy. */
    enum Listed
    {
        /** Listed, with the network file's match, progress and history. */
        MATCHED,
        /** Listed; the network file had no match to carry over. */
        UNMATCHED,
        /** Not listed yet. */
        NOT_YET
    }

    boolean scanning();

    /** Something is open in the player. */
    boolean watching();

    /** The TV is off or the screen is dark: what is copied now is copied in standby. */
    boolean standby();

    long now();

    /** The hour of the day here. */
    int hour();

    /** The file, null when its folder answers and the file isn't in it; an exception when nothing answers. */
    Remote remote(String address) throws Exception;

    /** Null when the drive isn't there. */
    Drive drive(File folder);

    /** Makes sure the library looks in this folder. */
    void addToLibrary(File root);

    Listed adopt(Transfer transfer, File copy);

    /** Whether the library has this finished copy and its network file as the same title. */
    boolean sameTitle(Transfer transfer);

    /** What was watched of the network file since the copy was made comes along, before that file goes. */
    void catchUp(Transfer transfer);

    /** Takes a file that was moved away out of the library. */
    void forget(File moved);

    /**
     * Deletes the network file of a copy that was checked and matched, while it is still the very file that was
     * copied. False when it stays.
     */
    boolean removeSource(Transfer transfer, File copy);

    /** Something is running, or will: keep the device from sleeping. {@code nextTry} is 0 when nothing is timed. */
    void awake(boolean running, long nextTry);

    void event(String name, Object... facts);
}
