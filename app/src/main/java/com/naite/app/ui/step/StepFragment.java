// app/src/main/java/com/naite/app/ui/step/StepFragment.java
package com.naite.app.ui.step;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.card.MaterialCardView;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.data.model.Action;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.Categories;
import com.naite.app.domain.Moods;
import com.naite.app.domain.Recommender;
import com.naite.app.domain.RingCalculator;
import com.naite.app.domain.TimeOfDay;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.MoodPicker;
import com.naite.app.ui.common.NoteActions;
import com.naite.app.ui.rings.RingView;
import com.naite.app.ui.safety.SafetyPlanFragment;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// 한 걸음 탭 (단계마다 화면 다시 조립)
public class StepFragment extends Fragment {
    private static final long WAVE_MILLIS = 10 * 60 * 1000;
    private static final String[] WAVE_GUIDES = {
            "천천히 숨쉬기: 4초 들이쉬고, 6초 내쉬어요",
            "지금 보이는 것 다섯 개를 찾아봐요",
            "들리는 소리 세 개를 찾아봐요",
            "발바닥이 바닥에 닿는 느낌을 느껴봐요",
            "다시 천천히 숨쉬기",
    };

    private StepViewModel vm;
    private FrameLayout root;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable ticker;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(StepViewModel.class);
        root = new FrameLayout(requireContext());
        render();
        return root;
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);

        // 다른 탭으로 가면 상태 표시줄·하단 탭 다시 밝게
        boolean heavy = !hidden && vm != null
                && (vm.stage == StepViewModel.Stage.HOLD_ON || vm.stage == StepViewModel.Stage.WAVE);
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setHeavy(heavy);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopTicker();
    }

    // 함께 숲·위젯에서 고른 행동으로 바로 하기 화면
    public void startWithAction(long actionId) {
        Action a = Graph.repo().action(actionId);
        if (a == null || vm == null) {
            return;
        }

        // 행동 넣기
        vm.reset();
        vm.action = a;
        vm.actionText = a.text;
        vm.category = a.category;
        vm.minutes = a.minutes;

        // 3시간 안에 고른 기분 있으면 바로 하기 화면으로
        java.util.List<MoodEntry> today = Graph.repo().moods(Graph.todayKey());
        if (com.naite.app.domain.MoodCadence.askBefore(today, Graph.now())) {
            vm.stage = StepViewModel.Stage.MOOD;
        } else {
            vm.moodBefore = com.naite.app.domain.MoodCadence.latest(today).mood;
            vm.stage = StepViewModel.Stage.DO;
        }

        render();
    }

    // 시스템 뒤로: 한 단계 앞으로 (처리했으면 true)
    // 하기 화면에서 뒤로 가면 아직 기록 전이라 아무것도 안 남음 (기분 기록은 남음)
    public boolean handleBack() {
        if (vm == null) {
            return false;
        }

        switch (vm.stage) {
            case PICK:
                // 하루 탭으로
                vm.reset();
                render();
                return false;
            case HOLD_ON:
                if (vm.picks.isEmpty()) {
                    recommend();
                }
                go(StepViewModel.Stage.PICK);
                return true;
            case DO:
                // 이미 기록 남았으면 하루 탭으로
                if (vm.step != null) {
                    return false;
                }
                vm.timerStartAt = 0;
                vm.doStartedAt = 0;
                if (!vm.picks.isEmpty()) {
                    go(StepViewModel.Stage.PICK);
                } else {
                    vm.reset();
                    render();
                }
                return true;
            case WAVE:
                go(StepViewModel.Stage.HOLD_ON);
                return true;
            case MOOD_AFTER:
                go(StepViewModel.Stage.DONE);
                return true;
            case DONE:
                // 하루 탭으로
                vm.reset();
                render();
                return false;
            case MOOD:
            default:
                // "바꾸기"로 왔으면 미션 화면으로
                if (vm.forceMood) {
                    vm.forceMood = false;
                    go(StepViewModel.Stage.PICK);
                    return true;
                }
                if (vm.action != null) {
                    vm.reset();
                    render();
                    return true;
                }
                return false;
        }
    }

    // 화면 맨 위 뒤로 아이콘 (제스처 모르는 사람을 위해)
    private View backBar(Context c, int tint) {
        LinearLayout bar = Ui.hbox(c);
        bar.addView(Ui.iconButton(c, R.drawable.ic_back, "뒤로", tint, v -> {
            if (!handleBack()) {
                ((MainActivity) requireActivity()).showTab(MainActivity.TAB_DAY);
            }
        }));
        return bar;
    }

    // 한 걸음 기록 (아직 없을 때만)
    private void ensureStep() {
        if (vm.step != null) {
            return;
        }

        RecordRepository repo = Graph.repo();
        vm.step = repo.addStep(Graph.now(), vm.action, vm.actionText, vm.category, vm.moodBefore);
        if (vm.moodEntryId != null) {
            repo.linkMood(vm.moodEntryId, vm.step.id, MoodEntry.BEFORE);
        }
    }

    private static final String K_REST_OFFERED = "rest_offered_at";

    // 무거운 정도 높고 3시간 안에 쉬어가기 안 띄웠으면 true (띄운 시각 남김)
    private boolean shouldOfferRest() {
        long last = Graph.prefs().getLong(K_REST_OFFERED, 0);
        if (Graph.now() - last < com.naite.app.domain.MoodCadence.WINDOW) {
            return false;
        }
        if (!com.naite.app.domain.HeavySignal.of(Graph.repo(), Graph.today()).offerRest()) {
            return false;
        }

        Graph.prefs().edit().putLong(K_REST_OFFERED, Graph.now()).apply();
        return true;
    }

    private void go(StepViewModel.Stage stage) {
        vm.stage = stage;
        render();
    }

    private void render() {
        if (root == null) {
            return;
        }
        stopTicker();

        // 3시간 안에 고른 기분 있으면 기분 화면 건너뛰기
        if (vm.stage == StepViewModel.Stage.MOOD && vm.action == null && !vm.forceMood) {
            java.util.List<MoodEntry> today = Graph.repo().moods(Graph.todayKey());
            if (!com.naite.app.domain.MoodCadence.askBefore(today, Graph.now())) {
                vm.moodBefore = com.naite.app.domain.MoodCadence.latest(today).mood;
                vm.moodEntryId = null;
                if (vm.picks.isEmpty()) {
                    recommend();
                }
                vm.stage = shouldOfferRest() ? StepViewModel.Stage.HOLD_ON : StepViewModel.Stage.PICK;
            }
        }

        // 바탕 (무거운 날 화면은 어둡게)
        root.removeAllViews();
        Context c = requireContext();
        boolean heavy = vm.stage == StepViewModel.Stage.HOLD_ON || vm.stage == StepViewModel.Stage.WAVE;
        root.setBackgroundColor(heavy ? Palette.HEAVY_BG : Palette.BG);
        if (getActivity() instanceof MainActivity && !isHidden()) {
            ((MainActivity) getActivity()).setHeavy(heavy);
        }

        // 단계별 화면
        View screen;
        switch (vm.stage) {
            case PICK:
                screen = pickScreen(c);
                break;
            case DO:
                screen = doScreen(c);
                break;
            case MOOD_AFTER:
                screen = moodAfterScreen(c);
                break;
            case DONE:
                screen = doneScreen(c);
                break;
            case HOLD_ON:
                screen = holdOnScreen(c);
                break;
            case WAVE:
                screen = waveScreen(c);
                break;
            case MOOD:
            default:
                screen = moodScreen(c);
                break;
        }
        root.addView(screen, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        Ui.enter(screen);
    }

    // 스크롤 되는 한 화면
    private LinearLayout page(Context c, LinearLayout content) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        Ui.pad(content, 24, 20);
        scroll.addView(content);
        LinearLayout wrap = Ui.vbox(c);
        wrap.addView(scroll, new LinearLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        return wrap;
    }

    // 1. 기분 무게

    private View moodScreen(Context c) {
        LinearLayout content = Ui.vbox(c);

        // 해볼 것 정해져 있으면 위에 표시
        if (vm.action != null) {
            content.addView(backBar(c, Palette.TEXT));
            TextView will = Ui.text(c, "해볼 것 · " + vm.actionText, 15, Palette.ACCENT);
            will.setBackground(Ui.rounded(c, Palette.ACCENT_SOFT, 12));
            Ui.pad(will, 12, 6);
            content.addView(will, Ui.lp(Ui.WRAP, Ui.WRAP));
        }

        // 제목
        Ui.add(content, Ui.display(c, "지금 마음은\n어떤 무게예요?"), 12);
        Ui.add(content, Ui.sub(c, "좋고 나쁨이 아니라 무게예요. 고르면 바로 넘어가요."), 8);

        // 아까 고른 무게
        List<MoodEntry> today = Graph.repo().moods(Graph.todayKey());
        int last = today.isEmpty() ? 0 : today.get(today.size() - 1).mood;
        if (last > 0) {
            Ui.add(content, Ui.sub(c, "아까는 '" + Moods.label(last) + "'였어요"), 6);
        }

        // 무게 고르기
        Ui.add(content, MoodPicker.vertical(c, last, Palette.TEXT, this::onMoodBefore), 20);
        return page(c, content);
    }

    private void onMoodBefore(int mood) {
        // 기분 기록
        RecordRepository repo = Graph.repo();
        MoodEntry entry = repo.addMood(Graph.now(), mood, MoodEntry.ALONE);
        vm.moodBefore = mood;
        vm.moodEntryId = entry.id;
        vm.forceMood = false;

        // 해볼 것 있으면 바로 하기, 없으면 추천
        if (vm.action != null) {
            go(StepViewModel.Stage.DO);
        } else {
            vm.excluded.clear();
            recommend();
            go(shouldOfferRest() ? StepViewModel.Stage.HOLD_ON : StepViewModel.Stage.PICK);
        }
    }

    // 2. 추천

    private void recommend() {
        if (vm.picks == null) {
            vm.picks = new ArrayList<>();
        }
        RecordRepository repo = Graph.repo();
        long now = Graph.now();

        // 누구나 할 수 있고 담아두지 않은 것
        List<Action> pool = new ArrayList<>();
        for (Action a : repo.actions()) {
            if (com.naite.app.domain.QuestPicker.universal(a) && !Graph.quests().isSaved(a.id)) {
                pool.add(a);
            }
        }

        // 추천 (다 보여줬으면 처음부터 다시)
        int mood = vm.moodBefore > 0 ? vm.moodBefore : 3;
        List<Recommender.Pick> picks = Graph.recommender().recommend(pool, mood, now,
                TimeOfDay.of(now), repo.allSteps(), repo.lastShown(), vm.excluded);
        if (picks.isEmpty() && !vm.excluded.isEmpty()) {
            vm.excluded.clear();
            picks = Graph.recommender().recommend(pool, mood, now,
                    TimeOfDay.of(now), repo.allSteps(), repo.lastShown(), vm.excluded);
        }
        vm.picks = picks;

        // 보여준 것 기록
        List<Long> ids = new ArrayList<>();
        for (Recommender.Pick p : picks) {
            ids.add(p.action.id);
        }
        repo.markShown(ids, now);
    }

    private View pickScreen(Context c) {
        LinearLayout wrap = Ui.vbox(c);

        // 맨 위 기분 색 띠
        View band = new View(c);
        band.setBackgroundColor(Palette.mood(vm.moodBefore));
        wrap.addView(band, Ui.lp(Ui.MATCH, Ui.dp(c, 6)));

        // 제목 (탭 첫 화면이라 뒤로 아이콘 없음, 아래 "지금은 안 할래요"로 나감)
        LinearLayout content = Ui.vbox(c);
        TextView pickTitle = Ui.title(c, "지금 해볼 만한 미션");
        pickTitle.setPadding(0, Ui.dp(c, 12), 0, 0);
        content.addView(pickTitle);

        // 지금 기분 + 바꾸기
        LinearLayout moodRow = Ui.hbox(c);
        moodRow.addView(Ui.moodToken(c, vm.moodBefore, 20, false, 1f));
        TextView moodText = Ui.sub(c, "지금 기분: " + Moods.label(vm.moodBefore));
        moodText.setPadding(Ui.dp(c, 8), 0, 0, 0);
        moodRow.addView(moodText, Ui.lpWeight(1));
        moodRow.addView(Ui.quiet(c, "바꾸기", Palette.ACCENT, v -> {
            vm.forceMood = true;
            go(StepViewModel.Stage.MOOD);
        }));
        Ui.add(content, moodRow, 4);
        Ui.add(content, Ui.caption(c, "누르면 시작해요. 돈이 들지 않고 집에서 할 수 있는 것들이에요."), 2);

        // 추천 카드
        if (vm.picks.isEmpty()) {
            Ui.add(content, Ui.body(c, "맞는 걸 찾지 못했어요. 직접 쓸 수 있어요."), 16);
        }
        for (Recommender.Pick p : vm.picks) {
            Ui.add(content, pickCard(c, p), 14);
        }

        // 다른 거 / 직접 쓰기
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        row.addView(Ui.secondary(c, "다른 거", v -> {
            for (Recommender.Pick p : vm.picks) {
                vm.excluded.add(p.action.id);
            }
            recommend();
            render();
        }), l);
        row.addView(Ui.secondary(c, "직접 쓰기", v ->
                NoteActions.ask(c, "어떤 걸 해볼까요?", "예: 물 한 잔 마시기", "이걸로 할게요", text -> {
                    vm.action = null;
                    vm.actionText = text;
                    vm.category = Categories.CUSTOM;
                    vm.minutes = 5;
                    go(StepViewModel.Stage.DO);
                })), Ui.lpWeight(1));
        Ui.add(content, row, 20);

        // 담아둔 미션 (하루 탭과 같은 목록)
        List<Action> saved = Graph.quests().savedActions();
        if (!saved.isEmpty()) {
            Ui.add(content, Ui.label(c, "담아둔 미션 " + saved.size() + "/" + com.naite.app.domain.QuestPicker.MAX_SAVED), 24);
            for (Action a : saved) {
                LinearLayout srow = Ui.hbox(c);
                srow.addView(Ui.categoryIcon(c, a.category, 32));
                TextView t = Ui.body(c, a.text);
                t.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 4), 0);
                srow.addView(t, Ui.lpWeight(1));

                // 하기
                srow.addView(Ui.quiet(c, "하기", Palette.ACCENT, v -> {
                    Graph.quests().startDoing(a.id);
                    vm.action = a;
                    vm.actionText = a.text;
                    vm.category = a.category;
                    vm.minutes = a.minutes;
                    go(StepViewModel.Stage.DO);
                }));

                // 빼기
                srow.addView(Ui.iconButton(c, R.drawable.ic_close, a.text + " 빼기", Palette.TEXT_SUB, v -> {
                    Graph.quests().removeSaved(a.id);
                    render();
                }));
                Ui.add(content, srow, 6);
            }
        }

        // 많이 무거운 날: 쉬어가기는 고를 수 있게만 (바로 안 띄움)
        if (vm.moodBefore == Moods.HEAVIEST) {
            com.google.android.material.button.MaterialButton rest = Ui.secondary(c, "쉬어가기 · 숨쉬기, 10분 파도 넘기기", v -> {
                vm.restChosen = true;
                go(StepViewModel.Stage.HOLD_ON);
            });
            Ui.add(content, rest, 20);
        }

        // 지금은 안 할래요
        Ui.add(content, Ui.quiet(c, "지금은 안 할래요", Palette.TEXT_SUB, v -> {
            vm.reset();
            render();
            ((MainActivity) requireActivity()).showTab(MainActivity.TAB_DAY);
        }), 12);

        LinearLayout pageView = page(c, content);
        wrap.addView(pageView, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        return wrap;
    }

    private View pickCard(Context c, Recommender.Pick p) {
        MaterialCardView card = Ui.card(c);
        LinearLayout outer = Ui.hbox(c);
        outer.setGravity(Gravity.TOP);

        // 영역 아이콘
        View icon = Ui.categoryIcon(c, p.action.category, 40);
        LinearLayout.LayoutParams il = (LinearLayout.LayoutParams) icon.getLayoutParams();
        il.setMargins(Ui.dp(c, 16), Ui.dp(c, 18), 0, 0);
        outer.addView(icon);

        // 이름 + 분·영역 + 이유
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 14, 18);
        TextView name = Ui.text(c, p.action.text, 18, Palette.TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(name);
        String meta = p.action.minutes + "분 · " + Categories.name(p.action.category)
                + (p.action.favorite ? " · 즐겨찾기" : "");
        Ui.add(box, Ui.sub(c, meta), 4);
        if (p.reason != null) {
            Ui.add(box, Ui.text(c, p.reason, 15, Palette.ACCENT), 6);
        }
        outer.addView(box, Ui.lpWeight(1));

        // 담아두기
        View keep = Ui.iconButton(c, R.drawable.ic_bookmark, p.action.text + " 담아두기", Palette.ACCENT, v -> {
            if (Graph.quests().saveAction(p.action.id)) {
                vm.picks.remove(p);
                render();
                Ui.snack(root, "담아뒀어요. 하루 탭과 이 화면 아래에서 할 수 있어요", null);
            } else {
                Ui.snack(root, "담아둔 미션이 5개예요. 하나를 빼면 더 담을 수 있어요", null);
            }
        });

        // 더보기
        View more = Ui.iconButton(c, R.drawable.ic_more, p.action.text + " 더보기: 즐겨찾기, 나랑 안 맞아요",
                Palette.TEXT_SUB, null);

        // 담아두기 + 더보기 세로로 (미션 글자 칸 넓게)
        LinearLayout side = Ui.vbox(c);
        side.addView(keep);
        side.addView(more);
        LinearLayout.LayoutParams sl = Ui.lp(Ui.WRAP, Ui.WRAP);
        sl.setMargins(0, Ui.dp(c, 4), Ui.dp(c, 4), 0);
        outer.addView(side, sl);
        card.addView(outer);

        // 누르면 하기 화면
        card.setOnClickListener(v -> {
            vm.action = p.action;
            vm.actionText = p.action.text;
            vm.category = p.action.category;
            vm.minutes = p.action.minutes;
            go(StepViewModel.Stage.DO);
        });

        // 길게 누르기 / 더보기: 즐겨찾기, 나랑 안 맞아요
        View.OnLongClickListener menuOpener = v -> {
            PopupMenu menu = new PopupMenu(c, more);
            menu.getMenu().add(0, 1, 0, p.action.favorite ? "즐겨찾기 빼기" : "즐겨찾기");
            menu.getMenu().add(0, 2, 1, "나랑 안 맞아요");
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    Graph.repo().setFavorite(p.action.id, !p.action.favorite);
                } else {
                    Graph.repo().setHidden(p.action.id, true);
                    recommend();
                }
                render();
                return true;
            });
            menu.show();
            return true;
        };
        card.setOnLongClickListener(menuOpener);
        more.setOnClickListener(menuOpener::onLongClick);

        return card;
    }

    // 3. 하기

    private View doScreen(Context c) {
        if (vm.doStartedAt == 0) {
            vm.doStartedAt = Graph.now();
        }
        LinearLayout content = Ui.vbox(c);

        // 뒤로
        LinearLayout top = Ui.hbox(c);
        top.addView(Ui.iconButton(c, R.drawable.ic_back, "뒤로", Palette.TEXT, v -> {
            if (!handleBack()) {
                ((MainActivity) requireActivity()).showTab(MainActivity.TAB_DAY);
            }
        }));
        content.addView(top, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 아이콘 + 이름 + 분
        LinearLayout center = Ui.vbox(c);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        View catIcon = Ui.categoryIcon(c, vm.category, 64);
        Ui.add(center, catIcon, 32);
        ((LinearLayout.LayoutParams) catIcon.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;
        TextView name = Ui.display(c, vm.actionText);
        name.setGravity(Gravity.CENTER);
        Ui.add(center, name, 18);
        TextView minutes = Ui.sub(c, vm.minutes + "분 정도");
        minutes.setGravity(Gravity.CENTER);
        Ui.add(center, minutes, 8);

        // 타이머 (시간 재기 누르면 보임)
        TimerRingView timer = new TimerRingView(c);
        TextView timerLabel = Ui.sub(c, "");
        timerLabel.setGravity(Gravity.CENTER);
        FrameLayout timerBox = new FrameLayout(c);
        timerBox.addView(timer, new FrameLayout.LayoutParams(Ui.dp(c, 160), Ui.dp(c, 160), Gravity.CENTER));
        timerBox.addView(timerLabel, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));
        Ui.add(center, timerBox, 24);
        timerBox.setVisibility(vm.timerStartAt > 0 ? View.VISIBLE : View.GONE);
        View startTimer = Ui.quiet(c, "시간 재기", Palette.ACCENT, v -> {
            vm.timerStartAt = Graph.now();
            render();
        });
        startTimer.setVisibility(vm.timerStartAt > 0 ? View.GONE : View.VISIBLE);
        Ui.add(center, startTimer, 16);

        // 타이머 돌리기 (0.5초마다)
        if (vm.timerStartAt > 0) {
            long total = Math.max(1, vm.minutes) * 60_000L;
            ticker = new Runnable() {
                @Override
                public void run() {
                    long el = Graph.now() - vm.timerStartAt;
                    timer.setProgress(el / (float) total);
                    long left = Math.max(0, total - el) / 1000;
                    timerLabel.setText(String.format(Locale.KOREAN, "%d:%02d", left / 60, left % 60));
                    if (el < total) {
                        handler.postDelayed(this, 500);
                    }
                }
            };
            ticker.run();
        }

        // 내용은 가운데, "했어요"는 엄지 닿는 아래쪽
        center.setGravity(Gravity.CENTER);
        content.addView(center, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 했어요 / 오늘은 여기까지
        LinearLayout bottom = Ui.vbox(c);
        Ui.add(bottom, Ui.primary(c, "했어요", v -> finishStep(true)), 24);
        Ui.add(bottom, Ui.quiet(c, "오늘은 여기까지", Palette.TEXT_SUB, v -> finishStep(false)), 6);
        content.addView(bottom, Ui.lp(Ui.MATCH, Ui.WRAP));

        return page(c, content);
    }

    private void finishStep(boolean done) {
        // 기록 + 걸린 시간
        ensureStep();
        Step s = vm.step;
        s.completed = done;
        long started = vm.doStartedAt > 0 ? vm.doStartedAt : s.createdAt;
        s.durationSec = (int) ((Graph.now() - started) / 1000);
        Graph.repo().updateStep(s);
        vm.timerStartAt = 0;

        // 끝난 뒤 기분 물을지 (3시간에 한 번)
        vm.askAfter = done && com.naite.app.domain.MoodCadence.askAfter(
                Graph.repo().moods(Graph.todayKey()), Graph.now());

        // 완료 화면
        if (done) {
            go(StepViewModel.Stage.DONE);
        } else {
            vm.endedEarly = true;
            go(StepViewModel.Stage.DONE);
        }
    }

    // 4. 다시 기분 무게

    private View moodAfterScreen(Context c) {
        LinearLayout content = Ui.vbox(c);

        // 제목
        content.addView(Ui.display(c, "지금은\n어떤 무게예요?"));
        Ui.add(content, Ui.sub(c, "아까는 '" + Moods.label(vm.moodBefore) + "'였어요"), 6);

        // 고르면 기록하고 완료로
        Ui.add(content, MoodPicker.vertical(c, vm.moodBefore, Palette.TEXT, mood -> {
            RecordRepository repo = Graph.repo();
            MoodEntry e = repo.addMood(Graph.now(), mood, MoodEntry.AFTER);
            repo.linkMood(e.id, vm.step.id, MoodEntry.AFTER);
            vm.step.moodAfter = mood;
            repo.updateStep(vm.step);
            go(StepViewModel.Stage.DONE);
        }), 20);

        // 건너뛰기
        Ui.add(content, Ui.quiet(c, "건너뛰기", Palette.TEXT_SUB, v -> go(StepViewModel.Stage.DONE)), 12);
        return page(c, content);
    }

    // 5. 완료

    private View doneScreen(Context c) {
        LinearLayout content = Ui.vbox(c);
        LocalDate today = Graph.today();
        LinearLayout center = Ui.vbox(c);
        center.setGravity(Gravity.CENTER);

        // 오늘의 나무 + 작은 나이테
        com.naite.app.ui.rings.TreeView tree = new com.naite.app.ui.rings.TreeView(c);
        tree.setState(com.naite.app.domain.TodayTree.of(Graph.repo(), today));
        center.addView(tree, Ui.lp(Ui.MATCH, Ui.dp(c, 200)));
        RingView ring = new RingView(c);
        ring.setRings(RingCalculator.forMonth(YearMonth.from(today), today, Graph.repo(), Graph.startDay()));
        Ui.add(center, ring, 4);
        ring.getLayoutParams().width = Ui.dp(c, 72);
        ring.getLayoutParams().height = Ui.dp(c, 72);
        ((LinearLayout.LayoutParams) ring.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;

        // 겹 자라기 (나무가 살짝 자라 오르고 나이테 마지막 겹이 퍼짐)
        if (!Ui.reduceMotion(c)) {
            tree.setPivotY(Ui.dp(c, 200));
            tree.setScaleX(0.9f);
            tree.setScaleY(0.9f);
            tree.setAlpha(0.4f);
            tree.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(1400)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .start();
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
            a.setDuration(2000);
            a.addUpdateListener(an -> ring.setGrowProgress((float) an.getAnimatedValue()));
            ring.setGrowProgress(0f);
            a.start();
        }

        // 한 줄 + 설명
        TextView line = Ui.title(c, doneLine());
        line.setGravity(Gravity.CENTER);
        Ui.add(center, line, 20);
        TextView sub = Ui.sub(c, vm.endedEarly ? "멈춘 것도 기록돼요" : "오늘 나이테가 조금 두꺼워졌어요");
        sub.setGravity(Gravity.CENTER);
        Ui.add(center, sub, 6);
        content.addView(center, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 지금 기분 (선택, 3시간에 한 번만)
        if (vm.askAfter && vm.step != null && vm.step.moodAfter == null) {
            Ui.add(content, Ui.label(c, "지금 기분도 남길까요? (선택)"), 18);
            Ui.add(content, MoodPicker.horizontal(c, 1f, 0, mood -> {
                RecordRepository repo = Graph.repo();
                MoodEntry e = repo.addMood(Graph.now(), mood, MoodEntry.AFTER);
                repo.linkMood(e.id, vm.step.id, MoodEntry.AFTER);
                vm.step.moodAfter = mood;
                repo.updateStep(vm.step);
                render();
            }), 4);
        }

        // 한마디 (이 한 걸음 기록에 붙음)
        if (vm.step != null) {
            if (vm.savedNote == null) {
                Ui.add(content, Ui.label(c, "한마디 남기기 (선택)"), 16);

                // 입력칸
                LinearLayout noteRow = Ui.hbox(c);
                android.widget.EditText input = new android.widget.EditText(c);
                input.setHint("해보니 어땠는지 한 줄");
                input.setTextSize(17);
                input.setSingleLine(true);
                input.setBackground(Ui.rounded(c, Palette.CARD, 20));
                Ui.pad(input, 16, 10);
                noteRow.addView(input, Ui.lpWeight(1));

                // 함께 숲에도 보여주기 (기본 꺼짐)
                com.google.android.material.checkbox.MaterialCheckBox share = new com.google.android.material.checkbox.MaterialCheckBox(c);
                share.setText("함께 숲에도 보여주기");
                share.setTextColor(Palette.TEXT_SUB);
                share.setChecked(false);

                // 남기기
                com.google.android.material.button.MaterialButton saveNote = Ui.quiet(c, "남기기", Palette.ACCENT, v -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) {
                        return;
                    }

                    // 저장 + 공유 표시
                    Note n = NoteActions.keep(text, Graph.todayKey(), Note.SAME_DAY, vm.step.id);
                    boolean wantShare = share.isChecked() && Graph.share().isSharing();
                    if (wantShare) {
                        Graph.repo().setNoteShared(n.id, true);
                    }
                    vm.savedNote = text;
                    render();

                    // 위기 글이면 공유 안 됨
                    if (wantShare && !n.shared) {
                        Ui.snack(root, "기록에 남겼어요. 이 글은 함께 숲에는 보이지 않아요", null);
                    } else {
                        Ui.snack(root, wantShare ? "기록에 남기고 함께 숲에도 보여줘요" : "이 한 걸음 기록에 남겼어요", null);
                    }
                });
                noteRow.addView(saveNote);
                Ui.add(content, noteRow, 6);
                if (Graph.share().isSharing()) {
                    Ui.add(content, share, 0);
                }
            } else {
                // 남긴 한마디
                Ui.add(content, Ui.label(c, "남긴 한마디"), 16);
                Ui.add(content, Ui.body(c, vm.savedNote), 4);
            }
        }

        // 하나 더 / 하루로 가기
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        row.addView(Ui.secondary(c, "하나 더", v -> {
            int mood = vm.step != null && vm.step.moodAfter != null ? vm.step.moodAfter : vm.moodBefore;
            vm.reset();
            vm.moodBefore = mood;
            vm.stage = StepViewModel.Stage.PICK;
            recommend();
            go(StepViewModel.Stage.PICK);
        }), l);
        row.addView(Ui.primary(c, "하루로 가기", v -> {
            vm.reset();
            render();
            ((MainActivity) requireActivity()).showTab(MainActivity.TAB_DAY);
        }), Ui.lpWeight(1));
        Ui.add(content, row, 16);

        return page(c, content);
    }

    // 완료 화면 한 줄
    private String doneLine() {
        if (vm.endedEarly) {
            return "여기까지 기록했어요.";
        }

        Step s = vm.step;
        if (s == null || s.moodAfter == null) {
            return "한 걸음을 기록했어요.";
        }
        if (s.moodAfter > s.moodBefore) {
            return "기분이 한 칸 가벼워졌어요.";
        }
        if (s.moodAfter.equals(s.moodBefore)) {
            return "기분은 그대로예요. 한 걸음은 기록됐어요.";
        }

        return "기분이 더 무거워졌어요. 해본 건 기록됐어요.";
    }

    // 버티기 모드

    private View holdOnScreen(Context c) {
        LinearLayout content = Ui.vbox(c);

        // 위로 쏠리지 않게 가운데에 조용히
        content.setGravity(Gravity.CENTER);

        // 제목 + 이유
        TextView head = Ui.text(c, vm.restChosen ? "쉬어가기" : "많이 무거운 날이네요.", 22, Palette.HEAVY_TEXT);
        head.setGravity(Gravity.CENTER);
        Ui.add(content, head, 40);
        TextView why = Ui.text(c, vm.restChosen
                ? "숨쉬기, 버팀목, 파도 넘기기 중에 고를 수 있어요. 아무것도 안 하고 닫아도 돼요."
                : "요즘 무거운 날이 이어져서, 미션보다 쉬어가기를 먼저 보여드려요.", 16, Palette.HEAVY_TEXT);
        why.setGravity(Gravity.CENTER);
        why.setAlpha(0.8f);
        Ui.add(content, why, 8);

        // 위기 표현 있었으면 109 한 줄
        if (com.naite.app.domain.HeavySignal.of(Graph.repo(), Graph.today()).crisis) {
            TextView line = com.naite.app.ui.common.CrisisLine.build(c, Palette.HEAVY_TEXT);
            line.setGravity(Gravity.CENTER);
            Ui.add(content, line, 12);
        }

        // 숨쉬기
        Action breath = Graph.repo().action(Recommender.HOLD_ON_ACTION_ID);
        BreathView breathView = new BreathView(c);
        if (vm.breathing) {
            Ui.add(content, breathView, 28);
            breathView.getLayoutParams().width = Ui.dp(c, 220);
            breathView.getLayoutParams().height = Ui.dp(c, 220);
            breathView.start();
            TextView done = Ui.text(c, "", 15, Palette.HEAVY_TEXT);
            done.setGravity(Gravity.CENTER);
            Ui.add(content, done, 8);

            // 세 번 숨쉬면(30초) 조용히 한 줄만
            handler.postDelayed(() -> {
                breathView.stop();
                done.setText("세 번 쉬었어요.");
            }, 30_000);
        } else {
            TextView small = Ui.text(c, "숨을 천천히 세 번 쉬어 보기", 17, Palette.HEAVY_TEXT);
            small.setGravity(Gravity.CENTER);
            if (breath != null) {
                small.setContentDescription(breath.text);
            }
            Ui.add(content, small, 36);
            Ui.add(content, Ui.heavy(c, "시작", v -> {
                vm.breathing = true;
                render();
            }), 12);
        }

        // 버팀목
        LinearLayout bottom = Ui.vbox(c);
        if (Graph.repo().safetyPlan().isEmpty()) {
            TextView t = Ui.text(c, "내 버팀목은 설정에서 미리 적어 둘 수 있어요", 15, Palette.HEAVY_TEXT);
            t.setGravity(Gravity.CENTER);
            Ui.add(bottom, t, 8);
        } else {
            Ui.add(bottom, Ui.heavy(c, "내 버팀목 열기",
                    v -> ((MainActivity) requireActivity()).push(new SafetyPlanFragment())), 8);
        }

        // 미션 보기 / 파도 넘기기 / 닫기
        Ui.add(bottom, Ui.heavy(c, "미션 보기", v -> {
            if (vm.picks.isEmpty()) {
                recommend();
            }
            go(StepViewModel.Stage.PICK);
        }), 10);
        Ui.add(bottom, Ui.heavy(c, "파도 넘기기", v -> {
            vm.waveStartAt = Graph.now();
            go(StepViewModel.Stage.WAVE);
        }), 10);
        Ui.add(bottom, Ui.quiet(c, "닫기", Palette.HEAVY_TEXT, v -> {
            vm.reset();
            render();
            ((MainActivity) requireActivity()).showTab(MainActivity.TAB_DAY);
        }), 16);
        Ui.add(content, bottom, 40);

        return page(c, content);
    }

    // 파도 넘기기

    private View waveScreen(Context c) {
        // 아래 파도
        FrameLayout frame = new FrameLayout(c);
        WaveView wave = new WaveView(c);
        frame.addView(wave, new FrameLayout.LayoutParams(Ui.MATCH, Ui.dp(c, 200), Gravity.BOTTOM));

        // 안내 + 남은 시간 + 1분마다 바뀌는 할 일
        LinearLayout content = Ui.vbox(c);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(content, 24, 32);
        TextView head = Ui.text(c, "강한 감정은 시간이 지나면 조금씩 약해지는 경우가 많아요.\n10분 동안 아래 안내를 따라 해 볼 수 있어요.", 18, Palette.HEAVY_TEXT);
        head.setGravity(Gravity.CENTER);
        content.addView(head);
        TextView clock = Ui.text(c, "10:00", 56, Palette.HEAVY_TEXT);
        clock.setGravity(Gravity.CENTER);
        Ui.add(content, clock, 32);
        TextView guide = Ui.text(c, "", 16, Palette.HEAVY_TEXT);
        guide.setGravity(Gravity.CENTER);
        Ui.add(content, guide, 20);
        View stop = Ui.quiet(c, "멈추기", Palette.HEAVY_TEXT, v -> go(StepViewModel.Stage.HOLD_ON));
        Ui.add(content, stop, 28);
        frame.addView(content, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));

        // 0.5초마다 시계 갱신
        ticker = new Runnable() {
            @Override
            public void run() {
                long el = Graph.now() - vm.waveStartAt;

                // 10분 끝
                if (el >= WAVE_MILLIS) {
                    clock.setText("0:00");
                    guide.setText("10분이 지났어요. 필요하면 다시 시작할 수 있어요.");
                    ((TextView) stop).setText("돌아가기");
                    return;
                }

                // 남은 시간 + 할 일 (1분마다 바뀜)
                long left = (WAVE_MILLIS - el) / 1000;
                clock.setText(String.format(Locale.KOREAN, "%d:%02d", left / 60, left % 60));
                guide.setText(WAVE_GUIDES[(int) (el / 60_000) % WAVE_GUIDES.length]);
                handler.postDelayed(this, 500);
            }
        };
        ticker.run();

        return frame;
    }

    private void stopTicker() {
        handler.removeCallbacksAndMessages(null);
        ticker = null;
    }
}
