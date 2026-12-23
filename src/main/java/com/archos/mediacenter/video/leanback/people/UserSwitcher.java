package com.archos.mediacenter.video.leanback.people;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.Viewer;

/**
 * Who is watching: the round icon at the far left of the top bar and the menu under it (USERS_TAGS.md,
 * `users-tags-v8/tv/01`). People, then groups with their members, then Guest; the present one ticked. A press switches
 * at once and the page shows that user's library.
 */
@SuppressLint("ViewConstructor")
public final class UserSwitcher extends View
{
    public static final String TAG = "semantic:topnav.user";
    /** At 1080p the box is 66 px (the words' own), the circle 52 px and the icon in it 28 px. */
    private static final int BOX_DP = 33;
    private static final int CIRCLE_DP = 26;
    private static final int ICON_DP = 14;
    private static final int MENU_DP = 280;
    private static final int RING = 0xB3FFFFFF;
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable changed = this::refresh;
    /** The page was made again under the remote: it stays on the icon. */
    private static boolean stay;
    private final Runnable switched;
    private Drawable icon;

    /** @param switched on the screen's thread, once someone else is watching */
    public UserSwitcher(Context context, Runnable switched)
    {
        super(context);
        this.switched = switched;
        setTag(TAG);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Math.max(1f, SupernovaStyle.dp(context, 1) * .75f));
        setOnFocusChangeListener((view, focused) -> refresh());
        setOnClickListener(view -> menu(context));
        refresh();
    }

    private void refresh()
    {
        Person now = Viewer.now(getContext());
        icon = PreviewIcon.of(PickerIcons.mark(now.icon));
        icon.setColorFilter(new PorterDuffColorFilter(ink(), PorterDuff.Mode.SRC_IN));
        ring.setColor(isFocused() ? SupernovaStyle.FOCUS_TEXT : RING);
        setBackground(isFocused() ? SupernovaStyle.focusFill(getContext(), SupernovaStyle.SMALL_BOX_RADIUS_DP) : null);
        setContentDescription("Watching as " + now.name);
        invalidate();
    }

    private int ink()
    {
        return isFocused() ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        People.listen(changed);
        refresh();
        if (stay)
        {
            stay = false;
            post(this::requestFocus);
        }
    }

    private void switchTo(Person user)
    {
        if (user.id != Viewer.id(getContext()))
        {
            UserSwitch.to(getContext(), user.id, () -> {
                refresh();
                if (isAttachedToWindow())
                {
                    switched.run();
                }
            });
        }
    }

    @Override
    protected void onDetachedFromWindow()
    {
        People.unlisten(changed);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int width, int height)
    {
        int side = TvLayout.dimension(getContext(), BOX_DP);
        setMeasuredDimension(side, resolveSize(side, height));
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        float x = getWidth() / 2f;
        float y = getHeight() / 2f;
        canvas.drawCircle(x, y, TvLayout.dimension(getContext(), CIRCLE_DP) / 2f, ring);
        int half = TvLayout.dimension(getContext(), ICON_DP) / 2;
        icon.setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
        icon.draw(canvas);
    }

    /** The same page again, for the user watching now, with the remote where it was. */
    public static void again(Activity page)
    {
        stay = true;
        page.recreate();
    }

    private void menu(Context context)
    {
        People people = People.of(context);
        FloatingPanel menu = new FloatingPanel(context, "Who is watching");
        View focus = null;
        for (Person user : people.users())
        {
            boolean now = user.id == Viewer.id(context);
            String second = PeopleWords.choosing(context, people, user);
            View row = menu.choice("people.watch:" + user.id, PickerIcons.mark(user.icon), user.name,
                                   second.isEmpty() ? null : second, now, () -> {
                                       menu.dismiss();
                                       switchTo(user);
                                   });
            focus = now ? row : focus;
        }
        menu.line();
        menu.door("people.edit", "edit", "Edit users and tags", null, () -> {
            menu.dismiss();
            if (!GuestNotice.locks(context))
            {
                UsersAndTags.show(context);
            }
        });
        menu.drop(MENU_DP);
        menu.show(focus);
    }
}
