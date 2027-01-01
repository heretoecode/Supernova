package com.archos.mediacenter.video.requests;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Objects;

/**
 * #364: the one state pill (DISCOVER_REQUEST.md): Request · Requested · Waiting for approval · Downloading n% · In your
 * library · Out 14 Feb. Read from what Seerr says of a title; "Arrived" is there, but not yet in this library.
 */
public final class TitleState
{
    public enum Kind
    {
        REQUEST, REQUESTED, WAITING, DOWNLOADING, ARRIVED, IN_LIBRARY, OUT
    }

    /** Seerr hasn't said yet. */
    public static final TitleState UNKNOWN = new TitleState(Kind.REQUEST, 0, 0, null);
    static final TitleState NONE = new TitleState(Kind.REQUEST, 0, 0, null);
    public static final TitleState HERE = new TitleState(Kind.IN_LIBRARY, 0, 0, null);
    public static final TitleState ASKED = new TitleState(Kind.REQUESTED, 0, 0, null);

    public final Kind kind;
    /** How much has come, while it downloads. */
    public final int percent;
    /** Until it is here, while it downloads; 0 when nobody knows. */
    public final int minutes;
    /** When it comes out, if that is still ahead; also of a title already asked for. */
    public final LocalDate out;

    TitleState(Kind kind, int percent, int minutes, LocalDate out)
    {
        this.kind = kind;
        this.percent = percent;
        this.minutes = minutes;
        this.out = out;
    }

    /** {@code media} is Seerr's mediaInfo, null for a title it has never heard of. */
    static TitleState of(JSONObject media, String released, LocalDate today)
    {
        LocalDate date = date(released);
        LocalDate ahead = date != null && date.isAfter(today) ? date : null;
        int status = media == null ? 0 : media.optInt("status");
        JSONArray coming = media == null ? null : media.optJSONArray("downloadStatus");
        if (coming != null && coming.length() > 0)
        {
            return downloading(coming, ahead);
        }
        if (status == 2 || asked(media, 1))
        {
            return new TitleState(Kind.WAITING, 0, 0, ahead);
        }
        if (status == 3 || status == 4 && asked(media, 2))
        {
            return new TitleState(Kind.REQUESTED, 0, 0, ahead);
        }
        if (status == 4 || status == 5)
        {
            return new TitleState(Kind.ARRIVED, 0, 0, null);
        }
        return ahead == null ? NONE : new TitleState(Kind.OUT, 0, 0, ahead);
    }

    private static boolean asked(JSONObject media, int status)
    {
        JSONArray requests = media == null ? null : media.optJSONArray("requests");
        for (int i = 0; requests != null && i < requests.length(); i++)
        {
            JSONObject request = requests.optJSONObject(i);
            if (request != null && request.optInt("status") == status)
            {
                return true;
            }
        }
        return false;
    }

    /** All that is on its way together; an episode counts as much as it weighs. */
    private static TitleState downloading(JSONArray coming, LocalDate ahead)
    {
        double whole = 0;
        double left = 0;
        int minutes = 0;
        for (int i = 0; i < coming.length(); i++)
        {
            JSONObject one = coming.optJSONObject(i);
            if (one == null)
            {
                continue;
            }
            whole += Math.max(0, one.optDouble("size", 0));
            left += Math.max(0, one.optDouble("sizeLeft", 0));
            minutes = Math.max(minutes, minutes(one.optString("timeLeft")));
        }
        int percent = whole <= 0 ? 0 : (int) Math.floor(100 * (whole - Math.min(left, whole)) / whole);
        return new TitleState(Kind.DOWNLOADING, percent, minutes, ahead);
    }

    /** From "00:18:40" or "1.02:03:04" (days first), rounded up. */
    static int minutes(String timeLeft)
    {
        java.util.regex.Matcher time =
            java.util.regex.Pattern.compile("(?:(\\d{1,4})\\.)?(\\d{1,2}):(\\d{2}):(\\d{2})(?:\\.\\d+)?")
                .matcher(timeLeft == null ? "" : timeLeft);
        if (!time.matches())
        {
            return 0;
        }
        int days = time.group(1) == null ? 0 : Integer.parseInt(time.group(1));
        int whole = (days * 24 + Integer.parseInt(time.group(2))) * 60 + Integer.parseInt(time.group(3));
        return Integer.parseInt(time.group(4)) > 0 ? whole + 1 : whole;
    }

    /** From "2027-02-14" or a whole moment; null for anything else. */
    static LocalDate date(String words)
    {
        if (words == null || words.length() < 10)
        {
            return null;
        }
        try
        {
            return LocalDate.parse(words.substring(0, 10));
        }
        catch (DateTimeParseException none)
        {
            return null;
        }
    }

    /** The pill's words. */
    public String words()
    {
        switch (kind)
        {
            case REQUESTED:
                return "Requested";
            case WAITING:
                return "Waiting for approval";
            case DOWNLOADING:
                return "Downloading · " + percent + "%";
            case ARRIVED:
                return "Arrived";
            case IN_LIBRARY:
                return "In your library";
            case OUT:
                return out(out);
            default:
                return "Request";
        }
    }

    /** "Out 14 Feb", or with its year when that isn't this one or the next few months. */
    static String out(LocalDate date)
    {
        boolean near = date.isBefore(LocalDate.now().plusMonths(10));
        return "Out " + date.format(DateTimeFormatter.ofPattern(near ? "d MMM" : "d MMM yyyy", Locale.UK));
    }

    /** "about 20 min", "about 3 h"; empty when nobody knows. */
    public String left()
    {
        if (kind != Kind.DOWNLOADING || minutes <= 0)
        {
            return "";
        }
        int shown = minutes <= 10 ? minutes : (minutes + 4) / 5 * 5;
        return "about " + (shown < 90 ? shown + " min" : Math.round(shown / 60f) + " h");
    }

    /** Among what was asked for: a title that isn't out yet says when it is, which is why nothing has come. */
    public TitleState listed()
    {
        return kind == Kind.REQUESTED && out != null ? new TitleState(Kind.OUT, 0, 0, out) : this;
    }

    /** Asked for, and not all here: there is something to cancel. */
    public boolean onItsWay()
    {
        return kind == Kind.REQUESTED || kind == Kind.WAITING || kind == Kind.DOWNLOADING;
    }

    /** Nobody has asked for it. */
    public boolean free()
    {
        return kind == Kind.REQUEST || kind == Kind.OUT;
    }

    @Override
    public boolean equals(Object other)
    {
        return other instanceof TitleState && kind == ((TitleState) other).kind
            && percent == ((TitleState) other).percent && minutes == ((TitleState) other).minutes
            && Objects.equals(out, ((TitleState) other).out);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(kind, percent, minutes, out);
    }
}
