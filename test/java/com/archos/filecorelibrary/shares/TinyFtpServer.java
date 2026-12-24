package com.archos.filecorelibrary.shares;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Just enough of an FTP server for one folder, on this machine only. */
final class TinyFtpServer implements Closeable
{
    private final ServerSocket door = new ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"));
    private final File folder;
    private final String user;
    private final String password;
    private final boolean modern;
    /** Servers from before UTF-8 write names in the older alphabet, and don't say so. */
    private final Charset letters;
    private final Thread waiting = new Thread(this::welcome, "tiny-ftp");

    TinyFtpServer(File folder, String user, String password, boolean modern) throws IOException
    {
        this.folder = folder;
        this.user = user;
        this.password = password;
        this.modern = modern;
        letters = modern ? StandardCharsets.UTF_8 : StandardCharsets.ISO_8859_1;
        waiting.setDaemon(true);
        waiting.start();
    }

    int port()
    {
        return door.getLocalPort();
    }

    /** Off is off: a caller who slipped in while the door was closing isn't served any more. */
    @Override public void close() throws IOException
    {
        door.close();
        try
        {
            waiting.join();
        }
        catch (InterruptedException stopped)
        {
            Thread.currentThread().interrupt();
        }
    }

    private void welcome()
    {
        while (!door.isClosed())
        {
            try
            {
                Socket caller = door.accept();
                if (door.isClosed())
                {
                    caller.close();
                    return;
                }
                Thread talking = new Thread(new Talk(caller), "tiny-ftp-talk");
                talking.setDaemon(true);
                talking.start();
            }
            catch (IOException closed)
            {
                return;
            }
        }
    }

    private final class Talk implements Runnable
    {
        private final Socket caller;
        private OutputStream out;
        private ServerSocket data;
        private String at = "/";
        private String name = "";
        private boolean in;
        private long from;
        private File renamed;

        Talk(Socket caller)
        {
            this.caller = caller;
        }

        @Override public void run()
        {
            try (Socket line = caller)
            {
                BufferedReader words = new BufferedReader(
                    new InputStreamReader(line.getInputStream(), letters));
                out = line.getOutputStream();
                say("220 Ready");
                String said;
                while ((said = words.readLine()) != null)
                {
                    String[] parts = said.split(" ", 2);
                    String rest = parts.length > 1 ? parts[1] : "";
                    if (!answer(parts[0].toUpperCase(Locale.ROOT), rest))
                    {
                        return;
                    }
                }
            }
            catch (IOException gone)
            {
                // The app hung up
            }
        }

        private void say(String words) throws IOException
        {
            out.write((words + "\r\n").getBytes(letters));
            out.flush();
        }

        private boolean answer(String command, String rest) throws IOException
        {
            switch (command)
            {
                case "USER":
                    name = rest;
                    say("331 Password, please");
                    return true;
                case "PASS":
                    in = user.equals(name) && password.equals(rest);
                    say(in ? "230 Come in" : "530 Not with that password");
                    return true;
                case "QUIT":
                    say("221 Goodbye");
                    return false;
                case "FEAT":
                    say(modern ? "211-These\r\n UTF8\r\n SIZE\r\n MDTM\r\n MLST type*;size*;modify*;\r\n211 End"
                               : "500 Never heard of it");
                    return true;
                default:
            }
            if (!in)
            {
                say("530 Log in first");
                return true;
            }
            signedIn(command, rest);
            return true;
        }

        private void signedIn(String command, String rest) throws IOException
        {
            File file = file(rest);
            switch (command)
            {
                case "TYPE":
                case "NOOP":
                case "OPTS":
                    say("200 Fine");
                    break;
                case "PWD":
                    say("257 \"" + at + "\"");
                    break;
                case "CWD":
                    if (file.isDirectory())
                    {
                        at = "/" + folder.toPath().relativize(file.toPath());
                    }
                    say(file.isDirectory() ? "250 There" : "550 No such folder");
                    break;
                case "PASV":
                    data = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
                    say("227 Here (127,0,0,1," + data.getLocalPort() / 256 + "," + data.getLocalPort() % 256 + ")");
                    break;
                case "REST":
                    from = Long.parseLong(rest);
                    say("350 From there");
                    break;
                case "LIST":
                    list(file);
                    break;
                case "RETR":
                    send(file);
                    break;
                case "STOR":
                    take(file);
                    break;
                case "SIZE":
                    say(modern && file.isFile() ? "213 " + file.length() : "550 No");
                    break;
                case "MDTM":
                    say(modern && file.isFile() ? "213 " + when(file) : "550 No");
                    break;
                case "MLST":
                    say(modern && file.exists() ? "250-Facts\r\n " + facts(file) + " " + rest + "\r\n250 End"
                                                : "550 No");
                    break;
                case "MKD":
                    say(file.mkdir() ? "257 \"" + rest + "\" made" : "550 No");
                    break;
                case "DELE":
                    say(file.isFile() && file.delete() ? "250 Gone" : "550 No");
                    break;
                case "RNFR":
                    renamed = file;
                    say(file.exists() ? "350 To what?" : "550 No");
                    break;
                case "RNTO":
                    say(renamed.renameTo(file) ? "250 Renamed" : "550 No");
                    break;
                default:
                    say("502 Not here");
            }
        }

        private File file(String path)
        {
            String whole = path.startsWith("/") ? path : at + "/" + path;
            return new File(folder, whole).toPath().normalize().toFile();
        }

        private void list(File asked) throws IOException
        {
            StringBuilder lines = new StringBuilder("total 0\r\n");
            File[] all = asked.isDirectory() ? asked.listFiles() : asked.isFile() ? new File[] {asked} : new File[0];
            for (File one : all)
            {
                SimpleDateFormat date = new SimpleDateFormat("MMM dd  yyyy", Locale.ENGLISH);
                lines.append(one.isDirectory() ? "drwxr-xr-x" : "-rw-r--r--")
                    .append(" 1 anna anna ")
                    .append(one.length())
                    .append(' ')
                    .append(date.format(new Date(one.lastModified())))
                    .append(' ')
                    .append(one.getName())
                    .append("\r\n");
            }
            try (Socket line = opened(); OutputStream to = line.getOutputStream())
            {
                to.write(lines.toString().getBytes(letters));
            }
            say("226 Listed");
        }

        private void send(File file) throws IOException
        {
            if (!file.isFile())
            {
                say("550 No such file");
                return;
            }
            boolean whole = false;
            try (Socket line = opened(); OutputStream to = line.getOutputStream();
                 InputStream bytes = new FileInputStream(file))
            {
                bytes.skip(from);
                bytes.transferTo(to);
                whole = true;
            }
            catch (IOException left)
            {
                // The app stopped half-way, as it does to seek
            }
            from = 0;
            say(whole ? "226 Sent" : "426 Left half-way");
        }

        private void take(File file) throws IOException
        {
            try (Socket line = opened(); InputStream bytes = line.getInputStream();
                 OutputStream to = new FileOutputStream(file))
            {
                bytes.transferTo(to);
            }
            say("226 Taken");
        }

        private Socket opened() throws IOException
        {
            say("150 Coming");
            try (ServerSocket once = data)
            {
                return once.accept();
            }
        }

        private String facts(File file)
        {
            return "type=" + (file.isDirectory() ? "dir" : "file") + ";size=" + file.length() + ";modify=" + when(file)
                + ";";
        }

        private String when(File file)
        {
            SimpleDateFormat date = new SimpleDateFormat("yyyyMMddHHmmss", Locale.ROOT);
            date.setTimeZone(TimeZone.getTimeZone("UTC"));
            return date.format(new Date(file.lastModified()));
        }
    }
}
