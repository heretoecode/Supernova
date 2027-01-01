package com.archos.mediacenter.video.leanback;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * #411 (R482): names in the order a person would put them. An accented letter stands beside the plain one (Éclair
 * under E, not after Z), capitals make no difference, and figures count as numbers (2 before 10).
 */
public final class TitleOrder implements Comparator<String>
{
    public static final TitleOrder BY_NAME = new TitleOrder();

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    /** An order of thousands asks for each name many times; only names with more than plain letters are kept. */
    private static final int KEPT = 8000;
    private static final Map<String, String> PLAIN = new ConcurrentHashMap<>();

    private TitleOrder()
    {
    }

    @Override
    public int compare(String a, String b)
    {
        int result = inOrder(plain(a), plain(b));
        return result != 0 ? result : a.compareToIgnoreCase(b);
    }

    private static String plain(String name)
    {
        for (int at = 0; at < name.length(); at++)
        {
            if (name.charAt(at) > 127)
            {
                String known = PLAIN.get(name);
                return known != null ? known : keep(name);
            }
        }
        return name;
    }

    private static String keep(String name)
    {
        String letters = MARKS.matcher(Normalizer.normalize(name, Normalizer.Form.NFKD)).replaceAll("");
        String plain = letters.toLowerCase(Locale.ROOT).replace('ł', 'l').replace('ø', 'o').replace('đ', 'd')
                           .replace("æ", "ae").replace("œ", "oe").replace("ß", "ss");
        if (PLAIN.size() >= KEPT)
        {
            PLAIN.clear();
        }
        PLAIN.put(name, plain);
        return plain;
    }

    private static int inOrder(String a, String b)
    {
        int left = 0;
        int right = 0;
        while (left < a.length() && right < b.length())
        {
            char one = a.charAt(left);
            char other = b.charAt(right);
            if (figure(one) && figure(other))
            {
                int endLeft = endOfNumber(a, left);
                int endRight = endOfNumber(b, right);
                int result = numbers(a, left, endLeft, b, right, endRight);
                if (result != 0)
                {
                    return result;
                }
                left = endLeft;
                right = endRight;
                continue;
            }
            char first = Character.toLowerCase(Character.toUpperCase(one));
            char second = Character.toLowerCase(Character.toUpperCase(other));
            if (first != second)
            {
                return Character.compare(first, second);
            }
            left++;
            right++;
        }
        return Integer.compare(a.length() - left, b.length() - right);
    }

    private static boolean figure(char letter)
    {
        return letter >= '0' && letter <= '9';
    }

    private static int endOfNumber(String text, int from)
    {
        int end = from;
        while (end < text.length() && figure(text.charAt(end)))
        {
            end++;
        }
        return end;
    }

    /** Without the noughts in front, the longer number is the larger; no number is too long for this. */
    private static int numbers(String a, int left, int endLeft, String b, int right, int endRight)
    {
        int from = left;
        while (from < endLeft && a.charAt(from) == '0')
        {
            from++;
        }
        int start = right;
        while (start < endRight && b.charAt(start) == '0')
        {
            start++;
        }
        int length = endLeft - from;
        if (length != endRight - start)
        {
            return Integer.compare(length, endRight - start);
        }
        for (int at = 0; at < length; at++)
        {
            int result = Character.compare(a.charAt(from + at), b.charAt(start + at));
            if (result != 0)
            {
                return result;
            }
        }
        return 0;
    }
}
