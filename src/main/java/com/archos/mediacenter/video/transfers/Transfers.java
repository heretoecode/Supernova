package com.archos.mediacenter.video.transfers;

import android.content.Context;
import com.archos.mediacenter.video.scanning.ScanActivitySignal;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The queue of copies to this device (TRANSFERS.md). It decides which copy runs, how fast, and what waits for the
 * owner; {@link CopyRun} does one copy from start to finish. Scans go first, then playback, then copies. Everything
 * is kept as it happens, so a restart, a power cut or a lost connection only costs the piece being copied.
 */
public final class Transfers
{
    /** However long finished copies stay listed (#280), never more than this many. */
    static final int FINISHED_KEPT = 200;
    private static final long DAY_MS = 24 * 3600_000L;
    /** While something is on the go, the queue looks round this often. */
    private static final long LOOK_ROUND_MS = 2000;
    /** A cancelled copy's file stays this long, for Undo. */
    static final long UNDO_MS = 20_000;

    /** What the owner asked of a copy that is running. */
    enum Asked
    {
        NOTHING,
        PAUSE,
        CANCEL,
        /** Stop: it goes to another folder. */
        ELSEWHERE,
        /** Stand aside for a scan or for playback; go on by itself afterwards. */
        STAND_ASIDE
    }

    private static Transfers instance;

    private final TransferStore store;
    private final TransferSettings settings;
    private final Surroundings world;
    private final ScheduledExecutorService clock;
    private final List<Transfer> queue = new ArrayList<>();
    private final List<FollowedSeries> followed = new ArrayList<>();
    private final Map<String, Long> cancelled = new HashMap<>();
    private final Map<String, String> leftovers = new LinkedHashMap<>();
    /** The folders already looked through for copies nothing knows of. */
    private final Set<String> lookedThrough = new HashSet<>();
    private final Map<String, CopyRun> running = new HashMap<>();
    private final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();
    private boolean boostAll;
    private boolean slowForThisWatch;
    private boolean lookingRound;
    private boolean ready;
    /** Asked for already and not begun: asking again would only do the same twice. */
    private final AtomicBoolean keepAsked = new AtomicBoolean();
    private final AtomicBoolean lookAsked = new AtomicBoolean();

    /** The app's one queue. What was kept is read in the background; until then the list is empty. */
    public static synchronized Transfers of(Context context)
    {
        if (instance == null)
        {
            Context app = context.getApplicationContext();
            instance = new Transfers(new TransferStore(new File(app.getNoBackupFilesDir(), "transfers")),
                                     new TransferSettings(app), new DeviceSurroundings(app), thread());
            NewEpisodes episodes = new NewEpisodes(app, instance, instance.clock);
            instance.listen(() -> episodes.watch(!instance.followed().isEmpty()));
            instance.clock.execute(instance::load);
            Transfers queue = instance;
            ScanActivitySignal.LIBRARY.observe(queue.clock, scanning -> {
                if (!scanning)
                {
                    queue.sourcesThatWait();
                }
            });
        }
        return instance;
    }

    /** At start-up: goes on with what was left unfinished. Nothing is set up when nothing was. */
    public static void resume(Context context)
    {
        if (new TransferStore(new File(context.getNoBackupFilesDir(), "transfers")).exists())
        {
            of(context);
        }
    }

    /** Run in the background once the kept list has been read: before that it looks empty. */
    public void onceRead(Runnable work)
    {
        clock.execute(work);
    }

    /** For tests: the queue with other surroundings. */
    static synchronized void use(Transfers other)
    {
        instance = other;
    }

    static ScheduledExecutorService thread()
    {
        return Executors.newSingleThreadScheduledExecutor(work -> {
            Thread thread = new Thread(work, "Transfers");
            thread.setDaemon(true);
            return thread;
        });
    }

    Transfers(TransferStore store, TransferSettings settings, Surroundings world, ScheduledExecutorService clock)
    {
        this.store = store;
        this.settings = settings;
        this.world = world;
        this.clock = clock;
    }

    void load()
    {
        TransferStore.Kept kept;
        try
        {
            kept = store.load();
        }
        catch (IOException damaged)
        {
            world.event("transfers_queue_unreadable", "reason", String.valueOf(damaged.getMessage()));
            kept = new TransferStore.Kept();
        }
        synchronized (this)
        {
            // Anything asked for while this was being read comes after what was already waiting.
            queue.addAll(0, kept.transfers);
            for (FollowedSeries series : kept.series)
            {
                if (series(series.online) == null)
                {
                    followed.add(series);
                }
            }
            leftovers.putAll(kept.leftovers);
            lookedThrough.addAll(kept.lookedThrough);
            boostAll |= kept.boostAll;
            ready = true;
        }
        changed(true);
        lookRound();
        sourcesThatWait();
    }

    /**
     * A copy that was finished before the library had it kept its network file; once a scan has listed and matched
     * it, that file goes after all, looked at once more first (#314). Not for the main thread.
     */
    void sourcesThatWait()
    {
        if (!settings.removesSource())
        {
            return;
        }
        List<Transfer> due = removable();
        due.removeIf(copy -> !copy.sourceWaits);
        if (!due.isEmpty())
        {
            world.event("transfer_sources_go_after_all", "files", due.size());
            removeSources(due);
        }
    }

    /**
     * Unfinished copies the list knows nothing of (it was damaged, or the app's data was cleared) would stay for
     * ever, as they are hidden: each folder copies go to is looked through once.
     */
    private void clearForgotten()
    {
        for (File root : List.of(settings.folder(false), settings.folder(true)))
        {
            if (isLookedThrough(root) || !root.isDirectory())
            {
                continue;
            }
            int cleared = 0;
            for (File part : Forgotten.in(root))
            {
                if (forget(part.getPath(), root.getPath()))
                {
                    clear(part.getPath());
                    cleared++;
                }
            }
            synchronized (this)
            {
                lookedThrough.add(root.getPath());
            }
            changed(true);
            if (cleared > 0)
            {
                world.event("transfers_forgotten_cleared", "files", cleared);
            }
        }
    }

    private synchronized boolean isLookedThrough(File root)
    {
        return lookedThrough.contains(root.getPath());
    }

    /** False for an unfinished copy that is still on the list, or can still be brought back with Undo. */
    private synchronized boolean forget(String part, String root)
    {
        for (Transfer transfer : queue)
        {
            if (part(transfer).getPath().equals(part)
                || !transfer.goTo.isEmpty() && part(transfer, transfer.goTo).getPath().equals(part))
            {
                return false;
            }
        }
        return !cancelled.containsKey(part) && leftovers.putIfAbsent(part, root) == null;
    }

    // ---- what the pages read ---------------------------------------------------------------------------------

    /** Every copy, oldest first; copies of the queue's own, so a page can keep them. */
    public synchronized List<Transfer> all()
    {
        List<Transfer> all = new ArrayList<>();
        for (Transfer transfer : queue)
        {
            all.add(transfer.copy());
        }
        return all;
    }

    /** The unfinished copies by their file's address, for a page that marks its files. */
    public synchronized Map<String, Transfer> underWay()
    {
        Map<String, Transfer> underWay = new HashMap<>();
        for (Transfer transfer : queue)
        {
            if (transfer.unfinished())
            {
                underWay.put(transfer.source, transfer.copy());
            }
        }
        return underWay;
    }

    public synchronized List<FollowedSeries> followed()
    {
        List<FollowedSeries> all = new ArrayList<>();
        for (FollowedSeries series : followed)
        {
            all.add(series.copy());
        }
        return all;
    }

    /** The count on the Transfers tab and the dot beside Files. */
    public synchronized int needsLook()
    {
        int count = 0;
        for (Transfer transfer : queue)
        {
            count += transfer.needsLook() ? 1 : 0;
        }
        return count;
    }

    /** The unfinished copy of this file, or null. */
    public synchronized Transfer of(String source)
    {
        for (Transfer transfer : queue)
        {
            if (transfer.unfinished() && transfer.source.equals(source))
            {
                return transfer.copy();
            }
        }
        return null;
    }

    /** The size of the drive films or episodes go to; 0 while it isn't there. Not for the main thread. */
    public long driveSize(boolean episodes)
    {
        Surroundings.Drive drive = world.drive(settings.folder(episodes));
        return drive == null ? 0 : drive.total();
    }

    public TransferSettings settings()
    {
        return settings;
    }

    public synchronized boolean everyoneBoosted()
    {
        return boostAll;
    }

    public void listen(Runnable listener)
    {
        listeners.addIfAbsent(listener);
    }

    public void stopListening(Runnable listener)
    {
        listeners.remove(listener);
    }

    // ---- what the owner asks ---------------------------------------------------------------------------------

    /** Queues a copy; false when that file is already on its way. */
    public boolean add(Transfer transfer)
    {
        return !addAll(Collections.singletonList(transfer)).isEmpty();
    }

    /** Queues copies in one go; gives back those that weren't on their way already. */
    public List<Transfer> addAll(List<Transfer> copies)
    {
        List<Transfer> added = new ArrayList<>();
        synchronized (this)
        {
            Set<String> coming = new HashSet<>();
            for (Transfer one : queue)
            {
                if (one.unfinished())
                {
                    coming.add(one.source);
                }
            }
            for (Transfer copy : copies)
            {
                if (coming.add(copy.source))
                {
                    copy.root = copy.root == null ? settings.folder(copy.episode).getPath() : copy.root;
                    added.add(copy);
                }
            }
            queue.addAll(added);
        }
        if (!added.isEmpty())
        {
            world.event("transfer_queued", "source", kind(added.get(0)), "new_episode", added.get(0).newEpisode,
                        "files", added.size());
            changed(true);
            lookRoundSoon();
        }
        return added;
    }

    /** Takes a copy off the list. Undo ({@link #restore}) goes on where it was. */
    public Transfer cancel(String id)
    {
        Transfer gone;
        synchronized (this)
        {
            gone = find(id);
            if (gone == null)
            {
                return null;
            }
            CopyRun run = running.get(id);
            if (run != null)
            {
                run.ask(Asked.CANCEL);
            }
            queue.remove(gone);
            if (!gone.goTo.isEmpty())
            {
                leftovers.put(part(gone, gone.goTo).getPath(), gone.goTo);
            }
            if (gone.state != Transfer.State.FINISHED)
            {
                cancelled.put(part(gone).getPath(), world.now() + UNDO_MS);
                leftovers.put(part(gone).getPath(), gone.root);
            }
        }
        world.event("transfer_cancelled", "source", kind(gone), "percent", gone.percent());
        changed(true);
        lookRoundSoon();
        return gone.copy();
    }

    /** Takes a finished copy off the list (#280): its file stays, and {@link #restore} puts it back. */
    public Transfer takeOff(String id)
    {
        Transfer gone;
        synchronized (this)
        {
            gone = find(id);
            if (gone == null || gone.unfinished())
            {
                return null;
            }
            queue.remove(gone);
        }
        changed(true);
        return gone.copy();
    }

    /** Undo after Cancel: back in the queue, going on from what is already copied. */
    public void restore(Transfer gone)
    {
        synchronized (this)
        {
            if (find(gone.id) != null)
            {
                return;
            }
            cancelled.remove(part(gone).getPath());
            leftovers.remove(part(gone).getPath());
            if (gone.active())
            {
                gone.state = Transfer.State.WAITING;
            }
            int place = 0;
            while (place < queue.size() && queue.get(place).added <= gone.added)
            {
                place++;
            }
            queue.add(place, gone);
        }
        changed(true);
        lookRoundSoon();
    }

    public void pause(String id)
    {
        change(id, transfer -> {
            transfer.state = Transfer.State.PAUSED;
            CopyRun run = running.get(id);
            if (run != null)
            {
                run.ask(Asked.PAUSE);
            }
        });
    }

    /** Resume after Pause, or Try again after it stopped. */
    public void go(String id)
    {
        change(id, this::goOn);
    }

    /** Copy anyway: less room is kept free, this once. */
    public void allow(String id)
    {
        change(id, transfer -> {
            transfer.allowed = true;
            goOn(transfer);
        });
    }

    /**
     * Choose another folder: this copy goes there. What was copied to the old place is cleared away. It may have gone
     * on by itself while the folders were looked through: then it stops there first, and one that already has its
     * name stays where it is.
     */
    public void sendTo(String id, File root)
    {
        change(id, transfer -> {
            CopyRun run = running.get(id);
            if (!transfer.unfinished() || transfer.state == Transfer.State.MATCHING
                || run != null && !transfer.file.isEmpty())
            {
                return;
            }
            if (root.getPath().equals(transfer.root))
            {
                goOn(transfer);
                return;
            }
            elsewhere(transfer, root);
            waitAgain(transfer);
        });
    }

    /** An unfinished copy goes to another folder: on the same drive with what is there of it, else from the start. */
    private void elsewhere(Transfer transfer, File root)
    {
        CopyRun run = running.get(transfer.id);
        if (run != null)
        {
            run.ask(Asked.ELSEWHERE);
        }
        String first = transfer.root;
        File there = part(transfer);
        leftovers.put(there.getPath(), first);
        cancelled.put(there.getPath(), world.now());
        transfer.root = root.getPath();
        transfer.file = "";
        transfer.allowed = false;
        File next = part(transfer);
        // Back to a folder it was sent away from: what lies there is its own again.
        leftovers.remove(next.getPath());
        cancelled.remove(next.getPath());
        File folder = next.getParentFile();
        boolean along = sameDrive(first, transfer.root) && there.isFile() && !next.exists()
            && (folder.isDirectory() || folder.mkdirs()) && there.renameTo(next);
        if (!along)
        {
            store.log(transfer.id).delete();
            transfer.done = 0;
        }
    }

    /** The copies under way to this folder, by their numbers (#272). */
    public synchronized List<String> underWayTo(boolean episodes, File root)
    {
        List<String> found = new ArrayList<>();
        for (Transfer transfer : queue)
        {
            if (transfer.unfinished() && !transfer.clearing && transfer.episode == episodes
                && transfer.root.equals(root.getPath()) && transfer.goTo.isEmpty())
            {
                found.add(transfer.id);
            }
        }
        return found;
    }

    /**
     * The folder for new copies was changed, and these go there too: one still being copied finishes there, one that
     * has its name by now is moved there ({@link CopyMove}). A paused one stays paused.
     */
    public void sendOn(List<String> ids, File root)
    {
        synchronized (this)
        {
            for (String id : ids)
            {
                Transfer transfer = find(id);
                if (transfer != null && !root.getPath().equals(transfer.root) && transfer.goTo.isEmpty())
                {
                    sendOn(transfer, root);
                }
            }
        }
        world.event("transfers_sent_on", "copies", ids.size());
        changed(true);
        lookRoundSoon();
    }

    private void sendOn(Transfer transfer, File root)
    {
        boolean running = this.running.containsKey(transfer.id);
        if (transfer.state == Transfer.State.FINISHED || transfer.state == Transfer.State.MATCHING
            || running && !transfer.file.isEmpty())
        {
            transfer.goTo = root.getPath();
            transfer.nextTry = 0;
            transfer.tries = 0;
            transfer.state = transfer.state == Transfer.State.FINISHED ? Transfer.State.MATCHING : transfer.state;
            return;
        }
        boolean paused = transfer.state == Transfer.State.PAUSED;
        elsewhere(transfer, root);
        if (!paused)
        {
            waitAgain(transfer);
        }
    }

    /**
     * The finished copies whose network copy may go (#273): there, whole, and the same title in the library as the
     * network file, as for new copies. Not for the main thread.
     */
    public List<Transfer> removable()
    {
        List<Transfer> found = new ArrayList<>();
        for (Transfer copy : all())
        {
            boolean whole = copy.state == Transfer.State.FINISHED && !copy.sourceRemoved && copy.size > 0
                && new File(copy.file).length() == copy.size;
            if (whole && world.sameTitle(copy))
            {
                found.add(copy);
            }
        }
        return found;
    }

    /** Those of them the owner hasn't been asked about, while network copies are to go (#314). */
    public List<Transfer> stillOnTheNetwork()
    {
        List<Transfer> found = settings.removesSource() ? removable() : new ArrayList<>();
        found.removeIf(copy -> copy.sourceStays);
        return found;
    }

    /** The owner said no: their network copies stay, and nothing asks again. */
    public void keepSources(List<Transfer> copies)
    {
        synchronized (this)
        {
            for (Transfer copy : copies)
            {
                Transfer transfer = find(copy.id);
                if (transfer != null)
                {
                    transfer.sourceStays = true;
                    transfer.sourceWaits = false;
                }
            }
        }
        changed(true);
    }

    /** Removes their network copies, each looked at once more first, as after a new copy ({@link CopyRun}). */
    public void removeSources(List<Transfer> copies)
    {
        synchronized (this)
        {
            for (Transfer copy : copies)
            {
                Transfer transfer = find(copy.id);
                if (transfer != null && transfer.state == Transfer.State.FINISHED)
                {
                    transfer.clearing = true;
                    transfer.sourceWaits = false;
                    transfer.state = Transfer.State.MATCHING;
                    transfer.nextTry = 0;
                    transfer.tries = 0;
                }
            }
        }
        changed(true);
        lookRoundSoon();
    }

    /** It waits for its turn again, unless a run is at it already. */
    private void goOn(Transfer transfer)
    {
        CopyRun run = running.get(transfer.id);
        if (run == null || run.stops())
        {
            waitAgain(transfer);
        }
    }

    public void boost(String id, boolean on)
    {
        change(id, transfer -> transfer.boosted = on);
    }

    /** Boost all, until the queue is empty. */
    public void boostAll(boolean on)
    {
        synchronized (this)
        {
            boostAll = on;
            for (Transfer transfer : queue)
            {
                transfer.boosted &= on;
            }
        }
        changed(true);
        lookRoundSoon();
    }

    /** True when pressing Play has to ask first: a boosted copy is running. */
    public synchronized boolean asksBeforePlaying()
    {
        for (CopyRun run : running.values())
        {
            if ((boostAll || run.transfer.boosted) && run.transfer.active() && !world.watching())
            {
                return true;
            }
        }
        return false;
    }

    /** The answer to "Boost is on": slow copies while I watch, or keep the boost. Until playback ends. */
    public synchronized void slowForThisWatch(boolean slow)
    {
        slowForThisWatch = slow;
    }

    public void follow(FollowedSeries series)
    {
        synchronized (this)
        {
            if (series(series.online) == null)
            {
                followed.add(series);
            }
        }
        world.event("transfers_series_followed", "known_episodes", series.known.size());
        changed(true);
    }

    public FollowedSeries stopFollowing(long online)
    {
        FollowedSeries stopped;
        synchronized (this)
        {
            stopped = series(online);
            followed.remove(stopped);
        }
        changed(true);
        return stopped;
    }

    public synchronized boolean follows(long online)
    {
        return series(online) != null;
    }

    /** An episode of a followed series was queued: never again. */
    void brought(long online, String key, String label)
    {
        synchronized (this)
        {
            FollowedSeries series = series(online);
            if (series == null || !series.known.add(key))
            {
                return;
            }
            series.last = label;
            series.lastAt = world.now();
        }
        changed(true);
    }

    // ---- how it runs -----------------------------------------------------------------------------------------

    /** The settings changed: what waits may go now. */
    public void settingsChanged()
    {
        changed(false);
        lookRoundSoon();
    }

    /** Something the queue waits for may have happened: playback ended, a scan ended, a drive came back. */
    public void lookRoundSoon()
    {
        if (!lookAsked.getAndSet(true))
        {
            clock.execute(() -> {
                lookAsked.set(false);
                lookRound();
            });
        }
    }

    /** Starts what may start, and looks round again in a moment while anything is on the go. */
    void lookRound()
    {
        List<String> clearNow = new ArrayList<>();
        boolean busy = false;
        long nextTry = 0;
        boolean changed = false;
        synchronized (this)
        {
            if (!ready)
            {
                return;
            }
            long now = world.now();
            boolean scanning = world.scanning();
            boolean watching = world.watching();
            slowForThisWatch &= watching || asksBeforePlaying();
            clearNow.addAll(toClear(now));
            int days = settings.clearAfter();
            changed = days > 0 && queue.removeIf(one -> !one.unfinished() && now - one.finished > days * DAY_MS);
            for (Transfer transfer : new ArrayList<>(queue))
            {
                if (transfer.state == Transfer.State.NEEDS_OK && fitsNow(transfer))
                {
                    waitAgain(transfer);
                    changed = true;
                }
                if (transfer.state != Transfer.State.WAITING && transfer.state != Transfer.State.MATCHING
                    || running.containsKey(transfer.id))
                {
                    continue;
                }
                if (transfer.nextTry - now > TransferRules.LONGEST_WAIT)
                {
                    // Longer than any wait there is: the clock was put back since.
                    transfer.nextTry = now;
                }
                if (transfer.nextTry > now)
                {
                    nextTry = nextTry == 0 ? transfer.nextTry : Math.min(nextTry, transfer.nextTry);
                    changed |= hold(transfer, Transfer.Hold.NONE);
                    continue;
                }
                TransferRules.Pace pace = pace(transfer, scanning, watching);
                if (pace.held())
                {
                    changed |= hold(transfer, pace == TransferRules.Pace.AFTER_SCAN ? Transfer.Hold.SCAN
                                                                                   : Transfer.Hold.WATCHING);
                    busy = true;
                    continue;
                }
                if (running.size() >= settings.atOnce())
                {
                    changed |= hold(transfer, Transfer.Hold.TURN);
                    continue;
                }
                transfer.hold = Transfer.Hold.NONE;
                CopyRun run = new CopyRun(this, transfer, store, world);
                running.put(transfer.id, run);
                run.start();
                changed = true;
            }
            busy |= !running.isEmpty();
            boostAll &= busy || nextTry > 0;
            if ((busy || nextTry > 0 || !cancelled.isEmpty()) && !lookingRound)
            {
                lookingRound = true;
                clock.schedule(this::lookAgain, LOOK_ROUND_MS, TimeUnit.MILLISECONDS);
            }
        }
        world.awake(busy, nextTry);
        for (String path : clearNow)
        {
            clear(path);
        }
        clearForgotten();
        if (changed)
        {
            changed(true);
        }
    }

    /**
     * The unfinished copies nobody can bring back any more. One that is still being written waits for its run to end,
     * and one on a drive that isn't there waits for the drive.
     */
    private List<String> toClear(long now)
    {
        List<String> due = new ArrayList<>();
        for (Map.Entry<String, String> left : leftovers.entrySet())
        {
            String path = left.getKey();
            Long undoUntil = cancelled.get(path);
            if (undoUntil != null && undoUntil > now || running.containsKey(idOf(path)))
            {
                continue;
            }
            cancelled.remove(path);
            if (world.drive(new File(left.getValue())) != null)
            {
                due.add(path);
            }
        }
        return due;
    }

    private void lookAgain()
    {
        synchronized (this)
        {
            lookingRound = false;
        }
        lookRound();
    }

    private static boolean hold(Transfer transfer, Transfer.Hold hold)
    {
        boolean different = transfer.hold != hold;
        transfer.hold = hold;
        return different;
    }

    private static void waitAgain(Transfer transfer)
    {
        transfer.state = Transfer.State.WAITING;
        transfer.why = Transfer.Why.NONE;
        transfer.tries = 0;
        transfer.nextTry = 0;
    }

    /** Room was made since: it no longer needs an OK. */
    private boolean fitsNow(Transfer transfer)
    {
        Surroundings.Drive drive = world.drive(new File(transfer.root));
        return drive != null && room(transfer, drive) == TransferRules.Room.ENOUGH;
    }

    synchronized TransferRules.Room room(Transfer transfer, Surroundings.Drive drive)
    {
        long toCome = Math.max(0, transfer.size - transfer.done);
        for (CopyRun run : running.values())
        {
            Transfer other = run.transfer;
            if (other != transfer && other.state == Transfer.State.COPYING && sameDrive(other.root, transfer.root))
            {
                toCome += Math.max(0, other.size - other.done);
            }
        }
        transfer.leaves = drive.free() - toCome;
        return TransferRules.room(drive.free(), drive.total(), toCome, settings.keepFree(), transfer.allowed);
    }

    /** Whether so much more fits on a drive with what the owner keeps free. */
    synchronized boolean fits(long bytes, Surroundings.Drive drive)
    {
        return TransferRules.room(drive.free(), drive.total(), bytes, settings.keepFree(), false)
            == TransferRules.Room.ENOUGH;
    }

    /** Two folders on one drive ("/storage/1234-ABCD", "/storage/emulated"). */
    static boolean sameDrive(String one, String other)
    {
        return drive(one).equals(drive(other));
    }

    private static String drive(String root)
    {
        String[] parts = root.split("/", 4);
        return parts.length > 2 ? parts[1] + "/" + parts[2] : root;
    }

    /**
     * How fast one that is under way may go on. A scan slows it instead of stopping it (#314: nineteen stops in half
     * an hour, as scans came and went); one that hasn't begun waits until the scan is done.
     */
    TransferRules.Pace pace(Transfer transfer)
    {
        TransferRules.Pace pace = pace(transfer, false, world.watching());
        return world.scanning() && !pace.held() ? TransferRules.Pace.SLOW : pace;
    }

    private synchronized TransferRules.Pace pace(Transfer transfer, boolean scanning, boolean watching)
    {
        boolean fullSpeed = TransferRules.fullSpeed(settings.fullSpeedFrom(), world.hour());
        return TransferRules.pace(scanning, watching, settings.whileWatching(), fullSpeed,
                                  boostAll || transfer.boosted, slowForThisWatch);
    }

    /** The unfinished copy: a name of its own, hidden, in the folder it goes to ({@link Forgotten} knows it by). */
    static File part(Transfer transfer)
    {
        return part(transfer, transfer.root);
    }

    static File part(Transfer transfer, String root)
    {
        File folder = transfer.folder.isEmpty() ? new File(root) : new File(root, transfer.folder);
        return new File(folder, "." + transfer.name + "." + transfer.id + ".copying");
    }

    /** The copy's own number in an unfinished copy's name. */
    private static String idOf(String part)
    {
        String[] name = new File(part).getName().split("\\.");
        return name.length < 2 ? "" : name[name.length - 2];
    }

    /** Clears away an unfinished copy of a cancelled transfer: only ever a file this queue made. */
    private void clear(String path)
    {
        File part = new File(path);
        if (!part.getName().startsWith(".") || !part.getName().endsWith(".copying"))
        {
            return;
        }
        String root;
        synchronized (this)
        {
            root = leftovers.get(path);
            if (root == null)
            {
                // Brought back with Undo a moment ago.
                return;
            }
            if (find(idOf(path)) == null)
            {
                // One that was sent to another folder still needs its pieces written down: they are of the copy there.
                store.log(idOf(path)).delete();
            }
        }
        boolean gone = !part.exists() || part.delete();
        if (gone)
        {
            synchronized (this)
            {
                leftovers.remove(path);
            }
        }
        // The folders made for it go too, while they are empty: delete() refuses a folder with anything in it.
        File folder = part.getParentFile();
        while (folder != null && folder.getPath().startsWith(root + "/") && folder.delete())
        {
            folder = folder.getParentFile();
        }
    }

    /** A run ended, one way or another. */
    void ended(CopyRun run)
    {
        synchronized (this)
        {
            running.remove(run.transfer.id);
            int finished = 0;
            for (int index = queue.size() - 1; index >= 0; index--)
            {
                boolean done = queue.get(index).state == Transfer.State.FINISHED;
                finished += done ? 1 : 0;
                if (done && finished > FINISHED_KEPT)
                {
                    queue.remove(index);
                }
            }
        }
        changed(true);
        lookRoundSoon();
    }

    /** Changes one copy, tells everyone, and lets the queue go on. */
    private void change(String id, java.util.function.Consumer<Transfer> change)
    {
        synchronized (this)
        {
            Transfer transfer = find(id);
            if (transfer == null)
            {
                return;
            }
            change.accept(transfer);
        }
        changed(true);
        lookRoundSoon();
    }

    private Transfer find(String id)
    {
        for (Transfer transfer : queue)
        {
            if (transfer.id.equals(id))
            {
                return transfer;
            }
        }
        return null;
    }

    private FollowedSeries series(long online)
    {
        for (FollowedSeries series : followed)
        {
            if (series.online == online)
            {
                return series;
            }
        }
        return null;
    }

    /** Something is different: pages redraw; {@code keep} writes the queue down too. */
    void changed(boolean keep)
    {
        if (keep && !keepAsked.getAndSet(true))
        {
            clock.execute(() -> {
                keepAsked.set(false);
                keep();
            });
        }
        for (Runnable listener : listeners)
        {
            listener.run();
        }
    }

    /** Writes the queue down now, on whichever thread asks: one at a time, each as the queue is at that moment. */
    void keep()
    {
        synchronized (store)
        {
            TransferStore.Kept kept = asItIs();
            if (kept == null)
            {
                return;
            }
            try
            {
                store.save(kept);
            }
            catch (IOException refused)
            {
                world.event("transfers_queue_not_kept", "reason", String.valueOf(refused.getMessage()));
            }
        }
    }

    /** Null until what was kept has been read: until then there is nothing worth writing over it. */
    private synchronized TransferStore.Kept asItIs()
    {
        if (!ready)
        {
            return null;
        }
        TransferStore.Kept kept = new TransferStore.Kept();
        for (Transfer transfer : queue)
        {
            kept.transfers.add(transfer.copy());
        }
        for (FollowedSeries series : followed)
        {
            kept.series.add(series.copy());
        }
        kept.leftovers.putAll(leftovers);
        kept.lookedThrough.addAll(lookedThrough);
        kept.boostAll = boostAll;
        return kept;
    }

    /** "smb", "sftp": never the address. */
    static String kind(Transfer transfer)
    {
        int colon = transfer.source.indexOf(':');
        return colon < 0 ? "unknown" : transfer.source.substring(0, colon);
    }
}
