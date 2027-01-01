package com.archos.mediacenter.video.leanback.onboarding;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.FocusFinder;
import android.view.View;
import android.widget.FrameLayout;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLanguageIcon;
import com.archos.mediacenter.video.leanback.files.ConnectionFormPage;
import com.archos.mediacenter.video.leanback.files.DeviceLine;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.leanback.files.FoldersPicker;
import com.archos.mediacenter.video.leanback.people.PeopleWords;
import com.archos.mediacenter.video.leanback.people.UsersAndTags;
import com.archos.mediacenter.video.leanback.settings.BackupFolder;
import com.archos.mediacenter.video.leanback.settings.BackupRows;
import com.archos.mediacenter.video.leanback.settings.FolderChooser;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.streaming.StreamingCountries;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Setting Supernova up, on Home in place of the hero and rows (ONBOARDING.md, {@code onboarding-v5/tv/01}–{@code 10}):
 * the top bar stays, so every page can be looked at first. What each step leads to is {@link Onboarding}'s; the words
 * and boxes are {@link OnboardingViews}'.
 */
public final class OnboardingPage extends FrameLayout
{
    static final String FOLDERS_TITLE = "Choose folders for your videos";
    private static final String NEEDS_ACCESS = "Needs access to your files first";
    /** How often the backups folder is looked at while its list is on screen. */
    private static final long WATCH_MS = 2000;

    /** What Home does for this page. */
    public interface Host
    {
        /** The top bar takes the remote: nothing on the page can (Restoring, Finding your videos). */
        void focusTopBar();

        /** Setting up is over: Home shows what comes next. */
        void finished();
    }

    private final Host host;
    private final OnboardingViews views;
    private List<FilesPage.Device> drives = new ArrayList<>();
    private ConnectionFormPage form;
    private OnboardingRestore restore;
    private boolean waitingForAccess;
    private boolean leftForAccess;
    /** The row or button to return to when a step is drawn again. */
    private String wanted;

    /** @param above how much of the screen the top bar takes, in pixels: the drawings measure from its top. */
    public OnboardingPage(Context context, int above, Host host)
    {
        super(context);
        this.host = host;
        views = new OnboardingViews(context, above);
        setClipChildren(false);
        setTag("onboarding");
        if (steps().screen() == Onboarding.Screen.ACCESS && FileAccess.allowed(context))
        {
            // Android closed Home while its own page was open: what was chosen there stands.
            steps().accessAnswered(context);
        }
        show();
    }

    /** "Finding your videos" ({@code 05}): nothing here takes the remote, which stays in the top bar. */
    public static View finding(Context context, int above)
    {
        OnboardingViews views = new OnboardingViews(context, above);
        views.begin();
        views.mark(150, 55, true);
        views.centred("Finding your videos", 223, 22, true);
        views.centred("They’ll appear here as they’re ready. Feel free to look around.", 257, 14, false);
        View whole = views.whole();
        whole.setTag("onboarding.finding");
        return whole;
    }

    private Onboarding steps()
    {
        return Onboarding.current();
    }

    /** The drives plugged in now (Home reads them for Files as well). */
    public void setDrives(List<FilesPage.Device> devices)
    {
        List<FilesPage.Device> removable = new ArrayList<>();
        for (FilesPage.Device device : devices)
        {
            if (device.removable && device.path != null)
            {
                removable.add(device);
            }
        }
        boolean changed = !same(drives, removable);
        drives = removable;
        if (changed && form == null && steps().screen() == Onboarding.Screen.ADD_VIDEOS)
        {
            show();
        }
    }

    private static boolean same(List<FilesPage.Device> before, List<FilesPage.Device> now)
    {
        if (before.size() != now.size())
        {
            return false;
        }
        for (int i = 0; i < now.size(); i++)
        {
            if (!now.get(i).path.equals(before.get(i).path) || now.get(i).totalBytes != before.get(i).totalBytes)
            {
                return false;
            }
        }
        return true;
    }

    // ---- moving about ----

    /** "Add your videos" pressed on an empty library page (LIBRARY.md); a server half filled in stays as it is. */
    public void toAddVideos()
    {
        if (form != null)
        {
            return;
        }
        if (steps().screen() == Onboarding.Screen.IN_THIS_BACKUP && restore != null)
        {
            restore.close();
        }
        if (Onboarding.toAddVideos(getContext()))
        {
            wanted = null;
            show();
        }
    }

    private void go(Onboarding.Screen next)
    {
        wanted = null;
        steps().go(getContext(), next);
        show();
        focusFirst();
    }

    /** Draws the step again; the remote stays where it was. */
    private void show()
    {
        View focus = findFocus();
        String keep = focus != null && focus.getTag() instanceof String ? (String) focus.getTag() : null;
        removeCallbacks(watchFolder);
        form = null;
        removeAllViews();
        views.begin();
        switch (steps().screen())
        {
            case ACCESS:
                access();
                break;
            case ADD_VIDEOS:
                addVideos();
                break;
            case WHO:
                whosWatching();
                break;
            case LANGUAGES:
                languages();
                break;
            case CHOOSE_BACKUP:
                chooseBackup();
                break;
            case IN_THIS_BACKUP:
                inThisBackup();
                break;
            case RESTORING:
                restoring();
                break;
            case RESTORED:
                restored();
                break;
            default:
                welcome();
                break;
        }
        addView(views.whole(), new LayoutParams(-1, -1));
        View again = keep == null ? null : findViewWithTag(keep);
        if (again != null)
        {
            again.requestFocus();
        }
        else if (keep != null)
        {
            focusFirst();
        }
    }

    /** The step's own first choice; false when nothing on it takes the remote. */
    public boolean focusFirst()
    {
        View first = wanted == null ? null : findViewWithTag(wanted);
        if (first == null && form != null)
        {
            first = form.findViewWithTag("files.form.field:Name");
        }
        if (first == null)
        {
            first = views.first();
        }
        return first != null && first.requestFocus();
    }

    /** True when Up leaves for the top bar. */
    public boolean atTop()
    {
        View focus = findFocus();
        if (focus == null)
        {
            return true;
        }
        // Looked for on this page alone: the pages' own search asks this method where Up leads, and would go round.
        View above = FocusFinder.getInstance().findNextFocus(this, focus, View.FOCUS_UP);
        return above == null || above == focus;
    }

    /** Back: out of the connection form, else the step before; false when there is nothing to go back to here. */
    public boolean back()
    {
        if (form != null)
        {
            if (!form.back())
            {
                show();
                focusFirst();
            }
            return true;
        }
        Onboarding.Screen before = steps().screen();
        if (before == Onboarding.Screen.RESTORING)
        {
            // Leaving Home would undo it half way.
            return true;
        }
        if (before == Onboarding.Screen.IN_THIS_BACKUP && restore != null)
        {
            restore.close();
        }
        if (!steps().back(getContext(), FileAccess.allowed(getContext())))
        {
            return false;
        }
        wanted = null;
        show();
        return focusFirst();
    }

    // ---- 01 Welcome ----

    private void welcome()
    {
        views.mark(85, 66, false);
        views.centred("Welcome to Supernova", 168, 26, true);
        views.centred("Your films and TV shows from anywhere, in one place.", 206, 14.5f, false);
        views.rowsFrom(250);
        views.row("start", "sparkle", "Start fresh", "Choose your videos and languages", null, OnboardingViews.OPENS,
                  () -> start(Onboarding.Path.FRESH));
        views.row("restore", "restart", "Restore from a backup",
                  "Bring back your settings, rows, history and connections", null, OnboardingViews.OPENS,
                  () -> start(Onboarding.Path.RESTORE));
        views.centred("Or look around first: every page is up in the top bar.", 395, 13, false);
    }

    private void start(Onboarding.Path path)
    {
        wanted = null;
        steps().start(getContext(), path, FileAccess.allowed(getContext()));
        show();
        focusFirst();
    }

    // ---- 02 Access to your files ----

    private void access()
    {
        views.step(steps().label(), "Access to your files",
                   "Supernova asks once, so it can play, copy and delete your videos and read your backups without "
                       + "Android asking each time.");
        views.stepsFrom(200);
        views.oneStep(OnboardingViews.bold("Press ", "Allow access", ": Android opens its own page for Supernova."));
        views.oneStep(OnboardingViews.bold("Turn on its one switch, ", "Allow access to manage all files", "."));
        views.oneStep(OnboardingViews.bold("Press ", "Back", ": you come straight back here for step 2."));
        views.buttonsFrom(310);
        views.button("allow", "shield", "Allow access", this::askForAccess);
        views.button("not_now", "skip", "Not now", this::accessAnswered);
        views.soft("Not now is fine: a folder on this device will ask again when you open it.", 15);
    }

    private void askForAccess()
    {
        waitingForAccess = true;
        leftForAccess = false;
        if (!(getContext() instanceof Activity) || !FileAccess.ask((Activity) getContext()))
        {
            waitingForAccess = false;
            accessAnswered();
        }
    }

    private void accessAnswered()
    {
        Diagnostics.event("onboarding_access", "allowed", FileAccess.allowed(getContext()));
        FileAccess.answered(getContext());
        if (steps().screen() == Onboarding.Screen.ACCESS)
        {
            wanted = null;
            steps().accessAnswered(getContext());
        }
        show();
        focusFirst();
    }

    /** Back from Android's own screen, whatever was chosen there. */
    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus)
    {
        super.onWindowFocusChanged(hasWindowFocus);
        if (!waitingForAccess)
        {
            return;
        }
        if (!hasWindowFocus)
        {
            leftForAccess = true;
        }
        else if (leftForAccess)
        {
            waitingForAccess = false;
            accessAnswered();
        }
    }

    // ---- 03 and 10 Add your videos ----

    private void addVideos()
    {
        Context context = getContext();
        boolean allowed = FileAccess.allowed(context);
        OnboardingPlaces places = OnboardingPlaces.read(context);
        List<File> tops = new ArrayList<>();
        for (FilesPage.Device drive : drives)
        {
            tops.add(new File(drive.path));
        }
        views.step(steps().label(), "Add your videos",
                   "Pick where your films and TV shows are. Nothing is scanned until you finish.");
        views.rowsFrom(190);
        List<File> here = places.on(null, tops);
        folderRow("device", "internal-storage", "Folders on this device", "Choose folders", here, null, allowed,
                  () -> pick("device", "This device", android.os.Environment.getExternalStorageDirectory(), null, here));
        for (int i = 0; i < drives.size(); i++)
        {
            FilesPage.Device drive = drives.get(i);
            File top = tops.get(i);
            String kind = drive.kind.isEmpty() ? "USB drive" : drive.kind;
            String line = drive.totalBytes > 0 ? kind + " · " + DeviceLine.size(drive.totalBytes) : kind;
            List<File> chosen = places.on(top, tops);
            folderRow("drive:" + drive.path, "usbdrive", drive.name, line, chosen, top, allowed,
                      () -> pick("drive:" + drive.path, drive.name, top, "Use the whole drive", chosen));
        }
        for (FilesPage.Connection server : places.servers)
        {
            String kind = OnboardingPlaces.kind(server.root);
            String line = OnboardingWords.server(kind, folderNames(server),
                                                 !steps().addedHere.contains(OnboardingPlaces.key(server.root)));
            views.row("server:" + server.root, icon(kind), server.name, line, null, OnboardingViews.TICK,
                      () -> serverFolders(server));
        }
        views.row("add_server", "plus", "Add a server", "Computer or NAS, WebDAV, SFTP or FTP", null,
                  OnboardingViews.OPENS, () -> openForm(null, null));
        views.buttonsBelowRows(13);
        views.button("continue", "check", "Continue", () -> go(Onboarding.Screen.WHO));
    }

    private static String folderNames(FilesPage.Connection server)
    {
        List<Uri> named = new ArrayList<>();
        for (Uri folder : server.folders)
        {
            if (folder != null && !folder.getPathSegments().isEmpty())
            {
                named.add(folder);
            }
        }
        return FilesPageData.folderNames(named);
    }

    private static String icon(String kind)
    {
        return "WebDAV".equals(kind) ? "cloud" : "integration";
    }

    /** A place on this device: how much of it is used once chosen (ticked); without access, OK asks for it again. */
    private void folderRow(String tag, String icon, String name, String line, List<File> chosen, File drive,
                           boolean allowed, Runnable picker)
    {
        String second = !allowed ? NEEDS_ACCESS : chosen.isEmpty() ? line : OnboardingPlaces.count(chosen, drive);
        views.row(tag, icon, name, second, null,
                  allowed && !chosen.isEmpty() ? OnboardingViews.TICK : OnboardingViews.OPENS, () -> {
                      wanted = tag;
                      if (allowed)
                      {
                          picker.run();
                      }
                      else
                      {
                          askForAccess();
                      }
                  });
    }

    /** The one folder picker on this device or a drive; what is ticked there comes back as "2 folders". */
    private void pick(String tag, String name, File top, String whole, List<File> chosen)
    {
        List<Uri> before = OnboardingPlaces.places(chosen);
        FoldersPicker.show(getContext(), FOLDERS_TITLE, name, Uri.fromFile(top), whole, "usbdrive", before,
                           now -> picked(tag, before, now));
    }

    /** OK on a server: its own folders, to change which are used. Taking it away stays in Files. */
    private void serverFolders(FilesPage.Connection server)
    {
        List<Uri> before = OnboardingPlaces.used(server);
        String key = OnboardingPlaces.key(server.root);
        Uri top = steps().serverTops.computeIfAbsent(key, first -> OnboardingPlaces.top(server));
        String tag = "server:" + server.root;
        wanted = tag;
        FoldersPicker.show(getContext(), "Choose the folders to use on " + server.name, server.name, top,
                           "Use the whole server", icon(OnboardingPlaces.kind(server.root)), before, now -> {
                               if (now.isEmpty())
                               {
                                   views.say("To take a server away, use Files.");
                                   return;
                               }
                               picked(now.contains(server.root) ? tag : "server:" + now.get(0), before, now);
                           });
    }

    private void picked(String tag, List<Uri> before, List<Uri> now)
    {
        boolean kept = OnboardingPlaces.use(getContext(), before, now);
        Diagnostics.event("onboarding_folders", "used", now.size(), "before", before.size(), "kept", kept);
        wanted = tag;
        show();
        if (findViewWithTag(tag) == null)
        {
            wanted = null;
        }
        focusFirst();
        views.say(kept ? "" : "Those folders could not be kept just now. Try again.");
    }

    /** Files' own connection form, over the step; saved or left with Back, it returns here. */
    private void openForm(Uri editing, String name)
    {
        String from = editing == null ? "add_server" : "server:" + editing;
        removeAllViews();
        form = new ConnectionFormPage(getContext(), (saved, called) -> {
            steps().addedHere.add(OnboardingPlaces.key(saved));
            wanted = steps().screen() == Onboarding.Screen.RESTORED ? null : "server:" + saved;
            show();
            focusFirst();
        });
        if (editing == null)
        {
            form.startNew(null);
        }
        else
        {
            form.startEdit(editing, name);
        }
        addView(form, new LayoutParams(-1, -1));
        wanted = null;
        focusFirst();
        wanted = from;
    }

    // ---- Who's watching? (USERS_TAGS.md, users-tags-v8/tv/18) ----

    /** Optional: everyone added here exists at once, as in Edit users and tags, whose own panels these rows open. */
    private void whosWatching()
    {
        Context context = getContext();
        People people = People.of(context);
        steps().meetGuest(people);
        views.step(steps().label(), "Who’s watching?",
                   "Each person gets their own progress and Continue Watching. Nothing is ever locked away. Skip this "
                       + "if it’s just you.");
        views.rowsFrom(211);
        for (Person user : people.users())
        {
            if (!user.guest())
            {
                views.row("user:" + user.id, PickerIcons.mark(user.icon), user.name,
                          PeopleWords.choosing(context, people, user), null, OnboardingViews.OPENS,
                          () -> UsersAndTags.edit(context, user, this::knownAs));
            }
        }
        views.row("add_person", "plus", "Add a person", "A name and an icon", null, OnboardingViews.OPENS,
                  () -> UsersAndTags.add(context, this::knownAs));
        views.toggle("guest", PickerIcons.mark(Person.GUEST_ICON), "Guest",
                     "For visitors: watches anything; changes nothing", people.guest() != null, on -> {
                         if (on)
                         {
                             people.addGuest();
                         }
                         else
                         {
                             people.leaveGuestOut();
                         }
                     });
        views.buttonsBelowRows(14);
        views.button("continue", "check", "Continue", () -> whoAnswered(false));
        views.button("skip", "skip", "Skip this step", () -> whoAnswered(true));
    }

    private void whoAnswered(boolean skipped)
    {
        Diagnostics.event("onboarding_users", "users", People.of(getContext()).users().size(), "skipped", skipped);
        go(Onboarding.Screen.LANGUAGES);
    }

    /** Back from somebody's panel, on their row. */
    private void knownAs(long user)
    {
        wanted = user > 0 ? "user:" + user : "add_person";
        show();
        focusFirst();
    }

    // ---- 04 Languages ----

    private void languages()
    {
        Context context = getContext();
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        String own = Locale.getDefault().getLanguage();
        views.step(steps().label(), "Languages", "Change these any time in Settings.");
        views.rowsFrom(190);
        languageRow(preferences, VideoPreferencesCommon.KEY_AUDIO_TRACK_FAV_LANG, "audio", "Audio language",
                    "Chosen first when a film has several", own);
        languageRow(preferences, VideoPreferencesCommon.KEY_SUBTITLES_FAV_LANG, "sub", "Subtitles",
                    "On, in this language", own);
        String country = StreamingRepository.country(context);
        boolean chosen = !country.equals(Locale.getDefault().getCountry());
        views.row(StreamingRepository.COUNTRY, "map-pin", "Where to watch",
                  setWhere(StreamingRepository.COUNTRY, chosen, "From this device"),
                  views.value(PreviewLanguageIcon.countryCode(country), StreamingCountries.name(country)),
                  chosen ? OnboardingViews.TICK : OnboardingViews.OPENS, this::chooseCountry);
        views.buttonsBelowRows(13);
        boolean anything = OnboardingPlaces.read(context).any();
        views.button("finish", anything ? "scan" : "check", anything ? "Finish and start scanning" : "Finish",
                     () -> finish(anything));
        if (!anything)
        {
            views.say("No videos are chosen yet. Press Back to choose some, or add them later in Files.");
        }
    }

    private void languageRow(SharedPreferences preferences, String key, String icon, String name, String line,
                             String own)
    {
        String code = preferences.getString(key, own);
        boolean chosen = !own.equals(code);
        Map<String, String> choices = VideoPreferencesCommon.subtitleLanguageChoices(getContext());
        String language = choices.containsKey(code) ? choices.get(code)
            : Locale.forLanguageTag(code).getDisplayLanguage();
        views.row(key, icon, name, setWhere(key, chosen, line),
                  views.value(PreviewLanguageIcon.providerCode(code), language),
                  chosen ? OnboardingViews.TICK : OnboardingViews.OPENS, () -> {
                      List<String> codes = new ArrayList<>(choices.keySet());
                      List<String> flags = new ArrayList<>();
                      for (String one : codes)
                      {
                          flags.add(PreviewLanguageIcon.providerCode(one));
                      }
                      choose(key, name, codes, new ArrayList<>(choices.values()), flags, code);
                  });
    }

    /** "Set in Settings" for a choice made there; the step's own line for the rest. */
    private String setWhere(String key, boolean chosen, String line)
    {
        return chosen && !steps().chosenHere.contains(key) ? "Set in Settings" : line;
    }

    private void chooseCountry()
    {
        List<String> codes = StreamingCountries.codes();
        List<String> names = new ArrayList<>();
        List<String> flags = new ArrayList<>();
        for (String code : codes)
        {
            names.add(StreamingCountries.name(code));
            flags.add(PreviewLanguageIcon.countryCode(code));
        }
        choose(StreamingRepository.COUNTRY, "Where to watch", codes, names, flags,
               StreamingRepository.country(getContext()));
    }

    /** The shared choice list with a flag for each (RULES §7). */
    private void choose(String key, String title, List<String> codes, List<String> names, List<String> flags,
                        String code)
    {
        int at = Math.max(0, codes.indexOf(code));
        Dialog list = PreviewDialog.choose(getContext(), title, names.toArray(new String[0]), at,
                                           Collections.singleton(at), index -> {
                                               steps().chosenHere.add(key);
                                               PreferenceManager.getDefaultSharedPreferences(getContext()).edit()
                                                   .putString(key, codes.get(index)).apply();
                                               wanted = key;
                                               show();
                                               focusFirst();
                                           });
        for (int i = 0; list != null && i < flags.size(); i++)
        {
            PreviewLanguageIcon.bind(list, i, flags.get(i));
        }
    }

    private void finish(boolean anything)
    {
        wanted = null;
        if (steps().finish(getContext(), anything))
        {
            host.finished();
            host.focusTopBar();
            return;
        }
        show();
        focusFirst();
    }

    // ---- 06 to 09 Restore from a backup ----

    private OnboardingRestore restore()
    {
        if (restore == null)
        {
            restore = new OnboardingRestore(getContext(), this::restoreMoved);
        }
        return restore;
    }

    private void chooseBackup()
    {
        OnboardingRestore found = restore();
        String place = found.place();
        boolean some = !found.backups().isEmpty();
        String lead = some ? "Found in " : "Supernova looks in ";
        views.step(steps().label(), some ? "Choose a backup" : "No backups found yet",
                   OnboardingViews.bold(lead, place, found.onDrive() ? "." : " on this device."));
        long now = System.currentTimeMillis();
        if (some)
        {
            views.rowsFrom(190, 3);
            for (OnboardingRestore.Found backup : found.backups())
            {
                views.row("backup:" + backup.file.getName(), BackupRows.restoreIcon(backup.file.getName()),
                          OnboardingWords.when(backup.facts.when, now), OnboardingWords.backup(backup.facts), null,
                          OnboardingViews.OPENS, () -> found.open(backup));
            }
            views.note("Backup from another device? Copy its file into Download › Supernova › Backups (from a "
                           + "computer, a phone app or a USB drive) and it appears here.", 13);
            views.buttonsBelowRows(14);
        }
        else
        {
            views.rowsFrom(190, 1);
            views.note("Copy a Supernova backup there from a computer, a phone app or a USB drive. It shows up here by "
                           + "itself: no need to restart.", 0);
            views.buttonsBelowRows(19);
            views.button("again", "refresh", "Look again", () -> found.look(drives, true));
        }
        views.button("folder", "folder", "Use another folder",
                     () -> FolderChooser.show(getContext(), "Choose the folder with your backups",
                                              BackupFolder.folder(getContext()), folder -> {
                                                  BackupFolder.use(getContext(), folder);
                                                  found.lookIn(folder, null);
                                              }));
        views.button("usb", "usbdrive", "Look on a USB drive", this::lookOnDrive);
        if (!some)
        {
            views.below("Or press Back to start fresh.", 17);
        }
        views.say(found.said());
        found.look(drives, false);
        postDelayed(watchFolder, WATCH_MS);
    }

    private final Runnable watchFolder = new Runnable()
    {
        @Override
        public void run()
        {
            if (isAttachedToWindow() && steps().screen() == Onboarding.Screen.CHOOSE_BACKUP)
            {
                restore().look(drives, false);
                postDelayed(this, WATCH_MS);
            }
        }
    };

    private void lookOnDrive()
    {
        if (drives.isEmpty())
        {
            views.say("No USB drive is plugged in.");
        }
        else if (drives.size() == 1)
        {
            restore().lookIn(new File(drives.get(0).path), drives.get(0).name);
        }
        else
        {
            // The drives as they were asked about: one may be pulled out before the answer.
            List<FilesPage.Device> asked = drives;
            String[] names = new String[asked.size()];
            String[] icons = new String[asked.size()];
            for (int i = 0; i < names.length; i++)
            {
                names[i] = asked.get(i).name;
                icons[i] = "usbdrive";
            }
            PreviewDialog.choose(getContext(), "Which drive?", names, icons, 0,
                                 index -> restore().lookIn(new File(asked.get(index).path), names[index]));
        }
    }

    /** The backups found, or how far the restore has gone, changed. */
    private void restoreMoved(OnboardingRestore.Moved moved)
    {
        Onboarding.Screen at = steps().screen();
        if (moved == OnboardingRestore.Moved.FOUND && at == Onboarding.Screen.CHOOSE_BACKUP)
        {
            show();
        }
        else if (moved == OnboardingRestore.Moved.READ && at == Onboarding.Screen.CHOOSE_BACKUP)
        {
            go(Onboarding.Screen.IN_THIS_BACKUP);
        }
        else if (moved == OnboardingRestore.Moved.PROGRESS && at == Onboarding.Screen.RESTORING)
        {
            views.progress(restore().percent(), OnboardingWords.restoring(restore().percent()));
        }
        else if (moved == OnboardingRestore.Moved.RESTORED && at == Onboarding.Screen.RESTORING)
        {
            boolean watching = hasWindowFocus() && isShown();
            wanted = null;
            steps().go(getContext(), Onboarding.Screen.RESTORED);
            show();
            if (watching)
            {
                focusFirst();
            }
        }
        else if (moved == OnboardingRestore.Moved.FAILED)
        {
            if (at == Onboarding.Screen.RESTORING)
            {
                go(Onboarding.Screen.CHOOSE_BACKUP);
            }
            views.say(restore().said());
        }
    }

    private void inThisBackup()
    {
        OnboardingRestore.Found backup = restore().opened();
        if (backup == null)
        {
            // The page was made again while a backup was open: its list is one step back.
            steps().go(getContext(), Onboarding.Screen.CHOOSE_BACKUP);
            chooseBackup();
            return;
        }
        views.step(steps().label(), OnboardingWords.when(backup.facts.when, System.currentTimeMillis()),
                   OnboardingWords.backup(backup.facts));
        views.factsFrom(190);
        for (String[] part : restore().parts())
        {
            views.fact(part[0], part[1]);
        }
        views.buttonsBelowRows(20);
        views.button("restore_this", "restart", "Restore this backup", () -> {
            wanted = null;
            steps().go(getContext(), Onboarding.Screen.RESTORING);
            show();
            host.focusTopBar();
            restore().restore();
        });
        views.button("another", "save", "Choose another", () -> {
            restore().close();
            go(Onboarding.Screen.CHOOSE_BACKUP);
        });
    }

    private void restoring()
    {
        if (restore().opened() == null)
        {
            // Home was closed while it ran: put back as it was, or finished as the app started. Choosing it again is
            // right after either.
            steps().go(getContext(), Onboarding.Screen.CHOOSE_BACKUP);
            chooseBackup();
            views.say("The restore was cut short. Choose the backup again.");
            return;
        }
        int percent = restore().percent();
        views.step(steps().label(), "Restoring", OnboardingWords.restoring(percent));
        views.bar(195);
        views.progress(percent, OnboardingWords.restoring(percent));
    }

    private void restored()
    {
        OnboardingPlaces places = OnboardingPlaces.read(getContext());
        boolean servers = !places.servers.isEmpty();
        views.step(steps().label(), "Restored",
                   "Your settings, rows, history and matches are back."
                       + (servers ? " Backups never keep usernames or passwords, so sign in to these again." : ""));
        views.rowsFrom(210);
        for (FilesPage.Connection server : places.servers)
        {
            String kind = OnboardingPlaces.kind(server.root);
            boolean signedIn = OnboardingPlaces.signedIn(server.root);
            views.row("server:" + server.root, icon(kind), server.name,
                      kind + (signedIn ? " · signed in" : " · sign-in needed"), null,
                      signedIn ? OnboardingViews.TICK : OnboardingViews.OPENS,
                      () -> openForm(server.root, server.name));
        }
        views.buttonsBelowRows(servers ? 12 : 0);
        views.button("restart", "restart", "Restart now", () -> {
            steps().finish(getContext(), true);
            BackupRows.restart(getContext());
        });
        if (servers)
        {
            views.button("later", "skip", "Sign in later, in Files", () -> {
                PreferenceManager.getDefaultSharedPreferences(getContext()).edit()
                    .putLong(BackupFolder.RESTORED_AT, System.currentTimeMillis()).apply();
                steps().finish(getContext(), true);
                host.finished();
                host.focusTopBar();
            });
        }
    }

    @Override
    protected void onDetachedFromWindow()
    {
        removeCallbacks(watchFolder);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        if (steps().screen() == Onboarding.Screen.CHOOSE_BACKUP)
        {
            postDelayed(watchFolder, WATCH_MS);
        }
    }
}
