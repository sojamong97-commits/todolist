package com.simpletodo.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * 날짜 칸 아이콘.
 * - 할 일을 체크하면 체크한 카테고리 색으로 칠해지고, 여러 카테고리면 색이 섞여 보인다.
 * - 가운데 숫자는 남은 할 일 수, 다 끝내면 흰 체크.
 */
public class FillBox extends View {
    private Store.DayStat stat = new Store.DayStat();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public static final int EMPTY = 0xFFE3E6E9;

    public FillBox(Context c) {
        super(c);
    }

    public void set(Store.DayStat s) {
        stat = s;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        rect.set(0, 0, getWidth(), getHeight());
        draw(canvas, rect, stat, getResources().getDisplayMetrics().density, paint);
    }

    /** 위젯 비트맵에서도 같은 모양을 그리기 위한 공용 함수 */
    public static void draw(Canvas cv, RectF box, Store.DayStat st, float density, Paint p) {
        float size = Math.min(box.width(), box.height());
        float rad = size * 0.32f;
        p.setShader(null);
        p.setAlpha(255);
        p.setStyle(Paint.Style.FILL);

        int n = st.colors.length;
        if (n == 0) {
            p.setColor(EMPTY);
            cv.drawRoundRect(box, rad, rad, p);
        } else {
            // 첫 색으로 바탕을 칠하고, 나머지 색은 모서리에서 번지는 원으로 겹쳐 섞인 느낌을 낸다
            Path clip = new Path();
            clip.addRoundRect(box, rad, rad, Path.Direction.CW);
            cv.save();
            cv.clipPath(clip);
            p.setColor(st.colors[0]);
            cv.drawRect(box, p);
            float[][] spots = spots(n);
            for (int i = 1; i < n && i < spots.length; i++) {
                p.setColor(st.colors[i]);
                p.setAlpha(225);
                cv.drawCircle(box.left + box.width() * spots[i][0], box.top + box.height() * spots[i][1],
                        size * spots[i][2], p);
            }
            cv.restore();
            p.setAlpha(255);
        }

        int left = st.total - st.done;
        if (st.total > 0 && left == 0) {
            Path check = new Path();
            float w = box.width(), h = box.height();
            check.moveTo(box.left + w * 0.27f, box.top + h * 0.52f);
            check.lineTo(box.left + w * 0.44f, box.top + h * 0.68f);
            check.lineTo(box.left + w * 0.74f, box.top + h * 0.35f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.5f * density, w * 0.1f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(Ui.WHITE);
            cv.drawPath(check, p);
        } else if (left > 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(n == 0 ? Ui.GRAY : Ui.WHITE);
            p.setFakeBoldText(true);
            p.setTextSize(Math.min(size * 0.48f, 13f * density));
            p.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = p.getFontMetrics();
            float y = box.centerY() - (fm.ascent + fm.descent) / 2f;
            cv.drawText(String.valueOf(left), box.centerX(), y, p);
            p.setFakeBoldText(false);
        }
    }

    /** 색 개수별 원 위치 {x비율, y비율, 반지름비율}. 0번은 바탕색이라 쓰지 않음 */
    private static float[][] spots(int n) {
        if (n == 2) return new float[][]{{0, 0, 0}, {0.5f, 1.0f, 0.62f}};
        if (n == 3) return new float[][]{{0, 0, 0}, {1.0f, 0.15f, 0.55f}, {0.75f, 1.0f, 0.55f}};
        return new float[][]{{0, 0, 0}, {1.0f, 0.0f, 0.52f}, {1.0f, 1.0f, 0.52f}, {0.0f, 1.0f, 0.52f}, {0.5f, 0.5f, 0.3f}};
    }
}
