package com.simpletodo.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 할 일 체크 상자. 완료하면 카테고리 색으로 채워지고 흰 체크가 생긴다. */
public class CheckMark extends View {
    private boolean done;
    private boolean dashed;
    private int color = Ui.BLACK;
    private float sizeDp = 22f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    public CheckMark(Context c) {
        super(c);
    }

    public void set(boolean done, int color) {
        this.done = done;
        this.color = color;
        invalidate();
    }

    public void setSizeDp(float dp) {
        sizeDp = dp;
        invalidate();
    }

    /** 입력 중이거나 '탭해서 추가'용 흐린 상자 */
    public void setDashed(boolean dashed) {
        this.dashed = dashed;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        float d = getResources().getDisplayMetrics().density;
        float size = sizeDp * d;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        rect.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        float r = size * 0.27f;
        if (done) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            cv.drawRoundRect(rect, r, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(size * 0.11f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Ui.WHITE);
            path.reset();
            path.moveTo(rect.left + size * 0.26f, rect.top + size * 0.52f);
            path.lineTo(rect.left + size * 0.44f, rect.top + size * 0.69f);
            path.lineTo(rect.left + size * 0.75f, rect.top + size * 0.34f);
            cv.drawPath(path, paint);
        } else {
            // 체크 전: 연한 회색 상자 (입력칸·탭해서 추가는 더 연하게)
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(dashed ? 0xFFEDEFF1 : FillBox.EMPTY);
            cv.drawRoundRect(rect, r, r, paint);
        }
    }
}
