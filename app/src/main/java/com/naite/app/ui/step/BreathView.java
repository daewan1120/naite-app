// app/src/main/java/com/naite/app/ui/step/BreathView.java
package com.naite.app.ui.step;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 숨쉬기 원: 4초 커지고 6초 작아짐 (움직임 줄이기면 크기 그대로, 글자만 바뀜)
public class BreathView extends View {
    private static final long CYCLE = 10_000;
    private static final long IN = 4_000;

    private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean still;
    private long startedAt;
    private boolean running;

    public BreathView(Context context) {
        super(context);
        still = Ui.reduceMotion(context);
        text.setColor(Palette.HEAVY_TEXT);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTextSize(Ui.sp(context, 20));
    }

    public void start() {
        startedAt = SystemClock.uptimeMillis();
        running = true;
        invalidate();
    }

    public void stop() {
        running = false;
    }

    public long elapsed() {
        return running ? SystemClock.uptimeMillis() - startedAt : 0;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        running = false;
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float max = Math.min(cx, cy) * 0.95f;
        float min = max * 0.45f;

        // 들이쉬기 / 내쉬기 진행
        long t = running ? (SystemClock.uptimeMillis() - startedAt) % CYCLE : 0;
        boolean breathingIn = t < IN;
        float f;
        if (still) {
            f = 0.7f;
        } else if (breathingIn) {
            f = ease(t / (float) IN);
        } else {
            f = 1f - ease((t - IN) / (float) (CYCLE - IN));
        }

        // 원 두 개
        float r = min + (max - min) * f;
        circle.setColor(Palette.withAlpha(Palette.MOOD[4], 0.35f));
        c.drawCircle(cx, cy, r, circle);
        circle.setColor(Palette.withAlpha(Palette.MOOD[5], 0.6f));
        c.drawCircle(cx, cy, r * 0.7f, circle);

        // 글자
        c.drawText(breathingIn ? "들이쉬고" : "내쉬고", cx, cy + text.getTextSize() / 3, text);

        if (running) {
            postInvalidateOnAnimation();
        }
    }

    private static float ease(float x) {
        return (float) (0.5 - 0.5 * Math.cos(Math.PI * x));
    }
}
