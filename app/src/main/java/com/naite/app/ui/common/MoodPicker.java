// app/src/main/java/com/naite/app/ui/common/MoodPicker.java
package com.naite.app.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.naite.app.domain.Moods;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 기분 무게 5개 (나무 단면 그림 + 글자, 누르면 바로 넘어감)
public final class MoodPicker {

    public interface OnPick {
        void onPick(int mood);
    }

    private MoodPicker() {}

    // 한 걸음 탭: 세로로 크게, 위가 가벼움 (한 줄 전체가 눌림, 높이 68dp)
    public static LinearLayout vertical(Context c, int outlinedMood, int textColor, OnPick cb) {
        LinearLayout box = Ui.vbox(c);

        for (int m = 5; m >= 1; m--) {
            final int mood = m;
            LinearLayout row = Ui.hbox(c);
            Ui.pad(row, 12, 6);

            // 단면 그림 + 이름
            row.addView(Ui.moodToken(c, m, 52, m == outlinedMood, 1f));
            TextView label = Ui.text(c, Moods.label(m), 18, textColor);
            label.setPadding(Ui.dp(c, 18), 0, 0, 0);
            if (m == outlinedMood) {
                label.setTypeface(Typeface.DEFAULT_BOLD);
            }
            row.addView(label, Ui.lpWeight(1));

            // 아까 고른 무게 표시
            if (m == outlinedMood) {
                TextView was = Ui.caption(c, "아까");
                was.setTextColor(textColor);
                was.setAlpha(0.7f);
                row.addView(was);
            }

            // 누르기
            row.setMinimumHeight(Ui.dp(c, 68));
            row.setContentDescription(Moods.label(m) + ", 5개 중 " + (6 - m) + "번째"
                    + (m == outlinedMood ? ", 아까 고른 무게" : ""));
            row.setOnClickListener(v -> cb.onPick(mood));
            Ui.ripple(row);
            Ui.add(box, row, 2);
        }

        return box;
    }

    // 가로로 작게 (하루 카드, 한 걸음 끝난 화면). 안 골랐으면 흐리게(alpha), selected는 지금 고른 무게(없으면 0)
    // 큰 글씨에서 붙지 않게 원 아래에는 양 끝 뜻풀이만 (낭독기는 원마다 이름을 읽음)
    public static LinearLayout horizontal(Context c, float alpha, int selected, OnPick cb) {
        LinearLayout box = Ui.vbox(c);

        // 원 5개
        LinearLayout row = Ui.hbox(c);
        for (int m = 5; m >= 1; m--) {
            final int mood = m;
            LinearLayout cell = Ui.vbox(c);
            cell.setGravity(Gravity.CENTER);
            boolean on = m == selected;
            View dot = Ui.moodToken(c, m, 44, on, on || selected == 0 ? (selected == 0 ? alpha : 1f) : 0.45f);
            cell.addView(dot);
            cell.setMinimumHeight(Ui.dp(c, 56));
            cell.setContentDescription(Moods.label(m) + ", 5개 중 " + (6 - m) + "번째" + (on ? ", 선택됨" : ""));
            cell.setOnClickListener(v -> cb.onPick(mood));
            Ui.ripple(cell);
            row.addView(cell, Ui.lpWeight(1));
        }
        box.addView(row);

        // 양 끝 뜻풀이
        LinearLayout legend = Ui.hbox(c);
        legend.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView light = Ui.caption(c, Moods.label(5));
        legend.addView(light, Ui.lpWeight(1));
        TextView heavy = Ui.caption(c, Moods.label(1));
        heavy.setGravity(Gravity.END);
        legend.addView(heavy, Ui.lpWeight(1));
        legend.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 6), 0);
        Ui.add(box, legend, 2);

        return box;
    }
}
