package com.sagar.jarvis;

import android.os.Bundle;
import android.speech.tts.UtteranceProgressListener;
import android.view.WindowManager;

public class JarvisQuick extends JarvisActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        findViewById(android.R.id.content).setAlpha(0f);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { runOnUiThread(() -> finish()); }
            @Override public void onError(String id) { runOnUiThread(() -> finish()); }
        });
        orb.postDelayed(() -> finish(), 15000);
    }
}
