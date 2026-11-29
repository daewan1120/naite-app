// app/src/main/java/com/naite/app/ui/rings/ForestView.java
package com.naite.app.ui.rings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.art.Art;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// 내 숲: 달마다 한 그루, 언덕 위에 (오래된 달이 왼쪽)
public class ForestView extends View {

    public interface Listener {
        void onTreeTap(YearMonth month);
    }

    public static final class Tree {
        final YearMonth month;
        final TreeState state;
        final boolean growing;

        public Tree(YearMonth month, TreeState state, boolean growing) {
            this.month = month;
            this.state = state;
            this.growing = growing;
        }
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<Tree> trees = new ArrayList<>();
    private Listener listener;
    private float slot;
    private float treeSize;

    public ForestView(Context context) {
        super(context);
        label.setColor(Palette.TEXT_SUB);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTextSize(Ui.sp(context, 15));
    }

    public void setTrees(List<Tree> trees) {
        this.trees = new ArrayList<>(trees);
        setContentDescription("내 숲, 나무 " + trees.size() + "그루");
        invalidate();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        paint.setAlpha(255);

        // 언덕 (아래쪽에 깔고 나무 밑동이 앞 언덕 위에 오게)
        Bitmap hills = Art.hills(getContext());
        if (hills != null) {
            float hh = w * hills.getHeight() / (float) hills.getWidth();
            c.drawBitmap(hills, null, new RectF(0, h - hh * 1.05f, w, h + hh * 0.05f), paint);
        } else {
            paint.setColor(Palette.HILL_BACK);
            c.drawOval(new RectF(-w * 0.2f, h * 0.55f, w * 1.2f, h * 1.3f), paint);
        }

        // 나무 칸 크기
        int n = Math.max(trees.size(), 1);
        slot = w / Math.max(n, 3);
        treeSize = Math.min(slot * 1.1f, Ui.dp(getContext(), 120));
        float startX = (w - slot * trees.size()) / 2f;

        // 달 이름은 흙 아래 (큰 글씨에서도 안 겹치게 글자 높이만큼 비움)
        float soil = treeSize * 30f / 300f;
        float labelH = label.getFontSpacing();
        float baseY = Math.min(h * 0.78f, h - soil - labelH - Ui.dp(getContext(), 6));

        // 나무 + 달 이름
        for (int i = 0; i < trees.size(); i++) {
            Tree t = trees.get(i);
            float cx = startX + slot * (i + 0.5f);

            // 그림판 기준점 (150, 270)이 언덕 위에 오게
            c.save();
            c.translate(cx - treeSize / 2f, baseY - treeSize * 270f / 300f);
            c.scale(treeSize / 300f, treeSize / 300f);
            TreeView.draw(getContext(), c, paint, t.state, t.growing ? 0.5f : 1f, 2);
            c.restore();

            c.drawText(t.month.getMonthValue() + "월", cx, baseY + soil + labelH * 0.85f, label);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (listener == null || trees.isEmpty()) {
            return super.onTouchEvent(e);
        }

        // 손 뗀 곳의 나무
        if (e.getAction() == MotionEvent.ACTION_UP) {
            float startX = (getWidth() - slot * trees.size()) / 2f;
            int i = (int) ((e.getX() - startX) / slot);
            if (i >= 0 && i < trees.size()) {
                listener.onTreeTap(trees.get(i).month);
            }
            performClick();
        }

        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
