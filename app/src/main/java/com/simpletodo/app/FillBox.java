package com.simpletodo.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * 날짜별 달성률을 보여주는 네모 칸.
 * 완료한 만큼 아래에서부터 검은색으로 차오른다.
 */
public class FillBox extends View {
    private float fraction;
    private int total;
    private boolean past;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public FillBox(Context c) {
        super(c);
    }

    public void set(int done, int total, boolean past) {
        this.total = total;
        this.fraction = total == 0 ? 0f : (float) done / total;
        this.past = past;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        rect.set(0, 0, getWidth(), getHeight());
        draw(canvas, rect, fraction, total, past, getResources().getDisplayMetrics().density, paint);
    }

    /** 위젯 비트맵에서도 같은 모양을 그리기 위한 공용 함수 */
    public static void draw(Canvas cv, RectF box, float fraction, int total, boolean past, float density, Paint p) {
        float rad = Math.min(box.width(), box.height()) * 0.28f;
        p.setShader(null);
        if (fraction > 0f) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.LIGHT);
            cv.drawRoundRect(box, rad, rad, p);
            cv.save();
            cv.clipRect(box.left, box.bottom - box.height() * fraction, box.right, box.bottom);
            p.setColor(Ui.BLACK);
            cv.drawRoundRect(box, rad, rad, p);
            cv.restore();
            if (fraction >= 1f) {
                // 다 끝낸 날은 흰 체크 표시
                Path check = new Path();
                float w = box.width(), h = box.height();
                check.moveTo(box.left + w * 0.27f, box.top + h * 0.52f);
                check.lineTo(box.left + w * 0.44f, box.top + h * 0.68f);
                check.lineTo(box.left + w * 0.74f, box.top + h * 0.35f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.5f * density, w * 0.09f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(Ui.WHITE);
                cv.drawPath(check, p);
            }
        } else if (total > 0 && past) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFE2E2E2);
            cv.drawRoundRect(box, rad, rad, p);
        } else {
            float sw = 1.5f * density;
            RectF in = new RectF(box);
            in.inset(sw / 2f, sw / 2f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(sw);
            p.setColor(0xFFD0D0D0);
            cv.drawRoundRect(in, rad, rad, p);
            if (total > 0) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Ui.GRAY);
                p.setTextSize(Math.min(box.height() * 0.42f, 12f * density));
                p.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fm = p.getFontMetrics();
                float y = box.centerY() - (fm.ascent + fm.descent) / 2f;
                cv.drawText(String.valueOf(total), box.centerX(), y, p);
            }
        }
    }
}
