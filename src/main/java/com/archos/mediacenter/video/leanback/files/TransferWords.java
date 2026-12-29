package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.leanback.onboarding.OnboardingWords;
import com.archos.mediacenter.video.transfers.FollowedSeries;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.TransferRules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/** Everything Files › Transfers says about a copy (TRANSFERS.md, frames 02–05). Pure. */
public final class TransferWords
{
    /** What a row's words depend on besides the copy itself. */
    static final class Now
    {
        final long time;
        final int atOnce;
        final int keepFree;
        final boolean everyoneBoosted;

        Now(long time, int atOnce, int keepFree, boolean everyoneBoosted)
        {
            this.time = time;
            this.atOnce = atOnce;
            this.keepFree = keepFree;
            this.everyoneBoosted = everyoneBoosted;
        }
    }

    private TransferWords()
    {
    }

    /** "2.1 GB", "62 GB", "850 MB": one decimal while it says something, as the file's own row shows it. */
    public static String size(long bytes)
    {
        double value = Math.max(0, bytes);
        String[] units = {"bytes", "KB", "MB", "GB", "TB"};
        int unit = 0;
        while (value >= 999.95 && unit < units.length - 1)
        {
            value /= 1000;
            unit++;
        }
        boolean decimal = unit >= 3 && value < 99.95 && Math.round(value * 10) % 10 != 0;
        return String.format(Locale.UK, decimal ? "%.1f %s" : "%.0f %s", value, units[unit]);
    }

    /** "1.4 of 2.1 GB", or "850 MB of 2.1 GB" while the units differ. */
    static String amount(long done, long size)
    {
        String whole = size(size);
        String part = size(Math.min(done, size));
        String unit = whole.substring(whole.lastIndexOf(' '));
        return (part.endsWith(unit) ? part.substring(0, part.length() - unit.length()) : part) + " of " + whole;
    }

    /** The row's first line. */
    static String name(Transfer transfer)
    {
        boolean asks = transfer.needsLook() && transfer.size > 0;
        return asks ? transfer.title + " · " + size(transfer.size) : transfer.title;
    }

    /** The row's second line. */
    static String second(Transfer transfer, Now now)
    {
        switch (transfer.state)
        {
            case COPYING:
                return dots(transfer.place, amount(transfer.done, transfer.size), transfer.percent() + "%",
                            pace(transfer, now));
            case CHECKING:
                return dots(transfer.place, size(transfer.size), "checking the copy");
            case MATCHING:
                return dots(transfer.place, size(transfer.size), last(transfer));
            case PAUSED:
                return dots(transfer.place, soFar(transfer), "paused");
            case NEEDS_OK:
                return under(transfer, now);
            case STOPPED:
                return stopped(transfer);
            case FINISHED:
                return dots(OnboardingWords.when(transfer.finished, now.time),
                            size(transfer.size) + " from " + transfer.place, network(transfer));
            default:
                return dots("From " + transfer.place, soFar(transfer), waitsFor(transfer, now));
        }
    }

    private static String last(Transfer transfer)
    {
        if (transfer.moving())
        {
            return "moving it to the new folder";
        }
        return transfer.clearing() ? "removing the network copy" : "adding it to your library";
    }

    /** What {@link #second} becomes while the row is focused, so its buttons fit (frame 04). */
    static String shortSecond(Transfer transfer, Now now)
    {
        return transfer.state == Transfer.State.NEEDS_OK ? needs(transfer) : second(transfer, now);
    }

    private static String needs(Transfer transfer)
    {
        if (transfer.leaves < 0)
        {
            return "Paused: needs " + size(-transfer.leaves) + " more room";
        }
        return "Paused: would leave " + size(transfer.leaves) + " free";
    }

    private static String under(Transfer transfer, Now now)
    {
        return transfer.leaves < 0 ? needs(transfer)
            : "Paused: would leave " + size(transfer.leaves) + ", under the " + now.keepFree + "% you keep free";
    }

    private static String pace(Transfer transfer, Now now)
    {
        if (transfer.slowedForScan)
        {
            return "slowed for the scan";
        }
        if (transfer.slowed)
        {
            return "slowed while you watch";
        }
        return transfer.boosted || now.everyoneBoosted ? "boosted until done" : "";
    }

    private static String soFar(Transfer transfer)
    {
        if (transfer.size <= 0)
        {
            return "";
        }
        return transfer.done > 0 ? amount(transfer.done, transfer.size) : size(transfer.size);
    }

    private static String waitsFor(Transfer transfer, Now now)
    {
        if (transfer.nextTry > now.time)
        {
            return nextTry(transfer.why);
        }
        switch (transfer.hold)
        {
            case SCAN:
                return "after the scan";
            case WATCHING:
                return "after you've watched";
            case TURN:
                if (transfer.newEpisode)
                {
                    return "new episode";
                }
                return now.atOnce == 1 ? "one copy at a time" : now.atOnce + " copies at a time";
            default:
                return transfer.newEpisode ? "new episode" : "about to start";
        }
    }

    private static String nextTry(Transfer.Why why)
    {
        switch (why)
        {
            case DRIVE_AWAY:
                return "goes on when its drive is back";
            case CHANGING:
                return "still being written, tries again by itself";
            case CHECK_FAILED:
                return "didn't match, copied again by itself";
            default:
                return "no answer yet, tries again by itself";
        }
    }

    private static String stopped(Transfer transfer)
    {
        switch (transfer.why)
        {
            case FULL:
                return "The drive it goes to is full";
            case GONE:
                return "It's no longer on " + transfer.place;
            case TOO_BIG:
                return "The drive it goes to can't hold a file over 4 GB";
            case CHECK_FAILED:
                return "The copy didn't match the original, twice";
            case UNREACHABLE:
                return transfer.place + " doesn't answer";
            default:
                return "The folder it goes to can't be written to";
        }
    }

    private static String network(Transfer transfer)
    {
        if (transfer.sourceRemoved)
        {
            return "network copy removed";
        }
        if (transfer.sourceWaits)
        {
            return "network copy kept, not in your library yet";
        }
        return transfer.sourceLeft ? "network copy couldn't be removed" : "";
    }

    /** The pill, or null for a row without one. */
    static String pill(Transfer transfer)
    {
        switch (transfer.state)
        {
            case NEEDS_OK:
                return "Needs your OK";
            case STOPPED:
                return "Stopped";
            case WAITING:
                return "Waiting";
            case FINISHED:
                return "Copied and checked";
            default:
                return null;
        }
    }

    /** The pill of a file's own row in the folder list while it is on its way (frame 02), or null. */
    public static String filePill(Transfer transfer)
    {
        if (transfer == null || !transfer.unfinished())
        {
            return null;
        }
        switch (transfer.state)
        {
            case COPYING:
                return "Copying · " + transfer.percent() + "%";
            case CHECKING:
            case MATCHING:
                return "Checking";
            case PAUSED:
                return "Paused";
            default:
                return pill(transfer);
        }
    }

    /** "Every new episode, from any connection · last: S1 E6 today". */
    static String following(FollowedSeries series, long now)
    {
        String always = "Every new episode, from any connection";
        if (series.last.isEmpty())
        {
            return always;
        }
        String day = OnboardingWords.when(series.lastAt, now);
        String when = day.substring(0, day.indexOf(" · "));
        boolean near = "Today".equals(when) || "Yesterday".equals(when);
        return always + " · last: " + series.last + " " + (near ? when.toLowerCase(Locale.UK) : when);
    }

    /** "10% · 100 GB"; without the amount while the drive isn't known. */
    static String keepFree(int percent, long total)
    {
        return total <= 0 ? percent + "%" : percent + "% · " + size(TransferRules.keptFree(total, percent));
    }

    /** "7 days", or "Never". */
    static String clearAfter(int days)
    {
        return days == 0 ? "Never" : days == 1 ? "1 day" : days + " days";
    }

    /** The folder for new copies was changed while some are under way (#272). */
    static String sendOn(int copies)
    {
        return copies == 1 ? "Send the copy in progress to the new folder too?"
                           : "Send the " + copies + " copies in progress to the new folder too?";
    }

    /** Remove the network copy was switched on with copies already done (#273). */
    static String alsoRemove(int copies)
    {
        return copies == 1 ? "Also remove the network copy of the video already copied and checked?"
                           : "Also remove the network copies of the " + copies + " videos already copied and checked?";
    }

    /** The row that offers what is left of #273 and #314. */
    static String stillThere(int copies)
    {
        return copies == 1 ? "1 network copy is still there" : copies + " network copies are still there";
    }

    /** "2 from Seedbox · 1 from Put.io". */
    static String from(List<Transfer> copies)
    {
        Map<String, Integer> places = new LinkedHashMap<>();
        for (Transfer copy : copies)
        {
            places.merge(copy.place, 1, Integer::sum);
        }
        List<String> said = new ArrayList<>();
        places.forEach((place, count) -> said.add(count + " from " + place));
        return String.join(" · ", said);
    }

    static String whileWatching(String choice)
    {
        if (TransferRules.PAUSE.equals(choice))
        {
            return "Pause";
        }
        return TransferRules.CARRY_ON.equals(choice) ? "Carry on" : "Slow down";
    }

    /** "02:00–07:00", or "Off". */
    static String fullSpeed(int from)
    {
        return from < 0 ? "Off" : String.format(Locale.UK, "%02d:00–%02d:00", from,
                                                TransferRules.fullSpeedUntil(from));
    }

    private static String dots(String... parts)
    {
        List<String> said = new ArrayList<>();
        for (String part : parts)
        {
            if (part != null && !part.isEmpty())
            {
                said.add(part);
            }
        }
        return String.join(" · ", said);
    }
}
