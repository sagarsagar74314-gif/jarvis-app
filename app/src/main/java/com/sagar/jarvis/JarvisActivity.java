package com.sagar.jarvis;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JarvisActivity extends MainActivity {
    JarvisOrb orb;
    TextView status;
    SpeechRecognizer sr;
    boolean listening = false;
    String cur = "IDLE";
    String pending = null;
    String pendArg = "";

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

        startOrb(false);
        String c0 = getIntent().getStringExtra("cmd");
        if (c0 != null) karo(c0);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        String c = i.getStringExtra("cmd");
        if (c != null) karo(c);
    }

    @Override
    protected void onResume() {
        super.onResume();
        JarvisService.pause(true);
    }

    @Override
    protected void onStop() {
        super.onStop();
        JarvisService.pause(false);
    }

    void startOrb(boolean verbose) {
        if (!Settings.canDrawOverlays(this)) {
            if (verbose) {
                out.setText("'दूसरे ऐप के ऊपर दिखाएँ' की इजाज़त दीजिए। Settings खुल रही है।");
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            }
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            if (verbose)
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 8);
            return;
        }
        try {
            startForegroundService(new Intent(this, JarvisService.class));
        } catch (Exception e) {
            if (verbose) out.setText("गोला चालू नहीं हो पाया: " + e.getMessage());
        }
    }

        @Override
    void karo(String raw) {
        st("THINKING");
        super.karo(raw);
        orb.postDelayed(() -> {
            if (cur.equals("THINKING")) st("IDLE");
        }, 40000);
        String c = getIntent().getStringExtra("cmd");
        if (c != null && c.equals(raw)) {
            getIntent().removeExtra("cmd");
            orb.postDelayed(() -> moveTaskToBack(true), 3500);
        }
    }

    String doPending(String p, String a) throws Exception {
        if (p.equals("wa")) {
            String[] x = a.split("\\|", 2);
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91" + x[0]
                    + "?text=" + java.net.URLEncoder.encode(x.length > 1 ? x[1] : "", "UTF-8")));
            i.setPackage("com.whatsapp");
            go(i);
            if (JarvisAccess.inst == null)
                return "WhatsApp खुल गई। भेजने का बटन आप दबाइए (या कहिए: accessibility)।";
            Thread.sleep(4500);
            boolean ok = JarvisAccess.click("send") || JarvisAccess.click("भेजें")
                    || JarvisAccess.click("भेजो");
            return ok ? "मैसेज भेज दिया।"
                    : "WhatsApp खुल गई, पर भेजने का बटन नहीं मिला। आप दबा दीजिए।";
        }
        runOnUiThread(() -> moveTaskToBack(true));
        Thread.sleep(1300);
        if (JarvisAccess.inst == null)
            return "पहले Accessibility चालू कीजिए। कहिए: accessibility";
        if (p.equals("click"))
            return JarvisAccess.click(a) ? "दबा दिया: " + a : "स्क्रीन पर '" + a + "' नहीं दिखा।";
        if (p.equals("paste"))
            return JarvisAccess.paste() ? "चिपका दिया।"
                    : "कोई लिखने वाला खाना चुना हुआ नहीं मिला। पहले उसमें टैप कीजिए।";
        if (p.equals("back")) {
            JarvisAccess.back();
            return "पीछे गया।";
        }
        return "";
    }
    String act(String what, String arg) throws Exception {
        runOnUiThread(() -> moveTaskToBack(true));
        Thread.sleep(1300);
        if (JarvisAccess.inst == null)
            return "पहले Accessibility चालू कीजिए। कहिए: accessibility";
        boolean ok = false;
        String done = "हो गया।";
        switch (what) {
            case "home": ok = JarvisAccess.home(); done = "होम स्क्रीन पर गया।"; break;
            case "recents": ok = JarvisAccess.recents(); done = "रीसेंट ऐप्स खोले।"; break;
            case "notif": ok = JarvisAccess.notifications(); done = "नोटिफिकेशन खोले।"; break;
            case "quick": ok = JarvisAccess.quick(); done = "क्विक सेटिंग्स खोलीं।"; break;
            case "shot": ok = JarvisAccess.shot(); done = "स्क्रीनशॉट ले लिया।"; break;
            case "lock": ok = JarvisAccess.lock(); done = "स्क्रीन लॉक कर दी।"; break;
            case "sdown": ok = JarvisAccess.scroll(true); done = "नीचे स्क्रॉल किया।"; break;
            case "sup": ok = JarvisAccess.scroll(false); done = "ऊपर स्क्रॉल किया।"; break;
            case "swipe": ok = JarvisAccess.swipe(arg); done = "स्वाइप किया: " + arg; break;
            case "type": ok = JarvisAccess.type(arg); done = "लिख दिया।"; break;
            default: break;
        }
        return ok ? done : "यह नहीं हो पाया। इस स्क्रीन पर यह काम मुमकिन नहीं या ऐप ने रोक रखा है।";
    }
    @Override
    String jawab(String raw, String s) throws Exception {
        String s2 = s.replace("ओपन", "open").replace("ओपेन", "open");
        if (s2.equals("keycheck") || s2.equals("key check")) {
            String k = getSharedPreferences("j", MODE_PRIVATE).getString("gk", "");
            if (k.isEmpty()) return "कोई key सेव नहीं है।";
            return "key की लंबाई " + k.length() + ", शुरू के 4 अक्षर: "
                    + k.substring(0, Math.min(4, k.length()))
                }
                + ", आखिरी 3: " + k.substring(Math.max(0, k.length() - 3));
        if (has(s2, "reel", "reels", "रील", "रील्स", "shorts", "शॉर्ट्स", "शॉर्ट")) {
            if (has(s2, "instagram", "इंस्टाग्राम", "insta")) {
                go(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/reels/")));
                return "इंस्टाग्राम रील्स खोल रहा हूँ।";
            }
            go(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/shorts")));
            return "यूट्यूब शॉर्ट्स खोल रहा हूँ।";
        }   
            String t2 = s2.trim();
        if (t2.equals("home") || t2.equals("होम") || has(t2, "होम स्क्रीन", "home screen"))
            return act("home", "");
        if (has(t2, "recent apps", "recents", "रीसेंट"))
            return act("recents", "");
        if (has(t2, "notifications kholo", "notification kholo", "नोटिफिकेशन खोल"))
            return act("notif", "");
        if (has(t2, "quick settings", "क्विक सेटिंग"))
            return act("quick", "");
        if (has(t2, "screenshot", "स्क्रीनशॉट"))
            return act("shot", "");
        if (has(t2, "lock screen", "screen lock", "स्क्रीन लॉक", "फोन लॉक"))
            return act("lock", "");
        if (has(t2, "scroll down", "नीचे स्क्रॉल", "स्क्रॉल डाउन"))
            return act("sdown", "");
        if (has(t2, "scroll up", "ऊपर स्क्रॉल", "स्क्रॉल अप"))
            return act("sup", "");
        if (t2.startsWith("swipe "))
            return act("swipe", t2.substring(6).trim());
        if (t2.startsWith("type ") || t2.startsWith("लिखो "))
            return act("type", raw.trim().split("\\s+", 2)[1]);
        if (pending != null) {
            String p = pending;
            String a = pendArg;
            pending = null;
            if (has(s2, "haan", "han", "yes", "हाँ", "हां", "ठीक है", "कर दो", "kar do"))
                return doPending(p, a);
            return "ठीक है, रद्द कर दिया।";
        }

        if (has(s2, "orb on", "गोला चालू", "ओर्ब चालू", "orb chalu")) {
            runOnUiThread(() -> startOrb(true));
            return "गोला चालू कर रहा हूँ।";
        }
        if (has(s2, "orb off", "orb band", "गोला बंद", "ओर्ब बंद")) {
            stopService(new Intent(this, JarvisService.class));
            return "गोला बंद कर दिया।";
        }
        if (has(s2, "notification access", "नोटिफिकेशन एक्सेस")) {
            go(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            return "Settings खुल रही है, उसमें Jarvis को चालू कीजिए।";
        }
        if (has(s2, "accessibility", "एक्सेसिबिलिटी")) {
            go(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return "Settings खुल रही है, उसमें Jarvis ढूँढकर चालू कीजिए।";
        }

        if (has(s2, "message padho", "messages padho", "msg padho", "मैसेज पढ",
                "संदेश पढ", "notification padho", "नोटिफिकेशन पढ")) {
            synchronized (JarvisNotif.MSGS) {
                if (JarvisNotif.MSGS.isEmpty())
                    return "कोई मैसेज नहीं मिला। पहली बार है तो कहिए: notification access";
                StringBuilder sb = new StringBuilder();
                int from = Math.max(0, JarvisNotif.MSGS.size() - 5);
                for (int i = JarvisNotif.MSGS.size() - 1; i >= from; i--)
                    sb.append(JarvisNotif.MSGS.get(i)).append("\n");
                return sb.toString().trim();
            }
        }

        Matcher nm = Pattern.compile("\\d{10}").matcher(s2.replace(" ", ""));
        if (nm.find() && has(s2, "whatsapp", "व्हाट्सएप", "message", "मैसेज", "bhejo", "भेजो")) {
            String num = nm.group();
            String text = raw.replaceAll("(?i)whatsapp|व्हाट्सएप|message|मैसेज|bhejo|भेजो|send", "")
                    .replaceAll("\\d[\\d ]{8,}\\d", "").trim();
            pending = "wa";
            pendArg = num + "|" + text;
            return "WhatsApp पर " + num + " को भेजूँ: \"" + text + "\" ? हाँ या नहीं बोलिए।";
        }

        Matcher cm = Pattern.compile("^(tap|click|press|दबाओ|क्लिक)\\s+(.+)$").matcher(s2);
        if (cm.find()) {
            String label = cm.group(2).trim();
            if (has(label, "send", "share", "post", "publish", "delete", "remove",
                    "भेज", "शेयर", "पोस्ट", "डिलीट", "हटा")) {
                pending = "click";
                pendArg = label;
                return "पक्का दबाऊँ: \"" + label + "\" ? हाँ या नहीं बोलिए।";
            }
            return doPending("click", label);
        }
        if (s2.equals("paste") || has(s2, "चिपका")) return doPending("paste", "");
        if (s2.equals("back") || has(s2, "पीछे जाओ")) return doPending("back", "");

        if (s2.startsWith("caption ") || s2.startsWith("कैप्शन ")) {
            String topic = raw.trim().split("\\s+", 2)[1];
            String t = gemini("Instagram पोस्ट के लिए इस विषय पर 1 छोटा आकर्षक कैप्शन और "
                    + "15 लोकप्रिय हैशटैग दो। सिर्फ़ कैप्शन और हैशटैग लिखो, और कुछ नहीं। विषय: "
                    + topic).replace("*", "");
            if (t.startsWith("Gemini") || t.startsWith("पहले") || t.startsWith("अभी")) return t;
            final String ft = t;
            runOnUiThread(() -> {
                ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cb.setPrimaryClip(ClipData.newPlainText("jarvis", ft));
            });
            return t + "\n\n(कॉपी हो गया। किसी भी बॉक्स में टैप करके 'paste' बोलिए।)";
        }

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
        boolean ok = g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
        if (rc == 7) {
            if (ok) toggleMic();
            else out.setText("माइक की इजाज़त नहीं मिली। Settings → Apps → Jarvis → "
                    + "Permissions में Microphone चालू कीजिए।");
        }
        if (rc == 8 && ok) startOrb(true);
    }

    @Override
    protected void onDestroy() {
        if (sr != null) sr.destroy();
        super.onDestroy();
    }
}
