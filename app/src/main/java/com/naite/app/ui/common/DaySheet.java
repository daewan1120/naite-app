// app/src/main/java/com/naite/app/ui/common/DaySheet.java
package com.naite.app.ui.common;

import android.content.Context;
import android.widget.ScrollView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.naite.app.Graph;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 하루카드를 아래에서 올라오는 시트로 (하루 탭 이번 주 줄)
public final class DaySheet {

    private DaySheet() {}

    public static void show(Context c, String dayKey, Runnable onDismiss) {
        BottomSheetDialog sheet = new BottomSheetDialog(c);

        // 하루카드
        DayCardView card = new DayCardView(c);
        Ui.pad(card, 24, 20);
        boolean today = dayKey.equals(Graph.todayKey());
        card.bind(dayKey, today, true);
        ScrollView scroll = new ScrollView(c);
        scroll.setBackgroundColor(Palette.CARD);
        scroll.addView(card);

        // 위쪽 손잡이 (끌어서 닫기, 낭독기에서는 "닫기" 버튼)
        android.widget.LinearLayout wrap = Ui.vbox(c);
        wrap.setBackgroundColor(Palette.CARD);
        wrap.addView(new com.google.android.material.bottomsheet.BottomSheetDragHandleView(c),
                Ui.lp(Ui.MATCH, Ui.WRAP));
        wrap.addView(scroll, Ui.lp(Ui.MATCH, Ui.WRAP));
        sheet.setContentView(wrap);

        // 기록 바뀌면 다시 그리기
        Runnable rebind = () -> card.bind(dayKey, today, true);
        Graph.repo().addListener(rebind);
        sheet.setOnDismissListener(d -> {
            Graph.repo().removeListener(rebind);
            if (onDismiss != null) {
                onDismiss.run();
            }
        });

        // 바로 다 펼치기
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }
}
