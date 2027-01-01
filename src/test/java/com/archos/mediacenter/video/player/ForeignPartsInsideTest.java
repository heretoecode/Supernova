package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DeflaterOutputStream;

import org.junit.Test;

/**
 * #191: the foreign parts from a forced track inside the video, read through a Matroska file's own index. The file is
 * built here, as mkvmerge lays one out.
 */
public class ForeignPartsInsideTest
{
    private static final int ENGLISH = 3;
    private static final int FORCED = 4;
    private final List<byte[]> cues = new ArrayList<>();
    private final ByteArrayOutputStream cluster = new ByteArrayOutputStream();
    private boolean relative = true;
    private String codec = "S_TEXT/UTF8";
    private int packing = -1;
    private int reads;

    private static byte[] join(byte[]... parts)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts)
        {
            out.write(part, 0, part.length);
        }
        return out.toByteArray();
    }

    private static byte[] bytes(long value, int length)
    {
        byte[] out = new byte[length];
        for (int i = 0; i < length; i++)
        {
            out[length - 1 - i] = (byte) (value >> 8 * i);
        }
        return out;
    }

    /** One part: its name, its length in eight bytes, and what it holds. */
    private static byte[] part(long id, byte[]... held)
    {
        int width = 1;
        while (id >> 8 * width != 0)
        {
            width++;
        }
        byte[] body = join(held);
        return join(bytes(id, width), bytes(0x0100000000000000L | body.length, 8), body);
    }

    private static byte[] number(long id, long value)
    {
        return part(id, bytes(value, 4));
    }

    private static byte[] text(long id, String value)
    {
        return part(id, value.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] track(int number, int type, String held, String language, String name, boolean forced)
    {
        byte[] packed = packing < 0 || type != 0x11 ? new byte[0]
            : part(0x6D80, part(0x6240, part(0x5034, number(0x4254, packing), text(0x4255, "- "))));
        return part(0xAE, number(0xD7, number), number(0x83, type), text(0x86, held), text(0x22B59C, language),
                    text(0x536E, name), number(0x55AA, forced ? 1 : 0), packed);
    }

    private void line(int track, int start, int lasts, String words) throws IOException
    {
        byte[] held = words.getBytes(StandardCharsets.UTF_8);
        if (packing == 0)
        {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (DeflaterOutputStream deflated = new DeflaterOutputStream(out))
            {
                deflated.write(held);
            }
            held = out.toByteArray();
        }
        int place = cluster.size();
        cluster.write(part(0xA0, part(0xA1, new byte[] {(byte) (0x80 | track)}, bytes(start - 1000, 2), new byte[1],
                                      held), number(0x9B, lasts)));
        cues.add(part(0xBB, number(0xB3, start),
                      part(0xB7, number(0xF7, track), number(0xF1, 0xABCDEF), relative ? number(0xF0, place)
                                                                                      : new byte[0],
                           number(0xB2, lasts))));
    }

    /** The index comes after the film, and is found through the list of parts at its start. */
    private MatroskaLines file() throws IOException
    {
        byte[] info = part(0x1549A966L, number(0x2AD7B1, 1_000_000));
        byte[] tracks = part(0x1654AE6BL, track(1, 1, "V_MPEGH/ISO/HEVC", "und", "", false),
                             track(2, 2, "A_EAC3", "kor", "", false),
                             track(ENGLISH, 0x11, codec, "eng", "English", false),
                             track(FORCED, 0x11, codec, "eng", "English (forced)", true));
        int list = part(0x114D9B74L, part(0x4DBB, part(0x53AB, bytes(0x1C53BB6BL, 4)), number(0x53AC, 0))).length;
        int film = list + info.length + tracks.length;
        byte[] shown = part(0x1F43B675L, number(0xE7, 1000), part(0xA3, new byte[] {(byte) 0x81, 0, 0, 0, 7}),
                            cluster.toByteArray());
        int before = number(0xE7, 1000).length + part(0xA3, new byte[5]).length;
        byte[] index = part(0x1C53BB6BL, cues.toArray(new byte[0][]));
        byte[] seek = part(0x114D9B74L, part(0x4DBB, part(0x53AB, bytes(0x1C53BB6BL, 4)),
                                             number(0x53AC, film + shown.length)));
        byte[] held = join(seek, info, tracks, shown, index);
        // Each line's place is written when the film's own is known.
        held = swapped(held, number(0xF1, 0xABCDEF), number(0xF1, film));
        for (int i = held.length - 12; i >= 0 && relative; i--)
        {
            if ((held[i] & 0xFF) == 0xF0 && held[i + 1] == 1 && held[i + 8] == 4)
            {
                long place = (held[i + 9] & 0xFF) << 24 | (held[i + 10] & 0xFF) << 16 | (held[i + 11] & 0xFF) << 8 |
                             held[i + 12] & 0xFF;
                System.arraycopy(bytes(place + before, 4), 0, held, i + 9, 4);
            }
        }
        byte[] whole = join(part(0x1A45DFA3L, text(0x4282, "matroska")), part(0x18538067L, held));
        return MatroskaLines.open(new FileWindow(from -> {
            reads++;
            return new ByteArrayInputStream(whole, (int) from, (int) (whole.length - from));
        }));
    }

    private static byte[] swapped(byte[] held, byte[] from, byte[] to)
    {
        String one = new String(held, StandardCharsets.ISO_8859_1);
        return one.replace(new String(from, StandardCharsets.ISO_8859_1), new String(to, StandardCharsets.ISO_8859_1))
            .getBytes(StandardCharsets.ISO_8859_1);
    }

    private static ForeignParts.Chosen reading(int inside)
    {
        return new ForeignParts.Chosen(null, inside, "eng");
    }

    private static void said(List<ForeignPartsOverlay.Cue> lines, String... words)
    {
        List<String> shown = new ArrayList<>();
        for (ForeignPartsOverlay.Cue line : lines)
        {
            shown.add(line.words);
        }
        assertEquals(List.of(words), shown);
    }

    @Test
    public void theLinesInAnotherLanguageComeFromTheForcedTrack() throws Exception
    {
        line(ENGLISH, 2000, 1500, "Did you hear that?");
        line(FORCED, 6000, 2000, "<i>Where is the station?</i>");
        List<ForeignPartsOverlay.Cue> lines = ForeignParts.inside(file(), reading(0));
        said(lines, "Where is the station?");
        assertEquals(6000, lines.get(0).start);
        assertEquals(8000, lines.get(0).end);
    }

    @Test
    public void aLineTheChosenSubtitleHasIsNotSaidTwice() throws Exception
    {
        line(ENGLISH, 6000, 2000, "Where's the station?");
        line(FORCED, 6000, 2000, "Where is the station?");
        line(ENGLISH, 20000, 2000, "[speaking Spanish]");
        line(FORCED, 20000, 2000, "Two tickets, please.");
        said(ForeignParts.inside(file(), reading(0)), "Two tickets, please.");
    }

    @Test
    public void nothingIsAddedToTheForcedTrackItself() throws Exception
    {
        line(FORCED, 6000, 2000, "Where is the station?");
        said(ForeignParts.inside(file(), reading(1)));
    }

    @Test
    public void nothingIsAddedToASubtitleThatCantBeLookedAt() throws Exception
    {
        line(FORCED, 6000, 2000, "Where is the station?");
        said(ForeignParts.inside(file(), reading(0)));
    }

    @Test
    public void linesWithoutAPlaceInTheIndexAreLookedForByTheirTime() throws Exception
    {
        relative = false;
        line(ENGLISH, 2000, 1500, "Did you hear that?");
        line(FORCED, 6000, 2000, "Where is the station?");
        line(FORCED, 9000, 2000, "Over there.");
        said(ForeignParts.inside(file(), reading(0)), "Where is the station?", "Over there.");
    }

    @Test
    public void packedLinesAndStyledLinesReadTheSame() throws Exception
    {
        packing = 0;
        codec = "S_TEXT/ASS";
        line(ENGLISH, 2000, 1500, "1,0,Default,,0,0,0,,Did you hear that?");
        line(FORCED, 6000, 2000, "2,0,Signs,,0,0,0,,{\\an8}Station,\\Nplatform two");
        said(ForeignParts.inside(file(), reading(0)), "Station,\nplatform two");
    }

    @Test
    public void theStartEveryLineSharesIsPutBack() throws Exception
    {
        packing = 3;
        line(ENGLISH, 2000, 1500, "Did you hear that?");
        line(FORCED, 6000, 2000, "Yes.");
        said(ForeignParts.inside(file(), reading(0)), "- Yes.");
    }

    @Test
    public void picturesAreLeftAlone() throws Exception
    {
        codec = "S_HDMV/PGS";
        line(ENGLISH, 2000, 1500, "?");
        line(FORCED, 6000, 2000, "?");
        said(ForeignParts.inside(file(), reading(0)));
    }

    @Test
    public void onlyAFewPiecesOfTheFileAreRead() throws Exception
    {
        line(ENGLISH, 2000, 1500, "Did you hear that?");
        line(FORCED, 6000, 2000, "Where is the station?");
        ForeignParts.inside(file(), reading(0));
        assertTrue("reads: " + reads, reads <= 3);
    }

    @Test
    public void anotherKindOfFileIsPassedOver() throws Exception
    {
        byte[] film = new byte[4096];
        System.arraycopy(new byte[] {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'}, 0, film, 0, 12);
        assertNull(MatroskaLines.open(new FileWindow(
            from -> new ByteArrayInputStream(film, (int) from, film.length - (int) from))));
    }
}
