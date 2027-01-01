package com.archos.mediacenter.video.player;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * The subtitle lines inside a Matroska file (.mkv), found through the file's own index without reading the film
 * (#191): the engine draws one subtitle at a time, so a second track is read here. Only text tracks, and only files
 * whose index lists their subtitles, as mkvmerge writes them.
 */
final class MatroskaLines
{
    /** One subtitle track of the file, in the file's order. */
    static final class Track
    {
        long number;
        int type;
        String codec = "";
        String language = "eng";
        String name = "";
        boolean forced;
        /** -1 for none, 0 for zlib, 3 for a start that is left out of every line; anything else isn't read. */
        int packing = -1;
        byte[] start = new byte[0];

        boolean isText()
        {
            return codec.startsWith("S_TEXT/") && (packing == -1 || packing == 0 || packing == 3);
        }

        /** Said by the file, or by what the track is called. */
        boolean isForeignParts()
        {
            String words = name.toLowerCase(java.util.Locale.ROOT);
            return forced || words.contains("forced") || words.contains("foreign");
        }
    }

    /** When a line is on screen, and where its words are. */
    static final class Place
    {
        final long start;
        final long end;
        private final long cluster;
        private final long inCluster;

        Place(long start, long end, long cluster, long inCluster)
        {
            this.start = start;
            this.end = end;
            this.cluster = cluster;
            this.inCluster = inCluster;
        }
    }

    private static final int SUBTITLES = 0x11;
    private static final long EBML = 0x1A45DFA3L;
    private static final long SEGMENT = 0x18538067L;
    private static final long SEEK_HEAD = 0x114D9B74L;
    private static final long INFO = 0x1549A966L;
    private static final long TRACKS = 0x1654AE6BL;
    private static final long CUES = 0x1C53BB6BL;
    private static final long CLUSTER = 0x1F43B675L;
    private static final long BLOCK_GROUP = 0xA0;
    private static final long BLOCK = 0xA1;
    private static final long SIMPLE_BLOCK = 0xA3;
    private static final int HEADER = 12;
    private static final int LARGEST_LIST = 32 * 1024 * 1024;
    private static final int LARGEST_LINE = 256 * 1024;
    private static final int MOST_PARTS = 2000;
    private static final long NO_END_GIVEN_MS = 3000;

    private final FileWindow file;
    private final List<Track> tracks = new ArrayList<>();
    private long scale = 1_000_000;
    private long segment;
    private long cuesAt = -1;
    private Piece cues;

    private MatroskaLines(FileWindow file)
    {
        this.file = file;
    }

    /** Null for a file of another kind, or one without an index of its parts. */
    static MatroskaLines open(FileWindow file) throws IOException
    {
        MatroskaLines found = new MatroskaLines(file);
        return found.read() ? found : null;
    }

    List<Track> subtitles()
    {
        List<Track> found = new ArrayList<>();
        for (Track track : tracks)
        {
            if (track.type == SUBTITLES)
            {
                found.add(track);
            }
        }
        return found;
    }

    /** When {@code track} has lines; empty when the index doesn't list them. */
    List<Place> places(Track track)
    {
        List<Place> found = new ArrayList<>();
        for (Piece point : cues.children(0xBB))
        {
            long time = point.number(0xB3, 0);
            for (Piece position : point.children(0xB7))
            {
                if (position.number(0xF7, -1) == track.number)
                {
                    long lasts = position.number(0xB2, -1);
                    long start = millis(time);
                    long end = lasts < 0 ? start + NO_END_GIVEN_MS : millis(time + lasts);
                    found.add(new Place(start, end, segment + position.number(0xF1, 0), position.number(0xF0, -1)));
                }
            }
        }
        return found;
    }

    /** The words at {@code place}, without their styling; "" when they can't be found there. */
    String words(Track track, Place place) throws IOException
    {
        Head cluster = head(place.cluster);
        if (cluster.id != CLUSTER)
        {
            return "";
        }
        if (place.inCluster >= 0)
        {
            return said(track, line(track, cluster.body + place.inCluster, -1, 0));
        }
        long end = cluster.length < 0 ? Long.MAX_VALUE : cluster.body + cluster.length;
        long at = cluster.body;
        long time = 0;
        for (int i = 0; i < MOST_PARTS && at < end; i++)
        {
            Head part = head(at);
            if (part.id == 0xE7)
            {
                time = Piece.number(file.read(part.body, (int) part.length));
            }
            byte[] line = line(track, at, place.start, time);
            if (line != null)
            {
                return said(track, line);
            }
            at = part.body + part.length;
        }
        return "";
    }

    private boolean read() throws IOException
    {
        byte[] begins = file.upTo(0, 4);
        if (begins.length < 4 || Piece.number(begins) != EBML)
        {
            return false;
        }
        Head first = head(0);
        Head all = head(first.body + first.length);
        if (all.id != SEGMENT)
        {
            return false;
        }
        segment = all.body;
        long at = segment;
        for (int i = 0; i < 64; i++)
        {
            Head part = head(at);
            if (part.id == CLUSTER || part.length < 0)
            {
                break;
            }
            take(part, at);
            at = part.body + part.length;
        }
        if (cues == null && cuesAt >= 0)
        {
            take(head(cuesAt), cuesAt);
        }
        return cues != null && !tracks.isEmpty();
    }

    private void take(Head part, long at) throws IOException
    {
        if (part.id == SEEK_HEAD)
        {
            for (Piece seek : body(part).children(0x4DBB))
            {
                if (seek.number(0x53AB, 0) == CUES)
                {
                    cuesAt = segment + seek.number(0x53AC, 0);
                }
            }
        }
        else if (part.id == INFO)
        {
            scale = body(part).number(0x2AD7B1, scale);
        }
        else if (part.id == TRACKS)
        {
            for (Piece entry : body(part).children(0xAE))
            {
                tracks.add(track(entry));
            }
        }
        else if (part.id == CUES)
        {
            cues = body(part);
        }
    }

    private static Track track(Piece entry)
    {
        Track track = new Track();
        track.number = entry.number(0xD7, 0);
        track.type = (int) entry.number(0x83, 0);
        track.codec = entry.text(0x86, "");
        track.language = entry.text(0x22B59D, entry.text(0x22B59C, "eng"));
        track.name = entry.text(0x536E, "");
        track.forced = entry.number(0x55AA, 0) == 1;
        for (Piece encodings : entry.children(0x6D80))
        {
            for (Piece encoding : encodings.children(0x6240))
            {
                track.packing = 99;
                for (Piece packed : encoding.children(0x5034))
                {
                    track.packing = (int) packed.number(0x4254, 0);
                    List<Piece> start = packed.children(0x4255);
                    track.start = start.isEmpty() ? track.start : start.get(0).bytes();
                }
            }
        }
        return track;
    }

    /** What a block of {@code track} holds; null for another's. With {@code when} not -1, only the line of then. */
    private byte[] line(Track track, long at, long when, long clusterTime) throws IOException
    {
        Head part = head(at);
        if (part.id != BLOCK_GROUP && part.id != SIMPLE_BLOCK)
        {
            return null;
        }
        if (part.length > LARGEST_LINE || part.length < 4)
        {
            return null;
        }
        Piece whole = body(part);
        if (part.id == BLOCK_GROUP)
        {
            List<Piece> blocks = whole.children(BLOCK);
            if (blocks.isEmpty())
            {
                return null;
            }
            whole = blocks.get(0);
        }
        byte[] block = whole.bytes();
        int numbered = Piece.width(block[0] & 0xFF);
        if (Piece.sized(block, 0, numbered) != track.number || block.length < numbered + 3)
        {
            return null;
        }
        int after = (short) ((block[numbered] & 0xFF) << 8 | block[numbered + 1] & 0xFF);
        if (when >= 0 && Math.abs(millis(clusterTime + after) - when) > 1)
        {
            return null;
        }
        return java.util.Arrays.copyOfRange(block, numbered + 3, block.length);
    }

    private static String said(Track track, byte[] line) throws IOException
    {
        if (line == null)
        {
            return "";
        }
        byte[] words = line;
        if (track.packing == 0)
        {
            words = inflated(line);
        }
        else if (track.packing == 3)
        {
            words = new byte[track.start.length + line.length];
            System.arraycopy(track.start, 0, words, 0, track.start.length);
            System.arraycopy(line, 0, words, track.start.length, line.length);
        }
        String text = new String(words, StandardCharsets.UTF_8).replace("\0", "");
        if (track.codec.endsWith("/ASS") || track.codec.endsWith("/SSA"))
        {
            String[] fields = text.split(",", 9);
            text = fields[fields.length - 1].replaceAll("\\{[^}]*\\}", "").replaceAll("\\\\[Nn]", "\n")
                       .replace("\\h", " ");
        }
        return text.replaceAll("<[^>]+>", "").replace("\r", "").trim();
    }

    private static byte[] inflated(byte[] packed) throws IOException
    {
        Inflater inflater = new Inflater();
        try
        {
            inflater.setInput(packed);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            while (!inflater.finished() && out.size() < LARGEST_LINE)
            {
                int got = inflater.inflate(buffer);
                if (got == 0)
                {
                    break;
                }
                out.write(buffer, 0, got);
            }
            return out.toByteArray();
        }
        catch (DataFormatException damaged)
        {
            throw new IOException("A line can't be unpacked", damaged);
        }
        finally
        {
            inflater.end();
        }
    }

    private long millis(long ticks)
    {
        return ticks * scale / 1_000_000;
    }

    private static final class Head
    {
        long id;
        long body;
        /** -1 when the file doesn't say. */
        long length;
    }

    private Head head(long at) throws IOException
    {
        byte[] start = file.upTo(at, HEADER);
        if (start.length < 2)
        {
            throw new java.io.EOFException();
        }
        int named = Piece.width(start[0] & 0xFF);
        if (named > 4 || start.length <= named)
        {
            throw new IOException("Not a part of a Matroska file");
        }
        int sized = Piece.width(start[named] & 0xFF);
        if (sized > 8 || start.length < named + sized)
        {
            throw new IOException("Not a part of a Matroska file");
        }
        Head head = new Head();
        head.id = Piece.number(java.util.Arrays.copyOf(start, named));
        head.body = at + named + sized;
        head.length = Piece.sized(start, named, sized);
        return head;
    }

    private Piece body(Head part) throws IOException
    {
        if (part.length < 0 || part.length > LARGEST_LIST)
        {
            throw new IOException("A part of the file is too long to read");
        }
        return new Piece(file.read(part.body, (int) part.length), 0, (int) part.length);
    }

    /** A part already read, and the parts within it. */
    private static final class Piece
    {
        private final byte[] data;
        private final int from;
        private final int to;

        Piece(byte[] data, int from, int to)
        {
            this.data = data;
            this.from = from;
            this.to = to;
        }

        byte[] bytes()
        {
            return java.util.Arrays.copyOfRange(data, from, to);
        }

        List<Piece> children(long wanted)
        {
            List<Piece> found = new ArrayList<>();
            int at = from;
            while (at < to)
            {
                int named = width(data[at] & 0xFF);
                if (named > 4 || at + named >= to)
                {
                    break;
                }
                int sized = width(data[at + named] & 0xFF);
                int body = at + named + sized;
                if (sized > 8 || body > to)
                {
                    break;
                }
                long length = sized(data, at + named, sized);
                if (length < 0 || body + length > to)
                {
                    break;
                }
                if (number(java.util.Arrays.copyOfRange(data, at, at + named)) == wanted)
                {
                    found.add(new Piece(data, body, (int) (body + length)));
                }
                at = (int) (body + length);
            }
            return found;
        }

        long number(long wanted, long otherwise)
        {
            List<Piece> found = children(wanted);
            return found.isEmpty() ? otherwise : number(found.get(0).bytes());
        }

        String text(long wanted, String otherwise)
        {
            List<Piece> found = children(wanted);
            return found.isEmpty() ? otherwise
                                   : new String(found.get(0).bytes(), StandardCharsets.UTF_8).replace("\0", "");
        }

        static long number(byte[] bytes)
        {
            long number = 0;
            for (byte next : bytes)
            {
                number = number << 8 | next & 0xFF;
            }
            return number;
        }

        /** How many bytes a number of variable length takes, by its first; 9 for none. */
        static int width(int first)
        {
            return first == 0 ? 9 : Integer.numberOfLeadingZeros(first) - 23;
        }

        /** A length or a track's number: the mark of its own width taken off; -1 when every bit is set. */
        static long sized(byte[] data, int at, int width)
        {
            long value = data[at] & 0xFF >> width;
            boolean unknown = value == 0xFF >> width;
            for (int i = 1; i < width; i++)
            {
                int next = data[at + i] & 0xFF;
                unknown &= next == 0xFF;
                value = value << 8 | next;
            }
            return unknown ? -1 : value;
        }
    }
}
