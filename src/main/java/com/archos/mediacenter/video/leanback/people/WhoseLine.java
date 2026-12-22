package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.ViewRules;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.List;

/**
 * Search finds every title; one that isn't in this user's view says whose it is in its second line, with their icon
 * (USERS_TAGS.md, `users-tags-v8/tv/12`): "2021 · TV show · Alex’s, hidden from Me’s view".
 */
public final class WhoseLine
{
    private WhoseLine()
    {
    }

    /** The line as it is, or with whose title it is after it. */
    public static CharSequence with(Context context, CharSequence line, String title)
    {
        People people = People.of(context);
        Person viewer = Viewer.now(context);
        if (title == null || people.sees(viewer, title))
        {
            return line;
        }
        List<String> names = new ArrayList<>();
        String icon = null;
        for (Person user : people.users())
        {
            if (people.usersOf(title).contains(user.id))
            {
                names.add(user.name);
                icon = icon == null ? user.icon : icon;
            }
        }
        SpannableStringBuilder whole = new SpannableStringBuilder(line);
        whole.append(" · ");
        int at = whole.length();
        whole.append("\uFFFC ");
        whole.setSpan(new Mark(PreviewIcon.of(PickerIcons.mark(icon))), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return whole.append(Person.owns(ViewRules.and(names))).append(", hidden from ").append(viewer.owns())
            .append(" view");
    }

    /** An icon the height of the words, in their colour whatever the row's focus makes it. */
    private static final class Mark extends ReplacementSpan
    {
        private final Drawable icon;

        Mark(Drawable icon)
        {
            this.icon = icon;
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt metrics)
        {
            return Math.round(paint.getTextSize() * 1.05f);
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom,
                         Paint paint)
        {
            int size = Math.round(paint.getTextSize() * .9f);
            float middle = y + (paint.ascent() + paint.descent()) / 2f;
            int left = Math.round(x);
            int above = Math.round(middle - size / 2f);
            icon.setBounds(left, above, left + size, above + size);
            icon.setColorFilter(new PorterDuffColorFilter(paint.getColor(), PorterDuff.Mode.SRC_IN));
            icon.draw(canvas);
        }
    }
}
