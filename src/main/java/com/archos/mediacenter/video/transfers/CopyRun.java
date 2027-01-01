package com.archos.mediacenter.video.transfers;

import android.system.ErrnoException;
import android.system.OsConstants;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * One copy, from "is there room?" to "copied and checked", on a thread of its own: look at the file, look at the
 * room, copy, read back and compare, give it its name, wait for the library to list it, and only then (when the owner
 * asked for it) remove the network copy.
 */
final class CopyRun extends Thread implements FileCopier.Gate
{
    /** The library lists a new file within seconds; after this many looks the copy is done without it. */
    private static final int LOOKS_AT_LIBRARY = 6;
    private static final long TELL_EVERY_MS = 1000;
    /** With less than this free, hardly anything can be written, the library's own notes among them. */
    private static final long NEXT_TO_NOTHING = 4L * 1024 * 1024;
    /** What a copy that filled the drive gives back, so the device itself has room to work. */
    private static final long GIVEN_BACK = 512L * 1024 * 1024;
    /** Two copies never settle on the same name at the same moment. */
    static final Object NAMING = new Object();

    final Transfer transfer;
    private final Transfers queue;
    private final TransferStore store;
    private final Surroundings world;
    private volatile Transfers.Asked asked = Transfers.Asked.NOTHING;
    private long told;
    private long copied;
    private long copiedWhenTold;

    CopyRun(Transfers queue, Transfer transfer, TransferStore store, Surroundings world)
    {
        super("Copy to this device");
        setDaemon(true);
        setPriority(MIN_PRIORITY);
        this.queue = queue;
        this.transfer = transfer;
        this.store = store;
        this.world = world;
    }

    /** Stop where you are. The first thing the owner asked stands, except that Cancel is always heard. */
    void ask(Transfers.Asked what)
    {
        if (!ownerSaid() || what == Transfers.Asked.CANCEL)
        {
            asked = what;
        }
        interrupt();
    }

    /** Asked to stop, though it may not have stopped yet. */
    boolean stops()
    {
        return asked != Transfers.Asked.NOTHING;
    }

    @Override public void run()
    {
        try
        {
            if (transfer.state == Transfer.State.MATCHING)
            {
                match();
            }
            else
            {
                bring();
            }
        }
        catch (FileCopier.WriteFailure refused)
        {
            refused(refused);
        }
        catch (Exception lost)
        {
            if (asked == Transfers.Asked.NOTHING && noRoom(lost))
            {
                refused(new FileCopier.WriteFailure(new IOException(lost)));
            }
            else if (asked == Transfers.Asked.NOTHING)
            {
                later(Transfer.Why.UNREACHABLE, lost);
            }
        }
        finally
        {
            standby();
            stoodAside();
            queue.ended(this);
        }
    }

    /**
     * #407: on a full drive anything can fail first, the note of how far the copy is as well as the copy itself. That
     * is not the server's doing. Nor is it when the drive filled as the last of the copy came, and its name, its
     * subtitles or its place in the library failed.
     */
    private boolean noRoom(Exception lost)
    {
        if (why(lost) == Transfer.Why.FULL)
        {
            return true;
        }
        Surroundings.Drive drive = world.drive(new File(transfer.root));
        long toCome = Math.min(BlockLog.BLOCK, transfer.size - transfer.done);
        return drive != null && drive.free() < Math.max(NEXT_TO_NOTHING, toCome);
    }

    /**
     * The owner pressed Pause or Cancel, or chose another folder: that stands, whatever else happens to the copy at
     * that moment.
     */
    private boolean ownerSaid()
    {
        return asked == Transfers.Asked.PAUSE || asked == Transfers.Asked.CANCEL
            || asked == Transfers.Asked.ELSEWHERE;
    }

    /** Asked to stand aside for a scan or for playback: it waits its turn again. */
    private void stoodAside()
    {
        synchronized (queue)
        {
            boolean mayGoOn = asked == Transfers.Asked.NOTHING || asked == Transfers.Asked.STAND_ASIDE;
            if (mayGoOn && (transfer.state == Transfer.State.COPYING || transfer.state == Transfer.State.CHECKING))
            {
                transfer.state = Transfer.State.WAITING;
            }
        }
        if (asked == Transfers.Asked.STAND_ASIDE || asked == Transfers.Asked.PAUSE)
        {
            world.event("transfer_paused", "why", pausedFor(), "percent", transfer.percent(), "mb_in_standby",
                        mbInStandby());
        }
    }

    private long mbInStandby()
    {
        standby();
        return transfer.broughtInStandby >> 20;
    }

    private String pausedFor()
    {
        if (asked == Transfers.Asked.PAUSE)
        {
            return "owner";
        }
        return world.scanning() ? "scan" : "watching";
    }

    private void bring() throws Exception
    {
        File root = new File(transfer.root);
        Surroundings.Drive drive = world.drive(root);
        if (drive == null)
        {
            later(Transfer.Why.DRIVE_AWAY, null);
            return;
        }
        Surroundings.Remote remote = world.remote(transfer.source);
        if (remote == null || remote.size() <= 0)
        {
            stop(Transfer.Why.GONE);
            return;
        }
        if (stillChanging(remote))
        {
            later(Transfer.Why.CHANGING, null);
            return;
        }
        File part = Transfers.part(transfer);
        File named = transfer.file.isEmpty() ? null : new File(transfer.file);
        if (named != null && !part.exists() && named.length() == remote.size())
        {
            // The app stopped just as the copy was given its name: it is all there.
            transfer.size = remote.size();
            companions(remote, named);
            return;
        }
        FileCopier copier = new FileCopier(part, store.log(transfer.id), remote.size(), remote.modified());
        synchronized (queue)
        {
            transfer.size = remote.size();
            transfer.modified = remote.modified();
            transfer.done = copier.already();
            if (asked != Transfers.Asked.NOTHING)
            {
                return;
            }
            TransferRules.Room room = queue.room(transfer, drive);
            if (room != TransferRules.Room.ENOUGH)
            {
                transfer.state = Transfer.State.NEEDS_OK;
                transfer.why = room == TransferRules.Room.TOO_LITTLE ? Transfer.Why.FULL : Transfer.Why.NONE;
                world.event("transfer_needs_ok", "fits", room == TransferRules.Room.NEEDS_OK);
                return;
            }
            transfer.state = Transfer.State.COPYING;
            transfer.why = Transfer.Why.NONE;
        }
        queue.changed(true);
        File folder = part.getParentFile();
        if (!folder.isDirectory() && !folder.mkdirs())
        {
            throw new FileCopier.WriteFailure(new IOException("The folder couldn't be made"));
        }
        world.addToLibrary(root);
        world.event("transfer_started", "source", Transfers.kind(transfer), "mb", transfer.size >> 20, "from_percent",
                    transfer.percent());
        if (!copier.copy(remote::open, this, this::progress))
        {
            return;
        }
        Surroundings.Remote after = world.remote(transfer.source);
        if (after == null || changed(after))
        {
            // Still being written there, or replaced while it was copied: from the start, once it stays as it is.
            copier.forget();
            later(Transfer.Why.CHANGING, null);
            return;
        }
        check(copier, folder, remote);
    }

    /** Whether the file is another than when it was last looked at; from here on this is the last look. */
    private boolean changed(Surroundings.Remote remote)
    {
        synchronized (queue)
        {
            boolean changed = remote.size() != transfer.size || remote.modified() != transfer.modified;
            transfer.size = remote.size();
            transfer.modified = remote.modified();
            transfer.done = changed ? 0 : transfer.done;
            return changed;
        }
    }

    /** One that changed while it was copied is left alone until two looks, some time apart, find it the same. */
    private boolean stillChanging(Surroundings.Remote remote)
    {
        return transfer.why == Transfer.Why.CHANGING && changed(remote);
    }

    private void check(FileCopier copier, File folder, Surroundings.Remote remote) throws IOException
    {
        become(Transfer.State.CHECKING);
        FileCopier.Check result = copier.check(this);
        if (result == FileCopier.Check.STOPPED)
        {
            return;
        }
        if (result == FileCopier.Check.DIFFERENT)
        {
            if (ownerSaid())
            {
                // It may lie elsewhere by now: whether it is whole is found out there.
                return;
            }
            copier.forget();
            boolean again = !transfer.copiedAgain;
            transfer.copiedAgain = true;
            world.event("transfer_check_failed", "source", Transfers.kind(transfer), "again", again);
            if (again)
            {
                later(Transfer.Why.CHECK_FAILED, null);
                return;
            }
            stop(Transfer.Why.CHECK_FAILED);
            return;
        }
        File named;
        synchronized (NAMING)
        {
            named = FileCopier.free(folder, transfer.name);
            synchronized (queue)
            {
                if (ownerSaid())
                {
                    return;
                }
                transfer.file = named.getPath();
            }
            // Written down first: a power cut between the two must not bring the whole file again.
            queue.keep();
            try
            {
                copier.name(named);
            }
            catch (IOException refused)
            {
                throw new FileCopier.WriteFailure(refused);
            }
        }
        companions(remote, named);
    }

    /** Its subtitles too, then on to the library. */
    private void companions(Surroundings.Remote remote, File named)
    {
        boolean companions = remote.bringCompanions(named);
        synchronized (queue)
        {
            transfer.done = transfer.size;
            transfer.tries = 0;
            // Without its subtitles the network copy is still needed.
            transfer.why = companions ? Transfer.Why.NONE : Transfer.Why.CANNOT_WRITE;
        }
        standby();
        become(Transfer.State.MATCHING);
        match();
    }

    /** The library lists the copy as the same title; then, if asked, the network copy goes. */
    private void match()
    {
        File named = new CopyMove(queue, transfer, store, world, this).go();
        if (named == null)
        {
            return;
        }
        // Finished before: it has its match, and what was watched of it since is its own.
        boolean again = transfer.finished > 0;
        boolean listedBefore = again && transfer.before.isEmpty();
        Surroundings.Listed listed = listedBefore ? stillTheSame() : world.adopt(transfer, named);
        if (!named.isFile() && again)
        {
            // Finished long ago, and its drive is out: nothing of it is touched.
            finished(listed, false, false);
            return;
        }
        if (!named.isFile() && (world.drive(new File(transfer.root)) == null || Transfers.part(transfer).exists()))
        {
            // Its drive was pulled out, or a power cut took the new name away: nothing is finished yet.
            later(Transfer.Why.DRIVE_AWAY, null);
            return;
        }
        if (listed == Surroundings.Listed.NOT_YET && transfer.tries < LOOKS_AT_LIBRARY && named.isFile())
        {
            synchronized (queue)
            {
                transfer.tries++;
                transfer.nextTry = world.now() + TransferRules.nextTry(transfer.tries);
            }
            return;
        }
        boolean safe = listed == Surroundings.Listed.MATCHED && transfer.why == Transfer.Why.NONE
            && named.length() == transfer.size;
        boolean mayGo = !transfer.sourceRemoved && (!again || transfer.clearing) && transfer.goTo.isEmpty();
        boolean toRemove = safe && mayGo && asked != Transfers.Asked.CANCEL && queue.settings().removesSource();
        if (toRemove && again)
        {
            world.catchUp(transfer);
        }
        boolean removed = toRemove && world.removeSource(transfer, named);
        if (!transfer.before.isEmpty() && listed != Surroundings.Listed.NOT_YET)
        {
            world.forget(new File(transfer.before));
        }
        boolean waits = !safe && mayGo && listed != Surroundings.Listed.MATCHED
            && transfer.why == Transfer.Why.NONE && queue.settings().removesSource();
        if (!finished(listed, toRemove, removed))
        {
            return;
        }
        synchronized (queue)
        {
            transfer.sourceWaits = waits;
        }
        world.event("transfer_finished", "source", Transfers.kind(transfer), "mb", transfer.size >> 20, "listed",
                    listed.name().toLowerCase(Locale.ROOT), "source_removed", removed, "source_waits", waits,
                    "mb_a_second", speed(transfer.brought, transfer.broughtMs), "mb_in_standby", mbInStandby());
    }

    /** Megabytes a second, to one decimal. */
    static double speed(long bytes, long tookMs)
    {
        return tookMs <= 0 ? 0 : bytes * 10 / 1049 / tookMs / 10.0;
    }

    private Surroundings.Listed stillTheSame()
    {
        return world.sameTitle(transfer) ? Surroundings.Listed.MATCHED : Surroundings.Listed.UNMATCHED;
    }

    /** False when it was sent on to another folder at that very moment: then that comes first. */
    private boolean finished(Surroundings.Listed listed, boolean toRemove, boolean removed)
    {
        synchronized (queue)
        {
            transfer.sourceRemoved |= removed;
            transfer.sourceLeft = toRemove ? !removed : transfer.sourceLeft;
            transfer.before = listed == Surroundings.Listed.NOT_YET ? transfer.before : "";
            transfer.why = Transfer.Why.NONE;
            if (!transfer.goTo.isEmpty())
            {
                transfer.tries = 0;
                transfer.nextTry = 0;
                return false;
            }
            transfer.state = Transfer.State.FINISHED;
            transfer.boosted = false;
            transfer.clearing = false;
            transfer.finished = transfer.finished > 0 ? transfer.finished : world.now();
            return true;
        }
    }

    private void become(Transfer.State state)
    {
        synchronized (queue)
        {
            if (asked == Transfers.Asked.NOTHING)
            {
                transfer.state = state;
            }
        }
        queue.changed(true);
    }

    private void progress(long done)
    {
        transfer.done = done;
        long now = world.now();
        if (now - told >= TELL_EVERY_MS || now < told)
        {
            told = now;
            standby();
            queue.changed(false);
        }
    }

    /** Counts what comes across while the TV is in standby: the one thing only a report from the device can show. */
    private void standby()
    {
        if (world.standby())
        {
            transfer.broughtInStandby += copied - copiedWhenTold;
        }
        copiedWhenTold = copied;
    }

    /** After every piece: is anything asked, and how long to rest so the copy keeps to its pace. */
    @Override public boolean go(int bytes, long tookMs)
    {
        if (transfer.state != Transfer.State.CHECKING)
        {
            // Reading the copy back is this device's own speed, not the connection's.
            copied += bytes;
            transfer.brought += bytes;
            transfer.broughtMs += tookMs;
        }
        if (transfer.state == Transfer.State.COPYING && copied > BlockLog.BLOCK)
        {
            // It is getting somewhere: the next failure is a first one again.
            transfer.tries = 0;
        }
        long rest = -1;
        while (asked == Transfers.Asked.NOTHING)
        {
            TransferRules.Pace pace = queue.pace(transfer);
            transfer.slowedForScan = world.scanning();
            transfer.slowed = pace == TransferRules.Pace.SLOW && !transfer.slowedForScan;
            if (pace.held())
            {
                asked = Transfers.Asked.STAND_ASIDE;
                return false;
            }
            long wait = TransferRules.rest(pace, bytes, tookMs) - Math.max(0, rest);
            if (wait <= 0)
            {
                return asked == Transfers.Asked.NOTHING;
            }
            // In short naps, so a boost, a scan or Cancel is noticed at once.
            long nap = Math.min(wait, 250);
            try
            {
                Thread.sleep(nap);
            }
            catch (InterruptedException called)
            {
                continue;
            }
            rest = Math.max(0, rest) + nap;
        }
        return false;
    }

    /** Tried again by itself, a little later each time. */
    private void later(Transfer.Why why, Exception cause)
    {
        synchronized (queue)
        {
            if (ownerSaid())
            {
                return;
            }
            transfer.state = Transfer.State.WAITING;
            transfer.why = why;
            transfer.tries++;
            transfer.nextTry = world.now() + TransferRules.nextTry(transfer.tries);
        }
        world.event("transfer_waits", "source", Transfers.kind(transfer), "why", why.name().toLowerCase(Locale.ROOT),
                    "tries", transfer.tries, "error", cause == null ? "none" : cause.getClass().getSimpleName(),
                    "mb_in_standby", mbInStandby());
    }

    private void stop(Transfer.Why why)
    {
        synchronized (queue)
        {
            if (ownerSaid())
            {
                return;
            }
            transfer.state = Transfer.State.STOPPED;
            transfer.why = why;
        }
        world.event("transfer_stopped", "source", Transfers.kind(transfer), "why", why.name().toLowerCase(Locale.ROOT),
                    "percent", transfer.percent());
    }

    /** The drive wouldn't take it: gone, full, too small a drive format, or closed to Supernova. */
    private void refused(FileCopier.WriteFailure failure)
    {
        if (asked == Transfers.Asked.ELSEWHERE)
        {
            return;
        }
        Surroundings.Drive drive = world.drive(new File(transfer.root));
        if (drive == null)
        {
            later(Transfer.Why.DRIVE_AWAY, failure);
            return;
        }
        // Some drives only say "failed" when what was written no longer fits.
        Transfer.Why why = drive.free() < BlockLog.BLOCK ? Transfer.Why.FULL : why(failure);
        if (why == Transfer.Why.FULL)
        {
            makeRoom();
        }
        stop(why);
    }

    private void makeRoom()
    {
        if (!Transfers.part(transfer).exists())
        {
            // It is whole and has its name: nothing of it is given back, nor begun again.
            return;
        }
        try
        {
            transfer.done = new FileCopier(Transfers.part(transfer), store.log(transfer.id), transfer.size,
                                           transfer.modified).giveBack(GIVEN_BACK);
        }
        catch (IOException refused)
        {
            world.event("transfer_room_not_given_back", "error", refused.getClass().getSimpleName());
        }
    }

    static Transfer.Why why(Throwable failure)
    {
        for (Throwable at = failure; at != null; at = at.getCause())
        {
            if (at instanceof ErrnoException)
            {
                int number = ((ErrnoException) at).errno;
                if (number == OsConstants.ENOSPC || number == OsConstants.EDQUOT)
                {
                    return Transfer.Why.FULL;
                }
                if (number == OsConstants.EFBIG)
                {
                    return Transfer.Why.TOO_BIG;
                }
            }
            String words = String.valueOf(at.getMessage());
            if (words.contains("ENOSPC") || words.contains("No space left") || words.contains("disk is full"))
            {
                return Transfer.Why.FULL;
            }
            if (words.contains("EFBIG") || words.contains("File too large"))
            {
                return Transfer.Why.TOO_BIG;
            }
        }
        return Transfer.Why.CANNOT_WRITE;
    }
}
