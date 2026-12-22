package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Whose a title is and its tags, on the Details hero under the facts (USERS_TAGS.md, `users-tags-v8/tv/08`): a pill
 * each, users first. Information only; changed from More › Tags, which it follows at once.
 */
public final class HeroPeople extends LinearLayout
{
    /** Measured on the mock-up at 1080p. */
    private static final int HEIGHT_PX = 46;
    private static final int GAP_PX = 12;
    private static final int SIDE_PX = 18;
    private static final int ICON_PX = 20;
    private static final int WORDS_PX = 21;
    /** As far as the description goes; the rest are counted. */
    private static final int WIDEST_PX = 860;
    private final Supplier<String> title;
    private final Runnable changed = this::show;

    /** @param title the title's name where users and tags are kept; null while it isn't known */
    public HeroPeople(Context context, Supplier<String> title)
    {
        super(context);
        this.title = title;
        setTag("hero.people");
        setGravity(Gravity.CENTER_VERTICAL);
        setVisibility(GONE);
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        People.listen(changed);
        show();
    }

    @Override
    protected void onDetachedFromWindow()
    {
        People.unlisten(changed);
        super.onDetachedFromWindow();
    }

    /** As it is now. */
    public void show()
    {
        removeAllViews();
        String of = title.get();
        List<TextView> pills = new ArrayList<>();
        List<String> names = new ArrayList<>();
        if (of != null)
        {
            People people = People.of(getContext());
            for (Person user : people.users())
            {
                if (people.usersOf(of).contains(user.id))
                {
                    pills.add(pill(user.icon, user.name));
                    names.add(user.name);
                }
            }
            for (Tag tag : people.tags())
            {
                if (people.tagsOf(of).contains(tag.id))
                {
                    pills.add(pill(tag.icon, tag.name));
                    names.add(tag.name);
                }
            }
        }
        fill(pills);
        setVisibility(pills.isEmpty() ? GONE : VISIBLE);
        setContentDescription(String.join(", ", names));
    }

    private void fill(List<TextView> pills)
    {
        int room = px(WIDEST_PX);
        for (int n = 0; n < pills.size(); n++)
        {
            pills.get(n).measure(0, 0);
            int width = pills.get(n).getMeasuredWidth() + (n == 0 ? 0 : px(GAP_PX));
            int left = pills.size() - n;
            if (n > 0 && (width > room || left > 1 && width + px(2 * HEIGHT_PX) > room))
            {
                add(pill(null, "+" + left));
                return;
            }
            room -= width;
            add(pills.get(n));
        }
    }

    private void add(TextView pill)
    {
        LayoutParams size = new LayoutParams(-2, px(HEIGHT_PX));
        size.leftMargin = getChildCount() == 0 ? 0 : px(GAP_PX);
        addView(pill, size);
    }

    private TextView pill(String icon, String name)
    {
        TextView pill = new TextView(getContext());
        pill.setText(name);
        pill.setTextColor(Color.WHITE);
        pill.setTextSize(WORDS_PX / 2f);
        pill.setIncludeFontPadding(false);
        pill.setSingleLine(true);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(px(SIDE_PX), 0, px(SIDE_PX), 0);
        if (icon != null)
        {
            PreviewIcon.apply(pill, PickerIcons.mark(icon), ICON_PX / 2);
        }
        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(px(HEIGHT_PX) / 2f);
        outline.setStroke(Math.max(1, px(1)), 0xB3FFFFFF);
        pill.setBackground(outline);
        return pill;
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(getContext(), px1080);
    }
}
