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
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    TextView out;
    EditText in;
    TextToSpeech tts;
    boolean torch = false;
    ArrayList<String[]> hist = new ArrayList<>();
    String ex;
    int pos;

    static final List<String> REM = Arrays.asList("kholo", "khol", "open",
            "खोलो", "खोल", "चालू", "start", "karo", "करो", "app", "ऐप", "को");
        static final String[][] AL = {{"यूट्यूब", "youtube"}, {"युटुब", "youtube"}, {"यू ट्यूब", "youtube"}, {"व्हाट्सएप", "whatsapp"}, {"वॉट्सऐप", "whatsapp"}, {"व्हाट्सऐप", "whatsapp"},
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
        final String s = raw.toLowerCase(Locale.ROOT).trim();
        final String shown = s.startsWith("key ") ? "key ••••" : raw;
        out.setText(shown + "\n\nसोच रहा हूँ...");
        new Thread(() -> {
            String r;
            try {
                r = jawab(raw, s);
            } catch (Exception e) {
                r = "कुछ गड़बड़ हो गई: " + e.getMessage();
            }
            String f = r.replace("*", "");
            runOnUiThread(() -> out.setText(shown + "\n\n" + f));
            tts.speak(f.length() > 3500 ? f.substring(0, 3500) : f,
                    TextToSpeech.QUEUE_FLUSH, null, "j");
        }).start();
    }

    boolean has(String s, String... ks) {
        for (String k : ks) if (s.contains(k)) return true;
        return false;
    }

    void go(Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    String http(String url, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        c.setRequestProperty("Accept-Language", "en");
        if (body != null) {
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            c.getOutputStream().write(body.getBytes("UTF-8"));
        }
        BufferedReader br = new BufferedReader(
                new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = br.readLine()) != null) sb.append(l).append("\n");
        return sb.toString();
    }

    String clean(String t) {
        return t.replace("<![CDATA[", "").replace("]]>", "").replace("&amp;", "&")
                .replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").trim();
    }

    List<String> rd(String f) {
        try {
            return new ArrayList<>(Files.readAllLines(
                    new File(getFilesDir(), f).toPath(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    void wr(String f, List<String> l) throws Exception {
        Files.write(new File(getFilesDir(), f).toPath(), l, StandardCharsets.UTF_8);
    }

    double parseExpr() {
        double v = parseTerm();
        while (pos < ex.length()) {
            char c = ex.charAt(pos);
            if (c == '+') { pos++; v += parseTerm(); }
            else if (c == '-') { pos++; v -= parseTerm(); }
            else break;
        }
        return v;
    }

    double parseTerm() {
        double v = parseFactor();
        while (pos < ex.length()) {
            char c = ex.charAt(pos);
            if (c == '*') { pos++; v *= parseFactor(); }
            else if (c == '/') { pos++; v /= parseFactor(); }
            else break;
        }
        return v;
    }

    double parseFactor() {
        if (pos < ex.length() && ex.charAt(pos) == '-') { pos++; return -parseFactor(); }
        if (pos < ex.length() && ex.charAt(pos) == '(') {
            pos++;
            double v = parseExpr();
            if (pos < ex.length() && ex.charAt(pos) == ')') pos++;
            return v;
        }
        int st = pos;
        while (pos < ex.length() && (Character.isDigit(ex.charAt(pos)) || ex.charAt(pos) == '.')) pos++;
        return Double.parseDouble(ex.substring(st, pos));
    }

    String hisab(String s) {
        ex = s.replaceAll("[^0-9+\\-*/().]", "");
        if (ex.isEmpty()) return "हिसाब बोलिए, जैसे: calculate 5+3*2";
        try {
            pos = 0;
            double v = parseExpr();
            if (Double.isInfinite(v) || Double.isNaN(v)) return "इसका जवाब नहीं निकलता।";
            return "जवाब: " + (v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v));
        } catch (Exception e) {
            return "हिसाब में गड़बड़ है।";
        }
    }

    String pehla(String q) {
        try {
            String h = http("https://www.youtube.com/results?search_query="
                    + URLEncoder.encode(q, "UTF-8"), null);
            Matcher m = Pattern.compile("\"videoId\":\"([\\w-]{11})\"").matcher(h);
            Matcher m = Pattern.compile("\"videoRenderer\":\\{\"videoId\":\"([\\w-]{11})\"").matcher(h);
        } catch (Exception e) {
            // खोज वाला पेज खुलेगा
        }
        return null;
    }

    String khabar(String s) throws Exception {
        List<String> rm = Arrays.asList("news", "khabar", "खबर", "समाचार", "batao",
                "बताओ", "ki", "की", "ka", "का", "ke", "के", "bare", "बारे",
                "mein", "में", "about");
        StringBuilder sb = new StringBuilder();
        for (String t : s.split("\\s+")) if (!rm.contains(t)) sb.append(t).append(" ");
        String topic = sb.toString().trim();
        String url = topic.isEmpty()
                ? "https://news.google.com/rss?hl=hi&gl=IN&ceid=IN:hi"
                : "https://news.google.com/rss/search?q=" + URLEncoder.encode(topic, "UTF-8")
                + "&hl=hi&gl=IN&ceid=IN:hi";
        String x = http(url, null);
        Matcher m = Pattern.compile("<item>.*?<title>(.*?)</title>", Pattern.DOTALL).matcher(x);
        StringBuilder r = new StringBuilder();
        int n = 0;
        while (m.find() && n < 5) {
            n++;
            r.append(n).append(". ").append(clean(m.group(1))).append("\n");
        }
        return n == 0 ? "इस विषय पर खबर नहीं मिली।" : r.toString().trim();
    }

    String wiki(String q) {
        for (String lang : new String[]{"hi", "en"}) {
            try {
                String u = "https://" + lang + ".wikipedia.org/w/api.php?action=query"
                        + "&prop=extracts&exintro=1&explaintext=1&exchars=500"
                        + "&generator=search&gsrlimit=1&format=json&gsrsearch="
                        + URLEncoder.encode(q, "UTF-8");
                JSONObject pages = new JSONObject(http(u, null))
                        .getJSONObject("query").getJSONObject("pages");
                JSONObject p = pages.getJSONObject(pages.keys().next());
                return p.getString("title") + ": " + p.getString("extract");
            } catch (Exception e) {
                // अगली भाषा आज़माएँ
            }
        }
        return "इस बारे में जानकारी नहीं मिली।";
    }

    String anuvad(String t) throws Exception {
        boolean hindi = false;
        for (char c : t.toCharArray()) if (c >= 0x0900 && c <= 0x097F) hindi = true;
        String u = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                + (hindi ? "en" : "hi") + "&dt=t&q=" + URLEncoder.encode(t, "UTF-8");
        JSONArray a = new JSONArray(http(u, null)).getJSONArray(0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < a.length(); i++) sb.append(a.getJSONArray(i).getString(0));
        return sb.toString();
    }

    String mausam(String s) throws Exception {
        List<String> rm = Arrays.asList("weather", "मौसम", "kaisa", "hai", "बताओ",
                "batao", "in", "का", "ka");
        StringBuilder sb = new StringBuilder();
        for (String t : s.split("\\s+")) if (!rm.contains(t)) sb.append(t).append(" ");
        String city = sb.toString().trim();
        if (city.isEmpty()) city = "Delhi";
        return http("https://wttr.in/" + URLEncoder.encode(city, "UTF-8") + "?format=3", null).trim();
    }

    String bhav(String s) throws Exception {
        String c = has(s, "euro", "यूरो") ? "EUR" : has(s, "pound", "पाउंड") ? "GBP" : "USD";
        JSONObject o = new JSONObject(http("https://open.er-api.com/v6/latest/" + c, null));
        return "1 " + c + " = ₹" + String.format(Locale.ENGLISH, "%.2f",
                o.getJSONObject("rates").getDouble("INR"));
    }

    String todo(String raw) throws Exception {
        String b = raw.length() > 4 ? raw.substring(4).trim() : "";
        String bl = b.toLowerCase(Locale.ROOT);
        List<String> l = rd("todo.txt");
        if (b.isEmpty() || bl.equals("dikhao") || bl.equals("list") || bl.equals("दिखाओ")) {
            if (l.isEmpty()) return "टू-डू लिस्ट खाली है।";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < l.size(); i++)
                sb.append(i + 1).append(". ").append(l.get(i)).append("\n");
            return sb.toString().trim();
        }
        if (bl.startsWith("hatao") || bl.startsWith("हटाओ") || bl.startsWith("done")) {
            Matcher m = Pattern.compile("\\d+").matcher(bl);
            if (m.find()) {
                int n = Integer.parseInt(m.group());
                if (n >= 1 && n <= l.size()) {
                    String k = l.remove(n - 1);
                    wr("todo.txt", l);
                    return "हटा दिया: " + k;
                }
            }
            return "नंबर बताइए, जैसे: todo hatao 1";
        }
        l.add(b);
        wr("todo.txt", l);
        return "जोड़ लिया: " + b;
    }

    String note(String raw, String s) throws Exception {
        List<String> l = rd("notes.txt");
        String[] p = raw.trim().split("\\s+", 2);
        boolean show = s.startsWith("notes") || s.startsWith("नोट्स") || p.length < 2
                || has(s, "dikhao", "दिखाओ");
        if (show) {
            if (l.isEmpty()) return "कोई नोट नहीं है।";
            StringBuilder sb = new StringBuilder();
            for (String x : l) sb.append("- ").append(x).append("\n");
            return sb.toString().trim();
        }
        l.add(p[1]);
        wr("notes.txt", l);
        return "नोट सेव हो गया।";
    }

    String geminiPurana(String q) throws Exception {
        String key = getSharedPreferences("j", MODE_PRIVATE).getString("gk", "");
        if (key.isEmpty()) return "पहले Gemini key डालिए। लिखिए: key आपकी-key";
        hist.add(new String[]{"user", q});
        JSONArray cs = new JSONArray();
        int st = Math.max(0, hist.size() - 7);
        if (st % 2 == 1) st++;
        for (int i = st; i < hist.size(); i++) {
            JSONObject c = new JSONObject();
            c.put("role", hist.get(i)[0]);
            c.put("parts", new JSONArray().put(new JSONObject().put("text", hist.get(i)[1])));
            cs.put(c);
        }
        JSONObject body = new JSONObject();
        body.put("system_instruction", new JSONObject().put("parts",
                new JSONArray().put(new JSONObject().put("text", "छोटा जवाब हिंदी में दो।"))));
        body.put("contents", cs);
        for (String m : new String[]{"gemini-flash-latest", "gemini-flash-lite-latest",
                "gemini-3.5-flash", "gemini-3.6-flash"}) {
            try {
                String x = http("https://generativelanguage.googleapis.com/v1beta/models/"
                        + m + ":generateContent?key=" + key, body.toString());
                String t = new JSONObject(x).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                        .getJSONObject(0).getString("text");
                hist.add(new String[]{"model", t});
                return t;
            } catch (Exception e) {
                Thread.sleep(1000);
            }
        }
        hist.remove(hist.size() - 1);
        return "अभी Gemini व्यस्त है, थोड़ी देर बाद फिर कोशिश कीजिए।";
    }

    String lastErr = "";
    
String gcall(String model, String key, String body) throws Exception {
    String base = "https://generativelanguage.googleapis.com/v1beta/models/"
            + model + ":generateContent";
    Exception last = null;
    for (int t = 0; t < 2; t++) {
        HttpURLConnection c = (HttpURLConnection) new URL(
                t == 0 ? base + "?key=" + key : base).openConnection();
        if (t == 1) c.setRequestProperty("x-goog-api-key", key);
        c.setConnectTimeout(12000);
        c.setReadTimeout(25000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        c.getOutputStream().write(body.getBytes("UTF-8"));
        int code = c.getResponseCode();
        java.io.InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
        BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = br.readLine()) != null) sb.append(l).append("\n");
        if (code < 400) return sb.toString();
        last = new Exception("HTTP " + code + " "
                + sb.toString().replaceAll("\\s+", " "));
        if (code != 401 && code != 400 && code != 403) break;
    }
    throw last;
}

String gemini(String q) throws Exception {
    String key = getSharedPreferences("j", MODE_PRIVATE).getString("gk", "")
            .replace("\"", "").trim();
    if (key.isEmpty()) return "पहले Gemini key डालिए। लिखिए: key आपकी-key";
    lastErr = "";
    hist.add(new String[]{"user", q});
    JSONArray cs = new JSONArray();
    int st = Math.max(0, hist.size() - 7);
    if (st % 2 == 1) st++;
    for (int i = st; i < hist.size(); i++) {
        JSONObject c = new JSONObject();
        c.put("role", hist.get(i)[0]);
        c.put("parts", new JSONArray().put(new JSONObject().put("text", hist.get(i)[1])));
        cs.put(c);
    }
    JSONObject body = new JSONObject();
    body.put("system_instruction", new JSONObject().put("parts",
                    new JSONArray().put(new JSONObject().put("text", "तुम Jarvis हो, उपयोगकर्ता के Android फ़ोन में चलने वाला निजी असिस्टेंट। ऐप खोलना, गाना चलाना, टॉर्च, वॉल्यूम, अलार्म, कॉल, WhatsApp मैसेज, खबर, मौसम और नोट्स जैसे काम तुम्हारा ऐप सीधे कमांड मिलने पर खुद करता है। कभी मत कहना कि तुम्हें अनुमति नहीं है। अगर कोई काम सीधे सवाल से नहीं हुआ, तो बताओ कि कमांड कैसे बोलना है, जैसे open whatsapp। जवाब छोटा और हिंदी में दो।"))));
    body.put("contents", cs);
    for (String m : new String[]{"gemini-flash-latest", "gemini-flash-lite-latest",
            "gemini-3.5-flash", "gemini-3.6-flash"}) {
        try {
            String x = gcall(m, key, body.toString());
            String t = new JSONObject(x).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text");
            hist.add(new String[]{"model", t});
            return t;
        } catch (Exception e) {
            if (lastErr.isEmpty()) {
                lastErr = String.valueOf(e.getMessage()).replace(key, "••••");
                if (lastErr.length() > 220) lastErr = lastErr.substring(0, 220);
            }
            Thread.sleep(1000);
        }
    }
    hist.remove(hist.size() - 1);
    return "Gemini से जवाब नहीं मिला। वजह: " + lastErr;
}

String jawab(String raw, String s) throws Exception {
    if (has(s, "app", "application", "ऐप", "एप") && has(s, "kitn", "कितन", "total", "count")) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        return "फ़ोन में कुल " + pm.queryIntentActivities(main, 0).size() + " ऐप हैं।";
    }
      if (has(s, "lagao", "chalao", "sunao", "लगाओ", "चलाओ", "सुनाओ")
            && !has(s, "torch", "टॉर्च", "flashlight", "फ्लैशलाइट", "alarm", "अलार्म")) {
        List<String> stop = Arrays.asList("mere", "liye", "song", "gaana", "gana",
                "गाना", "गाने", "youtube", "यूट्यूब", "per", "par", "pe", "पर",
                "lagao", "chalao", "sunao", "लगाओ", "चलाओ", "सुनाओ", "play",
                "kar", "do", "दो", "करो");
        StringBuilder gs = new StringBuilder();
        for (String t : s.split("\\s+")) if (!stop.contains(t)) gs.append(t).append(" ");
        String gname = gs.toString().trim();
        if (!gname.isEmpty()) return jawabPurana("play " + gname, "play " + gname);
      }
    return jawabPurana(raw, s);
}

String jawabPurana(String raw, String s) throws Exception {
                if (s.startsWith("key ")) {
            String nk = raw.trim().split("\\s+", 2)[1].replaceAll("[^A-Za-z0-9._\\-]", "");
            getSharedPreferences("j", MODE_PRIVATE).edit().putString("gk", nk).apply();
            String t = gemini("ok कहो");
            if (t.startsWith("Gemini से जवाब नहीं मिला"))
                return "key सेव हुई, पर जाँच में फेल: " + t;
            return "key सही है, चल गई। जवाब: " + t;
                }
        if (s.startsWith("calculate ") || s.startsWith("calc ") || s.startsWith("हिसाब"))
            return hisab(s);
        if (s.startsWith("todo")) return todo(raw);
        if (s.startsWith("note") || s.startsWith("नोट")) return note(raw, s);
        if (has(s, "news", "khabar", "खबर", "समाचार")) return khabar(s);
        if (s.startsWith("wiki ") || s.startsWith("jankari ") || s.startsWith("जानकारी "))
            return wiki(raw.trim().split("\\s+", 2)[1]);
        if (s.startsWith("translate ") || s.startsWith("anuvad ") || s.startsWith("अनुवाद "))
            return anuvad(raw.trim().split("\\s+", 2)[1]);
        if (has(s, "weather", "मौसम")) return mausam(s);
        if (has(s, "dollar", "डॉलर", "euro", "यूरो", "pound", "पाउंड")
                && has(s, "rate", "bhav", "भाव", "रेट")) return bhav(s);

        if (has(s, "time", "समय", "टाइम") && s.length() < 25)
            return "अभी समय है " + new SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(new Date());
        if (has(s, "date", "तारीख") && s.length() < 25 && !s.contains("update"))
            return "आज की तारीख " + new SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(new Date());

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

        Matcher nm = Pattern.compile("\\d{10}").matcher(s.replace(" ", ""));
        if (has(s, "message", "मैसेज") && nm.find()) {
            String num = nm.group();
            String text = raw.replaceAll("(?i)message|मैसेज", "").replaceAll("\\d[\\d ]{8,}\\d", "").trim();
            go(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/91" + num
                    + "?text=" + URLEncoder.encode(text, "UTF-8"))));
            return "WhatsApp खोल रहा हूँ, भेजने का बटन आप दबाइए।";
        }

        if (has(s, "call", "कॉल")) {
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
                String id = pehla(p[1]);
                if (id != null) {
                    go(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/watch?v=" + id)));
                return "चला रहा हूँ: " + p[1];
            }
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

    return gemini(raw);
}
}          
