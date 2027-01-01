package com.archos.mediacenter.video.diagnostics;

/**
 * #401 (R472): Java's UnknownHostException says the server's name and nothing else. With the class in one field of an
 * event and the message in another, the message was a plain word to the report's cleaning, and stayed.
 */
final class UnknownHostWords
{
    private static final String CLASS = "UnknownHostException";
    private static final String BEFORE = CLASS + ": ";

    private UnknownHostWords()
    {
    }

    /** Whether any field of the event, its trace included, tells of a server the network doesn't know. */
    static boolean in(Object... fields)
    {
        for (Object field : fields)
        {
            if (field instanceof String && ((String) field).contains(CLASS))
            {
                return true;
            }
        }
        return false;
    }

    /** The value as the report may have it; the event is one that {@link #in} knows. */
    static String clean(String key, String value)
    {
        if (!key.endsWith("message") || value.isEmpty())
        {
            return DiagnosticRedactor.clean(value);
        }
        String clean = DiagnosticRedactor.clean(BEFORE + value);
        return clean.startsWith(BEFORE) ? clean.substring(BEFORE.length()) : clean;
    }
}
