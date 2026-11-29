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
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.util.ArrayList;

public class JarvisService extends Service {
    static JarvisService inst;
    static boolean paused = false;

    WindowManager wm;
    JarvisOrb orb;
    WindowManager.LayoutParams lp;
    SpeechRecognizer sr;
    Handler h = new Handler(Looper.getMainLooper());
    boolean awake = false;
    boolean alive = true;
    final Runnable loopR = () -> listen();

    static void pause(boolean p) {
        paused = p;
        if (inst == null) return;
        inst.h.post(() -> {
            if (inst == null) return;
            if (p && inst.sr != null) inst.sr.cancel();
            inst.again(p ? 1500 : 400);
        });
    }

    void again(long d) {
        h.removeCallbacks(loopR);
        if (alive) h.postDelayed(loopR, d);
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
        Notification n = new Notification.Builder(this, "jarvis")
                .setContentTitle("Jarvis सुन रहा है")
                .setContentText("\"Jarvis\" बोलिए या गोले पर टैप कीजिए")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .build();
        if (Build.VERSION.SDK_INT >= 30)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        else startForeground(1, n);
        if (orb == null) addOrb();
        again(500);
        return START_STICKY;
    }

    void addOrb() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        orb = new JarvisOrb(this);
        orb.hideWhenIdle = true;
        int size = (int) (130 * getResources().getDisplayMetrics().density);
        lp = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20;
        lp.y = 300;
        orb.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy;
            int sx, sy;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        dx = e.getRawX();
                        dy = e.getRawY();
                        sx = lp.x;
                        sy = lp.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - dx) > 15 || Math.abs(e.getRawY() - dy) > 15)
                            moved = true;
                        lp.x = sx + (int) (e.getRawX() - dx);
                        lp.y = sy + (int) (e.getRawY() - dy);
                        wm.updateViewLayout(orb, lp);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) wake();
                        return true;
                }
                return false;
            }
        });
        wm.addView(orb, lp);
    }

    void wake() {
        awake = true;
        orb.setState("LISTENING");
        if (sr != null) sr.cancel();
        again(200);
    }

    final RecognitionListener rl = new RecognitionListener() {
        public void onReadyForSpeech(Bundle b) {
            if (orb != null) orb.setState(awake ? "LISTENING" : "IDLE");
        }
        public void onBeginningOfSpeech() { }
        public void onRmsChanged(float r) {
            if (orb != null) orb.setLevel((r + 2f) / 12f);
        }
        public void onBufferReceived(byte[] b) { }
        public void onEndOfSpeech() { }
        public void onEvent(int t, Bundle b) { }
        public void onPartialResults(Bundle b) { }

        public void onError(int e) {
            if (awake && (e == 7 || e == 6)) {
                awake = false;
                if (orb != null) orb.setState("IDLE");
            }
            again(e == 8 ? 3000 : 700);
        }

        public void onResults(Bundle b) {
            ArrayList<String> l = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (l != null && !l.isEmpty()) handle(l.get(0));
            again(awake ? 300 : 600);
        }
    };

    void listen() {
        if (!alive) return;
        if (paused) {
            again(1500);
            return;
        }
        try {
            if (sr == null) {
                sr = SpeechRecognizer.createSpeechRecognizer(this);
                sr.setRecognitionListener(rl);
            }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
            sr.startListening(i);
        } catch (Exception e) {
            again(3000);
        }
    }

    void handle(String text) {
        String s = text.toLowerCase();
        boolean wake = s.contains("jarvis") || s.contains("जार्विस") || s.contains("जारविस")
                || s.contains("जार्विश") || s.contains("जर्विस") || s.contains("जारवीस")
                || s.contains("जार्वीस");
        if (awake) {
            awake = false;
            send(text);
            return;
        }
        if (wake) {
            String cmd = text.replaceAll(
                    "(?i)jarvis|जार्विस|जारविस|जार्विश|जर्विस|जारवीस|जार्वीस", "").trim();
            if (cmd.length() > 2) {
                send(cmd);
            } else {
                awake = true;
                if (orb != null) orb.setState("LISTENING");
            }
        }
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
        if (sr != null) sr.destroy();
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
