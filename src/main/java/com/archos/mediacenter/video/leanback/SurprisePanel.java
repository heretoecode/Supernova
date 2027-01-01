package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/** What Surprise me may pick from (#371; `ai-picks-v1/tv/01`): the side panel of the toolbar's last button. */
final class SurprisePanel
{
    private final Context context;
    private final SurpriseMe wishes;
    private final Consumer<Entry> picked;
    private final FloatingPanel panel;
    private TextView genre;
    private TextView who;
    private TextView pick;

    private SurprisePanel(Context context, SurpriseMe wishes, Consumer<Entry> picked)
    {
        this.context = context;
        this.wishes = wishes;
        this.picked = picked;
        panel = new FloatingPanel(context, "Surprise me");
    }

    static Dialog show(Context context, SurpriseMe wishes, View opener, Consumer<Entry> picked)
    {
        SurprisePanel made = new SurprisePanel(context, wishes, picked);
        made.build(FloatingPanel.onScreen(opener));
        return made.panel.dialog;
    }

    private void build(Rect opener)
    {
        panel.heading("Surprise Me");
        panel.note("One title from your library, picked at random from what fits");
        View first = panel.toggle("surprise.unwatched", "eye", "Only unwatched", null, wishes.unwatched, on -> {
            wishes.unwatched = on;
            count();
        });
        genre = panel.opener("surprise.genre", "genre", "Genre", genreWords(), this::chooseGenre);
        if (wishes.anyFilms())
        {
            panel.chips("surprise.length", "stopwatch", "Length", SurpriseMe.LENGTHS, wishes.length, chosen -> {
                wishes.length = chosen;
                count();
            });
        }
        String[] ratings = new String[SurpriseMe.RATINGS.length];
        for (int i = 0; i < ratings.length; i++)
        {
            ratings[i] = i == 0 ? "Any" : String.valueOf(SurpriseMe.RATINGS[i]);
        }
        panel.chips("surprise.rating", "star", "Rated at least", ratings, wishes.rating, chosen -> {
            wishes.rating = chosen;
            count();
        });
        if (!others().isEmpty() || !People.of(context).tags().isEmpty())
        {
            who = panel.opener("surprise.for", PickerIcons.MARK + Person.PERSON_ICON, "For", whoWords(),
                               this::chooseWho);
        }
        panel.line();
        pick = (TextView) panel.foot("surprise.pick", new String[] {words()}, new String[] {"sparkle"}, n -> pick());
        count();
        panel.dimPage();
        panel.clearOf(opener);
        panel.show(first);
    }

    private String words()
    {
        return "Pick one · " + wishes.fitting(System.currentTimeMillis()).size() + " fit";
    }

    private void count()
    {
        String words = words();
        pick.setText(words);
        pick.setContentDescription(words);
    }

    private void pick()
    {
        Entry entry = wishes.pick(System.currentTimeMillis(), new Random());
        if (entry == null)
        {
            PreviewNotice.show(context, "Nothing fits: try asking for less", false);
            return;
        }
        panel.dismiss();
        picked.accept(entry);
    }

    private String genreWords()
    {
        return wishes.genre.isEmpty() ? "Any" : wishes.genre;
    }

    private void chooseGenre()
    {
        Map<String, Integer> counts = LibraryLists.genreCounts(wishes.pool());
        List<String> keys = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        keys.add("");
        labels.add("Any genre");
        icons.add("infinity");
        for (Map.Entry<String, Integer> each : counts.entrySet())
        {
            keys.add(each.getKey());
            labels.add(each.getKey() + " · " + LibraryLists.titles(each.getValue()));
            icons.add(PreviewGenres.known(each.getKey()) ? each.getKey() : "genre");
        }
        int now = Math.max(0, keys.indexOf(wishes.genre));
        PreviewDialog.menuBelow(context, null, "Genre", labels.toArray(new String[0]), icons.toArray(new String[0]),
                                Collections.singleton(now), now, true, true, n -> {
                                    wishes.genre = keys.get(n);
                                    genre.setText(genreWords());
                                    count();
                                });
    }

    /** Everybody else here with a library of their own; a guest sees nobody else's. */
    private List<Person> others()
    {
        List<Person> others = new ArrayList<>();
        Person viewer = Viewer.now(context);
        if (!viewer.guest())
        {
            for (Person user : People.of(context).users())
            {
                if (user.id != viewer.id && !user.guest())
                {
                    others.add(user);
                }
            }
        }
        return others;
    }

    private String whoWords()
    {
        Tag tag = People.of(context).tag(wishes.tag);
        Person user = People.of(context).user(wishes.user);
        return tag != null ? tag.name : user != null ? user.name : Viewer.now(context).name;
    }

    private void chooseWho()
    {
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<long[]> choices = new ArrayList<>();
        Person viewer = Viewer.now(context);
        labels.add(viewer.name);
        icons.add(PickerIcons.mark(viewer.icon));
        choices.add(new long[] {0, 0});
        for (Person user : others())
        {
            labels.add(user.name);
            icons.add(PickerIcons.mark(user.icon));
            choices.add(new long[] {user.id, 0});
        }
        List<Tag> tags = People.of(context).tags();
        if (!tags.isEmpty())
        {
            labels.add("— Tags");
            icons.add(null);
            choices.add(null);
        }
        for (Tag tag : tags)
        {
            labels.add(tag.name);
            icons.add(PickerIcons.mark(tag.icon));
            choices.add(new long[] {0, tag.id});
        }
        int now = 0;
        for (int i = 0; i < choices.size(); i++)
        {
            long[] choice = choices.get(i);
            if (choice != null && choice[0] == wishes.user && choice[1] == wishes.tag)
            {
                now = i;
            }
        }
        PreviewDialog.menuBelow(context, null, "For", labels.toArray(new String[0]), icons.toArray(new String[0]),
                                Collections.singleton(now), now, true, n -> {
                                    wishes.user = choices.get(n)[0];
                                    wishes.tag = choices.get(n)[1];
                                    who.setText(whoWords());
                                    count();
                                });
    }
}
