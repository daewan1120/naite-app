// app/src/main/java/com/naite/app/ui/common/Segmented.java
package com.naite.app.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 알약 모양 전환 버튼 ("이번 달 | 내 숲 | 함께 숲"). 고른 칸은 카드색 + 굵게
public class Segmented extends LinearLayout {

    public interface OnSelect {
        void onSelect(int index);
    }

    private final TextView[] items;
    private int selected;

    public Segmented(Context c, String[] labels, OnSelect cb) {
        super(c);

        // 바탕
        setOrientation(HORIZONTAL);
        setBackground(Ui.rounded(c, Palette.ACCENT_SOFT, 24));
        int p = Ui.dp(c, 3);
        setPadding(p, p, p, p);

        // 칸 만들기
        items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView t = Ui.text(c, labels[i], 15, Palette.TEXT_SUB);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(c, 42));
            t.setOnClickListener(v -> {
                if (selected == index) {
                    return;
                }
                select(index);
                cb.onSelect(index);
            });
            items[i] = t;
            addView(t, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        }

        select(0);
    }

    public void select(int index) {
        selected = index;

        // 칸마다 선택 표시
        for (int i = 0; i < items.length; i++) {
            boolean on = i == index;
            TextView t = items[i];
            t.setBackground(on ? Ui.rounded(getContext(), Palette.CARD, 21) : null);
            t.setTextColor(on ? Palette.TEXT : Palette.TEXT_SUB);
            t.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            t.setSelected(on);
            t.setContentDescription(t.getText() + (on ? ", 선택됨" : "") + ", " + (i + 1) + "/" + items.length);
            if (on) {
                t.setElevation(Ui.dp(getContext(), 1));
            } else {
                t.setElevation(0);
            }
        }
    }

    public int selected() {
        return selected;
    }
}
