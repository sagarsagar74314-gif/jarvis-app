package com.sagar.jarvis;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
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

    static boolean back() {
        return inst != null && inst.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
    }
}
