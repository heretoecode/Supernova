package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;

import com.archos.filecorelibrary.connections.DraftConnectionTest;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.filebrowsing.ConnectionTestWords;

import java.util.ArrayList;
import java.util.List;

/**
 * A saved connection's folders on its form (P61, #212; FILES.md, `refine-0158-19/tv/05`-`07`): a row each with Change ·
 * Remove, then Add a folder. Remove takes effect at once, with Undo, as on Top Folders; a changed or added folder joins
 * the connection with Save.
 */
final class ConnectionFolders
{
    /** What the rows need of the form they stand in. */
    interface Form
    {
        LinearLayout row(String label);

        void add(View row);

        void style(LinearLayout row, boolean focused);

        /** The server the form describes now, its top folder; null while the address isn't right. */
        Uri server();

        String name();

        /** The login typed on the form: user name, then password. */
        String[] login();

        /** The rows again, with the remote on the one of this tag. */
        void rebuild(String focused);
    }

    /** One folder: how the library has it, or null until Save. */
    private static final class Folder
    {
        private final Uri saved;
        private final String path;
        private final long videos;

        Folder(Uri saved, String path, long videos)
        {
            this.saved = saved;
            this.path = path;
            this.videos = videos;
        }

        String line()
        {
            return saved == null ? "new, joins with Save" : videos <= 0 ? "empty" : FilesPage.count(videos, "video");
        }
    }

    /** From where a row's value starts to the row's end. */
    private static final int VALUE_DP = 240;

    private final Context context;
    private final Form form;
    private final List<Folder> folders = new ArrayList<>();
    /** The library's folders that the list no longer holds, let go with Save. */
    private final List<Uri> replaced = new ArrayList<>();

    ConnectionFolders(Context context, Form form, FilesPage.Connection connection)
    {
        this.context = context;
        this.form = form;
        for (Uri folder : connection.folders)
        {
            folders.add(new Folder(folder, plain(folder), connection.videosIn(folder)));
        }
    }

    /** "/home/alex/media", without the last stroke; the top of a server is "/". */
    static String plain(Uri folder)
    {
        String path = folder.getPath() == null ? "" : folder.getPath().replaceAll("/+$", "");
        return path.isEmpty() ? "/" : path;
    }

    List<String> paths()
    {
        List<String> paths = new ArrayList<>();
        for (Folder folder : folders)
        {
            paths.add(folder.path);
        }
        return paths;
    }

    /** As the library has it, or null for one that has been chosen since. */
    Uri saved(int index)
    {
        return folders.get(index).saved;
    }

    List<Uri> replaced()
    {
        return replaced;
    }

    // ---- the rows ----

    void rows()
    {
        for (int i = 0; i < folders.size(); i++)
        {
            folder(i);
        }
        LinearLayout add = form.row("Add a folder");
        add.setTag("files.form.folder.add");
        add.setOnClickListener(pressed -> choose(-1));
        add.setOnFocusChangeListener((view, focused) -> form.style(add, focused));
        form.style(add, false);
        form.add(add);
    }

    private void folder(int index)
    {
        Folder folder = folders.get(index);
        LinearLayout row = form.row(index > 0 ? "" : folders.size() == 1 ? "Folder" : "Folders");
        row.setTag("files.form.folder:" + folder.path);
        row.setContentDescription(folder.path + ", " + folder.line());
        row.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        TextView path = words(folder.path, 17);
        path.setEllipsize(android.text.TextUtils.TruncateAt.START);
        // The path gives way first, from its left; its videos and the buttons keep their room.
        LayoutParams room = new LayoutParams(-2, -2);
        row.addView(path, room);
        TextView line = words("  · " + folder.line(), 13.5f);
        row.addView(line, new LayoutParams(-2, -2));
        path.setMaxWidth(SupernovaStyle.dp(context, VALUE_DP) - Math.round(
            line.getPaint().measureText(line.getText().toString())));
        View rest = new View(context);
        row.addView(rest, new LayoutParams(0, 1, 1));
        List<TextView> buttons = new ArrayList<>();
        buttons.add(button(row, "Change", folder.path, () -> choose(index)));
        if (folders.size() > 1)
        {
            // The last one goes with the connection itself (Remove on Connections).
            buttons.add(button(row, "Remove", folder.path, () -> remove(index)));
        }
        Runnable restyle = () -> {
            boolean inside = row.hasFocus();
            form.style(row, inside);
            line.setTextColor(FilesPage.SECOND_LINE);
            line.setVisibility(inside ? View.GONE : View.VISIBLE);
            // With the remote here the buttons take the end of the row, and the path what is left of it.
            rest.setVisibility(inside ? View.GONE : View.VISIBLE);
            room.width = inside ? 0 : -2;
            room.weight = inside ? 1 : 0;
            for (TextView button : buttons)
            {
                int ink = button.isFocused() ? Color.WHITE : SupernovaStyle.FOCUS_TEXT;
                button.setVisibility(inside ? View.VISIBLE : View.GONE);
                button.setTextColor(ink);
                button.setBackground(box(button.isFocused() ? SupernovaStyle.FOCUS_TEXT : 0x1F000000));
            }
        };
        for (TextView button : buttons)
        {
            button.setOnFocusChangeListener((view, focused) -> row.post(restyle));
        }
        // Left at the first button stays there: there is nothing to its left on this row.
        buttons.get(0).setOnKeyListener((view, key, event) -> key == KeyEvent.KEYCODE_DPAD_LEFT);
        row.setOnFocusChangeListener((view, focused) -> {
            if (focused)
            {
                buttons.forEach(button -> button.setVisibility(View.VISIBLE));
                buttons.get(0).requestFocus();
            }
            row.post(restyle);
        });
        row.setOnClickListener(view -> choose(index));
        restyle.run();
        form.add(row);
    }

    private TextView words(String words, float size)
    {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(Color.WHITE);
        view.setSingleLine(true);
        return view;
    }

    private android.graphics.drawable.Drawable box(int colour)
    {
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setCornerRadius(SupernovaStyle.dp(context, 7));
        shape.setColor(colour);
        return shape;
    }

    private TextView button(LinearLayout row, String label, String folder, Runnable action)
    {
        TextView button = words(label, 13);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        int side = SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        button.setTag(label);
        button.setContentDescription(label + ", " + folder);
        button.setOnClickListener(pressed -> action.run());
        LayoutParams size = new LayoutParams(-2, SupernovaStyle.dp(context, ConnectionFormPage.ROW_DP - 6));
        size.leftMargin = SupernovaStyle.dp(context, 6);
        row.addView(button, size);
        return button;
    }

    // ---- what they do ----

    /** Choose a folder on the server, instead of the one at {@code index}, or as one more (-1). */
    void choose(int index)
    {
        Uri server = form.server();
        if (server == null)
        {
            return;
        }
        signIn(server);
        String near = folders.isEmpty() ? "/" : folders.get(Math.max(0, index)).path;
        RuleFolderPage.show(context, server, form.name(), near, paths(), chosen -> {
            Folder made = new Folder(null, plain(Uri.parse(chosen.address)), 0);
            if (index < 0)
            {
                folders.add(made);
            }
            else
            {
                Folder before = folders.set(index, made);
                if (before.saved != null)
                {
                    replaced.add(before.saved);
                }
            }
            back(made.path);
        }, () -> back(index < 0 ? null : folders.get(index).path));
    }

    /** The rows again, the remote on this folder's, or on Add a folder. */
    private void back(String path)
    {
        form.rebuild(path == null ? "files.form.folder.add" : "files.form.folder:" + path);
    }

    /** The folders above the connection's own are read with the same login, kept only while the app runs. */
    private void signIn(Uri server)
    {
        NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
        NetworkCredentialsDatabase.Credential known = logins.getCredential(server.toString());
        String[] login = form.login();
        if (login[0].isEmpty() || known != null && !known.isTemporary())
        {
            return;
        }
        logins.addCredential(new NetworkCredentialsDatabase.Credential(login[0], login[1], server.toString(), "", true));
    }

    private void remove(int index)
    {
        Folder folder = folders.get(index);
        if (folder.saved != null && !LibraryChanges.apply(context, selection -> selection.remove(folder.saved)))
        {
            return;
        }
        folders.remove(index);
        back(folders.get(Math.min(index, folders.size() - 1)).path);
        if (folder.saved == null)
        {
            // It had not joined the connection yet: there is nothing to say.
            return;
        }
        RemovedLogins.removed(context, folder.saved);
        UndoNotice.started(context, "folder", folder.path + " removed from " + form.name(),
                           FilesPage.removedFolderLine(folder.videos), () -> {
            if (LibraryChanges.apply(context, selection -> selection.include(folder.saved)))
            {
                folders.add(Math.min(index, folders.size()), folder);
                back(folder.path);
            }
            RemovedLogins.settled(context, folder.saved);
        }, () -> RemovedLogins.settled(context, folder.saved));
    }

    // ---- Test ----

    /** "Connected · /media: 179 videos · /media2: empty, nothing to play". */
    static String tested(List<String> paths, List<DraftConnectionTest.Result> results, boolean off)
    {
        if (results.size() == 1)
        {
            return ConnectionTestWords.message(results.get(0), off);
        }
        StringBuilder words = new StringBuilder("Connected");
        for (int i = 0; i < results.size(); i++)
        {
            DraftConnectionTest.Result result = results.get(i);
            if (!result.succeeded() && result.field != DraftConnectionTest.Field.FOLDER)
            {
                return ConnectionTestWords.message(result, off);
            }
            words.append(" · ").append(paths.get(i)).append(": ");
            words.append(result.succeeded() ? ConnectionTestWords.holds(result) : "can’t be opened");
        }
        return words + (off ? ConnectionTestWords.OFF : "");
    }
}
