package com.sagar.jarvis;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayList;

public class JarvisNotif extends NotificationListenerService {
    static final ArrayList<String> MSGS = new ArrayList<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String pkg = sbn.getPackageName();
            if (pkg.equals(getPackageName())) return;
            Notification n = sbn.getNotification();
            CharSequence ti = n.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence tx = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            if (tx == null) return;
            String app = pkg.substring(pkg.lastIndexOf('.') + 1);
            synchronized (MSGS) {
                MSGS.add(app + " - " + (ti == null ? "" : ti) + ": " + tx);
                while (MSGS.size() > 10) MSGS.remove(0);
            }
        } catch (Exception e) {
            // छोड़ दो
        }
    }
}
