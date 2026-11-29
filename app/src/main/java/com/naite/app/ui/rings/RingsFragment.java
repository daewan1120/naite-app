// app/src/main/java/com/naite/app/ui/rings/RingsFragment.java
package com.naite.app.ui.rings;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.data.model.Action;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.DayKey;
import com.naite.app.domain.Moods;
import com.naite.app.domain.MonthSummary;
import com.naite.app.domain.Ring;
import com.naite.app.domain.RingCalculator;
import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.DayCardView;
import com.naite.app.ui.common.Segmented;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// 나이테 탭: 이번 달 | 내 숲 | 함께 숲
// 이번 달: 나이테(보기) + 달력(고르기) + 고른 날 하루카드. 고른 날 테는 나이테에서 강조
public class RingsFragment extends Fragment {
    private static final int MODE_MONTH = 0;
    private static final int MODE_FOREST = 1;
    private static final int MODE_SHARED = 2;

    // 함께 숲 "도움이 됐던 한 걸음" 예시: 커튼 열기, 숨 천천히 세 번 쉬기, 고마운 사람 한 명 떠올리기
    private static final long[] HELPFUL_MOCK = {1, 153, 99};

    private final Runnable onChange = this::refresh;
    private int mode = MODE_MONTH;
    private YearMonth month;

    // 이번 달 화면에서 고른 날 (기본: 오늘, 지난 달이면 말일)
    private LocalDate selected;
    private FrameLayout body;
    private Segmented segmented;
    private boolean shareBannerClosed;
    private final Set<Integer> wateredMock = new HashSet<>();
    private int monthScrollY;

    // 달력에서 날짜 고른 직후: 아래 하루카드가 보이게 스크롤
    private boolean revealDayCard;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        month = YearMonth.from(Graph.today());
        selected = Graph.today();
        LinearLayout root = Ui.vbox(c);
        root.setBackgroundColor(Palette.BG);

        // 제목 + 전환 버튼
        LinearLayout top = Ui.vbox(c);
        Ui.pad(top, 20, 12);
        top.addView(Ui.display(c, "나이테"));
        segmented = new Segmented(c, new String[]{"이번 달", "내 숲", "함께 숲"}, i -> {
            if (i == MODE_MONTH && mode != MODE_MONTH) {
                resetToThisMonth();
            }
            mode = i;
            monthScrollY = 0;
            refresh();
        });
        Ui.add(top, segmented, 14);
        root.addView(top);

        // 내용 자리
        body = new FrameLayout(c);
        root.addView(body, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        return root;
    }

    @Override
    public void onStart() {
        super.onStart();
        Graph.repo().addListener(onChange);
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        Graph.repo().removeListener(onChange);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refresh();
        }
    }

    // 시스템 뒤로: 내 숲·함께 숲이면 이번 달로 (처리했으면 true)
    public boolean handleBack() {
        if (mode == MODE_MONTH) {
            return false;
        }

        setMode(MODE_MONTH);
        return true;
    }

    public void showForest() {
        if (segmented == null) {
            return;
        }

        mode = MODE_FOREST;
        segmented.select(MODE_FOREST);
        refresh();
    }

    // 이번 달 달력을 오늘 고른 상태로
    public void showThisMonth() {
        resetToThisMonth();
        monthScrollY = 0;
        if (segmented == null) {
            return;
        }

        if (mode != MODE_MONTH) {
            mode = MODE_MONTH;
            segmented.select(MODE_MONTH);
        }
        refresh();
    }

    private void resetToThisMonth() {
        month = YearMonth.from(Graph.today());
        selected = Graph.today();
    }

    private void setMode(int m) {
        if (m == MODE_MONTH && mode != MODE_MONTH && month == null) {
            resetToThisMonth();
        }
        mode = m;
        segmented.select(m);
        refresh();
    }

    private void refresh() {
        if (body == null || getContext() == null) {
            return;
        }

        // 같은 화면 다시 그릴 때 스크롤 자리 지키기
        if (body.getChildCount() > 0 && body.getChildAt(0) instanceof ScrollView && mode == MODE_MONTH) {
            monthScrollY = body.getChildAt(0).getScrollY();
        }

        // 모드별 화면
        body.removeAllViews();
        Context c = requireContext();
        View v;
        if (mode == MODE_FOREST) {
            v = forest(c);
        } else if (mode == MODE_SHARED) {
            v = shared(c);
        } else {
            v = monthView(c);
        }
        body.addView(v, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));

        // 스크롤 되돌리기 (+ 날짜 골랐으면 하루카드 보이게)
        if (mode == MODE_MONTH && v instanceof ScrollView) {
            int y = monthScrollY;
            boolean reveal = revealDayCard;
            revealDayCard = false;
            v.post(() -> {
                v.scrollTo(0, y);
                View dayCard = v.findViewWithTag("day_card");
                if (!reveal || dayCard == null) {
                    return;
                }

                // 하루카드 윗부분이 화면 아래쪽에 걸쳐 보이게만 살짝 내리기
                int visibleBottom = v.getScrollY() + v.getHeight();
                int want = dayCard.getTop() + Math.min(dayCard.getHeight(), Ui.dp(requireContext(), 220));
                if (want > visibleBottom) {
                    ((ScrollView) v).smoothScrollTo(0, want - v.getHeight() + Ui.dp(requireContext(), 16));
                }
            });
        }
    }

    // 이번 달

    private void changeMonth(int dir) {
        // 앞으로 올 달은 못 감
        YearMonth now = YearMonth.from(Graph.today());
        YearMonth next = month.plusMonths(dir);
        if (next.isAfter(now)) {
            return;
        }

        month = next;
        selected = next.equals(now) ? Graph.today() : next.atEndOfMonth();
        refresh();
    }

    private View monthView(Context c) {
        RecordRepository repo = Graph.repo();
        LocalDate today = Graph.today();
        YearMonth now = YearMonth.from(today);
        if (selected == null || !YearMonth.from(selected).equals(month)) {
            selected = month.equals(now) ? today : month.atEndOfMonth();
        }
        LinearLayout content = Ui.vbox(c);
        Ui.pad(content, 16, 4);

        // 달 바꾸기: ‹ 2026년 12월 ›
        LinearLayout header = Ui.hbox(c);
        header.setGravity(Gravity.CENTER);
        ImageButton prev = Ui.iconButton(c, R.drawable.ic_chevron_left, "지난 달", Palette.TEXT, v -> changeMonth(-1));
        header.addView(prev);
        TextView title = Ui.heading(c, month.getYear() + "년 " + month.getMonthValue() + "월");
        title.setGravity(Gravity.CENTER);
        title.setMinWidth(Ui.dp(c, 120));
        header.addView(title);
        ImageButton next = Ui.iconButton(c, R.drawable.ic_chevron_right, "다음 달", Palette.TEXT, v -> changeMonth(1));
        boolean canNext = month.isBefore(now);
        next.setEnabled(canNext);
        next.setAlpha(canNext ? 1f : 0.25f);
        header.addView(next);
        content.addView(header, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 나이테 단면 (보는 곳, 고른 날 테 강조, 테 눌러도 그날 골라짐)
        LocalDate start = Graph.startDay();
        List<Ring> rings = RingCalculator.forMonth(month, today, repo, start);
        RingView ringView = new RingView(c);
        ringView.setRings(rings);

        // 겹이 1일부터 시작 안 할 수 있어서 날짜로 찾기
        int selIndex = -1;
        for (int i = 0; i < rings.size(); i++) {
            if (rings.get(i).date.equals(selected)) {
                selIndex = i;
            }
        }
        ringView.setSelected(selIndex);
        ringView.setListener(new RingView.Listener() {
            @Override
            public void onRingTap(int index) {
                select(rings.get(index).date);
            }

            @Override
            public void onPinchIn() {
                setMode(MODE_FOREST);
            }
        });
        Ui.add(content, ringView, 4);

        // 크기 (달 초에는 겹이 적어서 자리 줄이기)
        int size = Math.min(c.getResources().getDisplayMetrics().widthPixels - Ui.dp(c, 120), Ui.dp(c, 220));
        boolean earlyMonth = month.equals(now) && today.getDayOfMonth() <= 7;
        ringView.getLayoutParams().height = earlyMonth ? Ui.dp(c, 120) : size;

        // 안내 한 줄
        String center = rings.isEmpty() || rings.get(0).date.getDayOfMonth() == 1 ? "1일"
                : rings.get(0).date.getDayOfMonth() + "일(쓰기 시작한 날)";
        TextView hint = Ui.caption(c, rings.isEmpty() ? "이 달에는 아직 무울을 쓰지 않았어요"
                : "가운데가 " + center + ", 바깥이 " + (month.equals(now) ? "오늘" : "말일") + "이에요");
        hint.setGravity(Gravity.CENTER);
        Ui.add(content, hint, 6);

        // 그림으로 내보내기
        MaterialButton export = Ui.quiet(c, "그림으로 내보내기", Palette.ACCENT, v -> {
            MonthSummary sum = MonthSummary.of(month, today, repo);
            String sub = "기록한 날 " + sum.recordedDays + "일";
            com.naite.app.ui.share.ExportSheet.show(c,
                    com.naite.app.ui.share.ExportImage.rings(c, month, rings, sub),
                    "muul_rings_" + month.getYear() + "_" + month.getMonthValue());
        });
        export.setIconResource(R.drawable.ic_share);
        export.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
        export.setIconSize(Ui.dp(c, 18));
        LinearLayout exportRow = Ui.hbox(c);
        exportRow.setGravity(Gravity.CENTER);
        exportRow.addView(export);
        content.addView(exportRow, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 달 초 빈 상태: 지난 달로 바로 가기
        if (earlyMonth) {
            YearMonth last = month.minusMonths(1);
            MaterialCardView early = Ui.card(c);
            early.setCardBackgroundColor(Palette.ACCENT_SOFT);
            early.setStrokeWidth(0);
            LinearLayout row = Ui.hbox(c);
            Ui.pad(row, 18, 6);
            row.addView(Ui.body(c, "이번 달은 이제 막 시작했어요"), Ui.lpWeight(1));
            com.google.android.material.button.MaterialButton go = Ui.quiet(c, last.getMonthValue() + "월 보기",
                    Palette.ACCENT, v -> changeMonth(-1));
            go.setIconResource(R.drawable.ic_chevron_right);
            go.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_END);
            go.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
            row.addView(go);
            early.addView(row);
            Ui.add(content, early, 12);
        }

        // 달력 (고르는 곳)
        MaterialCardView calCard = Ui.card(c);
        LinearLayout calBox = Ui.vbox(c);
        Ui.pad(calBox, 8, 10);
        MonthCalendarView cal = new MonthCalendarView(c);
        cal.setMonth(month, today, calendarDays(month, rings));
        cal.setSelected(selected);
        cal.setListener(new MonthCalendarView.Listener() {
            @Override
            public void onDayTap(LocalDate date) {
                revealDayCard = true;
                select(date);
            }

            @Override
            public void onSwipeMonth(int direction) {
                changeMonth(direction);
            }
        });
        calBox.addView(cal, Ui.lp(Ui.MATCH, Ui.WRAP));
        Ui.add(calBox, legend(c), 4);
        calCard.addView(calBox);
        Ui.add(content, calCard, 16);

        // 고른 날 하루카드 (시트 말고 바로 아래)
        MaterialCardView dayCard = Ui.card(c);
        dayCard.setTag("day_card");
        DayCardView card = new DayCardView(c);
        Ui.pad(card, 20, 18);
        String key = DayKey.of(selected);
        card.bind(key, selected.equals(today), true);
        dayCard.addView(card);
        Ui.add(content, dayCard, 12);

        // 이번 달 이야기
        View story = monthStory(c, repo, rings);
        if (story != null) {
            Ui.add(content, story, 12);
        }
        content.addView(Ui.space(c, 24));

        ScrollView scroll = new ScrollView(c);
        scroll.addView(content);
        return scroll;
    }

    private void select(LocalDate date) {
        selected = date;
        refresh();
    }

    private static List<MonthCalendarView.Day> calendarDays(YearMonth month, List<Ring> rings) {
        List<MonthCalendarView.Day> days = new ArrayList<>();

        // 날짜 → 겹
        java.util.Map<LocalDate, Ring> byDate = new java.util.HashMap<>();
        for (Ring r : rings) {
            byDate.put(r.date, r);
        }

        // 1일 ~ 말일
        LocalDate start = Graph.startDay();
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            Ring r = byDate.get(date);
            if (r != null) {
                days.add(new MonthCalendarView.Day(r.mood, r.stepCount, !r.isRest() || r.stepCount > 0));
            } else {
                // 쓰기 시작 전 날: 원 없이 흐린 숫자만, 못 누름
                days.add(new MonthCalendarView.Day(0, 0, false, date.isBefore(start)));
            }
        }

        return days;
    }

    // 색 뜻풀이: 가벼워요 ● ● ● ● ● 많이 무거워요 + 한 걸음 점
    private View legend(Context c) {
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 8, 4);

        // 원 다섯 개
        LinearLayout row = Ui.hbox(c);
        row.setGravity(Gravity.CENTER);
        row.addView(Ui.caption(c, "가벼워요"));
        for (int m = 5; m >= 1; m--) {
            View t = Ui.moodToken(c, m, 18, false, 1f);
            ((LinearLayout.LayoutParams) t.getLayoutParams()).setMargins(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
            row.addView(t);
        }
        row.addView(Ui.caption(c, "많이 무거워요"));
        box.addView(row);

        // 점 설명
        TextView steps = Ui.caption(c, "원 아래 점은 그날 한 한 걸음이에요. 흐린 원은 쉬는 날.");
        steps.setTextSize(13);
        steps.setGravity(Gravity.CENTER);
        Ui.add(box, steps, 6);

        box.setContentDescription("색 뜻풀이. 밝을수록 가볍고 진할수록 무거워요. 원 아래 점은 한 걸음, 흐린 원은 쉬는 날");
        return box;
    }

    // 이번 달 이야기 (기록 7일 이상일 때만)
    @Nullable
    private View monthStory(Context c, RecordRepository repo, List<Ring> rings) {
        MonthSummary sum = MonthSummary.of(month, Graph.today(), repo);
        if (sum.recordedDays < 7) {
            return null;
        }

        MaterialCardView card = Ui.card(c);
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 20, 18);
        box.addView(Ui.heading(c, month.getMonthValue() + "월 이야기"));

        // 무게 흐름: 날짜순 테 색 일렬로
        Ui.add(box, Ui.label(c, "무게 흐름"), 12);
        LinearLayout strip = Ui.hbox(c);
        for (Ring r : rings) {
            View cell = new View(c);
            cell.setBackgroundColor(Palette.mood(r.mood));
            strip.addView(cell, new LinearLayout.LayoutParams(0, Ui.dp(c, 16), 1f));
        }
        strip.setClipToOutline(true);
        strip.setBackground(Ui.rounded(c, Palette.LINE, 8));
        strip.setContentDescription("이번 달 무게 흐름");
        Ui.add(box, strip, 6);

        // 무거운 날 감정
        String emo = sum.heavyEmotionLine();
        if (emo != null) {
            Ui.add(box, Ui.body(c, emo), 14);
        }

        // 잘 맞았던 한 걸음
        if (!sum.goodSteps.isEmpty()) {
            Ui.add(box, Ui.label(c, "나한테 잘 맞았던 한 걸음"), 16);
            for (String s : sum.goodSteps) {
                Ui.add(box, Ui.body(c, "· " + s), 4);
            }
        }

        card.addView(box);
        return card;
    }

    // 내 숲

    private View forest(Context c) {
        RecordRepository repo = Graph.repo();
        LocalDate today = Graph.today();
        YearMonth now = YearMonth.from(today);

        // 처음 기록한 달
        YearMonth first = now;
        for (String d : repo.recordedDays()) {
            YearMonth m = DayKey.monthOf(d);
            if (m.isBefore(first)) {
                first = m;
            }
        }

        // 달마다 나무 한 그루
        List<ForestView.Tree> trees = new ArrayList<>();
        for (YearMonth m = first; !m.isAfter(now); m = m.plusMonths(1)) {
            boolean growing = m.equals(now);
            int day = growing ? today.getDayOfMonth() : m.lengthOfMonth();
            MonthSummary sum = MonthSummary.of(m, today, repo);
            TreeState state = new TreeState(
                    TreeState.trunkStageFor(day),
                    TreeState.Soil.BASE,
                    false,
                    TreeState.seasonOf(m.getMonth()),
                    TreeState.birdsFor(sum.brightDays),
                    TreeState.flowersFor(sum.steps)
            );
            trees.add(new ForestView.Tree(m, state, growing));
        }

        LinearLayout content = Ui.vbox(c);
        Ui.pad(content, 16, 4);

        // 1일이면 지난 달 나무 추가 안내
        if (today.getDayOfMonth() == 1 && trees.size() > 1) {
            YearMonth last = now.minusMonths(1);
            TextView planted = Ui.body(c, last.getMonthValue() + "월 나무가 숲에 추가됐어요");
            planted.setGravity(Gravity.CENTER);
            Ui.add(content, planted, 12);
        }

        // 숲 (나무 누르면 그 달로)
        ForestView view = new ForestView(c);
        view.setTrees(trees);
        view.setListener(m -> {
            month = m;
            selected = m.equals(now) ? today : m.atEndOfMonth();
            mode = MODE_MONTH;
            segmented.select(MODE_MONTH);
            refresh();
        });

        // 달 많아지면 옆으로 넘겨 봄 (나무 한 그루 약 110dp, 카드 안에서 꽉 차게)
        int screen = c.getResources().getDisplayMetrics().widthPixels - Ui.dp(c, 32);
        int width = Math.max(screen, Ui.dp(c, 110) * trees.size());
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);

        // 가로 스크롤 안에서는 폭 안 정해 주면 0
        view.setMinimumWidth(width);
        view.setMinimumHeight(Ui.dp(c, 250));
        hs.addView(view, new FrameLayout.LayoutParams(width, Ui.dp(c, 250)));

        // 하늘 → 땅으로 옅어지는 둥근 카드 안에
        MaterialCardView scene = Ui.card(c);
        scene.setStrokeWidth(0);
        android.graphics.drawable.GradientDrawable sky = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFFEFE6D6, 0xFFF8F2E8});
        hs.setBackground(sky);
        scene.addView(hs);
        Ui.add(content, scene, 8);

        // 이번 달(오른쪽 끝)부터 보이게
        hs.post(() -> hs.fullScroll(View.FOCUS_RIGHT));

        // 안내
        TextView hint = Ui.sub(c, "나무를 누르면 그 달의 나이테와 달력을 볼 수 있어요");
        hint.setGravity(Gravity.CENTER);
        Ui.add(content, hint, 10);
        TextView growing = Ui.caption(c, "흐린 나무는 이번 달 나무예요. 새는 한 걸음 뒤 기분이 가벼워진 날이 3일 이상인 달에 앉아요");
        growing.setGravity(Gravity.CENTER);
        Ui.add(content, growing, 4);

        // 숲 그림으로 내보내기
        final YearMonth from = first;
        MaterialButton export = Ui.secondary(c, "숲 그림으로 내보내기", v ->
                com.naite.app.ui.share.ExportSheet.show(c,
                        com.naite.app.ui.share.ExportImage.forest(c, trees,
                                from.getYear() + "년 " + from.getMonthValue() + "월부터 " + trees.size() + "그루"),
                        "muul_forest"));
        export.setIconResource(R.drawable.ic_share);
        export.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
        Ui.add(content, export, 18);

        return content;
    }

    // 함께 숲 (목업)

    private View shared(Context c) {
        LinearLayout content = Ui.vbox(c);
        Ui.pad(content, 20, 4);

        // 내 나무: 동의했으면 "다른 사람에게 이렇게 보여요", 아니면 심기 권유 (닫으면 다시 안 뜸)
        if (Graph.share().isSharing()) {
            MaterialCardView mine = Ui.card(c);
            LinearLayout mineBox = Ui.vbox(c);
            Ui.pad(mineBox, 16, 14);

            // 설명은 맨 위 한 줄, 아래는 나이테 + 이름 (좁은 칸에서 안 꺾이게)
            mineBox.addView(Ui.caption(c, "내 나무는 다른 사람에게 이렇게 보여요"));
            LinearLayout row = Ui.hbox(c);
            RingView my = new RingView(c);
            my.setSimple(true);
            my.setRings(RingCalculator.forMonth(YearMonth.from(Graph.today()), Graph.today(), Graph.repo(), Graph.startDay()));
            row.addView(my, Ui.lp(Ui.dp(c, 64), Ui.dp(c, 64)));
            LinearLayout texts = Ui.vbox(c);
            texts.setPadding(Ui.dp(c, 14), 0, 0, 0);
            texts.addView(Ui.heading(c, Graph.share().anonName()));
            Ui.add(texts, Ui.caption(c, Graph.share().receivesWater() ? "물 받기 켜짐" : "물 받기 꺼짐"), 2);
            row.addView(texts, Ui.lpWeight(1));
            Ui.add(mineBox, row, 8);

            // 자세히 / 바꾸기
            LinearLayout foot = Ui.hbox(c);
            foot.addView(Ui.caption(c, "누르면 자세히 볼 수 있어요"), Ui.lpWeight(1));
            foot.addView(Ui.quiet(c, "바꾸기", Palette.ACCENT, v ->
                    com.naite.app.ui.share.ShareConsentSheet.show(c, this::refresh)));
            Ui.add(mineBox, foot, 2);
            mine.addView(mineBox);
            mine.setOnClickListener(v -> showSharedTree(com.naite.app.data.share.SharedForest.mine(Graph.repo(),
                    Graph.today(), Graph.share().anonName(), Graph.share().sharesMissions()), true));
            Ui.add(content, mine, 12);
        } else if (!shareBannerClosed) {
            // 심기 권유
            MaterialCardView banner = Ui.card(c);
            banner.setCardBackgroundColor(Palette.ACCENT_SOFT);
            banner.setStrokeWidth(0);
            LinearLayout row = Ui.hbox(c);
            Ui.pad(row, 16, 4);
            row.addView(Ui.body(c, "내 나무도 이름 없이 함께 숲에 심을 수 있어요"), Ui.lpWeight(1));
            row.addView(Ui.quiet(c, "심기", Palette.ACCENT, v ->
                    com.naite.app.ui.share.ShareConsentSheet.show(c, this::refresh)));
            row.addView(Ui.iconButton(c, R.drawable.ic_close, "닫기", Palette.TEXT_SUB, v -> {
                shareBannerClosed = true;
                refresh();
            }));
            banner.addView(row);
            Ui.add(content, banner, 12);
        }

        // 묶음 세 개
        String[] groups = {"오늘 무거운 날을 지나는 나무들", "나와 비슷한 무게로 자라는 나무들", "오늘 새로 한 겹 자란 나무들"};
        for (int g = 0; g < groups.length; g++) {
            Ui.add(content, Ui.heading(c, groups[g]), 22);
            HorizontalScrollView hs = new HorizontalScrollView(c);
            hs.setHorizontalScrollBarEnabled(false);
            hs.setClipToPadding(false);
            LinearLayout row = Ui.hbox(c);

            // 나무마다 미니 나이테 + 최근 미션
            for (com.naite.app.data.share.SharedForest.Tree t
                    : com.naite.app.data.share.SharedForest.group(g, Graph.repo().actions())) {
                LinearLayout cell = Ui.vbox(c);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                RingView mini = new RingView(c);
                mini.setSimple(true);
                mini.setRings(t.rings);
                mini.setContentDescription(t.name + "의 나무. 누르면 나이테와 최근 한 미션을 볼 수 있어요");
                mini.setListener(index -> showSharedTree(t, false));
                cell.addView(mini, Ui.lp(Ui.dp(c, 84), Ui.dp(c, 84)));

                // 최근 한 미션 한 줄 (있으면)
                if (!t.missions.isEmpty()) {
                    TextView m = Ui.caption(c, t.missions.get(0).text);
                    m.setMaxLines(2);
                    m.setGravity(Gravity.CENTER);
                    m.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    Ui.add(cell, m, 4);
                    m.getLayoutParams().width = Ui.dp(c, 96);
                }

                LinearLayout.LayoutParams l = Ui.lp(Ui.dp(c, 96), Ui.WRAP);
                l.rightMargin = Ui.dp(c, 10);
                row.addView(cell, l);
            }
            hs.addView(row);
            Ui.add(content, hs, 10);
        }

        // 도움이 됐던 한 걸음
        Ui.add(content, Ui.heading(c, "도움이 됐던 한 걸음"), 26);
        Ui.add(content, Ui.sub(c, "무거운 날 해본 뒤 기분이 가벼워졌다고 기록한 사람이 많은 것들이에요"), 4);
        for (long id : HELPFUL_MOCK) {
            // 누구나 할 수 있는 것만
            Action a = Graph.repo().action(id);
            if (a == null || !com.naite.app.domain.QuestPicker.universal(a)) {
                continue;
            }

            MaterialCardView card = Ui.card(c);
            LinearLayout row = Ui.hbox(c);
            Ui.pad(row, 18, 6);
            row.addView(Ui.body(c, a.text), Ui.lpWeight(1));
            TextView go = Ui.text(c, "해보기", 15, Palette.ACCENT);
            go.setTypeface(Ui.MEDIUM);
            row.addView(go);
            row.setMinimumHeight(Ui.dp(c, 56));
            card.addView(row);

            // 누르면 해볼지 묻기
            card.setOnClickListener(v -> new AlertDialog.Builder(c)
                    .setTitle("지금 해볼까요?")
                    .setMessage(a.text)
                    .setPositiveButton("해볼게요", (d, w) -> ((MainActivity) requireActivity()).startStepWithAction(a.id))
                    .setNegativeButton("나중에", null)
                    .show());
            Ui.add(content, card, 8);
        }
        content.addView(Ui.space(c, 24));

        ScrollView scroll = new ScrollView(c);
        scroll.addView(content);
        return scroll;
    }

    private static List<Ring> mockRings(Random rnd, boolean heavy) {
        List<Ring> rings = new ArrayList<>();

        // 미니 나이테는 겹 4~8개로 단순화
        int n = 4 + rnd.nextInt(5);
        LocalDate d = LocalDate.of(2026, 1, 1);
        for (int i = 0; i < n; i++) {
            int mood = heavy && i == n - 1 ? 1 + rnd.nextInt(2) : rnd.nextInt(6);
            int steps = rnd.nextInt(4);
            boolean bright = rnd.nextDouble() < 0.3;
            rings.add(new Ring(d.plusDays(i), mood, steps, RingCalculator.thicknessFor(steps), bright, false, false));
        }

        return rings;
    }

    // 다른 사람 나무: 나이테, 최근 미션, 공개 한마디, 물 주기
    // 미션은 "나도 해보기" / "담아두기", 한마디는 신고·숨기기. mine이면 내 나무 미리보기 (물 주기 없음)
    private void showSharedTree(com.naite.app.data.share.SharedForest.Tree t, boolean mine) {
        Context c = requireContext();
        BottomSheetDialog sheet = new BottomSheetDialog(c);

        // 틀 + 손잡이
        LinearLayout box = Ui.vbox(c);
        box.setBackgroundColor(Palette.CARD);
        box.addView(new com.google.android.material.bottomsheet.BottomSheetDragHandleView(c), Ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout inner = Ui.vbox(c);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(inner, 24, 0);
        box.addView(inner);

        // 내 나무 미리보기 안내
        if (mine) {
            TextView hint = Ui.caption(c, "다른 사람에게 이렇게 보여요");
            hint.setGravity(Gravity.CENTER);
            inner.addView(hint, Ui.lp(Ui.MATCH, Ui.WRAP));
        }

        // 나이테 + 이름
        RingView big = new RingView(c);
        big.setSimple(true);
        big.setRings(t.rings);
        Ui.add(inner, big, 4);
        big.getLayoutParams().width = Ui.dp(c, 160);
        big.getLayoutParams().height = Ui.dp(c, 160);
        TextView title = Ui.heading(c, t.name);
        title.setGravity(Gravity.CENTER);
        Ui.add(inner, title, 12);

        // 최근 미션 목록
        LinearLayout list = Ui.vbox(c);
        Ui.add(inner, list, 16);
        list.getLayoutParams().width = Ui.MATCH;
        list.addView(Ui.label(c, "최근 한 미션"));
        java.util.Set<String> hidden = Graph.share().hiddenNotes();
        if (t.missions.isEmpty()) {
            Ui.add(list, Ui.sub(c, mine ? "보여줄 미션이 아직 없어요" : "최근 한 미션이 없어요"), 6);
        }
        for (com.naite.app.data.share.SharedForest.Mission m : t.missions) {
            // 아이콘 + 미션 + 언제
            LinearLayout row = Ui.hbox(c);
            row.setGravity(Gravity.TOP);
            row.addView(Ui.categoryIcon(c, m.category, 36));
            LinearLayout texts = Ui.vbox(c);
            texts.setPadding(Ui.dp(c, 12), 0, 0, 0);
            texts.addView(Ui.body(c, m.text));
            texts.addView(Ui.caption(c, m.when));

            // 공개 한마디 (숨긴 건 빼고) + 신고·숨기기
            if (m.note != null && !hidden.contains(m.key)) {
                LinearLayout noteRow = Ui.hbox(c);
                TextView said = Ui.text(c, "“" + m.note + "”", 15, Palette.TEXT_SUB);
                noteRow.addView(said, Ui.lpWeight(1));
                if (!mine) {
                    noteRow.addView(Ui.iconButton(c, R.drawable.ic_more, "이 한마디 신고하거나 숨기기", Palette.TEXT_SUB, v ->
                            new AlertDialog.Builder(c)
                                    .setTitle("이 한마디를 어떻게 할까요?")
                                    .setItems(new String[]{"숨기기", "신고하기 (상처 주는 말, 광고 등)"}, (d, which) -> {
                                        Graph.share().hideNote(m.key);
                                        said.setText(which == 0 ? "숨긴 한마디예요" : "신고한 한마디예요. 다시 보이지 않아요");
                                    })
                                    .setNegativeButton("닫기", null)
                                    .show()));
                }
                Ui.add(texts, noteRow, 2);
            }
            row.addView(texts, Ui.lpWeight(1));
            Ui.add(list, row, 10);

            // 나도 해보기 / 담아두기
            if (!mine) {
                LinearLayout actions = Ui.hbox(c);
                actions.setPadding(Ui.dp(c, 44), 0, 0, 0);
                actions.addView(Ui.quiet(c, "나도 해보기", Palette.ACCENT, v -> {
                    sheet.dismiss();
                    ((MainActivity) requireActivity()).startStepWithAction(m.actionId);
                }));
                actions.addView(Ui.quiet(c, "담아두기", Palette.ACCENT, v -> {
                    boolean ok = Graph.quests().saveAction(m.actionId);
                    Ui.snack(inner, ok ? "담아뒀어요" : "담아둔 미션이 5개예요. 하나를 빼면 더 담을 수 있어요", null);
                }));
                list.addView(actions);
            }
        }

        // 물 주기 (같은 나무 하루 한 번) / 내 나무 안내
        if (!mine) {
            TextView note = Ui.sub(c, "물은 하루 한 번 줄 수 있어요.");
            note.setGravity(Gravity.CENTER);
            Ui.add(inner, note, 16);
            boolean done = wateredMock.contains(t.id);
            MaterialButton water = Ui.primary(c, done ? "물을 줬어요" : "물 주기", null);
            water.setEnabled(!done);
            water.setOnClickListener(v -> {
                wateredMock.add(t.id);
                water.setText("물을 줬어요");
                water.setEnabled(false);
            });
            Ui.add(inner, water, 10);
            water.getLayoutParams().width = Ui.MATCH;
        } else {
            TextView note = Ui.caption(c, "한마디는 한 걸음을 마친 뒤 \"함께 숲에도 보여주기\"를 고른 것만 보여요");
            note.setGravity(Gravity.CENTER);
            Ui.add(inner, note, 16);
        }
        inner.addView(Ui.space(c, 24));

        // 시트 띄우기
        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        sheet.setContentView(scroll);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }
}
