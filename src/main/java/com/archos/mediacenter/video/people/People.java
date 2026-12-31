package com.archos.mediacenter.video.people;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.os.Handler;
import android.os.Looper;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/**
 * Users, groups, tags and who each title belongs to (USERS_TAGS.md). Read once and kept in memory; every change is
 * written before the call returns, so nothing is lost if the TV is switched off. Safe from any thread.
 */
public final class People
{
    private static People shared;

    private final Context context;
    private final Map<Long, Person> users = new LinkedHashMap<>();
    private final Map<Long, Tag> tags = new LinkedHashMap<>();
    private final Map<String, Set<Long>> titleUsers = new HashMap<>();
    private final Map<String, Set<Long>> titleTags = new HashMap<>();
    private final Map<Long, FolderRule> rules = new LinkedHashMap<>();
    private final Map<Long, Set<String>> ruleTitles = new HashMap<>();
    private final Map<String, Set<String>> skipped = new HashMap<>();
    /** The matched files whose old names have been looked for (UserViews), and the state that was true of. */
    Set<Long> followed = Collections.emptySet();
    int followedAt;

    /**
     * Counts changes, so what is made from users and tags is made again only after one. It goes on counting after a
     * restore: a number never stands for two different states.
     */
    private static final AtomicInteger CHANGES = new AtomicInteger();
    private volatile int version = CHANGES.incrementAndGet();
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Runnable TELL = () -> LISTENERS.forEach(Runnable::run);

    private People(Context context)
    {
        this.context = context.getApplicationContext();
        load();
    }

    public static synchronized People of(Context context)
    {
        if (shared == null)
        {
            shared = new People(context);
        }
        return shared;
    }

    /**
     * Read while Supernova starts, on a thread of its own (R343): Home asks who is watching as it is drawn, and then
     * waits for what is left to read at most.
     */
    static Thread readAhead(Context context)
    {
        Thread reading = new Thread(() -> of(context), "People");
        reading.start();
        return reading;
    }

    /** After a restore, and between tests: read again from the store. */
    public static synchronized void reread()
    {
        shared = null;
        tell();
    }

    /** Heard on the screen's thread after users, tags or whose a title is have changed; many at once are one. */
    public static void listen(Runnable listener)
    {
        LISTENERS.add(listener);
    }

    public static void unlisten(Runnable listener)
    {
        LISTENERS.remove(listener);
    }

    /** Someone else is watching: every page shows their view now. */
    static void viewerChanged()
    {
        tell();
    }

    private static void tell()
    {
        MAIN.removeCallbacks(TELL);
        MAIN.post(TELL);
    }

    public int version()
    {
        return version;
    }

    /** False while no title is anyone's in particular: every view is then the whole library. */
    public synchronized boolean anyOwned()
    {
        for (Set<Long> owners : titleUsers.values())
        {
            if (!owners.isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    /** True when something without a match was given a user or a tag, by hand or by its folder. */
    synchronized boolean anyUnmatched()
    {
        for (Map<String, Set<Long>> where : List.of(titleUsers, titleTags))
        {
            for (Map.Entry<String, Set<Long>> title : where.entrySet())
            {
                if (!title.getValue().isEmpty() && unmatched(title.getKey()))
                {
                    return true;
                }
            }
        }
        return ruleTitles.values().stream().flatMap(Set::stream).anyMatch(People::unmatched);
    }

    private static boolean unmatched(String title)
    {
        return !title.startsWith("tmdb:");
    }

    synchronized boolean has(String title)
    {
        return !usersOf(title).isEmpty() || !tagsOf(title).isEmpty();
    }

    /** A device too full to open the file doesn't keep Supernova shut: everybody is back once it can be read. */
    private void load()
    {
        try
        {
            read(PeopleStore.of(context));
        }
        catch (SQLiteException unreadable)
        {
            Diagnostics.error("people_not_read", unreadable);
        }
        if (users.isEmpty())
        {
            users.put(Person.FIRST, new Person(Person.FIRST, Person.PERSON, "Me", Person.PERSON_ICON,
                                               Collections.emptySet()));
        }
    }

    private void read(SQLiteDatabase db)
    {
        Map<Long, Set<Long>> members = new HashMap<>();
        each(db, "SELECT in_group, person FROM members ORDER BY rowid",
             row -> members.computeIfAbsent(row.getLong(0), k -> new LinkedHashSet<>()).add(row.getLong(1)));
        each(db, "SELECT id, kind, name, icon FROM users ORDER BY id",
             row -> users.put(row.getLong(0), new Person(row.getLong(0), row.getString(1), row.getString(2),
                                                         row.getString(3),
                                                         members.getOrDefault(row.getLong(0),
                                                                              Collections.emptySet()))));
        each(db, "SELECT id, name, icon, made_by, home, from_day, until_day FROM tags ORDER BY id",
             row -> tags.put(row.getLong(0), new Tag(row.getLong(0), row.getString(1), row.getString(2),
                                                     row.getLong(3), row.getString(4), row.getInt(5),
                                                     row.getInt(6))));
        each(db, "SELECT title, user FROM title_users", row -> add(titleUsers, row.getString(0), row.getLong(1)));
        each(db, "SELECT title, tag FROM title_tags", row -> add(titleTags, row.getString(0), row.getLong(1)));
        each(db, "SELECT id, folder, name, place, user, tag FROM folder_rules ORDER BY id",
             row -> rules.put(row.getLong(0), new FolderRule(row.getLong(0), row.getString(1), row.getString(2),
                                                             row.getString(3), row.getLong(4), row.getLong(5))));
        each(db, "SELECT rule, title FROM rule_titles",
             row -> ruleTitles.computeIfAbsent(row.getLong(0), k -> new HashSet<>()).add(row.getString(1)));
        each(db, "SELECT title, what FROM skipped",
             row -> skipped.computeIfAbsent(row.getString(0), k -> new HashSet<>()).add(row.getString(1)));
    }

    private interface Row
    {
        void read(Cursor row);
    }

    private static void each(SQLiteDatabase db, String query, Row reader)
    {
        try (Cursor rows = db.rawQuery(query, null))
        {
            while (rows.moveToNext())
            {
                reader.read(rows);
            }
        }
    }

    private static void add(Map<String, Set<Long>> to, String title, long id)
    {
        to.computeIfAbsent(title, k -> new LinkedHashSet<>()).add(id);
    }

    private interface Change
    {
        void make(SQLiteDatabase db);
    }

    /** A device with no room left never closes the app: the change then lasts until Supernova is closed. */
    private void write(Change change)
    {
        note(change);
        version = CHANGES.incrementAndGet();
        tell();
    }

    /** Written without a word to the pages: nothing they show is different. */
    private void note(Change change)
    {
        try
        {
            commit(change);
        }
        catch (SQLiteException noRoom)
        {
            Diagnostics.error("people_not_written", noRoom);
        }
    }

    /** All of a change, or none of it. */
    private void commit(Change change)
    {
        SQLiteDatabase db = PeopleStore.of(context);
        db.beginTransaction();
        SQLiteException first = null;
        try
        {
            change.make(db);
            db.setTransactionSuccessful();
        }
        catch (SQLiteException failed)
        {
            first = failed;
            throw failed;
        }
        finally
        {
            end(db, first);
        }
    }

    /** A full device has undone the change already, and complains when it is asked to again: the first fault counts. */
    private static void end(SQLiteDatabase db, SQLiteException first)
    {
        try
        {
            db.endTransaction();
        }
        catch (SQLiteException undone)
        {
            if (first == null)
            {
                throw undone;
            }
        }
    }

    // Users and groups.

    /** People first, then groups, Guest last: the switcher's order. */
    public synchronized List<Person> users()
    {
        List<Person> all = new ArrayList<>(people());
        all.addAll(groups());
        Person guest = guest();
        if (guest != null)
        {
            all.add(guest);
        }
        return all;
    }

    public synchronized List<Person> people()
    {
        return kind(Person.PERSON);
    }

    public synchronized List<Person> groups()
    {
        return kind(Person.GROUP);
    }

    private List<Person> kind(String kind)
    {
        List<Person> found = new ArrayList<>();
        for (Person user : users.values())
        {
            if (user.kind.equals(kind))
            {
                found.add(user);
            }
        }
        return found;
    }

    /** Null when Guest was left off in the first set-up. */
    public synchronized Person guest()
    {
        List<Person> guests = kind(Person.GUEST);
        return guests.isEmpty() ? null : guests.get(0);
    }

    public synchronized Person user(long id)
    {
        return users.get(id);
    }

    /** More than one of them: until then there is nobody to keep titles apart for. */
    public synchronized boolean several()
    {
        return people().size() + groups().size() > 1;
    }

    /** "Alex and Me": a group's members. */
    public synchronized String membersOf(Person group)
    {
        List<String> names = new ArrayList<>();
        for (Long member : group.members)
        {
            if (users.containsKey(member))
            {
                names.add(users.get(member).name);
            }
        }
        // The first user reads last, as in the drawings: "Alex and Me".
        Person first = users.get(Person.FIRST);
        if (first != null && names.size() > 1 && group.members.contains(Person.FIRST) && names.remove(first.name))
        {
            names.add(first.name);
        }
        return ViewRules.and(names);
    }

    public synchronized List<Person> groupsOf(long person)
    {
        List<Person> found = new ArrayList<>();
        for (Person group : groups())
        {
            if (group.members.contains(person))
            {
                found.add(group);
            }
        }
        return found;
    }

    public synchronized Person addPerson(String name, String icon)
    {
        return addUser(Person.PERSON, name, icon, Collections.emptySet());
    }

    /** A group needs at least two people; Guest can't be in one. */
    public synchronized Person addGroup(String name, String icon, Collection<Long> members)
    {
        if (!mayBeGroup(members))
        {
            throw new IllegalArgumentException("A group needs at least two people");
        }
        return addUser(Person.GROUP, name, icon, members);
    }

    public synchronized Person addGuest()
    {
        Person guest = guest();
        return guest != null ? guest : addUser(Person.GUEST, "Guest", Person.GUEST_ICON,
                                                  Collections.emptySet());
    }

    /** Only the first set-up leaves Guest out; from then on it stays. */
    public synchronized void leaveGuestOut()
    {
        Person guest = guest();
        if (guest != null)
        {
            write(db -> db.delete("users", "id=?", new String[] {Long.toString(guest.id)}));
            users.remove(guest.id);
        }
    }

    private Person addUser(String kind, String wanted, String icon, Collection<Long> members)
    {
        String name = unused(wanted, 0);
        // Never a number used before: what a deleted user watched can't become a new one's.
        long id = nextUser(PeopleStore.of(context));
        write(db -> {
            ContentValues row = new ContentValues();
            row.put("id", id);
            row.put("kind", kind);
            row.put("name", name);
            row.put("icon", icon);
            db.insertOrThrow("users", null, row);
            putMembers(db, id, members);
        });
        Person made = new Person(id, kind, name, icon, members);
        users.put(made.id, made);
        return made;
    }

    private long nextUser(SQLiteDatabase db)
    {
        long most = 0;
        for (String query : new String[] {"SELECT MAX(id) FROM users", "SELECT MAX(user) FROM plays",
                                          "SELECT MAX(made_by) FROM tags"})
        {
            try (Cursor row = db.rawQuery(query, null))
            {
                most = row.moveToFirst() ? Math.max(most, row.getLong(0)) : most;
            }
        }
        long next = Math.max(most + 1, Viewer.nextUser(context));
        Viewer.usedUser(context, next);
        return next;
    }

    private static void putMembers(SQLiteDatabase db, long group, Collection<Long> members)
    {
        db.delete("members", "in_group=?", new String[] {Long.toString(group)});
        for (Long member : members)
        {
            ContentValues row = new ContentValues();
            row.put("in_group", group);
            row.put("person", member);
            db.insertOrThrow("members", null, row);
        }
    }

    public synchronized boolean mayBeGroup(Collection<Long> members)
    {
        int found = 0;
        for (Long member : members)
        {
            Person person = users.get(member);
            if (person == null || !person.person())
            {
                return false;
            }
            found++;
        }
        return found >= 2;
    }

    /** False, and nothing changed, when that would leave fewer than two. */
    public synchronized boolean setMembers(long group, Collection<Long> members)
    {
        Person old = users.get(group);
        if (old == null || !old.group() || !mayBeGroup(members))
        {
            return false;
        }
        write(db -> putMembers(db, group, members));
        users.put(group, new Person(group, old.kind, old.name, old.icon, members));
        return true;
    }

    public synchronized void rename(long user, String name)
    {
        change(user, unused(name, user), users.get(user).icon);
    }

    /** No two users with one name: a second Alex becomes "Alex 2". {@code but}: whose own name it may be. */
    private String unused(String name, long but)
    {
        String wanted = name.trim();
        for (int next = 2; taken(wanted, but); next++)
        {
            wanted = name.trim() + " " + next;
        }
        return wanted;
    }

    private boolean taken(String name, long but)
    {
        for (Person user : users.values())
        {
            if (user.id != but && user.name.equalsIgnoreCase(name))
            {
                return true;
            }
        }
        return false;
    }

    public synchronized void icon(long user, String icon)
    {
        change(user, users.get(user).name, icon);
    }

    private void change(long user, String name, String icon)
    {
        Person old = users.get(user);
        ContentValues row = new ContentValues();
        row.put("name", name);
        row.put("icon", icon);
        write(db -> db.update("users", row, "id=?", new String[] {Long.toString(user)}));
        users.put(user, new Person(user, old.kind, name, icon, old.members));
    }

    /** The last person can't go, nor Guest. */
    public synchronized boolean mayDelete(Person user)
    {
        return user != null && (user.group() || user.person() && people().size() > 1);
    }

    /**
     * Deletes a user. Their titles go to the user given (0: left untagged); a group's go back to all its members. A
     * group left with one person goes too, its titles the same way as the user's own. Answers with everyone who went.
     */
    public synchronized List<Person> delete(long user, long titlesTo, Set<Long> tagsToo)
    {
        Person gone = users.get(user);
        if (!mayDelete(gone))
        {
            return Collections.emptyList();
        }
        List<Person> all = new ArrayList<>();
        all.add(gone);
        for (Person group : groupsOf(user))
        {
            if (group.members.size() <= 2)
            {
                all.add(group);
            }
        }
        Map<Long, Set<Long>> heirs = new LinkedHashMap<>();
        for (Person one : all)
        {
            boolean toOneUser = titlesTo > 0 && !left(all, titlesTo);
            Set<Long> to = toOneUser ? Collections.singleton(titlesTo) : Collections.emptySet();
            heirs.put(one.id, one.group() && one == gone ? one.members : to);
        }
        write(db -> {
            heirs.forEach((one, to) -> to.forEach(next -> db.execSQL(
                "INSERT OR IGNORE INTO title_users (title, user) SELECT title, ? FROM title_users WHERE user=?",
                new Object[] {next, one})));
            // What else was theirs (titles, places in a group, folder rules) goes with them.
            heirs.keySet().forEach(one -> db.delete("users", "id=?", new String[] {Long.toString(one)}));
            tagsToo.forEach(tag -> db.delete("tags", "id=?", new String[] {Long.toString(tag)}));
        });
        titleUsers.values().forEach(owners -> heirs.forEach((one, to) -> {
            if (owners.remove(one))
            {
                owners.addAll(to);
            }
        }));
        for (Person one : all)
        {
            users.remove(one.id);
        }
        for (Person group : groupsOf(user))
        {
            Set<Long> rest = new LinkedHashSet<>(group.members);
            rest.remove(user);
            users.put(group.id, new Person(group.id, group.kind, group.name, group.icon, rest));
        }
        forgetRules(rule -> left(all, rule.user));
        tagsToo.forEach(this::forgetTag);
        return all;
    }

    private static boolean left(List<Person> gone, long user)
    {
        for (Person one : gone)
        {
            if (one.id == user)
            {
                return true;
            }
        }
        return false;
    }

    // Tags.

    public synchronized List<Tag> tags()
    {
        return new ArrayList<>(tags.values());
    }

    public synchronized Tag tag(long id)
    {
        return tags.get(id);
    }

    public synchronized Tag tag(String name)
    {
        for (Tag tag : tags.values())
        {
            if (tag.name.equalsIgnoreCase(name.trim()))
            {
                return tag;
            }
        }
        return null;
    }

    /** A name already there gives that tag: two of the same would only confuse. */
    public synchronized Tag addTag(String name, String icon, long madeBy)
    {
        Tag same = tag(name);
        if (same != null)
        {
            return same;
        }
        // Never a number used before: what was skipped or filtered for a deleted tag can't become a new one's.
        long id = Math.max(next(tags), Viewer.nextTag(context));
        Viewer.usedTag(context, id);
        Tag made = new Tag(id, name.trim(), icon, madeBy, Tag.OFF, 1201, 106);
        write(db -> {
            ContentValues row = row(made);
            row.put("id", made.id);
            db.insertOrThrow("tags", null, row);
        });
        tags.put(made.id, made);
        return made;
    }

    /**
     * A suggested tag made, and given to {@code titles}.
     *
     * @return its Undo; a tag of that name made by hand since it was suggested is given, and stays
     */
    public synchronized Runnable make(String name, String icon, long madeBy, Collection<String> titles)
    {
        boolean there = tag(name) != null;
        Kept kept = keep(titles);
        long made = addTag(name, icon, madeBy).id;
        tag(titles, made, true);
        return () -> {
            putBack(kept);
            if (!there)
            {
                deleteTag(made);
            }
        };
    }

    /** One more than the highest number in use. */
    private static long next(Map<Long, ?> used)
    {
        return used.isEmpty() ? 1 : Collections.max(used.keySet()) + 1;
    }

    private static ContentValues row(Tag tag)
    {
        ContentValues row = new ContentValues();
        row.put("name", tag.name);
        row.put("icon", tag.icon);
        row.put("made_by", tag.madeBy);
        row.put("home", tag.home);
        row.put("from_day", tag.from);
        row.put("until_day", tag.until);
        return row;
    }

    public synchronized void change(Tag tag)
    {
        write(db -> db.update("tags", row(tag), "id=?", new String[] {Long.toString(tag.id)}));
        tags.put(tag.id, tag);
    }

    /** Comes off its titles; no video is deleted. */
    public synchronized void deleteTag(long tag)
    {
        write(db -> db.delete("tags", "id=?", new String[] {Long.toString(tag)}));
        forgetTag(tag);
    }

    private void forgetTag(long tag)
    {
        Viewer.usedTag(context, tag);
        tags.remove(tag);
        titleTags.values().forEach(ids -> ids.remove(tag));
        forgetRules(rule -> rule.tag == tag);
    }

    private void forgetRules(Predicate<FolderRule> which)
    {
        rules.values().removeIf(which);
        ruleTitles.keySet().retainAll(rules.keySet());
    }

    public synchronized List<Tag> madeBy(long user)
    {
        List<Tag> found = new ArrayList<>();
        for (Tag tag : tags.values())
        {
            if (tag.madeBy == user)
            {
                found.add(tag);
            }
        }
        return found;
    }

    // Who each title belongs to.

    public synchronized Set<Long> usersOf(String title)
    {
        return new LinkedHashSet<>(titleUsers.getOrDefault(title, Collections.emptySet()));
    }

    public synchronized Set<Long> tagsOf(String title)
    {
        return new LinkedHashSet<>(titleTags.getOrDefault(title, Collections.emptySet()));
    }

    public synchronized Set<String> titlesOf(long user)
    {
        return with(titleUsers, user);
    }

    public synchronized Set<String> titlesWith(long tag)
    {
        return with(titleTags, tag);
    }

    private static Set<String> with(Map<String, Set<Long>> where, long id)
    {
        Set<String> found = new LinkedHashSet<>();
        for (Map.Entry<String, Set<Long>> title : where.entrySet())
        {
            if (title.getValue().contains(id))
            {
                found.add(title.getKey());
            }
        }
        return found;
    }

    /** Whether a title is in this user's view; Search finds it either way. */
    public synchronized boolean sees(Person viewer, String title)
    {
        return ViewRules.sees(viewer, titleUsers.getOrDefault(title, Collections.emptySet()));
    }

    public synchronized void giveTo(Collection<String> titles, long user, boolean on)
    {
        Map<String, Set<Long>> changed = new LinkedHashMap<>();
        for (String title : titles)
        {
            Set<Long> owners = usersOf(title);
            if (on ? owners.add(user) : owners.remove(user))
            {
                changed.put(title, owners);
            }
        }
        put(changed, Collections.emptyMap());
    }

    public synchronized void tag(Collection<String> titles, long tag, boolean on)
    {
        Map<String, Set<Long>> changed = new LinkedHashMap<>();
        for (String title : titles)
        {
            Set<Long> has = tagsOf(title);
            if (on ? has.add(tag) : has.remove(tag))
            {
                changed.put(title, has);
            }
        }
        put(Collections.emptyMap(), changed);
    }

    /** However many titles, one write: all of it, or none. */
    private void put(Map<String, Set<Long>> owners, Map<String, Set<Long>> has)
    {
        if (owners.isEmpty() && has.isEmpty())
        {
            return;
        }
        write(db -> put(db, owners, has));
        keepInMind(owners, has);
    }

    private static void put(SQLiteDatabase db, Map<String, Set<Long>> owners, Map<String, Set<Long>> has)
    {
        owners.forEach((title, ids) -> put(db, "title_users", "user", title, ids));
        has.forEach((title, ids) -> put(db, "title_tags", "tag", title, ids));
    }

    private void keepInMind(Map<String, Set<Long>> owners, Map<String, Set<Long>> has)
    {
        owners.forEach((title, ids) -> titleUsers.put(title, new LinkedHashSet<>(ids)));
        has.forEach((title, ids) -> titleTags.put(title, new LinkedHashSet<>(ids)));
    }

    /** Several tags for several titles at once (Add suggested tags): title to the tags it gains. */
    public synchronized void addTags(Map<String, Set<Long>> more)
    {
        Map<String, Set<Long>> changed = new LinkedHashMap<>();
        more.forEach((title, ids) -> {
            Set<Long> has = tagsOf(title);
            Set<Long> there = new LinkedHashSet<>(ids);
            there.retainAll(tags.keySet());
            if (has.addAll(there))
            {
                changed.put(title, has);
            }
        });
        put(Collections.emptyMap(), changed);
    }

    private static void put(SQLiteDatabase db, String table, String column, String title, Set<Long> ids)
    {
        db.delete(table, "title=?", new String[] {title});
        for (Long id : ids)
        {
            ContentValues row = new ContentValues();
            row.put("title", title);
            row.put(column, id);
            db.insertOrThrow(table, null, row);
        }
    }

    /** What some titles have now, kept for Undo. */
    public static final class Kept
    {
        private final Map<String, Set<Long>> users = new LinkedHashMap<>();
        private final Map<String, Set<Long>> tags = new LinkedHashMap<>();
    }

    public synchronized Kept keep(Collection<String> titles)
    {
        Kept kept = new Kept();
        for (String title : titles)
        {
            kept.users.put(title, usersOf(title));
            kept.tags.put(title, tagsOf(title));
        }
        return kept;
    }

    public synchronized void putBack(Kept kept)
    {
        kept.users.values().forEach(owners -> owners.retainAll(users.keySet()));
        kept.tags.values().forEach(has -> has.retainAll(tags.keySet()));
        put(kept.users, kept.tags);
    }

    /**
     * A match was corrected (R349): whose the title is, its tags, what its folders gave it and the suggestions it
     * turned down go with it to its new name. The old name keeps its own while another file still has it.
     */
    synchronized void renamed(String before, String after, boolean stays)
    {
        handOver(Map.of(before, after), stays ? Set.of(before) : Collections.emptySet());
    }

    /**
     * Files now matched, their old names to their titles': what each was given before is its title's now, and nothing
     * is left under the old names. One write, however many a scan has matched.
     */
    synchronized void moved(Map<String, String> matched)
    {
        handOver(matched, Collections.emptySet());
    }

    private void handOver(Map<String, String> names, Set<String> staying)
    {
        if (names.isEmpty())
        {
            return;
        }
        Map<String, Set<Long>> owners = new LinkedHashMap<>();
        Map<String, Set<Long>> has = new LinkedHashMap<>();
        names.forEach((before, after) -> {
            boolean stays = staying.contains(before);
            hand(titleUsers, before, after, stays, owners);
            hand(titleTags, before, after, stays, has);
        });
        Change change = db -> {
            put(db, owners, has);
            names.forEach((before, after) -> remember(db, before, after, staying.contains(before)));
        };
        if (owners.isEmpty() && has.isEmpty())
        {
            note(change);
        }
        else
        {
            write(change);
        }
        keepInMind(owners, has);
        names.forEach((before, after) -> remember(before, after, staying.contains(before)));
    }

    private static void hand(Map<String, Set<Long>> where, String before, String after, boolean stays,
                             Map<String, Set<Long>> to)
    {
        Set<Long> given = where.getOrDefault(before, Collections.emptySet());
        if (given.isEmpty())
        {
            return;
        }
        to.computeIfAbsent(after, k -> new LinkedHashSet<>(where.getOrDefault(k, Collections.emptySet())))
            .addAll(given);
        if (!stays)
        {
            to.put(before, Collections.emptySet());
        }
    }

    /** One taken off by hand stays off, and one turned down stays turned down, under the new name too. */
    private static void remember(SQLiteDatabase db, String before, String after, boolean stays)
    {
        Object[] both = {after, before};
        db.execSQL("INSERT OR IGNORE INTO rule_titles (rule, title) SELECT rule, ? FROM rule_titles WHERE title=?",
                   both);
        db.execSQL("INSERT OR IGNORE INTO skipped (title, what) SELECT ?, what FROM skipped WHERE title=?", both);
        if (!stays)
        {
            db.delete("rule_titles", "title=?", new String[] {before});
            db.delete("skipped", "title=?", new String[] {before});
        }
    }

    private void remember(String before, String after, boolean stays)
    {
        for (Set<String> given : ruleTitles.values())
        {
            if (stays ? given.contains(before) : given.remove(before))
            {
                given.add(after);
            }
        }
        Set<String> down = stays ? skipped.get(before) : skipped.remove(before);
        if (down != null)
        {
            skipped.computeIfAbsent(after, k -> new HashSet<>()).addAll(down);
        }
    }

    /** True when this title was ever given anything, or turned a suggestion down. */
    synchronized boolean knows(String title)
    {
        return has(title) || skipped.containsKey(title) || givenByARule(title);
    }

    private boolean givenByARule(String title)
    {
        for (Set<String> given : ruleTitles.values())
        {
            if (given.contains(title))
            {
                return true;
            }
        }
        return false;
    }

    // Folder rules.

    public synchronized List<FolderRule> rulesOf(long user, long tag)
    {
        List<FolderRule> found = new ArrayList<>();
        for (FolderRule rule : rules.values())
        {
            if (rule.user == user && rule.tag == tag)
            {
                found.add(rule);
            }
        }
        return found;
    }

    public synchronized List<FolderRule> rules()
    {
        return new ArrayList<>(rules.values());
    }

    public synchronized FolderRule addRule(String folder, String name, String place, long user, long tag)
    {
        String at = folder.endsWith("/") ? folder : folder + "/";
        for (FolderRule rule : rulesOf(user, tag))
        {
            if (rule.folder.equals(at))
            {
                return rule;
            }
        }
        long id = next(rules);
        write(db -> {
            ContentValues row = new ContentValues();
            row.put("id", id);
            row.put("folder", at);
            row.put("name", name);
            row.put("place", place);
            if (user > 0)
            {
                row.put("user", user);
            }
            if (tag > 0)
            {
                row.put("tag", tag);
            }
            db.insertOrThrow("folder_rules", null, row);
        });
        FolderRule made = new FolderRule(id, at, name, place, user, tag);
        rules.put(made.id, made);
        return made;
    }

    /** New videos there are no longer tagged; titles keep what they have. */
    public synchronized void removeRule(long rule)
    {
        write(db -> db.delete("folder_rules", "id=?", new String[] {Long.toString(rule)}));
        rules.remove(rule);
        ruleTitles.remove(rule);
    }

    /**
     * Gives a rule's folder's titles to its user or tag, each title once: one taken off again by hand stays off.
     * Answers with the titles that changed; none for a rule that was removed while the library was being read.
     */
    public synchronized Set<String> applyRule(FolderRule rule, Collection<String> titles)
    {
        Set<String> fresh = new LinkedHashSet<>(titles);
        fresh.removeAll(ruleTitles.getOrDefault(rule.id, Collections.emptySet()));
        if (fresh.isEmpty() || !rules.containsKey(rule.id))
        {
            return Collections.emptySet();
        }
        boolean forUser = rule.user > 0;
        Map<String, Set<Long>> changed = new LinkedHashMap<>();
        for (String title : fresh)
        {
            Set<Long> has = forUser ? usersOf(title) : tagsOf(title);
            if (has.add(forUser ? rule.user : rule.tag))
            {
                changed.put(title, has);
            }
        }
        Change change = db -> {
            changed.forEach((title, ids) -> put(db, forUser ? "title_users" : "title_tags", forUser ? "user" : "tag",
                                                title, ids));
            fresh.forEach(title -> given(db, rule.id, title));
        };
        if (changed.isEmpty())
        {
            note(change);
        }
        else
        {
            write(change);
        }
        (forUser ? titleUsers : titleTags).putAll(changed);
        ruleTitles.computeIfAbsent(rule.id, k -> new HashSet<>()).addAll(fresh);
        return changed.keySet();
    }

    private static void given(SQLiteDatabase db, long rule, String title)
    {
        ContentValues row = new ContentValues();
        row.put("rule", rule);
        row.put("title", title);
        db.insertWithOnConflict("rule_titles", null, row, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // Suggestions that were skipped.

    public synchronized boolean skipped(String title, String what)
    {
        return skipped.getOrDefault(title, Collections.emptySet()).contains(what);
    }

    public synchronized void skip(String title, String what, boolean on)
    {
        write(db -> {
            if (on)
            {
                ContentValues row = new ContentValues();
                row.put("title", title);
                row.put("what", what);
                db.insertWithOnConflict("skipped", null, row, SQLiteDatabase.CONFLICT_IGNORE);
            }
            else
            {
                db.delete("skipped", "title=? AND what=?", new String[] {title, what});
            }
        });
        Set<String> has = skipped.computeIfAbsent(title, k -> new HashSet<>());
        if (on)
        {
            has.add(what);
        }
        else
        {
            has.remove(what);
        }
    }

    // Who watched each play.

    private static final int PLAYS_KEPT = 5000;

    public void played(long user, String title, long seconds, boolean finished)
    {
        if (title == null)
        {
            return;
        }
        try
        {
            commit(db -> {
                ContentValues row = new ContentValues();
                row.put("user", user);
                row.put("title", title);
                row.put("played_at", seconds);
                row.put("finished", finished ? 1 : 0);
                db.insertOrThrow("plays", null, row);
                db.execSQL("DELETE FROM plays WHERE id <= (SELECT MAX(id) FROM plays) - " + PLAYS_KEPT);
            });
        }
        catch (RuntimeException failure)
        {
            Diagnostics.error("play_not_recorded", failure);
        }
    }

    /** Everyone who has ever played one of these titles: title to users. */
    public Map<String, Set<Long>> whoWatched()
    {
        Map<String, Set<Long>> found = new HashMap<>();
        each(PeopleStore.of(context), "SELECT DISTINCT title, user FROM plays",
             row -> add(found, row.getString(0), row.getLong(1)));
        return found;
    }

    // Backup.

    private static final String[] TABLES = {
        "users", "members", "tags", "title_users", "title_tags", "folder_rules", "rule_titles", "skipped", "plays",
    };

    /** Everything here as text for a backup: table by table, each row its columns' values. */
    public synchronized JSONObject export() throws JSONException
    {
        JSONObject all = new JSONObject();
        for (String table : TABLES)
        {
            all.put(table, rows(PeopleStore.of(context), table));
        }
        return all;
    }

    private static JSONArray rows(SQLiteDatabase db, String table) throws JSONException
    {
        JSONArray rows = new JSONArray();
        try (Cursor from = db.rawQuery("SELECT * FROM " + table, null))
        {
            while (from.moveToNext())
            {
                JSONObject row = new JSONObject();
                for (int column = 0; column < from.getColumnCount(); column++)
                {
                    if (!from.isNull(column))
                    {
                        boolean number = from.getType(column) == Cursor.FIELD_TYPE_INTEGER;
                        row.put(from.getColumnName(column), number ? from.getLong(column) : from.getString(column));
                    }
                }
                rows.put(row);
            }
        }
        return rows;
    }

    /** Puts a backup's users and tags in place of these; all of it, or none. */
    public static void restore(Context context, JSONObject all) throws JSONException
    {
        SQLiteDatabase db = PeopleStore.of(context);
        db.beginTransaction();
        try
        {
            for (int at = TABLES.length - 1; at >= 0; at--)
            {
                db.delete(TABLES[at], null, null);
            }
            for (String table : TABLES)
            {
                putRows(db, table, all.getJSONArray(table));
            }
            try (Cursor people = db.rawQuery("SELECT COUNT(*) FROM users WHERE kind='person'", null))
            {
                if (!people.moveToFirst() || people.getInt(0) == 0)
                {
                    throw new JSONException("A backup without a single user");
                }
            }
            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
        reread();
    }

    private static void putRows(SQLiteDatabase db, String table, JSONArray rows) throws JSONException
    {
        Set<String> columns = new HashSet<>();
        try (Cursor shape = db.rawQuery("SELECT * FROM " + table + " LIMIT 0", null))
        {
            Collections.addAll(columns, shape.getColumnNames());
        }
        for (int at = 0; at < rows.length(); at++)
        {
            JSONObject row = rows.getJSONObject(at);
            ContentValues values = new ContentValues();
            for (java.util.Iterator<String> keys = row.keys(); keys.hasNext();)
            {
                String key = keys.next();
                if (!columns.contains(key))
                {
                    throw new JSONException("Unknown column in a backup's users and tags");
                }
                Object value = row.get(key);
                if (value instanceof Number)
                {
                    values.put(key, ((Number) value).longValue());
                }
                else
                {
                    values.put(key, String.valueOf(value));
                }
            }
            db.insertOrThrow(table, null, values);
        }
    }
}
