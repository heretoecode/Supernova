package com.archos.mediacenter.video.player;

import android.view.KeyEvent;

import java.util.function.BooleanSupplier;

/** OK held down in the player (#371). A short press is left to do what it always did. */
final class HeldOk
{
    private boolean mayHold;
    private boolean held;

    /** {@code free}: nothing else on the screen is waiting for OK. True when the key is taken. */
    boolean handle(KeyEvent event, BooleanSupplier free, Runnable action)
    {
        int key = event.getKeyCode();
        if (key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER
            && key != KeyEvent.KEYCODE_NUMPAD_ENTER)
        {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_UP)
        {
            boolean taken = held;
            held = false;
            mayHold = false;
            return taken;
        }
        if (event.getRepeatCount() == 0)
        {
            held = false;
            mayHold = free.getAsBoolean();
            return false;
        }
        if (mayHold)
        {
            mayHold = false;
            held = true;
            action.run();
        }
        return held;
    }
}
