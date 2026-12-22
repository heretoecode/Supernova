package com.archos.mediacenter.video.leanback.people;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PlayQuestion;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * "Watch without Alex?" (USERS_TAGS.md, `users-tags-v8/tv/14`): a group's title started by one of them alone, when
 * somebody else in the group hasn't seen it. Waiting has the focus and plays nothing; Watch now plays it as you are;
 * We're both here switches to the group first, so it counts for everyone.
 *
 * <p>Not asked for something you are part-way through or have already watched on your own (that was answered before),
 * nor for a title that is also yours.
 */
public final class WatchWithout
{
    private static final int WIDTH_DP = 450;
    private static final ExecutorService READER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "supernova-watch-without");
        thread.setDaemon(true);
        return thread;
    });

    private WatchWithout()
    {
    }

    /** True when it is being looked into: {@code play} runs at once if everybody has seen it, else on the answer. */
    public static boolean asked(Context context, Video video, Runnable play)
    {
        People people = People.of(context);
        if (!people.several() || !(context instanceof Activity) || video.isWatched() || video.getResumeMs() > 0)
        {
            return false;
        }
        Entry entry = entry(video);
        Person me = Viewer.now(context);
        Person group = entry == null ? null : group(people, me, Titles.of(entry));
        String key = entry == null ? null : ViewingHistory.identity(entry);
        if (group == null || key == null)
        {
            return false;
        }
        Activity page = (Activity) context;
        Context app = context.getApplicationContext();
        READER.execute(() -> {
            List<Person> waiting = waiting(app, people, me, group, key);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (page.isFinishing() || page.isDestroyed())
                {
                    return;
                }
                if (waiting.isEmpty())
                {
                    play.run();
                    return;
                }
                ask(page, me, group, waiting, video, play);
            });
        });
        return true;
    }

    private static Entry entry(Video video)
    {
        Snapshot library = PreviewLibraryLoader.memoryCache();
        for (Entry entry : library == null ? List.<Entry>of() : library.technical)
        {
            if (entry.media instanceof Video && ((Video) entry.media).getId() == video.getId())
            {
                return entry;
            }
        }
        return null;
    }

    /** The group whose title this is, with this person in it; null when it is theirs too, or nobody's. */
    static Person group(People people, Person me, String title)
    {
        if (!me.person() || title == null)
        {
            return null;
        }
        Set<Long> owners = people.usersOf(title);
        if (owners.contains(me.id))
        {
            return null;
        }
        for (Person group : people.groupsOf(me.id))
        {
            if (owners.contains(group.id))
            {
                return group;
            }
        }
        return null;
    }

    /** Everyone else in the group who hasn't finished it. */
    private static List<Person> waiting(Context app, People people, Person me, Person group, String key)
    {
        List<Person> waiting = new ArrayList<>();
        for (Long member : group.members)
        {
            Person person = member == me.id ? null : people.user(member);
            if (person == null)
            {
                continue;
            }
            try
            {
                ViewingHistory.Record seen = ViewingHistory.read(app, member).get(key);
                if (seen == null || !seen.completed)
                {
                    waiting.add(person);
                }
            }
            catch (RuntimeException unreadable)
            {
                Diagnostics.error("watch_without_failed", unreadable);
            }
        }
        return waiting;
    }

    private static void ask(Activity page, Person me, Person group, List<Person> waiting, Video video, Runnable play)
    {
        List<Long> ids = new ArrayList<>();
        waiting.forEach(person -> ids.add(person.id));
        String names = PeopleWords.names(People.of(page), ids);
        boolean one = waiting.size() == 1;
        new PlayQuestion(page, "watch.without", "Watch without " + names + "?",
                         names + (one ? " hasn’t" : " haven’t") + " seen " + what(video) + " yet.",
                         "You’re watching " + group.owns() + " " + (video instanceof Episode ? "show" : "film") + " as "
                             + me.name + ".")
            .answer("watch.wait", "Wait for " + (one ? names : "them"), "clock", () -> answered("wait"))
            .answer("watch.now", "Watch now", "play", () -> {
                answered("now");
                play.run();
            })
            .answer("watch.together", group.members.size() == 2 ? "We’re both here" : "We’re all here",
                    PickerIcons.mark(Person.GROUP_ICON), () -> {
                        answered("together");
                        UserSwitch.to(page, group.id, play);
                    })
            .show(WIDTH_DP);
    }

    private static void answered(String answer)
    {
        Diagnostics.event("watch_without_answered", "answer", answer);
    }

    private static String what(Video video)
    {
        if (video instanceof Episode)
        {
            Episode episode = (Episode) video;
            return "S" + episode.getSeasonNumber() + " E" + episode.getEpisodeNumber() + " of " + episode.getShowName();
        }
        return video.getName();
    }
}
