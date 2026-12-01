// app/src/main/java/com/naite/app/ui/settings/SettingsFragment.java
package com.naite.app.ui.settings;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.switchmaterial.SwitchMaterial;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.data.model.Action;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.Overlay;
import com.naite.app.ui.safety.SafetyPlanFragment;
import com.naite.app.domain.MonthSummary;
import com.naite.app.domain.Visits;
import com.naite.app.notify.Hello;
import com.naite.app.ui.day.HelloSetup;
import com.naite.app.ui.day.MonthRecapSheet;
import com.naite.app.widget.MuulWidget;

import java.time.YearMonth;

import java.util.ArrayList;
import java.util.List;

// 설정 (서버·저장소 필요한 항목은 "준비 중", 기본값은 모두 꺼짐)
public class SettingsFragment extends Fragment {

    private LinearLayout list;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        LinearLayout[] parts = Overlay.build(c, (MainActivity) requireActivity(), "설정");
        list = parts[1];
        build();
        return parts[0];
    }

    @Override
    public void onResume() {
        super.onResume();

        // 위젯 추가하고 돌아왔을 때 등
        build();
    }

    private void build() {
        if (list == null) {
            return;
        }

        Context c = requireContext();
        MainActivity activity = (MainActivity) requireActivity();
        list.removeAllViews();

        // 계정 (게스트 기본, 구글은 지금 목업)
        com.naite.app.auth.AuthService.Account acc = Graph.auth().current();
        if (acc.kind == com.naite.app.auth.AuthService.Kind.GOOGLE) {
            row(list, "계정 · " + acc.email, "기록은 이 폰에 있어요. 눌러서 로그아웃", v -> new AlertDialog.Builder(c)
                    .setTitle("로그아웃할까요?")
                    .setMessage("게스트로 돌아가요. 이 폰의 기록은 그대로 남아요.")
                    .setPositiveButton("로그아웃", (d, w) -> {
                        Graph.auth().signOut();
                        build();
                    })
                    .setNegativeButton("두기", null)
                    .show());
        } else {
            // 한 번 눌러 바로 연결되지 않게 먼저 물음
            row(list, "게스트로 쓰는 중", "기록은 이 폰에만 있어요. 눌러서 Google 계정 연결",
                    v -> new AlertDialog.Builder(c)
                            .setTitle("Google 계정을 연결할까요?")
                            .setMessage("지금 기록은 이 폰에 그대로 남아요. 다른 기기에서 이어 쓰는 기능은 준비 중이에요.")
                            .setPositiveButton("연결", (d, w) -> Graph.auth().signInWithGoogle((a, err) -> {
                                if (isAdded()) {
                                    build();
                                    Ui.snack(list, err != null ? err : a.email + " 계정을 연결했어요", null);
                                }
                            }))
                            .setNegativeButton("취소", null)
                            .show());
        }

        // 내 버팀목
        row(list, "내 버팀목", "다섯 칸, 모두 비워둬도 돼요", v -> activity.push(new SafetyPlanFragment()));

        // 알림
        if (Hello.enabled()) {
            row(list, "알림", HelloSetup.timeLabel() + " · " + Hello.intervalLabel()
                    + " · 자주 넘기면 횟수가 줄어요", v -> helloDialog(activity));
        } else {
            row(list, "알림", "꺼짐 · 켜면 하루 한 번 이하, 소리 없이 와요",
                    v -> HelloSetup.pickTime(activity, this::build));
        }

        // 위젯
        row(list, "홈 화면 위젯", MuulWidget.hasWidget(c)
                        ? "홈 화면에 있어요 · 원을 누르면 앱을 열지 않고 저장돼요"
                        : "홈 화면에서 바로 기분을 저장해요. 눌러서 추가",
                v -> addWidget(c));

        // 나머지 항목
        row(list, "더 깊게 읽기 (서버 분석)", "준비 중이에요", null);
        row(list, "함께 숲에 내 나무 심기", Graph.share().isSharing()
                        ? "켜짐 · 보이는 이름: " + Graph.share().anonName()
                        : "꺼짐 · 켜면 이름 없이 내 나무가 함께 숲에 보여요",
                v -> com.naite.app.ui.share.ShareConsentSheet.show(c, this::build));
        row(list, "행동 목록", "숨긴 행동 되돌리기", v -> restoreHidden(c));
        row(list, "앱 잠금", "지문 또는 PIN", null);
        row(list, "내 기록 내보내기", "준비 중이에요", null);
        info(list, "앱 정보", "무울 " + versionName(c) + " · 기록은 이 폰에만 저장돼요\n"
                + "글꼴: 고운돋움 (SIL Open Font License)");

        // 개발자 도구 (디버그 빌드에서만)
        boolean debuggable = (c.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (!debuggable) {
            list.addView(Ui.space(c, 24));
            return;
        }
        Ui.add(list, Ui.text(c, "개발자 도구", 14, Palette.ACCENT), 28);

        // 위기 표시 켜기
        SwitchMaterial crisis = new SwitchMaterial(c);
        crisis.setText("위기 표시 켜기");
        crisis.setTextColor(Palette.TEXT);
        crisis.setChecked(Graph.analyzer().isForceCrisis());
        crisis.setOnCheckedChangeListener((b, on) -> Graph.analyzer().setForceCrisis(on));
        Ui.add(list, crisis, 6);
        Ui.add(list, Ui.sub(c, "켜면 다음에 저장하거나 흙에 묻는 글을 위기 표현이 있는 글로 처리해요. 109 안내를 확인하는 용도예요."), 2);

        // 돌아온 날 화면
        row(list, "돌아온 날 화면 보기", "나흘 쉬었다 돌아온 것처럼 하루 탭을 보여줘요", v -> {
            Graph.simulateReturn();
            activity.pop();
            activity.showTab(MainActivity.TAB_DAY);
        });

        // 알림 받기 카드
        row(list, "알림 받기 카드 다시 보기", "하루 탭에 알림 받기 카드를 다시 띄워요", v -> {
            java.util.Set<String> days = Graph.openDays();
            for (int i = 1; i <= 3; i++) {
                days.add(com.naite.app.domain.DayKey.of(Graph.today().minusDays(i)));
            }
            Graph.prefs().edit().putStringSet("open_days", days).putBoolean("notify_asked", false).apply();
            Hello.disable(c);
            activity.pop();
            activity.showTab(MainActivity.TAB_DAY);
        });

        // 월말 정리
        row(list, "월말 정리 보기", "매달 처음 열 때 뜨는 지난 달 정리를 지금 열어요", v ->
                MonthRecapSheet.show(activity, MonthSummary.of(YearMonth.from(Graph.today()).minusMonths(1),
                        Graph.today(), Graph.repo())));

        // 물 받은 날
        row(list, "물 받은 날 시험하기", "오늘 내 나무가 물을 받은 것으로 하고 알림을 보내요", v -> {
            Graph.repo().setWatered(Graph.todayKey());
            Hello.post(c, Hello.CH_FOREST, 20, "무울", "누군가 내 나무에 물을 줬어요.");
            Ui.snack(list, "오늘 나무가 물을 받았어요", null);
        });

        // 알림 보내 보기
        row(list, "알림 지금 보내 보기", "알림 모양과 문구를 확인해요", v -> {
            if (!Hello.permitted(c)) {
                activity.requestNotificationPermission(() -> Hello.post(c, Hello.CH_HELLO, 10, "무울",
                        "오늘 기분을 골라 둘 수 있어요."));
            } else {
                Hello.post(c, Hello.CH_HELLO, 10, "무울", "오늘 기분을 골라 둘 수 있어요.");
            }
        });

        // 재방문 지표
        Visits vis = Graph.visits();
        Ui.add(list, Ui.label(c, "재방문 지표 (이 폰 안에서만 계산)"), 20);
        Ui.add(list, Ui.sub(c, "연 날 " + vis.openDays + "일 · 최근 7일 중 " + vis.last7 + "일\n"
                + "처음 연 뒤 일주일 안에 다시 옴: " + (vis.returnedWithin7 ? "예" : "아직") + "\n"
                + "8~30일 사이에 다시 옴: " + (vis.returnedDay8to30 ? "예" : "아직") + "\n"
                + "3일 넘게 쉬었다 돌아온 횟수: " + vis.comebacks), 4);

        // 초기화
        row(list, "예시 기록으로 초기화", "저장된 기록과 설정을 지우고 석 달치 예시 기록으로 다시 시작해요", v ->
                new AlertDialog.Builder(c)
                        .setMessage("저장된 기록과 설정을 모두 지우고 다시 시작할까요?")
                        .setPositiveButton("다시 시작", (d, w) -> Graph.resetAndRestart(c))
                        .setNegativeButton("두기", null)
                        .show());
        list.addView(Ui.space(c, 24));
    }

    private void helloDialog(MainActivity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("알림")
                .setMessage(HelloSetup.timeLabel() + "쯤, " + Hello.intervalLabel() + " 소리 없이 와요.\n"
                        + "오늘 이미 앱을 열었으면 보내지 않고, 세 번 연달아 넘기면 이틀·사흘에 한 번으로 줄어요.")
                .setPositiveButton("시간 바꾸기", (d, w) -> HelloSetup.pickTime(activity, this::build))
                .setNegativeButton("끄기", (d, w) -> {
                    Hello.disable(activity);
                    build();
                })
                .setNeutralButton("닫기", null)
                .show();
    }

    // build.gradle의 versionName
    private static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private void addWidget(Context c) {
        android.appwidget.AppWidgetManager m = android.appwidget.AppWidgetManager.getInstance(c);

        // 바로 추가 / 직접 추가 안내
        if (m.isRequestPinAppWidgetSupported()) {
            m.requestPinAppWidget(new android.content.ComponentName(c, MuulWidget.class), null, null);
        } else {
            new AlertDialog.Builder(c)
                    .setMessage("홈 화면을 길게 누르고 \"위젯\"에서 무울을 골라 주세요.")
                    .setPositiveButton("알겠어요", null)
                    .show();
        }
    }

    // 누를 수 없는 안내 줄 (준비 중 배지 없음)
    private void info(LinearLayout list, String title, String sub) {
        Context c = list.getContext();
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 4, 14);
        box.addView(Ui.text(c, title, 16, Palette.TEXT));
        Ui.add(box, Ui.sub(c, sub), 2);
        list.addView(box);
        list.addView(Ui.divider(c));
    }

    // 설정 한 줄 (l 없으면 "준비 중")
    private void row(LinearLayout list, String title, String sub, @Nullable View.OnClickListener l) {
        Context c = list.getContext();
        LinearLayout row = Ui.hbox(c);
        Ui.pad(row, 4, 14);

        // 제목 + 설명
        LinearLayout box = Ui.vbox(c);
        box.addView(Ui.text(c, title, 16, l != null ? Palette.TEXT : Palette.TEXT_SUB));
        TextView s = Ui.sub(c, sub);
        Ui.add(box, s, 2);
        row.addView(box, Ui.lpWeight(1));

        // 화살표 / 준비 중
        if (l != null) {
            android.widget.ImageView chevron = new android.widget.ImageView(c);
            chevron.setImageResource(com.naite.app.R.drawable.ic_chevron_right);
            chevron.setImageTintList(android.content.res.ColorStateList.valueOf(Palette.TEXT_SUB));
            row.addView(chevron, Ui.lp(Ui.dp(c, 24), Ui.dp(c, 24)));
            row.setOnClickListener(l);
            Ui.ripple(row);
        } else {
            TextView soon = Ui.caption(c, "준비 중");
            soon.setBackground(Ui.rounded(c, Palette.ACCENT_SOFT, 10));
            Ui.pad(soon, 8, 3);
            row.addView(soon);
        }

        row.setMinimumHeight(Ui.dp(c, 64));
        list.addView(row);
        list.addView(Ui.divider(c));
    }

    private void restoreHidden(Context c) {
        // 숨긴 행동
        List<Action> hidden = new ArrayList<>();
        for (Action a : Graph.repo().actions()) {
            if (a.hidden) {
                hidden.add(a);
            }
        }
        if (hidden.isEmpty()) {
            new AlertDialog.Builder(c).setMessage("숨긴 행동이 없어요.").setPositiveButton("닫기", null).show();
            return;
        }

        // 고르는 창
        String[] names = new String[hidden.size()];
        boolean[] checked = new boolean[hidden.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = hidden.get(i).text;
        }
        new AlertDialog.Builder(c)
                .setTitle("다시 보이게 할 행동")
                .setMultiChoiceItems(names, checked, (d, i, on) -> checked[i] = on)
                .setPositiveButton("되돌리기", (d, w) -> {
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            Graph.repo().setHidden(hidden.get(i).id, false);
                        }
                    }
                })
                .setNegativeButton("닫기", null)
                .show();
    }
}
