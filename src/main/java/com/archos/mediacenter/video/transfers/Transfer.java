package com.archos.mediacenter.video.transfers;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * One copy from the network to this device (TRANSFERS.md): what is copied, where it goes and how far it has got. The
 * queue ({@link Transfers}) owns the live ones; everybody else is handed copies.
 */
public final class Transfer
{
    /** Where a copy stands. */
    public enum State
    {
        /** In the queue, or held back for the moment (see {@link Hold}). */
        WAITING,
        COPYING,
        /** Copied; being read back and compared. */
        CHECKING,
        /** Checked; waiting for the library to list it. */
        MATCHING,
        /** The owner paused it. */
        PAUSED,
        /** It would leave less room than the owner keeps free. */
        NEEDS_OK,
        /** It can't go on by itself (see {@link Why}). */
        STOPPED,
        FINISHED
    }

    /** Why a copy stopped or waits for its next try. */
    public enum Why
    {
        NONE,
        /** The source doesn't answer: tried again by itself. */
        UNREACHABLE,
        /** The file is still being written where it comes from: copied by itself once it stays as it is. */
        CHANGING,
        /** The drive the copy goes to isn't there: tried again by itself. */
        DRIVE_AWAY,
        /** The drive filled up. */
        FULL,
        /** The file is no longer at its source. */
        GONE,
        /** Android or the drive refuses the file. */
        CANNOT_WRITE,
        /** The drive can't hold a file this big (FAT32: 4 GB). */
        TOO_BIG,
        /** The copy read back differently, twice. */
        CHECK_FAILED
    }

    /** What a waiting copy is waiting for. Not kept: worked out as the queue runs. */
    public enum Hold
    {
        NONE,
        TURN,
        SCAN,
        WATCHING
    }

    public final String id;
    /** The file's address on its connection. */
    public final String source;
    /** "Marshals · S1 E5". */
    public final String title;
    /** The connection's name: "Put.io". */
    public final String place;
    public final boolean episode;
    /** The folder inside Movies or TV Shows ("Marshals/Season 1"), or empty. */
    public final String folder;
    /** The file's name on this device. */
    public final String name;
    /** The library's row for the network file, or -1. */
    public final long video;
    /** Its picture (an episode's still, a film's backdrop), or empty. */
    public final String picture;
    /** Brought by "Bring new episodes to this device". */
    public final boolean newEpisode;
    public final long added;

    /** The folder on this device it goes to. */
    public String root;
    public State state = State.WAITING;
    public Why why = Why.NONE;
    public Hold hold = Hold.NONE;
    public long size;
    /** The source file's date when the copy began; a different one starts the copy again. */
    public long modified;
    public volatile long done;
    /** How much room would be left, for a copy that needs an OK. */
    public long leaves;
    /** Copy anyway was chosen. */
    public boolean allowed;
    /** Boost this was chosen. */
    public boolean boosted;
    /** Where the finished copy is. */
    public String file = "";
    public long finished;
    public int tries;
    /** It read back differently once and was copied again. */
    boolean copiedAgain;
    public long nextTry;
    /** Slower than it could be because something is playing. Not kept. */
    public volatile boolean slowed;
    /** Slower than it could be because the library is being scanned (#314). Not kept. */
    public volatile boolean slowedForScan;
    /** What came across so far, over how many runs it took (#314): bytes, the time they took, those in standby. */
    long brought;
    long broughtMs;
    long broughtInStandby;
    /** The folder the owner sent it on to after it had its name; empty once it is there (#272). */
    String goTo = "";
    /** Where it was before that, for as long as the library knows it there. */
    String before = "";
    /** Finished before, and only its network copy is still to go (#273). */
    boolean clearing;
    /** The network copy went once this one was checked and matched. */
    public boolean sourceRemoved;
    /** It should have gone and couldn't be removed. */
    public boolean sourceLeft;
    /** It should have gone, but the library hadn't the copy as the same title yet: it goes once it has (#314). */
    public boolean sourceWaits;
    /** The owner said this one's network copy stays. */
    boolean sourceStays;

    public Transfer(String id, String source, String title, String place, boolean episode, String folder, String name,
                    long video, String picture, boolean newEpisode, long added)
    {
        this.id = id;
        this.source = source;
        this.title = title;
        this.place = place;
        this.episode = episode;
        this.folder = folder;
        this.name = name;
        this.video = video;
        this.picture = picture == null ? "" : picture;
        this.newEpisode = newEpisode;
        this.added = added;
    }

    /** Copying, checking or being matched at this moment. */
    public boolean active()
    {
        return state == State.COPYING || state == State.CHECKING || state == State.MATCHING;
    }

    /** Still to be done, one way or another. */
    public boolean unfinished()
    {
        return state != State.FINISHED;
    }

    /** On its way to the folder the owner sent it on to. */
    public boolean moving()
    {
        return state == State.MATCHING && !goTo.isEmpty();
    }

    /** Only its network copy is still to go. */
    public boolean clearing()
    {
        return state == State.MATCHING && clearing;
    }

    /** Waits for the owner: the count on the Transfers tab. */
    public boolean needsLook()
    {
        return state == State.NEEDS_OK || state == State.STOPPED;
    }

    /** 0 to 100. */
    public int percent()
    {
        if (size <= 0)
        {
            return 0;
        }
        return (int) Math.max(0, Math.min(100, done * 100 / size));
    }

    public Transfer copy()
    {
        Transfer copy = new Transfer(id, source, title, place, episode, folder, name, video, picture, newEpisode,
                                     added);
        copy.root = root;
        copy.state = state;
        copy.why = why;
        copy.hold = hold;
        copy.size = size;
        copy.modified = modified;
        copy.done = done;
        copy.leaves = leaves;
        copy.allowed = allowed;
        copy.boosted = boosted;
        copy.file = file;
        copy.finished = finished;
        copy.tries = tries;
        copy.copiedAgain = copiedAgain;
        copy.nextTry = nextTry;
        copy.slowed = slowed;
        copy.slowedForScan = slowedForScan;
        copy.brought = brought;
        copy.broughtMs = broughtMs;
        copy.broughtInStandby = broughtInStandby;
        copy.sourceWaits = sourceWaits;
        copy.sourceStays = sourceStays;
        copy.sourceRemoved = sourceRemoved;
        copy.sourceLeft = sourceLeft;
        copy.goTo = goTo;
        copy.before = before;
        copy.clearing = clearing;
        return copy;
    }

    JSONObject write() throws JSONException
    {
        JSONObject kept = new JSONObject();
        kept.put("id", id);
        kept.put("source", source);
        kept.put("title", title);
        kept.put("place", place);
        kept.put("episode", episode);
        kept.put("folder", folder);
        kept.put("name", name);
        kept.put("video", video);
        kept.put("picture", picture);
        kept.put("newEpisode", newEpisode);
        kept.put("added", added);
        kept.put("root", root);
        kept.put("state", state.name());
        kept.put("why", why.name());
        kept.put("size", size);
        kept.put("modified", modified);
        kept.put("done", done);
        kept.put("leaves", leaves);
        kept.put("allowed", allowed);
        kept.put("boosted", boosted);
        kept.put("file", file);
        kept.put("finished", finished);
        kept.put("tries", tries);
        kept.put("copiedAgain", copiedAgain);
        kept.put("sourceRemoved", sourceRemoved);
        kept.put("sourceLeft", sourceLeft);
        kept.put("sourceWaits", sourceWaits);
        kept.put("sourceStays", sourceStays);
        kept.put("brought", brought);
        kept.put("broughtMs", broughtMs);
        kept.put("broughtInStandby", broughtInStandby);
        kept.put("goTo", goTo);
        kept.put("before", before);
        kept.put("clearing", clearing);
        return kept;
    }

    /** A copy as it was kept. One that was running when the app stopped waits its turn again. */
    static Transfer read(JSONObject kept) throws JSONException
    {
        Transfer transfer = new Transfer(kept.getString("id"), kept.getString("source"), kept.getString("title"),
            kept.optString("place"), kept.optBoolean("episode"), kept.optString("folder"), kept.getString("name"),
            kept.optLong("video", -1), kept.optString("picture"), kept.optBoolean("newEpisode"), kept.optLong("added"));
        transfer.root = kept.getString("root");
        transfer.state = state(kept.optString("state"));
        transfer.why = why(kept.optString("why"));
        transfer.size = kept.optLong("size");
        transfer.modified = kept.optLong("modified");
        transfer.done = kept.optLong("done");
        transfer.leaves = kept.optLong("leaves");
        transfer.allowed = kept.optBoolean("allowed");
        transfer.boosted = kept.optBoolean("boosted");
        transfer.file = kept.optString("file");
        transfer.finished = kept.optLong("finished");
        transfer.tries = kept.optInt("tries");
        transfer.copiedAgain = kept.optBoolean("copiedAgain");
        transfer.sourceRemoved = kept.optBoolean("sourceRemoved");
        transfer.sourceLeft = kept.optBoolean("sourceLeft");
        transfer.sourceWaits = kept.optBoolean("sourceWaits");
        transfer.sourceStays = kept.optBoolean("sourceStays");
        transfer.brought = kept.optLong("brought");
        transfer.broughtMs = kept.optLong("broughtMs");
        transfer.broughtInStandby = kept.optLong("broughtInStandby");
        transfer.goTo = kept.optString("goTo");
        transfer.before = kept.optString("before");
        transfer.clearing = kept.optBoolean("clearing");
        return transfer;
    }

    private static State state(String name)
    {
        State state = State.WAITING;
        for (State one : State.values())
        {
            state = one.name().equals(name) ? one : state;
        }
        return state == State.COPYING || state == State.CHECKING ? State.WAITING : state;
    }

    private static Why why(String name)
    {
        for (Why one : Why.values())
        {
            if (one.name().equals(name))
            {
                return one;
            }
        }
        return Why.NONE;
    }
}
