package com.sagar.jarvis;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Build;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public class JarvisAccess extends AccessibilityService {
    static JarvisAccess inst;

    @Override
    protected void onServiceConnected() {
        inst = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) { }

    @Override
    public void onInterrupt() { }

    @Override
    public boolean onUnbind(Intent i) {
        inst = null;
        return super.onUnbind(i);
    }

    static boolean click(String text) {
        if (inst == null) return false;
        AccessibilityNodeInfo root = inst.getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo n = find(root, text.toLowerCase());
        while (n != null) {
            if (n.isClickable() && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
            n = n.getParent();
        }
        return false;
    }

    static AccessibilityNodeInfo find(AccessibilityNodeInfo n, String t) {
        if (n == null) return null;
        CharSequence a = n.getText();
        CharSequence d = n.getContentDescription();
        if ((a != null && a.toString().toLowerCase().contains(t))
                || (d != null && d.toString().toLowerCase().contains(t))) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = find(n.getChild(i), t);
            if (r != null) return r;
        }
        return null;
    }

    static boolean paste() {
        if (inst == null) return false;
        AccessibilityNodeInfo root = inst.getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) return false;
        return f.performAction(AccessibilityNodeInfo.ACTION_PASTE);
    }

    static boolean type(String t) {
        if (inst == null) return false;
        AccessibilityNodeInfo root = inst.getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) return false;
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, t);
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    static boolean global(int a) {
        return inst != null && inst.performGlobalAction(a);
    }

    static boolean back() { return global(GLOBAL_ACTION_BACK); }
    static boolean home() { return global(GLOBAL_ACTION_HOME); }
    static boolean recents() { return global(GLOBAL_ACTION_RECENTS); }
    static boolean notifications() { return global(GLOBAL_ACTION_NOTIFICATIONS); }
    static boolean quick() { return global(GLOBAL_ACTION_QUICK_SETTINGS); }

    static boolean shot() {
        return Build.VERSION.SDK_INT >= 28 && global(GLOBAL_ACTION_TAKE_SCREENSHOT);
    }

    static boolean lock() {
        return Build.VERSION.SDK_INT >= 28 && global(GLOBAL_ACTION_LOCK_SCREEN);
    }

    static AccessibilityNodeInfo scrollable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isScrollable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = scrollable(n.getChild(i));
            if (r != null) return r;
        }
        return null;
    }

    static boolean scroll(boolean down) {
        if (inst == null) return false;
        AccessibilityNodeInfo n = scrollable(inst.getRootInActiveWindow());
        if (n == null) return false;
        return n.performAction(down ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    static boolean swipe(String dir) {
        if (inst == null) return false;
        int w = inst.getResources().getDisplayMetrics().widthPixels;
        int h = inst.getResources().getDisplayMetrics().heightPixels;
        int x1 = w / 2, y1 = h / 2, x2 = w / 2, y2 = h / 2;
        if (dir.equals("up")) { y1 = h * 3 / 4; y2 = h / 4; }
        else if (dir.equals("down")) { y1 = h / 4; y2 = h * 3 / 4; }
        else if (dir.equals("left")) { x1 = w * 3 / 4; x2 = w / 4; }
        else if (dir.equals("right")) { x1 = w / 4; x2 = w * 3 / 4; }
        else return false;
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 300)).build();
        return inst.dispatchGesture(g, null, null);
    }
}
