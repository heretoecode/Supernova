package com.archos.mediacenter.video.requests;

import android.content.Context;
import android.content.SharedPreferences;

import com.archos.medialib.SealedText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.HttpUrl;

/**
 * #363: one of the owner's own servers (Seerr, Sonarr, Radarr): where it is, its key, and what it last said. One
 * connection each, used by everything. Kept in a file of its own that no backup reads; the key is sealed, as the
 * network logins are. Neither the address nor the key is ever written in a log or a report.
 */
public enum MediaServer
{
    SEERR("Seerr", "5055", "/api/v1/"),
    SONARR("Sonarr", "8989", "/api/v3/"),
    RADARR("Radarr", "7878", "/api/v3/");

    /** Not the app's settings: backups hold those. */
    static final String STORE = "media-servers";
    /** http:// or https:// if typed, the server, its port if typed, and what follows; no name and password in it. */
    private static final Pattern ADDRESS = Pattern.compile("(?i)(?:(https?)://)?(\\[[0-9a-f:]+\\]|[^/:?#@\\s\\[\\]]+)"
                                                           + "(?::(\\d{1,5}))?(/[^?#\\s]*)?(?:[?#]\\S*)?");
    private static final int SHOWN = 4;
    private static final String DOTS = "••••••••";

    public final String label;
    final String port;
    final String api;

    MediaServer(String label, String port, String api)
    {
        this.label = label;
        this.port = port;
        this.api = api;
    }

    /** The name its answers are counted under in the diagnostics. */
    public String service()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }

    private String key(String what)
    {
        return service() + "_" + what;
    }

    public String address(Context context)
    {
        return store(context).getString(key("address"), "");
    }

    /** Asks the Keystore the first time: off the main thread. */
    String apiKey(Context context)
    {
        String opened = SealedText.open(store(context).getString(key("key"), ""));
        return opened == null ? "" : opened;
    }

    /** "••••••••3f9a": its last four, which were set beside it when it was typed; "" without a key. */
    public String maskedKey(Context context)
    {
        String end = store(context).getString(key("end"), "");
        return hasKey(context) ? DOTS + end : "";
    }

    /** A key as it may be shown: dots and its last four, and only dots for one too short to be one. Pure. */
    public static String mask(String typed)
    {
        return typed.isEmpty() ? "" : DOTS + end(typed);
    }

    private static String end(String typed)
    {
        return typed.length() >= 3 * SHOWN ? typed.substring(typed.length() - SHOWN) : "";
    }

    public boolean hasKey(Context context)
    {
        return !store(context).getString(key("key"), "").isEmpty();
    }

    /** It has an address and a key, and has answered with them. */
    public boolean connected(Context context)
    {
        return store(context).getBoolean(key("connected"), false);
    }

    /** What it said when it was last tested, or what went wrong. */
    public String said(Context context)
    {
        return store(context).getString(key("said"), "");
    }

    /** A new address has yet to answer. What is typed wrong is kept too, so that it can be put right. */
    public void setAddress(Context context, String typed)
    {
        store(context).edit().putString(key("address"), typed.trim()).remove(key("said")).remove(key("connected"))
            .apply();
    }

    public void setApiKey(Context context, String typed)
    {
        String plain = typed.trim();
        store(context).edit().putString(key("key"), SealedText.seal(plain)).putString(key("end"), end(plain))
            .remove(key("said")).remove(key("connected")).apply();
    }

    /** It answered at this address (the one typed, in full). */
    void answered(Context context, String address, String said)
    {
        store(context).edit().putString(key("address"), address).putString(key("said"), said)
            .putBoolean(key("connected"), true).apply();
    }

    /** It didn't. One that was connected stays so: a server that is off for the evening isn't a new server. */
    void failed(Context context, String why)
    {
        store(context).edit().putString(key("said"), why).apply();
    }

    public void disconnect(Context context)
    {
        SharedPreferences.Editor edit = store(context).edit();
        for (String what : new String[] {"address", "key", "end", "connected", "said", "as", "as_name", "ask"})
        {
            edit.remove(key(what));
        }
        edit.apply();
    }

    /** Seerr's user the requests are sent as; 0 for whoever the key belongs to. */
    public int requestAs(Context context)
    {
        return store(context).getInt(key("as"), 0);
    }

    public String requestAsName(Context context)
    {
        return requestAs(context) == 0 ? "Me" : store(context).getString(key("as_name"), "Me");
    }

    public void requestAs(Context context, int user, String name)
    {
        store(context).edit().putInt(key("as"), user).putString(key("as_name"), name).apply();
    }

    public boolean asksFirst(Context context)
    {
        return store(context).getBoolean(key("ask"), false);
    }

    public void askFirst(Context context, boolean ask)
    {
        store(context).edit().putBoolean(key("ask"), ask).apply();
    }

    /** Any of the three has answered: there is something to ask. */
    public static boolean any(Context context)
    {
        for (MediaServer server : values())
        {
            if (server.connected(context))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Where a server may be for what was typed, the likeliest first; none for what can't be an address. With
     * http:// or https:// typed it is there or nowhere. Without, it is the port typed, or its usual one, and then the
     * web's own. What was copied with the page's own path (/settings, /api/v3) loses it. Pure.
     */
    List<String> places(String typed)
    {
        List<String> places = new ArrayList<>();
        Matcher parts = ADDRESS.matcher(typed == null ? "" : typed.trim());
        if (!parts.matches())
        {
            return places;
        }
        String scheme = parts.group(1) == null ? null : parts.group(1).toLowerCase(Locale.ROOT);
        String host = parts.group(2).toLowerCase(Locale.ROOT);
        String typedPort = parts.group(3) == null ? "" : ":" + parts.group(3);
        String path = path(parts.group(4));
        if (scheme != null)
        {
            add(places, scheme + "://" + host + typedPort + path);
        }
        else if (!typedPort.isEmpty())
        {
            add(places, "http://" + host + typedPort + path);
            add(places, "https://" + host + typedPort + path);
        }
        else
        {
            if (host.contains(".") && !host.matches("[\\d.]+"))
            {
                add(places, "https://" + host + path);
            }
            add(places, "http://" + host + ":" + port + path);
            add(places, "http://" + host + path);
        }
        return places;
    }

    private static void add(List<String> places, String place)
    {
        if (HttpUrl.parse(place) != null)
        {
            places.add(place);
        }
    }

    private static String path(String typed)
    {
        String path = typed == null ? "" : typed;
        path = path.replaceFirst("(?i)/(?:api|settings|login|discover|calendar|system)(?:/.*)?$", "");
        while (path.endsWith("/"))
        {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    /** "seedbox.example:8989": an address without its http://, for a row. Pure. */
    public static String shortened(String address)
    {
        return address.replaceFirst("(?i)^https?://", "");
    }
}
