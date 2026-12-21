package com.archos.mediacenter.video.player;

import java.math.BigDecimal;
import java.util.Locale;

/** Display-only formatting; native picker bounds, increments and playback callbacks are unchanged. */
public final class PreviewAdjustmentValue
{
    private PreviewAdjustmentValue()
    {
    }

    public static String speed(float value)
    {
        return String.format(Locale.ROOT, "%.2f×", value);
    }

    public static String delay(int milliseconds)
    {
        if (milliseconds == 0)
            return "0 ms";
        long magnitude = Math.abs((long)milliseconds);
        String sign = milliseconds < 0 ? "−" : "+";
        if (magnitude < 1000)
            return sign + magnitude + " ms";
        return sign + BigDecimal.valueOf(magnitude, 3).stripTrailingZeros().toPlainString() + " s";
    }
}
