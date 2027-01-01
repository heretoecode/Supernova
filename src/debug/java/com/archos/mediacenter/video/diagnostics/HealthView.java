package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Layout;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.Checkable;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.RequiresApi;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Everything that stands on the screen, view by view (the test expansion): where it is, what it says, how big and in
 * what colour, whether its words are cut, and which icon it shows. Too long for a broadcast's answer, so it is left in
 * the app's own folder, where tools/health/page.py reads it. Debug builds only, like {@link HealthProbe}.
 */
@RequiresApi(29)
final class HealthView
{
    private static final String FILE = "health-tree.json";
    private static final int DEEPEST_WRAP = 6;

    private HealthView()
    {
    }

    static JSONObject written(Context context) throws JSONException, IOException
    {
        JSONArray windows = new JSONArray();
        List<View> all = WindowInspector.getGlobalWindowViews();
        for (int number = 0; number < all.size(); number++)
        {
            View window = all.get(number);
            if (!window.isShown() || window.getWidth() == 0)
                continue;
            int[] at = new int[2];
            window.getLocationOnScreen(at);
            JSONArray views = new JSONArray();
            put(window, -1, at, views, 1f);
            windows.put(new JSONObject()
                            .put("window", number)
                            .put("focused", window.hasWindowFocus())
                            .put("views", views));
        }
        byte[] words = new JSONObject()
                           .put("screen", Diagnostics.screenNow())
                           .put("page", Diagnostics.openPage())
                           .put("windows", windows)
                           .toString()
                           .getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(words);
        }
        return new JSONObject().put("windows", windows.length()).put("bytes", words.length);
    }

    /**
     * Words put into the box being typed in, as another keyboard or the microphone would: the app's own keyboard has
     * no emoji and no Arabic, but a phone or a voice has. They come in base64, for a shell spoils them otherwise.
     */
    static JSONObject type(String coded) throws JSONException
    {
        String words = new String(android.util.Base64.decode(coded, 0), StandardCharsets.UTF_8);
        List<View> all = WindowInspector.getGlobalWindowViews();
        // A form and the people panels keep what is typed in a box that is never shown, and show it in their own words
        for (boolean unseen : new boolean[] {false, true})
        {
            for (int i = all.size() - 1; i >= 0; i--)
            {
                View window = all.get(i);
                EditText box = window.isShown() && (!unseen || keyboard(window)) ? box(window, unseen) : null;
                if (box != null)
                {
                    box.setText(words);
                    box.setSelection(box.length());
                    return new JSONObject().put("typed", box.length()).put("of", words.length())
                        .put("unseen", unseen).put("text", hidden(box) ? "" : box.getText().toString());
                }
            }
        }
        return new JSONObject().put("typed", -1);
    }

    /** Whether the app's own keyboard is on the screen in this window. */
    private static boolean keyboard(View view)
    {
        if (view instanceof com.archos.mediacenter.video.leanback.PreviewKeyboard)
            return view.isShown();
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                if (keyboard(((ViewGroup) view).getChildAt(i)))
                    return true;
        return false;
    }

    /** The box typed in: the one with the cursor, or the only one there is. */
    private static EditText box(View view, boolean unseen)
    {
        if (view.getVisibility() != View.VISIBLE && !unseen)
            return null;
        if (view instanceof EditText)
            return (EditText) view;
        EditText found = null;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                EditText one = box(((ViewGroup) view).getChildAt(i), unseen);
                if (one != null && (found == null || one.isSelected() || one.isFocused()))
                    found = one;
            }
        return found;
    }

    private static void put(View view, int parent, int[] window, JSONArray into, float above) throws JSONException
    {
        float alpha = above * view.getAlpha();
        if (view.getVisibility() != View.VISIBLE || alpha == 0)
            return;
        Rect seen = new Rect();
        boolean onScreen = view.getGlobalVisibleRect(seen);
        seen.offset(window[0], window[1]);
        JSONObject told = new JSONObject()
                              .put("in", parent)
                              .put("type", view.getClass().getSimpleName())
                              .put("box", numbers(place(view)));
        if (onScreen)
            told.put("seen", numbers(new RectF(seen)));
        if (alpha < 1)
            told.put("alpha", round(alpha));
        name(view, told);
        state(view, told);
        put(told, "back", drawable(view.getBackground(), 0));
        put(told, "front", drawable(view.getForeground(), 0));
        if (view instanceof TextView)
            words((TextView) view, told);
        if (view instanceof ImageView)
        {
            Drawable picture = ((ImageView) view).getDrawable();
            told.put("picture", picture == null ? new JSONObject().put("kind", "none") : drawable(picture, 0));
        }
        int own = into.length();
        into.put(told);
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                put(((ViewGroup) view).getChildAt(i), own, window, into, alpha);
    }

    /** Its whole place on the screen, grown or moved as it is drawn, even where something else cuts it off. */
    private static RectF place(View view)
    {
        Matrix matrix = new Matrix();
        view.transformMatrixToGlobal(matrix);
        RectF box = new RectF(0, 0, view.getWidth(), view.getHeight());
        // On the whole screen already, the window's own place included
        matrix.mapRect(box);
        return box;
    }

    private static JSONArray numbers(RectF box) throws JSONException
    {
        return new JSONArray().put(round(box.left)).put(round(box.top)).put(round(box.right)).put(round(box.bottom));
    }

    private static double round(float value)
    {
        return Math.round(value * 10) / 10.0;
    }

    private static void put(JSONObject told, String name, JSONObject value) throws JSONException
    {
        if (value != null)
            told.put(name, value);
    }

    private static void name(View view, JSONObject told) throws JSONException
    {
        Object semantic = view.getTag(R.id.preview_diagnostic_semantic);
        if (semantic instanceof String)
            told.put("semantic", semantic);
        if (view.getTag() instanceof String)
            told.put("tag", view.getTag());
        if (view.getContentDescription() != null && view.getContentDescription().length() > 0)
            told.put("says", view.getContentDescription().toString());
        if (view.getId() != View.NO_ID && view.getId() >>> 24 != 0)
        {
            try
            {
                told.put("id", view.getResources().getResourceEntryName(view.getId()));
            }
            catch (android.content.res.Resources.NotFoundException made)
            {
                told.put("id", "made");
            }
        }
    }

    private static void state(View view, JSONObject told) throws JSONException
    {
        if (view.isFocused())
            told.put("focused", true);
        if (view.isFocusable())
            told.put("focusable", true);
        if (view.isClickable())
            told.put("clickable", true);
        if (view.isLongClickable())
            told.put("long", true);
        if (view.isSelected())
            told.put("selected", true);
        if (!view.isEnabled())
            told.put("disabled", true);
        if (view instanceof Checkable)
            told.put("checked", ((Checkable) view).isChecked());
        if (view.canScrollVertically(1))
            told.put("more_below", true);
        if (view.canScrollVertically(-1))
            told.put("more_above", true);
        if (!view.isImportantForAccessibility())
            told.put("silent", true);
    }

    private static void words(TextView view, JSONObject told) throws JSONException
    {
        CharSequence text = view.getText();
        if (view instanceof EditText)
            told.put("typing", true).put("password", hidden(view));
        if (text.length() == 0 && view.getHint() != null)
            told.put("hint", view.getHint().toString());
        // A typed password never leaves the app, not even a made-up one
        told.put("text", hidden(view) ? "•".repeat(text.length()) : text.toString());
        told.put("size", round(view.getTextSize()));
        told.put("ink", colour(view.getCurrentTextColor()));
        told.put("weight", view.getTypeface() == null ? 400 : view.getTypeface().getWeight());
        JSONArray beside = new JSONArray();
        for (Drawable icon : beside(view))
            if (icon != null)
                beside.put(drawable(icon, 0));
        if (beside.length() > 0)
            told.put("icons", beside);
        Layout layout = view.getLayout();
        if (layout == null || text.length() == 0)
            return;
        told.put("lines", layout.getLineCount());
        letters(view, layout, told);
        String cut = cut(view, layout);
        if (cut != null)
            told.put("cut", cut);
    }

    /** The icons beside its words: put there as left and right, or as start and end, which Android keeps apart. */
    private static Drawable[] beside(TextView view)
    {
        for (Drawable icon : view.getCompoundDrawablesRelative())
            if (icon != null)
                return view.getCompoundDrawablesRelative();
        return view.getCompoundDrawables();
    }

    private static boolean hidden(TextView view)
    {
        return view.getTransformationMethod() instanceof android.text.method.PasswordTransformationMethod;
    }

    /** Where the letters themselves begin and end, without the room a font keeps above and below them. */
    private static void letters(TextView view, Layout layout, JSONObject told) throws JSONException
    {
        Paint paint = view.getPaint();
        Rect ink = new Rect();
        String shown = view.getText().toString();
        int first = layout.getLineEnd(0);
        int last = layout.getLineCount() - 1;
        paint.getTextBounds(shown, 0, first, ink);
        int above = layout.getLineBaseline(0) + ink.top;
        paint.getTextBounds(shown, layout.getLineStart(last), layout.getLineEnd(last), ink);
        int below = layout.getLineBaseline(last) + ink.bottom;
        int from = view.getTotalPaddingTop() - view.getScrollY();
        told.put("letters", new JSONArray().put(from + above).put(from + below).put(from
            + layout.getLineBaseline(last)));
        told.put("wide", round(layout.getLineWidth(0)));
    }

    /** How its words are cut: with dots, off at the side, or off at the foot. Null when all of it can be read. */
    private static String cut(TextView view, Layout layout)
    {
        for (int line = 0; line < layout.getLineCount(); line++)
            if (layout.getEllipsisCount(line) > 0)
                return view.getEllipsize() == TextUtils.TruncateAt.MARQUEE ? null : "dots";
        int room = view.getWidth() - view.getTotalPaddingLeft() - view.getTotalPaddingRight();
        boolean scrolls = view.getEllipsize() == TextUtils.TruncateAt.MARQUEE || view instanceof EditText;
        for (int line = 0; line < layout.getLineCount(); line++)
            if (!scrolls && layout.getLineMax(line) > room + 2)
                return "side";
        int shown = Math.min(layout.getLineCount(), Math.max(1, view.getMaxLines()));
        int tall = view.getHeight() - view.getCompoundPaddingTop() - view.getCompoundPaddingBottom();
        if (!view.canScrollVertically(1) && layout.getLineBaseline(shown - 1) > tall + 2)
            return "foot";
        if (shown < layout.getLineCount() && view.getEllipsize() == null)
            return "foot";
        return null;
    }

    private static String colour(int argb)
    {
        return String.format(java.util.Locale.ROOT, "#%08X", argb);
    }

    private static JSONObject drawable(Drawable drawable, int deep) throws JSONException
    {
        if (drawable == null || deep > DEEPEST_WRAP)
            return null;
        JSONObject told = new JSONObject().put("kind", drawable.getClass().getSimpleName());
        String kind = field(drawable, "kind");
        if (kind != null)
            told.put("name", kind);
        if (drawable instanceof ColorDrawable)
            told.put("colour", colour(((ColorDrawable) drawable).getColor()));
        else if (drawable instanceof GradientDrawable)
            gradient((GradientDrawable) drawable, told);
        else if (drawable instanceof StateListDrawable)
            put(told, "now", drawable(drawable.getCurrent() == drawable ? null : drawable.getCurrent(), deep + 1));
        else if (drawable instanceof DrawableWrapper)
            put(told, "now", drawable(((DrawableWrapper) drawable).getDrawable(), deep + 1));
        else if (drawable instanceof LayerDrawable)
            put(told, "now", layers((LayerDrawable) drawable, deep));
        else
            inside(drawable, told, deep);
        Rect bounds = drawable.getBounds();
        return told.put("wide", bounds.width()).put("tall", bounds.height());
    }

    private static JSONObject layers(LayerDrawable drawable, int deep) throws JSONException
    {
        for (int i = drawable.getNumberOfLayers() - 1; i >= 0; i--)
        {
            JSONObject layer = drawable(drawable.getDrawable(i), deep + 1);
            if (layer != null)
                return layer;
        }
        return null;
    }

    private static void gradient(GradientDrawable drawable, JSONObject told) throws JSONException
    {
        if (drawable.getColor() != null)
            told.put("colour", colour(drawable.getColor().getColorForState(drawable.getState(), 0)));
        try
        {
            told.put("corner", round(drawable.getCornerRadius()));
        }
        catch (RuntimeException severalCorners)
        {
            told.put("corner", -1);
        }
    }

    /** An icon wrapped by another of the app's own drawables, such as SupernovaStyle.StateIcon. */
    private static void inside(Drawable drawable, JSONObject told, int deep) throws JSONException
    {
        if (!drawable.getClass().getName().startsWith("com.archos."))
            return;
        if (drawable instanceof SupernovaStyle.Box box)
        {
            told.put("colour", colour(box.fill())).put("corner", round(box.radius())).put("edge", colour(box.edge()));
            return;
        }
        if (drawable instanceof ArtworkEdge edge)
        {
            told.put("ring", edge.focused());
            return;
        }
        for (Field field : drawable.getClass().getDeclaredFields())
        {
            if (!Drawable.class.isAssignableFrom(field.getType()))
                continue;
            Object value = value(drawable, field);
            if (value instanceof Drawable && value != drawable)
            {
                put(told, "now", drawable((Drawable) value, deep + 1));
                return;
            }
        }
    }

    private static String field(Drawable drawable, String name)
    {
        if (!drawable.getClass().getName().startsWith("com.archos."))
            return null;
        try
        {
            Object value = value(drawable, drawable.getClass().getDeclaredField(name));
            return value instanceof String ? (String) value : null;
        }
        catch (NoSuchFieldException none)
        {
            return null;
        }
    }

    private static Object value(Object of, Field field)
    {
        try
        {
            field.setAccessible(true);
            return field.get(of);
        }
        catch (IllegalAccessException | RuntimeException closed)
        {
            return null;
        }
    }
}
