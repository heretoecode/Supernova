package com.archos.mediacenter.video.leanback.details;

import android.os.Bundle;

/** Where the remote stands on a Details page, kept while Android has taken the page away (R360). */
final class DetailsPlace
{
    private static final String TITLE = "details_title";
    private static final String SECTION = "details_section";
    private static final String ITEM = "details_item";
    private static final String OFFER = "details_offer";
    private static final String SEASON = "details_season";

    /** Whose page it is; no other title's page has any use for it. */
    final String title;
    /** The open tab. */
    final String section;
    /** The tag of what the remote stands on: words, or a number for a streaming service; null for nothing here. */
    final Object item;
    /** The season of the row it is in, which tells one season's card from another's; -1 when in no such row. */
    final int season;

    DetailsPlace(String title, String section, Object item, int season)
    {
        this.title = title;
        this.section = section;
        this.item = item;
        this.season = season;
    }

    /** Among the tabs or what they show, rather than on the title's own buttons above them. */
    boolean belowTheTitle()
    {
        return item instanceof String && !((String) item).startsWith("action:");
    }

    void into(Bundle kept)
    {
        kept.putString(TITLE, title);
        kept.putString(SECTION, section);
        kept.putInt(SEASON, season);
        if (item instanceof String)
        {
            kept.putString(ITEM, (String) item);
        }
        else if (item instanceof Long)
        {
            kept.putLong(OFFER, (Long) item);
        }
    }

    static DetailsPlace from(Bundle kept)
    {
        Object item = kept.containsKey(OFFER) ? (Object) kept.getLong(OFFER) : kept.getString(ITEM);
        return new DetailsPlace(kept.getString(TITLE, ""), kept.getString(SECTION, ""), item, kept.getInt(SEASON, -1));
    }
}
