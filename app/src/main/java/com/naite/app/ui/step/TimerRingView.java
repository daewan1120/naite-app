// app/src/main/java/com/naite/app/ui/step/TimerRingView.java
package com.naite.app.ui.step;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 원형 타이머 (끝나도 소리 없이 원만 채워짐)
public class TimerRingView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private float progress;

    public TimerRingView(Context context) {
        super(context);
        float sw = Ui.dp(context, 6);

        // 바탕 원
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(sw);
        track.setColor(Palette.LINE);

        // 채워지는 호
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(sw);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(Palette.MOOD[3]);
    }

    public void setProgress(float p) {
        progress = Math.max(0, Math.min(1, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        // 가운데 정사각형
        float pad = track.getStrokeWidth();
        float s = Math.min(getWidth(), getHeight());
        box.set(
                (getWidth() - s) / 2 + pad,
                (getHeight() - s) / 2 + pad,
                (getWidth() + s) / 2 - pad,
                (getHeight() + s) / 2 - pad
        );

        // 원 + 진행
        c.drawOval(box, track);
        c.drawArc(box, -90, 360 * progress, false, arc);
    }
}
