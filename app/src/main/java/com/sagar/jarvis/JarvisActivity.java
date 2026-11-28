package com.sagar.jarvis;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.UtteranceProgressListener;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;

public class JarvisActivity extends MainActivity {
    JarvisOrb orb;
    TextView status;
    SpeechRecognizer sr;
    boolean listening = false;
    String cur = "IDLE";

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    void st(String s) {
        cur = s;
        runOnUiThread(() -> {
            orb.setState(s);
            status.setText("STATUS: " + s);
        });
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050B14);
        root.setPadding(dp(14), dp(40), dp(14), dp(14));

        TextView title = new TextView(this);
        title.setText("JARVIS  //  AI ASSISTANT");
        title.setTextColor(0xFF00E5FF);
        title.setTextSize(15);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        orb = new JarvisOrb(this);
        root.addView(orb, new LinearLayout.LayoutParams(-1, 0, 3f));

        status = new TextView(this);
        status.setTextColor(0xFF1DA7C9);
        status.setTextSize(12);
        status.setGravity(Gravity.CENTER);
        status.setText("STATUS: IDLE");
        root.addView(status);

        ((ViewGroup) out.getParent()).removeView(out);
        out.setTextColor(0xFFE6F7FF);
        out.setTextSize(16);
        out.setPadding(dp(12), dp(10), dp(12), dp(10));
        ScrollView sc = new ScrollView(this);
        sc.addView(out);
        GradientDrawable box = new GradientDrawable();
        box.setColor(0x330A1F33);
        box.setStroke(dp(1), 0xFF1DA7C9);
        box.setCornerRadius(dp(10));
        sc.setBackground(box);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 2f);
        lp.topMargin = dp(6);
        root.addView(sc, lp);

        ((ViewGroup) in.getParent()).removeView(in);
        in.setTextColor(0xFFFFFFFF);
        in.setHintTextColor(0xFF6A8CA0);
        in.setHint("Ask JARVIS anything...");
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(in, new LinearLayout.LayoutParams(0, -2, 1f));
        Button send = new Button(this);
        send.setText("➤");
        send.setOnClickListener(v -> {
            String t = in.getText().toString().trim();
            in.setText("");
            if (!t.isEmpty()) karo(t);
        });
        row.addView(send);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = dp(8);
        root.addView(row, rp);

        Button mic = new Button(this);
        mic.setText("🎤");
        mic.setTextSize(28);
        GradientDrawable circ = new GradientDrawable();
        circ.setShape(GradientDrawable.OVAL);
        circ.setColor(0xFF00B8D4);
        mic.setBackground(circ);
        mic.setOnClickListener(v -> toggleMic());
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(78), dp(78));
        mp.gravity = Gravity.CENTER_HORIZONTAL;
        mp.topMargin = dp(8);
        root.addView(mic, mp);

        setContentView(root);

        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { st("SPEAKING"); }
            @Override public void onDone(String id) { st("IDLE"); }
            @Override public void onError(String id) { st("IDLE"); }
        });
    }

    @Override
    void karo(String raw) {
        st("THINKING");
        super.karo(raw);
        orb.postDelayed(() -> {
            if (cur.equals("THINKING")) st("IDLE");
        }, 40000);
    }
    @Override
    String jawab(String raw, String s) throws Exception {
        String s2 = s.replace("ओपन", "open").replace("ओपेन", "open");
        if (s2.contains("आवाज") && !has(s2, "volume", "वॉल्यूम", "बढ़ा", "कम",
                "घटा", "ज्यादा", "ज़्यादा", "up", "down", "increase", "decrease")) {
            return gemini(raw);
        }
        return super.jawab(raw, s2);
    }
    Intent speechIntent() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        return i;
    }

    void toggleMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
            return;
        }
        if (listening) {
            if (sr != null) sr.stopListening();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            try {
                startActivityForResult(speechIntent(), 1);
            } catch (Exception e) {
                out.setText("इस फ़ोन में बोलकर लिखने की सुविधा नहीं मिली।");
            }
            return;
        }
        tts.stop();
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle p) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float rms) { orb.setLevel((rms + 2f) / 12f); }
                @Override public void onBufferReceived(byte[] buf) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onEvent(int t, Bundle p) { }

                @Override
                public void onPartialResults(Bundle p) {
                    ArrayList<String> l = p.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (l != null && !l.isEmpty()) out.setText(l.get(0));
                }

                @Override
                public void onError(int e) {
                    listening = false;
                    st("IDLE");
                    String why = e == 7 ? "कुछ समझ नहीं आया, फिर बोलिए"
                            : e == 6 ? "आवाज़ सुनाई नहीं दी"
                            : e == 9 ? "माइक की इजाज़त नहीं है"
                            : e == 1 || e == 2 ? "इंटरनेट देखिए"
                            : e == 8 ? "माइक व्यस्त है, फिर दबाइए"
                            : "कोड " + e;
                    out.setText("माइक एरर: " + why);
                }

                @Override
                public void onResults(Bundle r) {
                    listening = false;
                    ArrayList<String> l = r.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (l != null && !l.isEmpty()) karo(l.get(0));
                    else st("IDLE");
                }
            });
        }
        listening = true;
        st("LISTENING");
        out.setText("सुन रहा हूँ... बोलिए");
        sr.startListening(speechIntent());
    }

    @Override
    public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        if (rc == 7) {
            if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) toggleMic();
            else out.setText("माइक की इजाज़त नहीं मिली। Settings → Apps → Jarvis → "
                    + "Permissions में Microphone चालू कीजिए।");
        }
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
    }
