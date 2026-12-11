package com.pspboy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Draws the emulator frame, on-screen controls, and maps touch/gamepad input to RetroPad bits. */
public class EmuView extends View {
    public interface Host { void onPsMenu(); }

    // RetroPad bit positions
    private static final int B = 0, Y = 1, SELECT = 2, START = 3, UP = 4, DOWN = 5, LEFT = 6, RIGHT = 7,
            A = 8, X = 9, L = 10, R = 11, L2 = 12, R2 = 13, L3 = 14, R3 = 15;

    private static final class Btn {
        final float x, y, r;
        final int bit;
        final String label;
        Btn(float x, float y, float r, int bit, String label) { this.x = x; this.y = y; this.r = r; this.bit = bit; this.label = label; }
    }

    private volatile Bitmap frame;
    private volatile float aspect;
    private boolean controls = true;
    private Host host;

    private int touchMask, padMask;
    private int tlx, tly, trx, try2, plx, ply, prx, pry;

    private final Paint bitmapPaint = new Paint();
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Btn> btns = new ArrayList<Btn>();
    private float dpX, dpY, dpR, rsX, rsY, rsR, psX, psY, psR;
    private final RectF dst = new RectF();

    public EmuView(Context c) {
        super(c);
        setFocusable(true);
        setFocusableInTouchMode(true);
        bitmapPaint.setFilterBitmap(false);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(Color.argb(150, 255, 255, 255));
        ring.setStrokeWidth(3f);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Color.argb(60, 255, 255, 255));
        text.setColor(Color.argb(200, 255, 255, 255));
        text.setTextAlign(Paint.Align.CENTER);
    }

    public void setHost(Host h) { host = h; }
    public void setControlsVisible(boolean v) { controls = v; postInvalidate(); }
    public void setAspect(float a) { aspect = a; }

    public void setFrame(Bitmap b) {
        frame = b;
        postInvalidateOnAnimation();
    }

    // ------------------------------------------------------------------ layout

    private boolean land() { return getWidth() >= getHeight(); }
    private float fx(float f) { return getWidth() * f; }
    private float fy(float f) { return land() ? getHeight() * f : getHeight() * (0.52f + 0.48f * f); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        boolean l = land();
        float u = Math.min(w, h) * (l ? 0.085f : 0.075f);
        btns.clear();
        dpX = fx(l ? 0.14f : 0.22f); dpY = fy(0.72f); dpR = u * 1.6f;
        rsX = fx(l ? 0.66f : 0.50f); rsY = fy(0.82f); rsR = u * 1.1f;
        float cx = fx(l ? 0.86f : 0.78f), cy = fy(0.68f), s = u * 1.25f;
        btns.add(new Btn(cx, cy + s, u * 0.62f, B, "B"));
        btns.add(new Btn(cx + s, cy, u * 0.62f, A, "A"));
        btns.add(new Btn(cx - s, cy, u * 0.62f, Y, "Y"));
        btns.add(new Btn(cx, cy - s, u * 0.62f, X, "X"));
        btns.add(new Btn(fx(0.08f), fy(0.10f), u * 0.75f, L, "L"));
        btns.add(new Btn(fx(0.21f), fy(0.10f), u * 0.75f, L2, "L2"));
        btns.add(new Btn(fx(0.92f), fy(0.10f), u * 0.75f, R, "R"));
        btns.add(new Btn(fx(0.79f), fy(0.10f), u * 0.75f, R2, "R2"));
        btns.add(new Btn(fx(0.42f), fy(0.93f), u * 0.6f, SELECT, "SEL"));
        btns.add(new Btn(fx(0.58f), fy(0.93f), u * 0.6f, START, "START"));
        psX = fx(0.5f); psY = fy(0.10f); psR = u * 0.7f;
        text.setTextSize(u * 0.45f);
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(Color.BLACK);
        Bitmap f = frame;
        float w = getWidth(), h = getHeight();
        if (f != null) {
            float vh = land() ? h : w * 0.75f;
            float a = aspect > 0 ? aspect : (float) f.getWidth() / f.getHeight();
            float dw = w, dh = dw / a;
            if (dh > vh) { dh = vh; dw = dh * a; }
            float left = (w - dw) / 2f, top = (vh - dh) / 2f;
            dst.set(left, top, left + dw, top + dh);
            synchronized (f) { c.drawBitmap(f, null, dst, bitmapPaint); }
        }
        if (!controls) return;
        c.drawCircle(dpX, dpY, dpR, fill);
        c.drawCircle(dpX, dpY, dpR, ring);
        c.drawCircle(rsX, rsY, rsR, fill);
        c.drawCircle(rsX, rsY, rsR, ring);
        c.drawCircle(psX, psY, psR, ring);
        c.drawText("PS", psX, psY + text.getTextSize() / 3f, text);
        for (Btn b : btns) {
            boolean on = ((touchMask >> b.bit) & 1) != 0;
            fill.setAlpha(on ? 140 : 60);
            c.drawCircle(b.x, b.y, b.r, fill);
            c.drawCircle(b.x, b.y, b.r, ring);
            c.drawText(b.label, b.x, b.y + text.getTextSize() / 3f, text);
        }
        fill.setAlpha(60);
    }

    // ------------------------------------------------------------------- touch

    private static int clampAxis(float v) {
        if (v > 1f) v = 1f;
        if (v < -1f) v = -1f;
        return (int) (v * 32767f);
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (!controls) return false;
        int act = ev.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
            int i = ev.getActionIndex();
            float dx = ev.getX(i) - psX, dy = ev.getY(i) - psY;
            if (dx * dx + dy * dy < psR * psR * 1.5f && host != null) host.onPsMenu();
        }
        int skip = (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP) ? ev.getActionIndex() : -1;
        int m = 0, lx = 0, ly = 0, rx = 0, ry = 0;
        if (act != MotionEvent.ACTION_CANCEL) {
            for (int i = 0; i < ev.getPointerCount(); i++) {
                if (i == skip) continue;
                float x = ev.getX(i), y = ev.getY(i);
                float dx = x - dpX, dy = y - dpY;
                if (dx * dx + dy * dy < dpR * dpR * 2.9f) {
                    lx = clampAxis(dx / dpR);
                    ly = clampAxis(dy / dpR);
                    if (dx > dpR * 0.35f) m |= 1 << RIGHT;
                    if (dx < -dpR * 0.35f) m |= 1 << LEFT;
                    if (dy > dpR * 0.35f) m |= 1 << DOWN;
                    if (dy < -dpR * 0.35f) m |= 1 << UP;
                    continue;
                }
                dx = x - rsX;
                dy = y - rsY;
                if (dx * dx + dy * dy < rsR * rsR * 2.25f) {
                    rx = clampAxis(dx / rsR);
                    ry = clampAxis(dy / rsR);
                    continue;
                }
                for (Btn b : btns) {
                    float bx = x - b.x, by = y - b.y;
                    if (bx * bx + by * by < b.r * b.r * 1.7f) m |= 1 << b.bit;
                }
            }
        }
        touchMask = m; tlx = lx; tly = ly; trx = rx; try2 = ry;
        push();
        invalidate();
        return true;
    }

    // ----------------------------------------------------------------- gamepad

    private static int bitFor(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_BUTTON_A: return B;
            case KeyEvent.KEYCODE_BUTTON_B: return A;
            case KeyEvent.KEYCODE_BUTTON_X: return Y;
            case KeyEvent.KEYCODE_BUTTON_Y: return X;
            case KeyEvent.KEYCODE_BUTTON_L1: return L;
            case KeyEvent.KEYCODE_BUTTON_R1: return R;
            case KeyEvent.KEYCODE_BUTTON_L2: return L2;
            case KeyEvent.KEYCODE_BUTTON_R2: return R2;
            case KeyEvent.KEYCODE_BUTTON_THUMBL: return L3;
            case KeyEvent.KEYCODE_BUTTON_THUMBR: return R3;
            case KeyEvent.KEYCODE_BUTTON_SELECT: return SELECT;
            case KeyEvent.KEYCODE_BUTTON_START: return START;
            case KeyEvent.KEYCODE_DPAD_UP: return UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return RIGHT;
            default: return -1;
        }
    }

    /** Call from Activity.dispatchKeyEvent. Returns true if consumed. */
    public boolean handleKey(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BUTTON_MODE) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0 && host != null) host.onPsMenu();
            return true;
        }
        int bit = bitFor(e.getKeyCode());
        if (bit < 0) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN) padMask |= 1 << bit;
        else if (e.getAction() == KeyEvent.ACTION_UP) padMask &= ~(1 << bit);
        push();
        return true;
    }

    private static float dead(float v) { return Math.abs(v) < 0.12f ? 0f : v; }

    /** Call from Activity.dispatchGenericMotionEvent. Returns true if consumed. */
    public boolean handleMotion(MotionEvent e) {
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK
                || e.getAction() != MotionEvent.ACTION_MOVE) return false;
        plx = clampAxis(dead(e.getAxisValue(MotionEvent.AXIS_X)));
        ply = clampAxis(dead(e.getAxisValue(MotionEvent.AXIS_Y)));
        prx = clampAxis(dead(e.getAxisValue(MotionEvent.AXIS_RX)));
        pry = clampAxis(dead(e.getAxisValue(MotionEvent.AXIS_RY)));
        float hx = e.getAxisValue(MotionEvent.AXIS_HAT_X), hy = e.getAxisValue(MotionEvent.AXIS_HAT_Y);
        int m = padMask & ~((1 << LEFT) | (1 << RIGHT) | (1 << UP) | (1 << DOWN) | (1 << L2) | (1 << R2));
        if (hx > 0.5f) m |= 1 << RIGHT;
        if (hx < -0.5f) m |= 1 << LEFT;
        if (hy > 0.5f) m |= 1 << DOWN;
        if (hy < -0.5f) m |= 1 << UP;
        if (e.getAxisValue(MotionEvent.AXIS_LTRIGGER) > 0.5f) m |= 1 << L2;
        if (e.getAxisValue(MotionEvent.AXIS_RTRIGGER) > 0.5f) m |= 1 << R2;
        padMask = m;
        push();
        return true;
    }

    private void push() {
        int ax = tlx != 0 ? tlx : plx, ay = tly != 0 ? tly : ply;
        int bx = trx != 0 ? trx : prx, by = try2 != 0 ? try2 : pry;
        Emu.setInput(touchMask | padMask, ax, ay, bx, by);
    }
}
