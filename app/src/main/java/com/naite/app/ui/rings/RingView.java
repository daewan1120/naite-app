// app/src/main/java/com/naite/app/ui/rings/RingView.java
package com.naite.app.ui.rings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import com.naite.app.domain.Moods;
import com.naite.app.domain.Ring;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.art.Art;

import java.util.ArrayList;
import java.util.List;

// 나이테 단면 (가운데가 1일, 바깥이 마지막 날)
// 비트맵에 그려두고 기록 바뀔 때만 다시. 마지막에 나뭇결 질감 덮기
public class RingView extends View {

    public interface Listener {
        void onRingTap(int index);

        default void onPinchIn() {}
    }

    private static final int POINTS = 180;
    private static final float NOISE = 0.015f;

    // 겹 적은 달 초에도 화면을 꽉 채우지 않게 하는 최소 단위 합
    private static final float MIN_TOTAL_UNITS = 30f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint texture = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final GestureDetector taps;
    private final ScaleGestureDetector pinch;

    private List<Ring> rings = new ArrayList<>();
    private int selected = -1;
    private boolean simple;
    private float growProgress = 1f;
    private Listener listener;
    private Bitmap cache;
    private boolean dirty = true;
    private float[] outerRadii = new float[0];
    private float pinchScale = 1f;
    private boolean pinchFired;

    public RingView(Context context) {
        super(context);
        stroke.setStyle(Paint.Style.STROKE);

        // 탭
        taps = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                handleTap(e.getX(), e.getY());
                return true;
            }
        });

        // 핀치 (오므리면 숲으로)
        pinch = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector d) {
                pinchScale = 1f;
                pinchFired = false;
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector d) {
                pinchScale *= d.getScaleFactor();
                if (!pinchFired && pinchScale < 0.75f && listener != null) {
                    pinchFired = true;
                    listener.onPinchIn();
                }
                return true;
            }
        });
    }

    // 함께 숲 미니 나이테: 노이즈 없이 단순하게
    public void setSimple(boolean simple) {
        this.simple = simple;
        dirty = true;
        invalidate();
    }

    public void setRings(List<Ring> rings) {
        this.rings = new ArrayList<>(rings);
        dirty = true;
        updateDescription();
        invalidate();
    }

    public void setSelected(int index) {
        selected = index;
        dirty = true;
        invalidate();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    // 겹 자라기: 마지막 겹이 0 → 1로 퍼짐
    public void setGrowProgress(float p) {
        growProgress = Math.max(0f, Math.min(1f, p));
        if (growProgress >= 1f) {
            dirty = true;
        }
        invalidate();
    }

    private void updateDescription() {
        if (rings.isEmpty()) {
            setContentDescription("아직 겹이 없는 나이테");
            return;
        }

        Ring last = rings.get(rings.size() - 1);
        setContentDescription(rings.get(0).date.getMonthValue() + "월의 나이테, " + rings.size()
                + "겹. 마지막 날은 " + Moods.label(last.mood));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        dirty = true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }

        // 움직이는 동안은 바로 그림
        if (growProgress < 1f) {
            drawRings(canvas, w, h);
            return;
        }

        // 바뀌었으면 비트맵에 다시 그리기
        if (dirty || cache == null || cache.getWidth() != w || cache.getHeight() != h) {
            if (cache == null || cache.getWidth() != w || cache.getHeight() != h) {
                cache = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            }
            cache.eraseColor(0);
            drawRings(new Canvas(cache), w, h);
            dirty = false;
        }

        canvas.drawBitmap(cache, 0, 0, null);
    }

    private void drawRings(Canvas c, int w, int h) {
        float cx = w / 2f;
        float cy = h / 2f;
        float maxR = Math.min(w, h) / 2f - Ui.dp(getContext(), 4);
        float bark = Ui.dp(getContext(), simple ? 3 : 6);
        float core = Ui.dp(getContext(), simple ? 2 : 5);
        int n = rings.size();

        // 두께 단위 → 픽셀
        float total = 0;
        for (int i = 0; i < n; i++) {
            total += units(i);
        }
        float unit = (maxR - bark - core) / Math.max(total, simple ? total : MIN_TOTAL_UNITS);
        if (n == 0 || total == 0) {
            unit = 0;
        }

        // 겹마다 바깥 반지름
        outerRadii = new float[n];
        float r = core;
        for (int i = 0; i < n; i++) {
            r += units(i) * unit;
            outerRadii[i] = r;
        }

        // 수피
        fill.setColor(Palette.BARK);
        c.drawPath(contour(cx, cy, r + bark, n), fill);

        // 바깥 겹부터 안쪽으로 덮어 그리기
        for (int i = n - 1; i >= 0; i--) {
            Ring ring = rings.get(i);

            // 같은 무게라도 밝기 ±3%
            float factor = 1f + 0.03f * pseudo(i);
            fill.setColor(Palette.shade(Palette.mood(ring.mood), factor));
            Path p = contour(cx, cy, outerRadii[i], i);
            c.drawPath(p, fill);

            // 겹 경계선
            stroke.setColor(Palette.withAlpha(Palette.BARK, 0.16f));
            stroke.setStrokeWidth(Ui.dp(getContext(), 0.5f));
            c.drawPath(p, stroke);
        }

        // 밝은 결
        for (int i = 0; i < n; i++) {
            if (!rings.get(i).bright) {
                continue;
            }

            float inner = i == 0 ? core : outerRadii[i - 1];
            stroke.setColor(Palette.GRAIN);
            stroke.setStrokeWidth(Ui.dp(getContext(), simple ? 0.8f : 1.2f));
            c.drawPath(contour(cx, cy, (inner + outerRadii[i]) / 2f, i), stroke);
        }

        // 심
        fill.setColor(Palette.BARK);
        c.drawCircle(cx, cy, core, fill);

        // 나뭇결 질감 (투명 바탕 위 진한 결이라 그냥 덧칠, MULTIPLY는 색이 지워져서 안 씀)
        android.graphics.Bitmap grain = Art.grain(getContext());
        if (grain != null && n > 0) {
            float gr = r + bark;
            c.save();
            c.clipPath(contour(cx, cy, gr, n));
            texture.setAlpha(simple ? 110 : 170);
            c.drawBitmap(grain, null, new RectF(cx - gr, cy - gr, cx + gr, cy + gr), texture);
            c.restore();
        }

        // 선택한 날
        if (selected >= 0 && selected < n) {
            Path sel = contour(cx, cy, outerRadii[selected], selected);
            stroke.setColor(Palette.withAlpha(Palette.BARK, 0.55f));
            stroke.setStrokeWidth(Ui.dp(getContext(), 5));
            c.drawPath(sel, stroke);
            stroke.setColor(Palette.WHITE);
            stroke.setStrokeWidth(Ui.dp(getContext(), 2.5f));
            c.drawPath(sel, stroke);
        }
    }

    // 겹 두께 (마지막 겹은 자라는 만큼)
    private float units(int i) {
        float t = rings.get(i).thickness;
        return i == rings.size() - 1 ? t * growProgress : t;
    }

    // r(θ) = r₀ × (1 + 0.015 × noise(θ)). 이웃한 겹은 비슷한 시드로 결이 같이 흐르게
    private Path contour(float cx, float cy, float r, int seed) {
        Path p = new Path();
        for (int k = 0; k <= POINTS; k++) {
            double th = 2 * Math.PI * k / POINTS;
            float rr = simple ? r : r * (1 + NOISE * noise(th, seed));
            float x = cx + (float) (rr * Math.cos(th));
            float y = cy + (float) (rr * Math.sin(th));
            if (k == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.close();
        return p;
    }

    private static float noise(double th, int seed) {
        return (float) (0.55 * Math.sin(3 * th + seed * 0.35 + 1.3)
                + 0.30 * Math.sin(5 * th + seed * 0.21 + 0.4)
                + 0.15 * Math.sin(9 * th + seed * 0.5));
    }

    // -1 ~ 1 사이 고정된 값
    private static float pseudo(int i) {
        double v = Math.sin(i * 12.9898 + 78.233) * 43758.5453;
        return (float) ((v - Math.floor(v)) * 2 - 1);
    }

    private void handleTap(float x, float y) {
        if (listener == null || outerRadii.length == 0) {
            return;
        }

        // 가운데서 거리 → 겹
        float d = (float) Math.hypot(x - getWidth() / 2f, y - getHeight() / 2f);
        for (int i = 0; i < outerRadii.length; i++) {
            if (d <= outerRadii[i]) {
                listener.onRingTap(i);
                return;
            }
        }

        // 바깥 살짝 밖은 마지막 겹으로
        if (d <= outerRadii[outerRadii.length - 1] + Ui.dp(getContext(), 8)) {
            listener.onRingTap(outerRadii.length - 1);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (listener == null) {
            return super.onTouchEvent(event);
        }

        pinch.onTouchEvent(event);
        if (!pinch.isInProgress()) {
            taps.onTouchEvent(event);
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
