// app/src/main/java/com/naite/app/ui/rings/TreeView.java
package com.naite.app.ui.rings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.art.Art;

// 나무 옆모습 (그림판 300 × 300, 기준점 150, 270)
// 쌓는 순서: 흙 → 물 흔적 / 눈 → 꽃 → 나무 → 새 → 빛나는 겹
public class TreeView extends View {
    private static final float[] TRUNK_W = {10, 14, 18, 22, 26};
    private static final float[] TRUNK_H = {70, 85, 95, 105, 115};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private TreeState state = new TreeState(1, TreeState.Soil.BASE, false);
    private boolean seedling;

    public TreeView(Context context) {
        super(context);
    }

    public void setState(TreeState state) {
        this.state = state;
        this.seedling = false;
        setContentDescription(describe(state));
        invalidate();
    }

    // 첫 실행의 막 돋아난 새싹
    public void setSeedling() {
        this.seedling = true;
        setContentDescription("막 돋아난 새싹");
        invalidate();
    }

    // 낭독기용 설명
    private static String describe(TreeState s) {
        StringBuilder b = new StringBuilder("오늘의 나무");
        if (s.glow) {
            b.append(", 오늘 한 겹이 자랐어요");
        }
        if (s.soil == TreeState.Soil.WET || s.soil == TreeState.Soil.BURIED_WET) {
            b.append(", 오늘 물을 받았어요");
        }
        if (s.soil == TreeState.Soil.BURIED || s.soil == TreeState.Soil.BURIED_WET) {
            b.append(", 흙에 내려놓은 게 있어요");
        }
        if (s.birds > 0) {
            b.append(", 새 ").append(s.birds).append("마리가 앉아 있어요");
        }
        if (s.flowers > 0) {
            b.append(", 흙에 꽃 ").append(s.flowers).append("송이");
        }
        return b.toString();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }

        // 그림 있는 부분(수관 꼭대기 ~ 흙 밑)만 꽉 차게, 흙 너비(240)는 화면 폭 80%까지
        float top = seedling ? 200 : contentTop(state);
        float scale = Math.min(h / (298 - top), 0.8f * w / 240f);
        float size = 300 * scale;

        canvas.save();
        canvas.translate((w - size) / 2f, h - 298 * scale);
        canvas.scale(scale, scale);

        // 새싹 / 나무
        if (seedling) {
            drawLayer(canvas, paint, Art.soil(getContext(), false, 1), 1f);
            drawLayer(canvas, paint, Art.seedling(getContext()), 1f);
        } else {
            draw(getContext(), canvas, paint, state, 1f, size < 500 ? 2 : 1);
        }

        canvas.restore();
    }

    private static final float[] LEAF_D = {120, 160, 200};

    // 그림판에서 그림이 시작되는 높이 (수관 꼭대기 + 여유)
    static float contentTop(TreeState s) {
        int i = Math.max(0, Math.min(4, s.trunkStage - 1));
        float trunkTop = 270 - TRUNK_H[i];
        float d = LEAF_D[Math.max(0, Math.min(2, s.leafSize - 1))];
        float crownTop = trunkTop - d * 0.22f - d * (s.season == TreeState.Season.WINTER ? 0.5f : 0.42f);
        return Math.max(0, crownTop - (s.birds > 0 ? 26 : 10));
    }

    // 300 × 300 그림판에 나무 하나 (숲에서도 같이 씀)
    static void draw(Context ctx, Canvas c, Paint p, TreeState s, float alpha, int sample) {
        boolean buried = s.soil == TreeState.Soil.BURIED || s.soil == TreeState.Soil.BURIED_WET;
        boolean wet = s.soil == TreeState.Soil.WET || s.soil == TreeState.Soil.BURIED_WET;

        // 흙 / 물 흔적 / 눈
        drawLayer(c, p, Art.soil(ctx, buried, sample), alpha);
        if (wet) {
            drawLayer(c, p, Art.wet(ctx, sample), alpha);
        }
        if (s.season == TreeState.Season.WINTER) {
            drawLayer(c, p, Art.snow(ctx, sample), alpha);
        }

        // 흙에 핀 꽃 (한 걸음 쌓인 만큼)
        Bitmap flower = s.flowers > 0 ? Art.flower(ctx) : null;
        for (int k = 0; k < Math.min(s.flowers, FLOWER_SPOTS.length); k++) {
            float fx = FLOWER_SPOTS[k][0];
            float fy = FLOWER_SPOTS[k][1];
            float fs = 17;
            drawAt(c, p, flower, new RectF(fx - fs / 2, fy - fs, fx + fs / 2, fy), alpha, false);
        }

        // 나무
        drawLayer(c, p, Art.tree(ctx, s.season, s.trunkStage, sample), alpha);

        // 나무에 앉은 새 (밝은 결 쌓인 만큼)
        if (s.birds > 0) {
            Bitmap bird = Art.bird(ctx);
            float d = LEAF_D[Math.max(0, Math.min(2, s.leafSize - 1))];
            float top = contentTop(s) + 26;
            float bs = 34;

            // 첫 번째 새
            float bx = 150 + d * 0.2f;
            float by = top + d * 0.1f;
            drawAt(c, p, bird, new RectF(bx - bs / 2, by - bs, bx + bs / 2, by), alpha, false);

            // 두 번째 새 (좌우 뒤집어서)
            if (s.birds > 1) {
                float b2x = 150 - d * 0.3f;
                float b2y = top + d * 0.26f;
                drawAt(c, p, bird, new RectF(b2x - bs / 2, b2y - bs, b2x + bs / 2, b2y), alpha, true);
            }
        }

        // 빛나는 겹: 줄기 위 가로로 긴 둥근 띠 (가장자리는 번지게)
        if (s.glow) {
            int i = Math.max(0, Math.min(4, s.trunkStage - 1));
            float w = TRUNK_W[i] * 1.35f;
            float gy = 270 - TRUNK_H[i] * 0.42f;
            float gw = Math.max(16, w * 0.95f);

            // 번지는 바깥
            p.setStyle(Paint.Style.FILL);
            p.setColor(Palette.GLOW);
            p.setAlpha(Math.round(110 * alpha));
            c.drawRoundRect(new RectF(150 - gw / 2 - 3, gy - 5, 150 + gw / 2 + 3, gy + 5), 5, 5, p);

            // 밝은 안쪽
            p.setColor(Palette.GRAIN);
            p.setAlpha(Math.round(255 * alpha));
            c.drawRoundRect(new RectF(150 - gw / 2, gy - 2.6f, 150 + gw / 2, gy + 2.6f), 2.6f, 2.6f, p);
        }
    }

    private static final RectF BOARD = new RectF(0, 0, 300, 300);

    // 꽃 자리 (그림판 단위, 꽃 밑동)
    private static final float[][] FLOWER_SPOTS = {{78, 268}, {222, 266}, {108, 276}, {196, 277}, {58, 274}};

    private static void drawAt(Canvas c, Paint p, Bitmap b, RectF r, float alpha, boolean mirror) {
        if (b == null) {
            return;
        }

        p.setAlpha(Math.round(255 * alpha));
        if (mirror) {
            c.save();
            c.scale(-1, 1, r.centerX(), r.centerY());
            c.drawBitmap(b, null, r, p);
            c.restore();
        } else {
            c.drawBitmap(b, null, r, p);
        }
        p.setAlpha(255);
    }

    // 위젯용: 나무 그림을 size × size 비트맵으로 (그림 있는 부분만 꽉 차게)
    public static Bitmap render(Context ctx, TreeState s, int size) {
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        // 크기 맞추기
        float top = contentTop(s);
        float scale = Math.min(size / (298 - top), size / 244f);
        float board = 300 * scale;
        c.translate((size - board) / 2f, size - 298 * scale);
        c.scale(scale, scale);

        draw(ctx, c, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), s, 1f, 2);
        return out;
    }

    private static void drawLayer(Canvas c, Paint p, Bitmap b, float alpha) {
        if (b == null) {
            return;
        }

        p.setAlpha(Math.round(255 * alpha));
        c.drawBitmap(b, null, BOARD, p);
        p.setAlpha(255);
    }
}
