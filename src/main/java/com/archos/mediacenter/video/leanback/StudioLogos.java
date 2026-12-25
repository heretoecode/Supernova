package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.net.Uri;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.squareup.picasso.Picasso;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * R94 (approved 11 Dec 2026; mock-up `library-filters-0158-25/tv/03`, picture 6): Studio / Network shows each one's
 * own logo, drawn white like our icons. TMDB sends the logo's address with the details already kept for each title,
 * so only the small picture itself is fetched. The TV or building icon stays where TMDB has no logo, or one that is
 * a filled shape and would turn into a white block.
 */
public final class StudioLogos
{
    /** The one box every logo is fitted into (#281, owner, 25 Dec: about 110 × 40 px at 1080p). */
    static final int WIDTH_DP = 55;
    static final int HEIGHT_DP = 20;
    /** The icon where there is no logo: a menu's own size. */
    private static final int ICON_DP = 18;
    /** From the box to the name, the same in every row. */
    static final int GAP_DP = 12;
    /** A picture that fills more of its own outline than this is a badge, not letters. */
    private static final float FILLED = 0.72f;
    private static final String KEPT = "studio_logos";
    private static final LruCache<String, Bitmap> WHITE = new LruCache<>(150);
    /** Names looked for since the app started and not found, or whose logo can't be drawn: asked once a run. */
    private static final Map<String, Boolean> WITHOUT = new ConcurrentHashMap<>();

    /** Fetches one logo; replaced in tests. */
    interface Fetch
    {
        Bitmap logo(Uri address) throws IOException;
    }

    static Fetch fetch = address -> Picasso.get().load(address).get();

    private StudioLogos()
    {
    }

    /** Makes room for the logos in {@code list} (rows in the order of {@code names}) and brings them in one by one. */
    static void show(Dialog list, List<Entry> pool, List<String> names)
    {
        List<ImageView> icons = room(list, names.size());
        if (icons.isEmpty())
        {
            return;
        }
        Context app = list.getContext().getApplicationContext();
        List<Entry> titles = new ArrayList<>(pool);
        BackgroundWork.run(() -> {
            Map<String, String> addresses = addresses(app, titles, names);
            for (int i = 0; i < icons.size(); i++)
            {
                String address = addresses.get(key(names.get(i)));
                ImageView icon = icons.get(i);
                if (address != null && icon != null)
                {
                    bringIn(list, icon, address);
                }
            }
        });
    }

    /** One logo at a time on the shared worker, so nothing else waits for the whole list. */
    private static void bringIn(Dialog list, ImageView icon, String address)
    {
        BackgroundWork.read(() -> list.isShowing() ? white(address) : null, logo -> {
            if (logo != null && list.isShowing())
            {
                icon.setPadding(0, 0, 0, 0);
                icon.setScaleType(ImageView.ScaleType.MATRIX);
                icon.setImageMatrix(fit(logo, icon.getLayoutParams().width, icon.getLayoutParams().height));
                icon.setImageBitmap(logo);
            }
        });
    }

    /**
     * In the middle of its box, as large as its width or its height lets it be: a word mark is as wide as the box and
     * a square one as high, so they weigh about the same (no ready-made scale type makes small ones larger).
     */
    static Matrix fit(Bitmap logo, int width, int height)
    {
        float scale = Math.min((float) width / logo.getWidth(), (float) height / logo.getHeight());
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate((width - logo.getWidth() * scale) / 2f, (height - logo.getHeight() * scale) / 2f);
        return matrix;
    }

    /** Widens each row's icon place, the icon in its middle; the list grows only if its longest name needs it. */
    private static List<ImageView> room(Dialog list, int count)
    {
        List<ImageView> icons = new ArrayList<>();
        if (list == null || list.getWindow() == null)
        {
            return icons;
        }
        View root = list.getWindow().getDecorView();
        Context context = list.getContext();
        int width = PreviewDialog.dp(context, WIDTH_DP);
        int height = PreviewDialog.dp(context, HEIGHT_DP);
        float longest = 0;
        for (int i = 0; i < count; i++)
        {
            TextView label = root.findViewWithTag("preview-label:" + i);
            ViewGroup row = label == null ? null : (ViewGroup) label.getParent();
            View first = row == null ? null : row.getChildAt(0);
            ImageView icon = first instanceof ImageView ? (ImageView) first : null;
            icons.add(icon);
            if (icon == null)
            {
                continue;
            }
            longest = Math.max(longest, label.getPaint().measureText(label.getText().toString()));
            icon.getLayoutParams().width = width;
            icon.getLayoutParams().height = height;
            int across = (width - PreviewDialog.dp(context, ICON_DP)) / 2;
            int above = (height - PreviewDialog.dp(context, ICON_DP)) / 2;
            icon.setPadding(across, above, across, above);
            if (label.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)
            {
                ((ViewGroup.MarginLayoutParams) label.getLayoutParams()).leftMargin = PreviewDialog.dp(context, GAP_DP);
            }
            icon.requestLayout();
        }
        widen(list, Math.round(longest) + width);
        return icons;
    }

    private static void widen(Dialog list, int content)
    {
        Context context = list.getContext();
        // Beside the logo and the name: the panel's and the row's padding, the gap after the logo and the tick.
        int around = PreviewDialog.dp(context, 12 + 15 + GAP_DP + 18 + 6)
            + 2 * SupernovaStyle.dp(context, SupernovaStyle.ROW_INSET_DP);
        WindowManager.LayoutParams at = list.getWindow().getAttributes();
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        int wide = Math.min(content + around, Math.round(screen * 0.5f));
        if (at.width <= 0 || wide <= at.width)
        {
            return;
        }
        boolean fromLeft = (at.gravity & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.LEFT;
        if (fromLeft && at.x + at.width > screen / 2)
        {
            // It stands at the right of the screen: its right edge stays where it is.
            at.x = Math.max(PreviewDialog.dp(context, 14), at.x - (wide - at.width));
        }
        at.width = wide;
        list.getWindow().setAttributes(at);
    }

    /** Each name's logo address: kept from before, else read from the details kept for the titles filed under it. */
    static Map<String, String> addresses(Context app, List<Entry> pool, List<String> names)
    {
        SharedPreferences kept = app.getSharedPreferences(KEPT, Context.MODE_PRIVATE);
        Map<String, String> found = new java.util.HashMap<>();
        java.util.Set<String> wanted = new java.util.HashSet<>();
        for (String name : names)
        {
            String key = key(name);
            String address = kept.getString(key, null);
            if (address != null)
            {
                found.put(key, address);
            }
            else if (!WITHOUT.containsKey(key))
            {
                wanted.add(key);
            }
        }
        SharedPreferences.Editor keep = kept.edit();
        for (Entry entry : pool)
        {
            if (wanted.isEmpty())
            {
                break;
            }
            if (entry.onlineId <= 0 || !filedUnder(entry, wanted))
            {
                continue;
            }
            String kind = entry.media instanceof Movie ? "movie" : "tv";
            JSONObject details = PreviewMetadataCache.read(app, kind, entry.onlineId, "");
            JSONObject data = details == null ? null : details.optJSONObject("data");
            if (data == null)
            {
                continue;
            }
            take(data.optJSONArray("networks"), wanted, found, keep);
            take(data.optJSONArray("production_companies"), wanted, found, keep);
        }
        keep.apply();
        for (String key : wanted)
        {
            WITHOUT.put(key, true);
        }
        return found;
    }

    private static boolean filedUnder(Entry entry, java.util.Set<String> wanted)
    {
        for (String studio : PreviewGenres.parse(entry.studio))
        {
            if (wanted.contains(key(studio)))
            {
                return true;
            }
        }
        return false;
    }

    private static void take(JSONArray companies, java.util.Set<String> wanted, Map<String, String> found,
                             SharedPreferences.Editor keep)
    {
        for (int i = 0; companies != null && i < companies.length(); i++)
        {
            JSONObject company = companies.optJSONObject(i);
            String key = company == null ? "" : key(company.optString("name"));
            String address = company == null ? "" : company.optString("logo_path");
            if (wanted.contains(key) && address.matches("/[A-Za-z0-9._-]+\\.(png|jpg)"))
            {
                wanted.remove(key);
                found.put(key, address);
                keep.putString(key, address);
            }
        }
    }

    private static String key(String name)
    {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    /** The logo at this address in white, or null when it can't be fetched or would only be a white block. */
    private static Bitmap white(String address)
    {
        Bitmap ready = WHITE.get(address);
        if (ready != null || WITHOUT.containsKey(address))
        {
            return ready;
        }
        try
        {
            Bitmap logo = fetch.logo(Uri.parse("https://image.tmdb.org/t/p/w185" + address));
            Bitmap white = logo == null ? null : whitened(logo);
            if (white == null)
            {
                WITHOUT.put(address, true);
                return null;
            }
            WHITE.put(address, white);
            return white;
        }
        catch (IOException | RuntimeException unavailable)
        {
            // No connection just now: the icon stays, and the next opening asks again.
            return null;
        }
    }

    /** The logo's shape filled white, without its empty edges; null for a filled badge or an empty picture. */
    static Bitmap whitened(Bitmap logo)
    {
        int width = logo.getWidth();
        int height = logo.getHeight();
        int[] pixels = new int[width * height];
        logo.getPixels(pixels, 0, width, 0, 0, width, height);
        Rect shape = new Rect(width, height, 0, 0);
        int solid = 0;
        for (int i = 0; i < pixels.length; i++)
        {
            int alpha = Color.alpha(pixels[i]);
            pixels[i] = Color.argb(alpha, 255, 255, 255);
            if (alpha > 32)
            {
                int x = i % width;
                int y = i / width;
                shape.set(Math.min(shape.left, x), Math.min(shape.top, y), Math.max(shape.right, x + 1),
                          Math.max(shape.bottom, y + 1));
                solid += alpha > 128 ? 1 : 0;
            }
        }
        if (shape.isEmpty() || solid > FILLED * shape.width() * shape.height())
        {
            return null;
        }
        Bitmap white = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        white.setPixels(pixels, 0, width, 0, 0, width, height);
        return Bitmap.createBitmap(white, shape.left, shape.top, shape.width(), shape.height());
    }

    /** 0.160.3: the logos held in memory go back when the app leaves the screen; they are read again when needed. */
    public static void release()
    {
        WHITE.evictAll();
    }

    /** For tests: forgets what was found. */
    static void forget(Context context)
    {
        WHITE.evictAll();
        WITHOUT.clear();
        context.getSharedPreferences(KEPT, Context.MODE_PRIVATE).edit().clear().commit();
    }
}
