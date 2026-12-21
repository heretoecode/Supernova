package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.EditText;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.util.ArrayList;

/**
 * R256 (owner, 19 Dec: "the microphone key on every keyboard; a long name is sometimes easier to say"): the
 * microphone key's listening for keyboards whose page has no voice of its own. The words heard fill the box, as if
 * typed; a device with no speech service says so and the box is left as it was.
 */
final class KeyboardVoice
{
    static final int PERMISSION_REQUEST = 4207;

    private KeyboardVoice()
    {
    }

    /** Starts listening for {@code box}; false when this device can't listen (the key then says so). */
    static boolean listen(EditText box)
    {
        Context context = box.getContext();
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            PreviewNotice.show(context, "Voice typing isn't available on this device", false);
            return false;
        }
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            if (context instanceof Activity)
                androidx.core.app.ActivityCompat.requestPermissions(
                    (Activity) context, new String[] {android.Manifest.permission.RECORD_AUDIO}, PERMISSION_REQUEST);
            return true;
        }
        SpeechRecognizer recognizer = SpeechRecognizer.createSpeechRecognizer(context);
        recognizer.setRecognitionListener(new Heard(box, recognizer));
        Intent speak = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speak.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speak.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        try {
            recognizer.startListening(speak);
        } catch (RuntimeException unavailable) {
            Diagnostics.error("keyboard_voice_unavailable", unavailable);
            recognizer.destroy();
            return false;
        }
        return true;
    }

    private static final class Heard implements RecognitionListener
    {
        private final EditText box;
        private final SpeechRecognizer recognizer;

        Heard(EditText box, SpeechRecognizer recognizer)
        {
            this.box = box;
            this.recognizer = recognizer;
        }

        private void fill(Bundle results)
        {
            ArrayList<String> heard =
                results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (heard == null || heard.isEmpty() || heard.get(0) == null)
                return;
            box.setText(heard.get(0));
            box.setSelection(box.length());
        }

        public void onReadyForSpeech(Bundle params)
        {
        }

        public void onBeginningOfSpeech()
        {
        }

        public void onRmsChanged(float rms)
        {
        }

        public void onBufferReceived(byte[] buffer)
        {
        }

        public void onEndOfSpeech()
        {
        }

        public void onError(int error)
        {
            recognizer.destroy();
        }

        public void onResults(Bundle results)
        {
            fill(results);
            recognizer.destroy();
        }

        public void onPartialResults(Bundle partial)
        {
            fill(partial);
        }

        public void onEvent(int type, Bundle params)
        {
        }
    }
}
