package com.archos.mediacenter.video.player;

import android.view.KeyEvent;
import android.view.View;

/**
 * #400 (R471): a seek bar with the remote on it has steps of its own, a twentieth of the film, and took Left and Right
 * before the player heard of them. Here both go to the player, so a press is as long wherever the remote stands.
 */
final class SeekBarKeys {
    interface Player {
        boolean onKey(int keyCode, KeyEvent event);
    }

    private SeekBarKeys() {
    }

    static View.OnKeyListener to(Player player) {
        return (bar, keyCode, event) -> {
            if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
                return false;
            }
            player.onKey(keyCode, event);
            // Also when the player can't go there: the bar must not go by itself.
            return true;
        };
    }
}
