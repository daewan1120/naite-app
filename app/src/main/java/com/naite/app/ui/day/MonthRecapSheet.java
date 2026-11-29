// app/src/main/java/com/naite/app/ui/day/MonthRecapSheet.java
package com.naite.app.ui.day;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.domain.MonthSummary;
import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.rings.RingView;
import com.naite.app.ui.rings.TreeView;

import java.time.YearMonth;

// 매달 첫 실행: "11월의 나무를 숲에 심었어요" + 그 달 요약
// 한 달에 한 번, 지난 달 기록 있을 때만. 숫자는 사실로만
public final class MonthRecapSheet {
    private static final String KEY = "recap_shown_month";

    private MonthRecapSheet() {}

    public static void maybeShow(FragmentActivity activity) {
        // 이번 달 이미 보여줬으면 끝
        YearMonth now = YearMonth.from(Graph.today());
        if (now.toString().equals(Graph.prefs().getString(KEY, null))) {
            return;
        }

        // 지난 달 요약 + 보여줬다고 표시
        YearMonth last = now.minusMonths(1);
        MonthSummary sum = MonthSummary.of(last, Graph.today(), Graph.repo());
        Graph.prefs().edit().putString(KEY, now.toString()).apply();

        // 기록 없으면 안 보여줌
        if (sum.recordedDays == 0) {
            return;
        }

        show(activity, sum);
    }

    public static void show(FragmentActivity activity, MonthSummary sum) {
        Context c = activity;
        BottomSheetDialog sheet = new BottomSheetDialog(c);
        LinearLayout box = Ui.vbox(c);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackgroundColor(Palette.CARD);
        Ui.pad(box, 24, 20);

        // 제목
        int m = sum.month.getMonthValue();
        TextView title = Ui.title(c, m + "월 정리");
        title.setGravity(Gravity.CENTER);
        box.addView(title, Ui.lp(Ui.MATCH, Ui.WRAP));
        TextView sub = Ui.sub(c, m + "월 나무가 내 숲에 추가됐어요.");
        sub.setGravity(Gravity.CENTER);
        Ui.add(box, sub, 4);

        // 나무 + 그 달 나이테 나란히
        LinearLayout pair = Ui.hbox(c);
        pair.setGravity(Gravity.CENTER);
        TreeView tree = new TreeView(c);
        tree.setState(new TreeState(
                5,
                TreeState.Soil.BASE,
                false,
                TreeState.seasonOf(sum.month.getMonth()),
                TreeState.birdsFor(sum.brightDays),
                TreeState.flowersFor(sum.steps)
        ));
        pair.addView(tree, Ui.lp(Ui.dp(c, 150), Ui.dp(c, 150)));
        RingView ring = new RingView(c);
        ring.setRings(sum.rings);
        FrameLayout ringBox = new FrameLayout(c);
        ringBox.addView(ring, new FrameLayout.LayoutParams(Ui.dp(c, 120), Ui.dp(c, 120), Gravity.CENTER));
        pair.addView(ringBox, Ui.lp(Ui.dp(c, 150), Ui.dp(c, 150)));
        Ui.add(box, pair, 12);

        // 숫자 (사실만)
        LinearLayout facts = Ui.vbox(c);
        facts.setBackground(Ui.rounded(c, Palette.BG, 18));
        Ui.pad(facts, 18, 14);
        facts.addView(fact(c, "기록한 날", sum.recordedDays + "일"));
        if (sum.stepDays > 0) {
            Ui.add(facts, fact(c, "한 걸음을 한 날", sum.stepDays + "일"), 6);
        }
        if (sum.brightDays > 0) {
            Ui.add(facts, fact(c, "한 걸음 뒤 기분이 가벼워진 날", sum.brightDays + "일"), 6);
        }
        Ui.add(box, facts, 16);
        facts.getLayoutParams().width = Ui.MATCH;

        // 잘 맞았던 한 걸음
        if (!sum.goodSteps.isEmpty()) {
            TextView h = Ui.label(c, "나한테 잘 맞았던 한 걸음");
            Ui.add(box, h, 16);
            h.getLayoutParams().width = Ui.MATCH;
            for (String s : sum.goodSteps) {
                TextView t = Ui.body(c, "· " + s);
                Ui.add(box, t, 4);
                t.getLayoutParams().width = Ui.MATCH;
            }
        }

        // 무거운 날 감정
        String emo = sum.heavyEmotionLine();
        if (emo != null) {
            TextView t = Ui.sub(c, emo);
            Ui.add(box, t, 12);
            t.getLayoutParams().width = Ui.MATCH;
        }

        // 닫기 / 숲 보러 가기
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        row.addView(Ui.secondary(c, "닫기", v -> sheet.dismiss()), l);
        row.addView(Ui.primary(c, "숲 보러 가기", v -> {
            sheet.dismiss();
            if (activity instanceof MainActivity) {
                ((MainActivity) activity).showForest();
            }
        }), Ui.lpWeight(1));
        Ui.add(box, row, 22);
        row.getLayoutParams().width = Ui.MATCH;

        // 시트 띄우기
        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        sheet.setContentView(scroll);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    // 이름 ··· 값 한 줄
    private static LinearLayout fact(Context c, String label, String value) {
        LinearLayout row = Ui.hbox(c);
        row.addView(Ui.sub(c, label), Ui.lpWeight(1));
        TextView v = Ui.text(c, value, 16, Palette.TEXT);
        v.setTypeface(Ui.MEDIUM);
        row.addView(v);
        return row;
    }
}
