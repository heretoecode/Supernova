package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;

import com.archos.mediacenter.video.scanning.ScanProgress;

import java.util.List;
import org.junit.Test;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** Library Care › Scan one source, its second line (FILES.md, `tv/21`). */
public class FilesScanWordsTest
{
    private static ScanProgress looking(long checked)
    {
        ClassParameter<?>[] facts = {
            text("b"), text("s"), text("Seedbox"), number(checked), number(100), number(0), number(0), number(0),
            number(0), number(0), flag(true), flag(false),
            ClassParameter.from(ScanProgress.Failure.class, ScanProgress.Failure.NONE)};
        return ReflectionHelpers.callConstructor(ScanProgress.class, facts);
    }

    private static ClassParameter<?> text(String value)
    {
        return ClassParameter.from(String.class, value);
    }

    private static ClassParameter<?> number(long value)
    {
        return ClassParameter.from(long.class, value);
    }

    private static ClassParameter<?> flag(boolean value)
    {
        return ClassParameter.from(boolean.class, value);
    }

    /** Check 14: once the scan had something to say, those that wait went unsaid. */
    @Test
    public void whileScanningTheStepAndHowManyWait()
    {
        assertEquals("Looking in Seedbox · 42% · 1 waiting",
                     FilesScanWords.oneSource(true, looking(42), List.of("Office PC")));
        assertEquals("Looking in Seedbox · 42%", FilesScanWords.oneSource(true, looking(42), List.of()));
        assertEquals("Looking for new videos… · 2 waiting",
                     FilesScanWords.oneSource(true, null, List.of("Office PC", "Seedbox")));
    }

    @Test
    public void otherwiseWhatItDoesOrWhoIsNext()
    {
        assertEquals("One drive, server or folder only", FilesScanWords.oneSource(false, null, List.of()));
        assertEquals("Office PC is waiting for its turn",
                     FilesScanWords.oneSource(false, null, List.of("Office PC")));
        assertEquals("Office PC, Seedbox are waiting for their turn",
                     FilesScanWords.oneSource(false, null, List.of("Office PC", "Seedbox")));
    }
}
