package com.archos.mediacenter.video.leanback.homescreen;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import androidx.tvprovider.media.tv.ChannelLogoUtils;
import androidx.tvprovider.media.tv.TvContractCompat;
import androidx.tvprovider.media.tv.TvContractCompat.Channels;
import androidx.tvprovider.media.tv.TvContractCompat.PreviewPrograms;
import androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What Supernova has on the Shield's home screen, as Android keeps it: rows ("channels"), their titles ("preview
 * programs") and Play Next ("watch next programs"). Only what differs is written, so the home screen doesn't flicker
 * and a title keeps its place. An app sees nothing but its own. Worker only.
 */
@SuppressLint("RestrictedApi") // the columns are TvContract's public ones; only the interface they sit in is not
final class HomeScreenStore
{
    /** Marks a row as one of these; NOVA's old ones have no such mark. */
    private static final String MARK = "supernova:";
    private static final int LOGO_PX = 160;

    /** One row that is there. */
    static final class There
    {
        final long id;
        final String row;
        final String name;
        /** False until Android's own question is answered with yes, and again once the row is taken off there. */
        final boolean seen;

        There(long id, String row, String name, boolean seen)
        {
            this.id = id;
            this.row = row;
            this.name = name;
            this.seen = seen;
        }
    }

    private final Context context;
    private final ContentResolver resolver;

    HomeScreenStore(Context context)
    {
        this.context = context;
        resolver = context.getContentResolver();
    }

    /** Supernova's rows by their Home row. Anything else of ours (NOVA's rows of old, one row twice) goes. */
    Map<String, There> rows()
    {
        Map<String, There> rows = new LinkedHashMap<>();
        Set<Long> others = new HashSet<>();
        String[] columns = {Channels._ID, Channels.COLUMN_INTERNAL_PROVIDER_ID, Channels.COLUMN_DISPLAY_NAME,
                            Channels.COLUMN_BROWSABLE};
        try (Cursor found = resolver.query(Channels.CONTENT_URI, columns, null, null, null))
        {
            while (found != null && found.moveToNext())
            {
                String mark = found.getString(1);
                String row = mark != null && mark.startsWith(MARK) ? mark.substring(MARK.length()) : null;
                if (row == null || rows.containsKey(row))
                {
                    others.add(found.getLong(0));
                    continue;
                }
                rows.put(row, new There(found.getLong(0), row, found.getString(2), found.getInt(3) == 1));
            }
        }
        for (long other : others)
        {
            resolver.delete(TvContractCompat.buildChannelUri(other), null, null);
        }
        return rows;
    }

    /** A new row, led by Supernova's tile; null when Android has nowhere to put one. */
    There add(String row, String name, Intent opens)
    {
        ContentValues values = new ContentValues();
        values.put(Channels.COLUMN_TYPE, Channels.TYPE_PREVIEW);
        values.put(Channels.COLUMN_INTERNAL_PROVIDER_ID, MARK + row);
        values.put(Channels.COLUMN_DISPLAY_NAME, name);
        values.put(Channels.COLUMN_APP_LINK_INTENT_URI, opens.toUri(Intent.URI_INTENT_SCHEME));
        Uri made = resolver.insert(Channels.CONTENT_URI, values);
        if (made == null)
        {
            return null;
        }
        long id = ContentUris.parseId(made);
        ChannelLogoUtils.storeChannelLogo(context, id, logo());
        return new There(id, row, name, false);
    }

    /** Asks Android to show it; Android does so unasked for an app's first row alone. */
    void show(There row)
    {
        TvContractCompat.requestChannelBrowsable(context, row.id);
    }

    private Bitmap logo()
    {
        Bitmap logo = Bitmap.createBitmap(LOGO_PX, LOGO_PX, Bitmap.Config.ARGB_8888);
        Drawable icon = context.getApplicationInfo().loadIcon(context.getPackageManager());
        icon.setBounds(0, 0, LOGO_PX, LOGO_PX);
        icon.draw(new Canvas(logo));
        return logo;
    }

    void rename(There row, String name)
    {
        ContentValues values = new ContentValues();
        values.put(Channels.COLUMN_DISPLAY_NAME, name);
        resolver.update(TvContractCompat.buildChannelUri(row.id), values, null, null);
    }

    /** Its titles go with it. */
    void remove(There row)
    {
        resolver.delete(TvContractCompat.buildChannelUri(row.id), null, null);
    }

    /** Makes a row hold exactly these titles, in this order; answers how many had to be written. */
    int titles(There row, List<ContentValues> titles)
    {
        int weight = titles.size();
        for (ContentValues title : titles)
        {
            title.put(PreviewPrograms.COLUMN_CHANNEL_ID, row.id);
            title.put(PreviewPrograms.COLUMN_WEIGHT, weight--);
        }
        return same(TvContractCompat.buildPreviewProgramsUriForChannel(row.id), PreviewPrograms.CONTENT_URI, titles);
    }

    int playNext(List<ContentValues> titles)
    {
        // One that was taken out stays unseen whatever is written to it: watched again, it comes as a new one.
        for (long unseen : takenOut(null))
        {
            resolver.delete(ContentUris.withAppendedId(WatchNextPrograms.CONTENT_URI, unseen), null, null);
        }
        return same(WatchNextPrograms.CONTENT_URI, WatchNextPrograms.CONTENT_URI, titles);
    }

    /**
     * Titles taken out of Play Next on the Shield, and when each was last watched as far as Play Next knew: Android
     * keeps them, unseen, for the app to hear of it.
     */
    Map<String, Long> takenOut()
    {
        Map<String, Long> out = new HashMap<>();
        takenOut(out);
        return out;
    }

    /** @return their numbers there; {@code watched} may be null */
    private Set<Long> takenOut(Map<String, Long> watched)
    {
        Set<Long> out = new HashSet<>();
        String[] columns = {WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID, WatchNextPrograms.COLUMN_BROWSABLE,
                            WatchNextPrograms._ID, WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS};
        try (Cursor found = resolver.query(WatchNextPrograms.CONTENT_URI, columns, null, null, null))
        {
            while (found != null && found.moveToNext())
            {
                if (found.isNull(1) || found.getInt(1) != 0)
                {
                    continue;
                }
                out.add(found.getLong(2));
                if (watched != null && found.getString(0) != null)
                {
                    watched.put(found.getString(0), found.getLong(3));
                }
            }
        }
        return out;
    }

    /** The pictures Play Next shows, for when it is left as it is. */
    Set<String> playNextPictures()
    {
        return pictures(WatchNextPrograms.CONTENT_URI);
    }

    /** The pictures a row shows, for one that is left as it is. */
    Set<String> pictures(There row)
    {
        return pictures(TvContractCompat.buildPreviewProgramsUriForChannel(row.id));
    }

    private Set<String> pictures(Uri listed)
    {
        Set<String> pictures = new HashSet<>();
        String[] columns = {PreviewPrograms.COLUMN_POSTER_ART_URI};
        try (Cursor found = resolver.query(listed, columns, null, null, null))
        {
            while (found != null && found.moveToNext())
            {
                if (found.getString(0) != null)
                {
                    pictures.add(Uri.parse(found.getString(0)).getLastPathSegment());
                }
            }
        }
        return pictures;
    }

    /** Everything of Supernova's goes; answers how much there was. */
    int clear()
    {
        int gone = playNext(List.of());
        for (There row : rows().values())
        {
            remove(row);
            gone++;
        }
        return gone;
    }

    /** {@code COLUMN_INTERNAL_PROVIDER_FLAG1} holds a sum of all that was written, so only a real change is again. */
    private int same(Uri listed, Uri all, List<ContentValues> wanted)
    {
        Map<String, long[]> there = new HashMap<>();
        Set<Long> gone = new HashSet<>();
        String[] columns = {PreviewPrograms._ID, PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID,
                            PreviewPrograms.COLUMN_INTERNAL_PROVIDER_FLAG1};
        try (Cursor found = resolver.query(listed, columns, null, null, null))
        {
            while (found != null && found.moveToNext())
            {
                String title = found.getString(1);
                if (title == null || there.containsKey(title))
                {
                    gone.add(found.getLong(0));
                    continue;
                }
                there.put(title, new long[] {found.getLong(0), found.getLong(2)});
            }
        }
        int written = 0;
        for (ContentValues title : wanted)
        {
            int sum = title.hashCode();
            title.put(PreviewPrograms.COLUMN_INTERNAL_PROVIDER_FLAG1, sum);
            long[] old = there.remove(title.getAsString(PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID));
            if (old == null)
            {
                resolver.insert(all, title);
                written++;
            }
            else if (old[1] != sum)
            {
                resolver.update(ContentUris.withAppendedId(all, old[0]), title, null, null);
                written++;
            }
        }
        for (long[] left : there.values())
        {
            gone.add(left[0]);
        }
        for (long id : gone)
        {
            resolver.delete(ContentUris.withAppendedId(all, id), null, null);
            written++;
        }
        return written;
    }
}
