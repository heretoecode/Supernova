package com.archos.mediacenter.video.streaming;

import android.app.Dialog;
import android.content.Context;
import android.view.*;
import android.widget.ImageView;
import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.ProviderMonogram;
import java.util.*;
import org.json.*;
import com.archos.mediacenter.video.R;

/** Shared authentic transparent marks. Missing assets use a semantic glyph, never an opaque tile. */
public final class PreviewProviderIcons {
    public static Map<String, String> catalogue(Context c) {
        Map<String, String> result = new HashMap<>();
        try {
            JSONArray rows = new JSONArray(
                StreamingRepository.prefs(c).getString("streaming_catalogue_" + StreamingRepository.country(c), "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONObject p = rows.getJSONObject(i);
                result.put(p.getString("id"), p.optString("logo"));
            }
        } catch (JSONException ignored) {
        }
        return result;
    }

    public static int resource(String name) {
        String key = name == null ? "" : name.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
        switch (key) {
        case "netflix":
        case "netflix standard with ads":
        case "netflix basic with ads":
            return R.drawable.provider_netflix;
        case "apple tv":
        case "apple tv+":
        case "apple tv plus":
        case "apple tv store":
            return R.drawable.provider_appletv;
        case "paramount+":
        case "paramount plus":
            return R.drawable.provider_paramountplus;
        case "hbo":
            return R.drawable.provider_hbo;
        case "hbo max":
            return R.drawable.provider_hbomax;
        case "disney+":
        case "disney plus":
            return R.drawable.provider_disneyplus_symbol;
        case "amazon prime video":
        case "prime video":
        case "amazon prime video with ads":
            return R.drawable.provider_primevideo_symbol;
        case "britbox":
            return R.drawable.provider_britbox;
        case "mubi":
            return R.drawable.provider_mubi;
        case "crunchyroll":
            return R.drawable.provider_crunchyroll;
        default:
            return 0;
        }
    }

    /** R121: the whole wordmark for a service whose usual mark is its symbol alone. Pure, for tests. */
    public static int whole(int resource) {
        if (resource == R.drawable.provider_disneyplus_symbol)
            return R.drawable.provider_disneyplus;
        if (resource == R.drawable.provider_primevideo_symbol)
            return R.drawable.provider_primevideo;
        return resource;
    }

    /** The service's brand colour for its mark; 0 keeps it white (Apple TV, MUBI, HBO). Pure, for tests. */
    public static int brand(String name) {
        int resource = resource(name);
        if (resource == R.drawable.provider_netflix)
            return 0xFFE50914;
        if (resource == R.drawable.provider_primevideo_symbol)
            return 0xFF00A8E1;
        if (resource == R.drawable.provider_disneyplus_symbol)
            return 0xFF1A73E8;
        if (resource == R.drawable.provider_paramountplus)
            return 0xFF0064FF;
        if (resource == R.drawable.provider_hbomax)
            return 0xFF9B4DFF;
        if (resource == R.drawable.provider_crunchyroll)
            return 0xFFF47521;
        if (resource == R.drawable.provider_britbox)
            return 0xFF00B2E3;
        return 0;
    }

    private static StreamingRepository.Provider provider(Context c, String path) {
        if (path == null || !path.matches("/[A-Za-z0-9._-]+"))
            return null;
        try {
            JSONArray rows = new JSONArray(
                StreamingRepository.prefs(c).getString("streaming_catalogue_" + StreamingRepository.country(c), "[]"));
            for (int i = 0; i < rows.length(); i++) {
                JSONObject p = rows.getJSONObject(i);
                if (path.equals(p.optString("logo")))
                    return new StreamingRepository.Provider(p.getInt("id"), p.getString("name"), path);
            }
        } catch (JSONException ignored) {
        }
        return null;
    }

    public static void bind(Dialog dialog, int row, String path) {
        bind(dialog, row, path, "provider.choice");
    }

    public static void bind(Dialog dialog, int row, String path, String surface) {
        bindProvider(dialog, row, provider(dialog.getContext(), path), surface);
    }

    public static void bindProvider(Dialog dialog, int row, StreamingRepository.Provider provider, String surface) {
        if (dialog.getWindow() == null)
            return;
        View found = dialog.getWindow().getDecorView().findViewWithTag(row);
        if (!(found instanceof ViewGroup) || ((ViewGroup)found).getChildCount() == 0)
            return;
        View child = ((ViewGroup)found).getChildAt(0);
        if (child instanceof ImageView)
            bindProvider((ImageView)child, provider, 0, surface);
    }

    public static void bind(ImageView icon, String path, long media, String surface) {
        bindProvider(icon, provider(icon.getContext(), path), media, surface);
    }

    public static void bindProvider(ImageView icon, StreamingRepository.Provider provider, long media, String surface) {
        ArtworkRequest.cancel(icon);
        icon.clearColorFilter();
        // R89 (owner, 11 Dec; RULES §23.9): a service logo keeps its own colour, focused or not; focus paints skip it.
        icon.setTag(com.archos.mediacenter.video.R.id.supernova_keep_colour, Boolean.TRUE);
        icon.setBackground(null);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int resource = provider == null ? 0 : resource(provider.name);
        // R121 (owner, 114337): More Like This shows the service's whole official logo (RULES §13), not the symbol
        // alone (Disney+ showed only its blue arc).
        if (surface != null && (surface.startsWith("details.related") || surface.equals("home.trakt")))
            resource = whole(resource);
        // Approved 2 Nov 2026: official single-colour symbol in a uniform tile; a monogram tile is the last resort.
        if (resource != 0) {
            icon.setImageResource(resource);
            // Service logos in their own colour, no background (D20, RULES §13): each mark in its brand colour.
            int colour = brand(provider.name);
            if (colour == 0 && resource == R.drawable.provider_disneyplus)
                colour = 0xFF1A73E8;
            if (colour == 0 && resource == R.drawable.provider_primevideo)
                colour = 0xFF00A8E1;
            if (colour != 0)
                icon.setColorFilter(new android.graphics.PorterDuffColorFilter(
                    colour, android.graphics.PorterDuff.Mode.SRC_IN));
        }
        else {
            ProviderMonogram letters = new ProviderMonogram(provider == null ? "" : provider.name);
            icon.setImageDrawable(letters);
            // R132 (owner, 12 Dec): a service with no mark of ours shows its own colour logo from TMDB's catalogue;
            // the letters stay only while it loads or if it can't be fetched.
            android.net.Uri logo = provider == null ? null : logoUri(provider.logo);
            if (logo != null && "settings.providers".equals(surface))
                ArtworkRequest.load(icon, logo, media, surface, "logo",
                    com.squareup.picasso.Picasso.get().load(logo).placeholder(letters).error(letters), true);
        }
        if ("provider.choice".equals(surface) && icon.getLayoutParams() != null) {
            float d = icon.getResources().getDisplayMetrics().density;
            icon.getLayoutParams().width = Math.round(28 * d);
            icon.getLayoutParams().height = Math.round(17 * d);
            icon.requestLayout();
        }
    }

    /** R132: TMDB's colour logo for a catalogue path ("/abc.jpg"); null for anything else. Pure. */
    public static android.net.Uri logoUri(String path) {
        if (path == null || !path.matches("/[A-Za-z0-9._-]+"))
            return null;
        return android.net.Uri.parse("https://image.tmdb.org/t/p/w92" + path);
    }

    private PreviewProviderIcons() {
    }
}
