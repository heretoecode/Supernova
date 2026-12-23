package com.archos.mediacenter.video.utils.backup;

import java.util.regex.Pattern;

/**
 * A name somebody typed, as a backup may hold it (R337). An address, and whatever follows "password:" and its like,
 * never leave the device; the rest of the name does. One such name used to stop the whole backup.
 */
public final class BackupNames
{
    /** Control characters, and halves of a character that lost their other half. */
    private static final Pattern UNREADABLE = Pattern.compile("[\\p{Cc}\\p{Cs}]");
    private static final Pattern ADDRESS = Pattern.compile("(?is)\\S*://\\S*");
    private static final Pattern SECRET = Pattern.compile(
        "(?is)(password|passwd|token|credential|secret|authorization|cookie|api[_-]?key)\\s*[:=].*");
    private static final Pattern LEADING_SLASHES = Pattern.compile("^[\\s/\\\\]+");
    private static final Pattern DRIVE = Pattern.compile("(?is)^(?:[a-z]|file|content):[/\\\\].*");

    private BackupNames()
    {
    }

    /** {@code name} without what must stay here; {@code otherwise} when nothing is left of it. */
    public static String plain(String name, int longest, String otherwise)
    {
        if (name == null)
        {
            return otherwise;
        }
        String plain = UNREADABLE.matcher(name).replaceAll(" ");
        plain = ADDRESS.matcher(plain).replaceAll("");
        plain = SECRET.matcher(plain).replaceAll("$1");
        plain = LEADING_SLASHES.matcher(plain).replaceAll("").trim();
        if (plain.isEmpty() || DRIVE.matcher(plain).matches())
        {
            return otherwise;
        }
        int end = Math.min(plain.length(), longest);
        if (end < plain.length() && Character.isHighSurrogate(plain.charAt(end - 1)))
        {
            end--;
        }
        return plain.substring(0, end);
    }
}
