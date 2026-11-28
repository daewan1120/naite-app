// app/src/main/java/com/naite/app/ui/common/Overlay.java
package com.naite.app.ui.common;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 탭 위에 쌓이는 화면 공통 틀: 뒤로 + 제목 + 스크롤 내용
public final class Overlay {

    private Overlay() {}

    // [0] 화면 전체, [1] 내용 넣을 곳
    public static LinearLayout[] build(Context c, MainActivity activity, String title) {
        // 전체 (아래 탭으로 터치 안 새게)
        LinearLayout root = Ui.vbox(c);
        root.setBackgroundColor(Palette.BG);
        root.setClickable(true);
        root.setFocusable(true);

        // 머리: 뒤로 + 제목
        LinearLayout header = Ui.hbox(c);
        Ui.pad(header, 4, 4);
        header.addView(Ui.iconButton(c, R.drawable.ic_back, "뒤로", Palette.TEXT, v -> activity.pop()));
        android.widget.TextView t = Ui.heading(c, title);
        t.setPadding(Ui.dp(c, 4), 0, 0, 0);
        header.addView(t, Ui.lpWeight(1));
        root.addView(header);

        // 스크롤 내용
        ScrollView scroll = new ScrollView(c);
        LinearLayout content = Ui.vbox(c);
        Ui.pad(content, 20, 8);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        return new LinearLayout[]{root, content};
    }
}
