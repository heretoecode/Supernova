package com.archos.mediacenter.video.people;

/** A shared collection anyone makes: Christmas, Classics (USERS_TAGS.md). */
public final class Tag
{
    /** Show as a row on Home: Off, Always, In season. */
    public static final String OFF = "off";
    public static final String ALWAYS = "always";
    public static final String SEASON = "season";

    public final long id;
    public final String name;
    public final String icon;
    public final long madeBy;
    public final String home;
    /** The season's first and last day as month × 100 + day (1201 to 106 runs over New Year). */
    public final int from;
    public final int until;

    public Tag(long id, String name, String icon, long madeBy, String home, int from, int until)
    {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.madeBy = madeBy;
        this.home = home;
        this.from = from;
        this.until = until;
    }

    /** True when its row is on Home on this day (month × 100 + day). */
    public boolean onHome(int day)
    {
        if (home.equals(ALWAYS))
        {
            return true;
        }
        if (!home.equals(SEASON))
        {
            return false;
        }
        return from <= until ? day >= from && day <= until : day >= from || day <= until;
    }
}
