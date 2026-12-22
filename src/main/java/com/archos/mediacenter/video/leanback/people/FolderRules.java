package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.files.RuleFolderPage;
import com.archos.mediacenter.video.people.FolderRule;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.UserViews;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The folders that give their videos to a user or a tag (USERS_TAGS.md › Folder rules, `users-tags-v8/tv/19`–`22`):
 * the Folders row of either panel, the list under it, and what adding a folder does at once.
 */
final class FolderRules
{
    private final Context context;
    private final People people;
    private final Sheet sheet;
    private final long user;
    private final long tag;
    /** Draws the panel again; true opens the list as well. */
    private final Consumer<Boolean> again;

    private FolderRules(Sheet sheet, long user, long tag, Consumer<Boolean> again)
    {
        context = sheet.context;
        people = People.of(context);
        this.sheet = sheet;
        this.user = user;
        this.tag = tag;
        this.again = again;
    }

    /** The Folders row: "None" or "2 folders". One of {@code user} and {@code tag} is 0. */
    static void row(Sheet sheet, long user, long tag, String second, Consumer<Boolean> again)
    {
        FolderRules rules = new FolderRules(sheet, user, tag, again);
        TextView[] value = {null};
        value[0] = sheet.panel.opener("people.folders", "folder", "Folders", second, rules.count(),
                                      () -> rules.list(value[0], null));
    }

    private String count()
    {
        int count = people.rulesOf(user, tag).size();
        return count == 0 ? "None" : count == 1 ? "1 folder" : count + " folders";
    }

    private String owner()
    {
        return user > 0 ? people.user(user).name : people.tag(tag).name;
    }

    /** `20`, `22`. */
    private void list(TextView value, String focus)
    {
        List<FolderRule> rules = people.rulesOf(user, tag);
        FloatingPanel list = new FloatingPanel(context, "Folders");
        String become = user > 0 ? "become " + people.user(user).owns() + " by themselves."
            : "get the " + owner() + " tag by themselves.";
        list.note("New videos that arrive in these folders " + become);
        list.heading(user > 0 ? people.user(user).owns() + " Folders" : owner() + " Folders");
        if (rules.isEmpty())
        {
            list.note("No folders yet.");
        }
        for (FolderRule rule : rules)
        {
            list.buttons("people.rule:" + rule.id, "folder", rule.name, line(rule), new String[] {"Remove"},
                         pressed -> {
                             people.removeRule(rule.id);
                             list.dismiss();
                             value.setText(count());
                             list(value, "people.rule.add");
                         });
        }
        View add = list.door("people.rule.add", "plus", "Add a folder", "Opens the folder picker", () -> {
            list.dismiss();
            sheet.go(this::pick);
        });
        add.findViewWithTag("chevron").setVisibility(View.GONE);
        list.under((View) value.getParent());
        View wanted = focus == null ? null : list.body.findViewWithTag(focus);
        list.show(wanted == null ? add : wanted);
    }

    private static String line(FolderRule rule)
    {
        int videos = videos(rule);
        String count = videos == 1 ? "1 video" : videos + " videos";
        return rule.place.isEmpty() ? count : rule.place + " · " + count;
    }

    private static Snapshot library()
    {
        Snapshot cached = PreviewLibraryLoader.memoryCache();
        return cached == null || cached.whole == null ? cached : cached.whole;
    }

    private static int videos(FolderRule rule)
    {
        Snapshot library = library();
        int count = 0;
        for (Entry entry : library == null ? Collections.<Entry>emptyList() : library.technical)
        {
            count += rule.holds(entry.path) ? 1 : 0;
        }
        return count;
    }

    /** `21`. */
    private void pick()
    {
        RuleFolderPage.show(context, "Choose a folder for " + owner(), this::use, () -> again.accept(true));
    }

    /** `22`: what is in the folder already is given away at once; Undo puts it all back. */
    private void use(RuleFolderPage.Place place)
    {
        int before = people.rulesOf(user, tag).size();
        FolderRule rule = people.addRule(place.address, place.name, place.where, user, tag);
        boolean isNew = people.rulesOf(user, tag).size() > before;
        Snapshot library = library();
        Set<String> titles = library == null ? Collections.<String>emptySet()
                                             : UserViews.titlesIn(library, rule.folder);
        People.Kept kept = people.keep(titles);
        people.applyRule(rule, titles);
        again.accept(true);
        if (!isNew)
        {
            return;
        }
        int videos = videos(rule);
        String now = user > 0 ? " now " + people.user(user).owns() : " now tagged " + owner();
        String title = place.name + " added" + (videos == 0 ? "" : " · " + (videos == 1 ? "1 video" : videos
            + " videos") + now);
        String icon = PickerIcons.mark(user > 0 ? people.user(user).icon : people.tag(tag).icon);
        UndoNotice.started(context, icon, title, "New videos in it follow by themselves.", () -> {
            people.removeRule(rule.id);
            people.putBack(kept);
            again.accept(true);
        });
    }
}
