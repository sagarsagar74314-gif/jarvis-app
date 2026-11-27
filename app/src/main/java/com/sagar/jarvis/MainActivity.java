package com.sagar.jarvis;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    TextView out;
    EditText in;
    TextToSpeech tts;
    boolean torch = false;

    static final List<String> REM = Arrays.asList("kholo", "khol", "open",
            "खोलो", "खोल", "चालू", "start", "karo", "करो", "app", "ऐप", "को");
    static final String[][] AL = {{"यूट्यूब", "youtube"}, {"व्हाट्सएप", "whatsapp"},
            {"इंस्टाग्राम", "instagram"}, {"फेसबुक", "facebook"}, {"क्रोम", "chrome"},
            {"कैमरा", "camera"}, {"सेटिंग", "settings"}, {"कैलकुलेटर", "calculator"},
            {"जीमेल", "gmail"}, {"मैप", "maps"}, {"टेलीग्राम", "telegram"}};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        tts = new TextToSpeech(this, st -> {
            if (st == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("hi", "IN"));
        });
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 90, 32, 32);
        out = new TextView(this);
        out.setTextSize(18);
        out.setText("नमस्ते! मैं Jarvis हूँ। माइक दबाकर बोलिए।");
        ScrollView sv = new ScrollView(this);
        sv.addView(out);
        in = new EditText(this);
        in.setHint("यहाँ लिखिए");
        Button send = new Button(this);
        send.setText("भेजो");
        Button mic = new Button(this);
        mic.setText("🎤 बोलिए");
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(in);
        root.addView(send);
        root.addView(mic);
        setContentView(root);
        send.setOnClickListener(v -> {
            String t = in.getText().toString().trim();
            in.setText("");
            if (!t.isEmpty()) karo(t);
        });
        mic.setOnClickListener(v -> {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
            try {
                startActivityForResult(i, 1);
            } catch (Exception e) {
                out.setText("आपके फ़ोन में बोलकर लिखने की सुविधा नहीं मिली।");
            }
        });
    }

    @Override
    protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == 1 && res == RESULT_OK && d != null) {
            ArrayList<String> r = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) karo(r.get(0));
        }
    }

    void karo(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).trim();
        String r;
        try {
            r = jawab(raw, s);
        } catch (Exception e) {
            r = "कुछ गड़बड़ हो गई: " + e.getMessage();
        }
        out.setText(raw + "\n\n" + r);
        tts.speak(r, TextToSpeech.QUEUE_FLUSH, null, "j");
    }

    boolean has(String s, String... ks) {
        for (String k : ks) if (s.contains(k)) return true;
        return false;
    }

    void go(Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    String jawab(String raw, String s) throws Exception {
        if (has(s, "time", "समय", "टाइम"))
            return "अभी समय है " + new SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(new Date());

        if (has(s, "torch", "टॉर्च", "flashlight", "फ्लैशलाइट")) {
            boolean on = has(s, " on", "चालू", "जला") ? true : (has(s, "off", "बंद", "बुझा") ? false : !torch);
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            cm.setTorchMode(cm.getCameraIdList()[0], on);
            torch = on;
            return on ? "टॉर्च चालू।" : "टॉर्च बंद।";
        }

        if (has(s, "volume", "वॉल्यूम", "आवाज")) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            boolean up = has(s, "up", "बढ़ा", "ज्यादा", "ज़्यादा", "increase");
            boolean down = has(s, "down", "कम", "घटा", "decrease");
            if (!up && !down) return "आवाज़ बढ़ानी है या कम करनी?";
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                    up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI);
            return up ? "आवाज़ बढ़ा दी।" : "आवाज़ कम कर दी।";
        }

        if (has(s, "alarm", "अलार्म")) {
            Matcher m = Pattern.compile("\\d+").matcher(s);
            int h = -1, mi = 0;
            if (m.find()) h = Integer.parseInt(m.group());
            if (m.find()) mi = Integer.parseInt(m.group());
            if (h < 0 || h > 23 || mi > 59) return "समय बताइए, जैसे: alarm 6 30";
            if (h < 12 && has(s, "pm", "शाम", "रात", "दोपहर", "shaam", "raat")) h += 12;
            Intent i = new Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, h)
                    .putExtra(AlarmClock.EXTRA_MINUTES, mi)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
            go(i);
            return "अलार्म सेट: " + h + ":" + (mi < 10 ? "0" : "") + mi;
        }

        if (has(s, "call", "कॉल", "फोन")) {
            String num = s.replaceAll("[^0-9+]", "");
            if (num.length() < 10) return "नंबर बोलिए, जैसे: call 9876543210";
            go(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + num)));
            return "डायलर खोल रहा हूँ, हरा बटन आप दबाइए।";
        }

        String[] p = raw.trim().split("\\s+", 2);
        if (p.length == 2) {
            String w = p[0].toLowerCase(Locale.ROOT);
            String q = URLEncoder.encode(p[1], "UTF-8");
            if (w.matches("install|download|uninstall|delete|इंस्टॉल|डाउनलोड|डिलीट|अनइंस्टॉल")) {
                go(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/search?q=" + q + "&c=apps")));
                return "प्ले स्टोर खोल रहा हूँ: " + p[1];
            }
            if (w.matches("play|गाना|गाने")) {
                go(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/results?search_query=" + q)));
                return "यूट्यूब पर खोज रहा हूँ: " + p[1];
            }
            if (w.matches("search|खोजो|सर्च")) {
                go(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=" + q)));
                return "गूगल पर खोज रहा हूँ: " + p[1];
            }
        }

        if (has(s, "open", "kholo", "khol", "खोल", "start")) {
            StringBuilder sb = new StringBuilder();
            for (String t : s.split("\\s+")) if (!REM.contains(t)) sb.append(t).append(" ");
            String name = sb.toString().trim();
            for (String[] a : AL) name = name.replace(a[0], a[1]);
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
                String label = ri.loadLabel(pm).toString().toLowerCase(Locale.ROOT);
                if (!name.isEmpty() && (label.contains(name) || name.contains(label))) {
                    Intent li = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                    if (li != null) {
                        go(li);
                        return label + " खोल रहा हूँ।";
                    }
                }
            }
            return "यह ऐप नहीं मिला: " + name;
        }

        go(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=" + URLEncoder.encode(raw, "UTF-8"))));
        return "यह मुझे समझ नहीं आया, गूगल पर खोज रहा हूँ।";
    }
              }
