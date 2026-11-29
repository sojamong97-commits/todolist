package com.simpletodo.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * 색 직접 고르기: 위쪽은 채도/밝기 영역, 아래쪽은 색상 막대.
 */
public class ColorPickerView extends View {

    public interface Listener {
        void onColor(int color);
    }

    private final float[] hsv = {0f, 1f, 1f};
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF sv = new RectF();
    private final RectF hue = new RectF();
    private final float d;
    private int tracking; // 0 없음, 1 영역, 2 막대
    private Listener listener;

    private static final int[] HUES = {
            0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
    };

    public ColorPickerView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(3 * d);
        ring.setColor(Color.WHITE);
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setColor(int color) {
        Color.colorToHSV(color, hsv);
        invalidate();
    }

    public int getColor() {
        return Color.HSVToColor(hsv);
    }

    private void layoutRects() {
        float w = getWidth();
        float h = getHeight();
        float pad = 12 * d;
        float barH = 22 * d;
        float gap = 18 * d;
        sv.set(pad, pad, w - pad, h - pad - barH - gap);
        hue.set(pad, h - pad - barH, w - pad, h - pad);
    }

    @Override
    protected void onDraw(Canvas cv) {
        layoutRects();
        float r = 14 * d;

        int pure = Color.HSVToColor(new float[]{hsv[0], 1f, 1f});
        fill.setShader(new LinearGradient(sv.left, 0, sv.right, 0, Color.WHITE, pure, Shader.TileMode.CLAMP));
        cv.drawRoundRect(sv, r, r, fill);
        fill.setShader(new LinearGradient(0, sv.top, 0, sv.bottom, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
        cv.drawRoundRect(sv, r, r, fill);

        fill.setShader(new LinearGradient(hue.left, 0, hue.right, 0, HUES, null, Shader.TileMode.CLAMP));
        float hr = hue.height() / 2f;
        cv.drawRoundRect(hue, hr, hr, fill);
        fill.setShader(null);

        // 영역 손잡이
        float x = sv.left + hsv[1] * sv.width();
        float y = sv.top + (1f - hsv[2]) * sv.height();
        fill.setColor(getColor());
        cv.drawCircle(x, y, 9 * d, fill);
        cv.drawCircle(x, y, 10 * d, ring);

        // 막대 손잡이
        float hx = hue.left + (hsv[0] / 360f) * hue.width();
        fill.setColor(pure);
        cv.drawCircle(hx, hue.centerY(), 11 * d, fill);
        cv.drawCircle(hx, hue.centerY(), 12 * d, ring);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        layoutRects();
        float x = e.getX();
        float y = e.getY();
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (y >= hue.top - 12 * d) tracking = 2;
                else tracking = 1;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                update(x, y);
                return true;
            case MotionEvent.ACTION_MOVE:
                update(x, y);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                update(x, y);
                tracking = 0;
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private void update(float x, float y) {
        if (tracking == 1) {
            hsv[1] = clamp((x - sv.left) / sv.width());
            hsv[2] = 1f - clamp((y - sv.top) / sv.height());
        } else if (tracking == 2) {
            hsv[0] = clamp((x - hue.left) / hue.width()) * 359.9f;
        } else {
            return;
        }
        invalidate();
        if (listener != null) listener.onColor(getColor());
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
