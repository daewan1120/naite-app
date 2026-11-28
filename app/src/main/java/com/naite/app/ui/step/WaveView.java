// app/src/main/java/com/naite/app/ui/step/WaveView.java
package com.naite.app.ui.step;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 파도 두 겹이 8초에 한 번 오르내림 (움직임 줄이기면 멈춘 파도)
public class WaveView extends View {
    private static final long CYCLE = 8_000;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean still;
    private final long startedAt = SystemClock.uptimeMillis();

    public WaveView(Context context) {
        super(context);
        still = Ui.reduceMotion(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();

        // 지금 위상
        double phase = still ? 0 : 2 * Math.PI * ((SystemClock.uptimeMillis() - startedAt) % CYCLE) / CYCLE;

        // 파도 두 겹
        drawWave(c, w, h, phase, 0.45f, Palette.withAlpha(Palette.WATER, 0.35f));
        drawWave(c, w, h, phase + Math.PI / 2, 0.6f, Palette.withAlpha(Palette.WATER_MID, 0.45f));

        if (!still) {
            postInvalidateOnAnimation();
        }
    }

    private void drawWave(Canvas c, float w, float h, double phase, float level, int color) {
        Path p = new Path();
        float base = h * (1 - level) + (float) Math.sin(phase) * h * 0.08f;

        // 사인 곡선
        p.moveTo(0, h);
        for (int x = 0; x <= w; x += 8) {
            float y = base + (float) Math.sin(x / w * 2 * Math.PI * 1.5 + phase) * h * 0.06f;
            p.lineTo(x, y);
        }
        p.lineTo(w, h);
        p.close();

        paint.setColor(color);
        c.drawPath(p, paint);
    }
}
