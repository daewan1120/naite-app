// app/src/main/java/com/naite/app/ui/common/CrisisLine.java
package com.naite.app.ui.common;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.TextView;

import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 109 한 줄 (팝업·진동·소리 없이 조용히). 누르면 전화 앱에 번호만 입력 (바로 안 걸음)
public final class CrisisLine {

    private CrisisLine() {}

    public static TextView build(Context c, int color) {
        // 한 줄
        TextView t = Ui.text(c, "지금 많이 힘들면 109에 전화할 수 있어요 · 24시간, 무료", 14, color);
        Ui.pad(t, 0, 8);
        t.setMinHeight(Ui.dp(c, 44));
        t.setContentDescription("지금 많이 힘들면 109에 전화할 수 있어요. 24시간, 무료. 누르면 전화 앱에 번호가 입력돼요");

        // 누르면 전화 앱
        t.setOnClickListener(v -> {
            try {
                c.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:109")));
            } catch (ActivityNotFoundException ignored) {
                // 전화 앱 없는 기기: 번호가 글자로 보이니 그대로 둠
            }
        });

        return t;
    }

    public static TextView build(Context c) {
        return build(c, Palette.ACCENT);
    }
}
