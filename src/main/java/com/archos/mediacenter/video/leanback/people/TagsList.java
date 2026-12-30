package com.archos.mediacenter.video.leanback.people;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.leanback.TvLayout;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.SuggestionReader;
import com.archos.mediacenter.video.people.Suggestions;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.TitleFacts;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * The one Tags list (USERS_TAGS.md, `users-tags-v8/tv/06`, `07`), on top of whichever menu opened it: users and tags,
 * each ticked or unticked at once, and New tag, typed inside the list. For one title or for many (select mode).
 */
public final class TagsList
{
    public static final String ICON = "tag";
    private static final int WIDTH_DP = 260;
    private static final int TYPING_DP = 320;
    /** 660 px at 1080p. */
    private static final int REASONS_DP = 330;
    private static final int SUGGESTED = 3;
    private final Context context;
    private final People people;
    private final List<String> titles;
    private final Runnable changed;
    /** The menu it is on top of; null in select mode. */
    private final Dialog menu;
    private FloatingPanel list;
    /** What is suggested for the one title, as it was when the list opened, less what has been ticked since. */
    private final List<Object> suggested = new ArrayList<>();
    private boolean typing;

    private TagsList(Context context, Dialog menu, Collection<String> titles, Runnable changed)
    {
        this.menu = menu;
        this.context = context;
        this.titles = new ArrayList<>(titles);
        this.changed = changed;
        people = People.of(context);
    }

    /** The Tags row of a long-press menu; a title that can't be told apart has none. */
    public static void into(Context context, LibraryItemMenu.Spec spec, String title)
    {
        if (title != null)
        {
            spec.tagsLabel = label(context, title);
            spec.tags = opener(context, title);
        }
    }

    /** "Tags", the title's users and tags at its right ("Me, Classics"). */
    public static String label(Context context, String title)
    {
        return row(context, PreviewDialog.VALUE + held(context, title));
    }

    /** "Tags" in an episode's or a season's menu: they belong to the show, and the row says so (#278: one line). */
    public static String ofTheShow(Context context)
    {
        return row(context, PreviewDialog.WHOLE_VALUE + "For the whole show");
    }

    /** For Guest the row is there without its arrow, and says why when it is pressed. */
    private static String row(Context context, String value)
    {
        return (Viewer.guest(context) ? "" : PreviewDialog.OPENS) + "Tags" + value;
    }

    private static String held(Context context, String title)
    {
        return PeopleWords.of(People.of(context), title).replace(" · ", ", ");
    }

    /** What the row does: the list on top of its menu, whose row keeps up with every tick. */
    public static Runnable opener(Context context, String title)
    {
        // The list is one press away now: what it suggests is looked up in the meantime.
        suggestions(context, found -> {
        });
        return () -> {
            if (GuestNotice.locks(context))
            {
                return;
            }
            Dialog menu = PreviewDialog.top(context);
            TextView value = value(menu);
            boolean own = value != null && !held(context, title).contentEquals(value.getText());
            new TagsList(context, menu, Collections.singletonList(title), () -> {
                if (value != null && !own)
                {
                    value.setText(held(context, title));
                }
            }).open();
        };
    }

    /** For several titles, on top of nothing (select mode, Tag them). */
    public static void forAll(Context context, Collection<String> titles, Runnable changed)
    {
        new TagsList(context, null, titles, changed).open();
    }

    /** The value of the row the remote is on. */
    private static TextView value(Dialog menu)
    {
        View row = menu == null ? null : menu.getCurrentFocus();
        return row == null || row.getTag() == null ? null : row.findViewWithTag("preview-value:" + row.getTag());
    }

    private static void suggestions(Context context, java.util.function.Consumer<Suggestions> then)
    {
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library != null && !Viewer.guest(context))
        {
            SuggestionReader.read(context, library, then);
        }
    }

    /** For one title up to three suggestions come first; several at once have Add suggested tags for that. */
    private void open()
    {
        boolean[] shown = {false};
        if (titles.size() == 1)
        {
            suggestions(context, found -> {
                suggested.addAll(found.forTitle(titles.get(0), SUGGESTED));
                if (shown[0] && !suggested.isEmpty() && !typing && list.isShowing())
                {
                    // They took their time: the section goes in at the top, and the remote stays on its row.
                    View at = list.body.findFocus();
                    again(at == null ? null : (String) at.getTag());
                }
            });
        }
        show(null);
        shown[0] = true;
    }

    /** The list as it is now, in place of the one on the screen. */
    private void again(String focus)
    {
        FloatingPanel old = list;
        show(focus);
        old.dismiss();
    }

    private static String mark(Object one)
    {
        return "tags.suggested:" + (one instanceof Suggestions.NewTag ? ((Suggestions.NewTag) one).what
            : ((Suggestions.Suggestion) one).what());
    }

    private void suggestion(Object one)
    {
        boolean fresh = one instanceof Suggestions.NewTag;
        Suggestions.NewTag tag = fresh ? (Suggestions.NewTag) one : null;
        Suggestions.Suggestion known = fresh ? null : (Suggestions.Suggestion) one;
        String why = fresh ? tag.reason : known.why;
        list.choice(mark(one), PickerIcons.mark(fresh ? tag.icon : known.icon()),
                    fresh ? "New: " + tag.name : known.name(),
                    why.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + why.substring(1), false, () -> take(one));
    }

    /** Ticked: it joins the tags below, and the remote stays where it is, on what is there now. */
    private void take(Object one)
    {
        int at = suggested.indexOf(one);
        suggested.remove(one);
        Runnable notice = null;
        if (one instanceof Suggestions.NewTag)
        {
            notice = make((Suggestions.NewTag) one, at);
        }
        else if (((Suggestions.Suggestion) one).tag != null)
        {
            people.tag(titles, ((Suggestions.Suggestion) one).tag.id, true);
        }
        else
        {
            people.giveTo(titles, ((Suggestions.Suggestion) one).user.id, true);
        }
        Diagnostics.event("suggestion_added", "kind", one instanceof Suggestions.NewTag ? "new_tag" : "tag", "list",
                          true);
        changed.run();
        again(at < suggested.size() ? mark(suggested.get(at)) : firstUser());
        if (notice != null)
        {
            notice.run();
        }
    }

    private String firstUser()
    {
        for (Person user : people.users())
        {
            if (!user.guest() && !suggests("user:" + user.id))
            {
                return "tags.user:" + user.id;
            }
        }
        return null;
    }

    /** `suggested-tags-list/02`: made, for this title only; the others it would suit wait in Library Care. */
    private Runnable make(Suggestions.NewTag wanted, int at)
    {
        Tag made = people.addTag(wanted.name, wanted.icon, Viewer.id(context));
        people.tag(titles, made.id, true);
        String title = "it";
        for (TitleFacts one : wanted.titles)
        {
            title = one.title.equals(titles.get(0)) ? one.name : title;
        }
        String said = wanted.name + " made · " + title + " tagged";
        return () -> UndoNotice.started(
            context, PickerIcons.mark(wanted.icon), said,
            wanted.others() + " are in Library Care › Suggested tags.", () -> {
                people.deleteTag(made.id);
                suggested.add(Math.min(at, suggested.size()), wanted);
                changed.run();
                if (list.isShowing())
                {
                    again(mark(wanted));
                }
            });
    }

    private boolean suggests(String what)
    {
        return suggested.stream().anyMatch(one -> one instanceof Suggestions.Suggestion
            && ((Suggestions.Suggestion) one).what().equals(what));
    }

    private void show(String focus)
    {
        list = new FloatingPanel(context, "Tags");
        if (!suggested.isEmpty())
        {
            list.heading("Suggested");
            suggested.forEach(this::suggestion);
        }
        list.heading("Users");
        for (Person user : people.users())
        {
            if (!user.guest() && !suggests("user:" + user.id))
            {
                row("tags.user:" + user.id, user.icon, user.name, title -> people.usersOf(title).contains(user.id),
                    on -> people.giveTo(titles, user.id, on));
            }
        }
        list.heading("Tags");
        for (Tag tag : people.tags())
        {
            if (!suggests("tag:" + tag.id))
            {
                row("tags.tag:" + tag.id, tag.icon, tag.name, title -> people.tagsOf(title).contains(tag.id),
                    on -> people.tag(titles, tag.id, on));
            }
        }
        View[] add = {null};
        add[0] = list.action("tags.new", "plus", "New tag", () -> type(add[0]));
        if (menu != null)
        {
            list.over(suggested.isEmpty() ? PreviewDialog.frameOf(menu) : roomy(PreviewDialog.frameOf(menu)));
        }
        else
        {
            list.fixedWidth(suggested.isEmpty() ? WIDTH_DP : REASONS_DP);
        }
        list.show(focus == null ? null : list.body.findViewWithTag(focus));
    }

    /** Over the menu, but with room for the reasons. */
    private Rect roomy(Rect menu)
    {
        if (menu == null)
        {
            return null;
        }
        int width = Math.max(menu.width(), list.dp(REASONS_DP));
        int most = context.getResources().getDisplayMetrics().widthPixels - TvLayout.sideMargin(context);
        int left = Math.max(0, Math.min(menu.left, most - width));
        return new Rect(left, menu.top, left + width, menu.bottom);
    }

    private interface Has
    {
        boolean has(String title);
    }

    private interface Turn
    {
        void turn(boolean on);
    }

    /** One user or tag: ticked when every title has it; "3 of 8" when only some have. */
    private void row(String tag, String icon, String name, Has has, Turn turn)
    {
        View[] row = {null};
        row[0] = list.choice(tag, PickerIcons.mark(icon), name, some(has), count(has) == titles.size(), () -> {
            turn.turn(count(has) < titles.size());
            FloatingPanel.tick(row[0], count(has) == titles.size());
            TextView second = row[0].findViewWithTag("second");
            if (second != null)
            {
                second.setVisibility(some(has) == null ? View.GONE : View.VISIBLE);
            }
            changed.run();
        });
    }

    private int count(Has has)
    {
        int count = 0;
        for (String title : titles)
        {
            count += has.has(title) ? 1 : 0;
        }
        return count;
    }

    private String some(Has has)
    {
        int count = count(has);
        return count == 0 || count == titles.size() ? null : count + " of " + titles.size();
    }

    /** `07`: the row becomes the box, the one keyboard under it; Back makes the tag, ticked, or nothing when empty. */
    private void type(View row)
    {
        typing = true;
        list.widen(TYPING_DP);
        TextView name = row.findViewWithTag("label");
        String[] wanted = {""};
        row.post(() -> {
            Dialog keyboard = PreviewTextInput.showLiveOver(context, "New tag", "", row, typed -> {
                wanted[0] = Sheet.fit(typed);
                name.setText(typed.isEmpty() ? "New tag" : wanted[0]);
            });
            keyboard.setOnDismissListener(closed -> made(wanted[0].trim()));
        });
    }

    private void made(String name)
    {
        typing = false;
        String focus = "tags.new";
        if (!name.isEmpty())
        {
            Tag tag = people.addTag(name, "", Viewer.id(context));
            people.tag(titles, tag.id, true);
            changed.run();
            focus = "tags.tag:" + tag.id;
            Diagnostics.event("tag_made", "titles", titles.size());
        }
        again(focus);
    }
}
