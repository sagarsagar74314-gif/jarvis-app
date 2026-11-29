package com.sagar.jarvis;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class JarvisOrb extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private String state = "IDLE";
    private float a = 0f;
    private float level = 0f;

      public boolean hideWhenIdle = false;
    public JarvisOrb(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        t.setTextAlign(Paint.Align.CENTER);
        t.setFakeBoldText(true);
    }

    public void setState(String s) {
        state = s;
        postInvalidate();
    }

    public void setLevel(float l) {
        level = Math.max(0f, Math.min(1f, l));
    }

    private int color() {
        if (state.equals("LISTENING")) return 0xFF00FF9C;
        if (state.equals("THINKING")) return 0xFFFFB300;
        if (state.equals("SPEAKING")) return 0xFF00E5FF;
        return 0xFF1DA7C9;
    }

    @Override
    protected void onDraw(Canvas c) {
        if (hideWhenIdle && state.equals("IDLE")) return;
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float R = Math.min(w, h) / 2f - 14f;
        int col = color();
        float speed = state.equals("IDLE") ? 0.7f : (state.equals("THINKING") ? 5f : 2.5f);
        a = (a + speed) % 360f;
        float pulse = 0f;
        if (state.equals("LISTENING")) pulse = level * 12f;
        if (state.equals("SPEAKING")) pulse = (float) Math.sin(Math.toRadians(a * 6)) * 5f;

        float[] k = {1f, 0.84f, 0.68f, 0.52f};
        for (int i = 0; i < k.length; i++) {
            float rr = R * k[i] + (i == 0 ? pulse : 0f);
            r.set(cx - rr, cy - rr, cx + rr, cy + rr);
            p.setColor(col);
            p.setAlpha(50);
            p.setStrokeWidth(2f);
            c.drawOval(r, p);
            p.setAlpha(255);
            p.setStrokeWidth(8f - i * 1.5f);
            float dir = (i % 2 == 0) ? 1f : -1f;
            for (int j = 0; j < 3; j++) {
                c.drawArc(r, dir * a * (1f + i * 0.4f) + j * 120f + i * 35f, 62f, false, p);
            }
        }
        t.setColor(0xFFFFFFFF);
        t.setTextSize(R * 0.2f);
        c.drawText("JARVIS", cx, cy + R * 0.05f, t);
        t.setColor(col);
        t.setTextSize(R * 0.085f);
        c.drawText(state, cx, cy + R * 0.22f, t);
        postInvalidateOnAnimation();
    }
}
