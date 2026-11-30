package com.sagar.jarvis;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.WindowManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.SpeechService;

public class JarvisService extends Service {
    static JarvisService inst;
    static boolean paused = false;

    static final String MODEL_DIR = "vosk-model-small-en-us-0.15";
    static final String[] MODEL_URLS = {
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
            "https://huggingface.co/grimso/vosk-models/resolve/main/vosk-model-small-en-us-0.15.zip"
    };

    WindowManager wm;
    JarvisOrb orb;
    SpeechRecognizer sr;
    Model model;
    Recognizer rec;
    SpeechService ss;
    Handler h = new Handler(Looper.getMainLooper());
    boolean alive = true;
    boolean loading = false;
    boolean cmdMode = false;
    int cycle = 0;

    static void pause(boolean p) {
        paused = p;
        final JarvisService s = inst;
        if (s == null) return;
        s.h.post(() -> {
            if (p) {
                s.stopWake();
                if (s.sr != null) s.sr.cancel();
                s.cmdMode = false;
                s.show("IDLE");
            } else {
                s.cmdMode = false;
                s.startWake();
            }
        });
    }

    void show(String st) {
        if (orb != null) orb.setState(st);
    }

    Notification build(String text) {
        return new Notification.Builder(this, "jarvis")
                .setContentTitle("Jarvis")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .build();
    }

    void notif(String text) {
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, build(text));
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) {
        inst = this;
        alive = true;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(
                "jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW));
        Notification n = build("\"Jarvis\" बोलिए");
        if (Build.VERSION.SDK_INT >= 30)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        else startForeground(1, n);
        if (orb == null) addOrb();
        h.postDelayed(this::startWake, 500);
        return START_STICKY;
    }

    void addOrb() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        orb = new JarvisOrb(this);
        orb.hideWhenIdle = true;
        int size = (int) (130 * getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20;
        lp.y = 300;
        wm.addView(orb, lp);
    }

    void unzip(File zip, File dest) throws Exception {
        String base = dest.getCanonicalPath();
        try (ZipInputStream z = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry e;
            byte[] b = new byte[65536];
            while ((e = z.getNextEntry()) != null) {
                File f = new File(dest, e.getName());
                if (!f.getCanonicalPath().startsWith(base)) continue;
                if (e.isDirectory()) {
                    f.mkdirs();
                    continue;
                }
                f.getParentFile().mkdirs();
                try (FileOutputStream o = new FileOutputStream(f)) {
                    int n;
                    while ((n = z.read(b)) > 0) o.write(b, 0, n);
                }
            }
        }
    }

    void prepareModel() {
        if (loading) return;
        loading = true;
        notif("पहली बार: भाषा-मॉडल डाउनलोड हो रहा है (40 MB)");
        new Thread(() -> {
            try {
                File root = new File(getFilesDir(), MODEL_DIR);
                File mark = new File(getFilesDir(), "model.ok");
                if (!mark.exists()) {
                    File zip = new File(getFilesDir(), "m.zip");
                    boolean ok = false;
                    String err = "";
                    for (String u : MODEL_URLS) {
                        try {
                            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
                            c.setConnectTimeout(15000);
                            c.setReadTimeout(30000);
                            try (InputStream in = c.getInputStream();
                                 FileOutputStream o = new FileOutputStream(zip)) {
                                byte[] b = new byte[65536];
                                int n;
                                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                            }
                            ok = true;
                            break;
                        } catch (Exception e) {
                            err = String.valueOf(e.getMessage());
                        }
                    }
                    if (!ok) throw new Exception(err);
                    unzip(zip, getFilesDir());
                    zip.delete();
                    mark.createNewFile();
                }
                final Model m = new Model(root.getAbsolutePath());
                h.post(() -> {
                    model = m;
                    loading = false;
                    notif("\"Jarvis\" बोलिए");
                    startWake();
                });
            } catch (Exception e) {
                final String msg = String.valueOf(e.getMessage());
                h.post(() -> {
                    loading = false;
                    notif("मॉडल नहीं मिला: " + msg);
                    h.postDelayed(this::startWake, 20000);
                });
            }
        }).start();
    }

    void startWake() {
        if (!alive || paused || cmdMode || ss != null) return;
        if (model == null) {
            prepareModel();
            return;
        }
        try {
            rec = new Recognizer(model, 16000.0f, "[\"jarvis\", \"[unk]\"]");
            rec.setWords(true);
            ss = new SpeechService(rec, 16000.0f);
            ss.startListening(wakeL);
            show("IDLE");
        } catch (Exception e) {
            stopWake();
            h.postDelayed(this::startWake, 3000);
        }
    }

    void stopWake() {
        if (ss != null) {
            try {
                ss.stop();
                ss.shutdown();
            } catch (Exception e) {
                // छोड़ दो
            }
            ss = null;
        }
        if (rec != null) {
            try {
                rec.close();
            } catch (Exception e) {
                // छोड़ दो
            }
            rec = null;
        }
    }

    final org.vosk.android.RecognitionListener wakeL = new org.vosk.android.RecognitionListener() {
        @Override public void onPartialResult(String s) { }
        @Override public void onResult(String s) { check(s); }
        @Override public void onFinalResult(String s) { check(s); }

        @Override
        public void onError(Exception e) {
            stopWake();
            h.postDelayed(JarvisService.this::startWake, 3000);
        }

        @Override public void onTimeout() { }
    };

        void check(String json) {
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            if (!"jarvis".equals(o.optString("text", "").trim())) return;
            org.json.JSONArray a = o.optJSONArray("result");
            double conf = 1.0;
            if (a != null && a.length() > 0) conf = a.getJSONObject(0).optDouble("conf", 1.0);
            android.media.AudioManager am =
                    (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
            double need = am.isMusicActive() ? 0.9 : 0.6;
            if (conf >= need) wake();
        } catch (Exception e) {
            // छोड़ दो
        }
        }

    void wake() {
        if (cmdMode || paused) return;
        cmdMode = true;
        h.post(() -> {
            stopWake();
            show("LISTENING");
            listenCmd();
        });
    }

    void listenCmd() {
        final int my = ++cycle;
        try {
            if (sr == null) {
                sr = SpeechRecognizer.createSpeechRecognizer(this);
                sr.setRecognitionListener(cmdL);
            }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
            sr.startListening(i);
            h.postDelayed(() -> {
                if (my == cycle && cmdMode) resumeWake();
            }, 15000);
        } catch (Exception e) {
            resumeWake();
        }
    }

    final RecognitionListener cmdL = new RecognitionListener() {
        public void onReadyForSpeech(Bundle b) { }
        public void onBeginningOfSpeech() { }
        public void onRmsChanged(float r) {
            if (orb != null) orb.setLevel((r + 2f) / 12f);
        }
        public void onBufferReceived(byte[] b) { }
        public void onEndOfSpeech() { }
        public void onEvent(int t, Bundle b) { }
        public void onPartialResults(Bundle b) { }

        public void onError(int e) {
            cmdMode = false;
            show("IDLE");
            h.postDelayed(JarvisService.this::startWake, e == 8 ? 2500 : 600);
        }

        public void onResults(Bundle b) {
            ArrayList<String> l = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (l != null && !l.isEmpty()) {
                show("THINKING");
                send(l.get(0));
                final int my = cycle;
                h.postDelayed(() -> {
                    if (my == cycle) resumeWake();
                }, 9000);
            } else {
                resumeWake();
            }
        }
    };

    void resumeWake() {
        if (sr != null) sr.cancel();
        cmdMode = false;
        show("IDLE");
        startWake();
    }

    void send(String cmd) {
        Intent i = new Intent(this, JarvisQuick.class);
        i.putExtra("cmd", cmd);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
    }

    @Override
    public void onDestroy() {
        alive = false;
        h.removeCallbacksAndMessages(null);
        stopWake();
        if (sr != null) sr.destroy();
        if (model != null) {
            model.close();
            model = null;
        }
        if (orb != null && wm != null) {
            try {
                wm.removeView(orb);
            } catch (Exception e) {
                // पहले ही हट चुका
            }
        }
        inst = null;
        super.onDestroy();
    }
                          }
