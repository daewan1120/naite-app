// app/src/main/java/com/naite/app/ui/day/DayFragment.java
package com.naite.app.ui.day;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.DayKey;
import com.naite.app.domain.Greeting;
import com.naite.app.domain.Insights;
import com.naite.app.domain.TodayTree;
import com.naite.app.notify.Hello;
import com.naite.app.ui.common.MoodPicker;
import com.naite.app.domain.Moods;
import com.naite.app.domain.RingCalculator;
import com.naite.app.domain.TimeOfDay;
import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.CrisisLine;
import com.naite.app.ui.common.DayCardView;
import com.naite.app.ui.common.DaySheet;
import com.naite.app.ui.common.NoteActions;
import com.naite.app.ui.rings.RingView;
import com.naite.app.ui.rings.TreeView;
import com.naite.app.ui.settings.SettingsFragment;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

// 하루 탭 (첫 화면): 오늘의 나무, 안부 한 줄, 이번 주 줄, 오늘 카드, 글 쓰는 칸
// 지난 날은 이번 주 줄의 날짜 칸을 눌러 바로 꺼내 봄
public class DayFragment extends Fragment {
    private static final String KEY_DRAFT = "note_draft";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable onChange = this::refresh;
    private final Runnable hidePeek = this::hidePeek;

    private TextView dateLabel;
    private TextView nightLabel;
    private TreeView tree;
    private RingView peek;
    private TextView peekHint;
    private boolean peeking;
    private TextView greeting;
    private LinearLayout crisisSlot;
    private LinearLayout weekRow;
    private LinearLayout returnSlot;
    private LinearLayout askSlot;
    private LinearLayout discoverySlot;
    private LinearLayout questSlot;
    private final Runnable onQuest = this::buildQuest;
    private DayCardView card;
    private EditText input;
    private LinearLayout inputActions;
    private View inputBox;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        LinearLayout root = Ui.vbox(c);
        root.setBackgroundColor(Palette.BG);

        // 스크롤 내용
        ScrollView scroll = new ScrollView(c);
        LinearLayout content = Ui.vbox(c);
        Ui.pad(content, 20, 8);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 맨 위 줄: 날짜, 설정
        LinearLayout header = Ui.hbox(c);
        LinearLayout dates = Ui.vbox(c);
        dateLabel = Ui.title(c, "");
        dates.addView(dateLabel);
        nightLabel = Ui.caption(c, "어제의 밤 · 하루는 새벽 5시에 바뀌어요");
        dates.addView(nightLabel);
        header.addView(dates, Ui.lpWeight(1));
        header.addView(Ui.iconButton(c, R.drawable.ic_settings, "설정", Palette.TEXT_SUB,
                v -> ((MainActivity) requireActivity()).push(new SettingsFragment())));
        content.addView(header);

        // 3일 이상 쉬었다 돌아온 날 카드 (가장 먼저)
        returnSlot = Ui.vbox(c);
        content.addView(returnSlot);

        // 오늘의 나무 (누르면 이번 달 나이테가 잠깐 비침)
        FrameLayout treeFrame = new FrameLayout(c);
        tree = new TreeView(c);
        peek = new RingView(c);
        peek.setAlpha(0f);
        peek.setVisibility(View.INVISIBLE);
        treeFrame.addView(tree, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH);
        pl.setMargins(Ui.dp(c, 40), Ui.dp(c, 20), Ui.dp(c, 40), Ui.dp(c, 20));
        treeFrame.addView(peek, pl);
        treeFrame.setOnClickListener(v -> onTreeTap());
        treeFrame.setContentDescription("오늘의 나무. 누르면 이번 달 나이테가 잠깐 보여요");
        Ui.add(content, treeFrame, 0);
        treeFrame.getLayoutParams().height = Ui.dp(c, 230);
        peekHint = Ui.caption(c, "");
        peekHint.setGravity(Gravity.CENTER);
        content.addView(peekHint);

        // 안부 한 줄 / 109 한 줄 / 알림 묻기
        greeting = Ui.text(c, "", 17, Palette.TEXT);
        greeting.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.add(content, greeting, 2);
        crisisSlot = Ui.vbox(c);
        crisisSlot.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(crisisSlot);
        askSlot = Ui.vbox(c);
        content.addView(askSlot);

        // 오늘 카드 (무게 고르기가 첫 화면에 보이게 나무 바로 아래)
        MaterialCardView cardBox = Ui.card(c);
        card = new DayCardView(c);
        Ui.pad(card, 20, 18);
        cardBox.addView(card);
        Ui.add(content, cardBox, 14);

        // 이번 주 (날짜 칸 누르면 그날 하루카드)
        MaterialCardView weekCard = Ui.card(c);
        LinearLayout weekBox = Ui.vbox(c);
        Ui.pad(weekBox, 12, 6);
        LinearLayout weekHead = Ui.hbox(c);
        TextView weekTitle = Ui.label(c, "이번 주");
        weekTitle.setPadding(Ui.dp(c, 8), 0, 0, 0);
        weekHead.addView(weekTitle, Ui.lpWeight(1));
        com.google.android.material.button.MaterialButton toCal = Ui.quiet(c, "달력 보기", Palette.ACCENT,
                v -> ((MainActivity) requireActivity()).showMonth());
        toCal.setIconResource(R.drawable.ic_calendar);
        toCal.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
        toCal.setIconSize(Ui.dp(c, 18));
        weekHead.addView(toCal);
        weekBox.addView(weekHead);
        weekRow = Ui.hbox(c);
        weekBox.addView(weekRow, Ui.lp(Ui.MATCH, Ui.WRAP));
        weekCard.addView(weekBox);
        Ui.add(content, weekCard, 12);

        // 작은 미션 / 작은 발견
        questSlot = Ui.vbox(c);
        content.addView(questSlot);
        discoverySlot = Ui.vbox(c);
        content.addView(discoverySlot);

        content.addView(Ui.space(c, 16));

        // 글 쓰는 칸 (아래 고정)
        inputBox = buildInput(c);
        root.addView(inputBox, Ui.lp(Ui.MATCH, Ui.WRAP));

        return root;
    }

    private View buildInput(Context c) {
        LinearLayout box = Ui.vbox(c);
        box.setBackgroundColor(Palette.CARD);
        box.addView(Ui.divider(c));
        LinearLayout inner = Ui.vbox(c);
        Ui.pad(inner, 16, 10);
        box.addView(inner);

        // 입력칸 (임시 저장된 글 있으면 이어서)
        input = new EditText(c);
        input.setHint("남기고 싶은 말이 있으면 적어요 (선택)");
        input.setTextSize(17);
        input.setTextColor(Palette.TEXT);
        input.setHintTextColor(Palette.TEXT_SUB);
        input.setMaxLines(6);
        input.setMinHeight(Ui.dp(c, 48));
        input.setBackground(Ui.rounded(c, Palette.BG, 24));
        Ui.pad(input, 18, 12);
        input.setText(Graph.prefs().getString(KEY_DRAFT, ""));
        inner.addView(input, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 흙에 묻기 / 간직하기
        inputActions = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        inputActions.addView(Ui.secondary(c, "흙에 묻기", v -> bury()), l);
        inputActions.addView(Ui.primary(c, "간직하기", v -> keep()), Ui.lpWeight(1));
        Ui.add(inner, inputActions, 10);
        TextView explain = Ui.caption(c, "간직하기: 오늘 카드에 저장 · 흙에 묻기: 저장하지 않고 지우기");
        explain.setGravity(Gravity.CENTER);
        Ui.add(inner, explain, 6);

        // 글 있을 때만 버튼 보이기
        boolean has = input.getText().toString().trim().length() > 0;
        inputActions.setVisibility(has ? View.VISIBLE : View.GONE);
        explain.setVisibility(has ? View.VISIBLE : View.GONE);
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int d) {}

            @Override
            public void afterTextChanged(Editable s) {
                boolean on = !s.toString().trim().isEmpty();
                inputActions.setVisibility(on ? View.VISIBLE : View.GONE);
                explain.setVisibility(on ? View.VISIBLE : View.GONE);
            }
        });

        return box;
    }

    @Override
    public void onStart() {
        super.onStart();
        Graph.repo().addListener(onChange);
        Graph.quests().addListener(onQuest);
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        Graph.repo().removeListener(onChange);
        Graph.quests().removeListener(onQuest);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            refresh();
        }
    }

    @Override
    public void onPause() {
        super.onPause();

        // 쓰다가 나가도 이어서 쓰게 임시 저장
        if (input != null) {
            Graph.prefs().edit().putString(KEY_DRAFT, input.getText().toString()).apply();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
    }

    public void refreshNow() {
        refresh();
    }

    private void refresh() {
        if (getView() == null) {
            return;
        }

        // 오늘 기록
        RecordRepository repo = Graph.repo();
        long now = Graph.now();
        LocalDate today = Graph.today();
        String key = DayKey.of(today);
        DayMark mark = repo.dayMark(key);
        boolean stepToday = !repo.steps(key).isEmpty();

        // 날짜 / 나무 / 나이테
        dateLabel.setText(DayCardView.dateLabel(today));
        nightLabel.setVisibility(DayKey.isLateNight(now) ? View.VISIBLE : View.GONE);
        tree.setState(TodayTree.of(repo, today));
        peek.setRings(RingCalculator.forMonth(YearMonth.from(today), today, repo, Graph.startDay()));

        // 안부 한 줄 (돌아온 날 카드 있으면 숨김)
        greeting.setText(Greeting.of(Graph.isFirstOpen(), Graph.returnedAfterGap(), mark, stepToday,
                !repo.moods(key).isEmpty(), TimeOfDay.of(now)));
        buildReturnCard(key);
        greeting.setVisibility(returnSlot.getChildCount() > 0 ? View.GONE : View.VISIBLE);

        // 카드들
        buildAskCard();
        buildDiscovery(today);
        buildQuest();

        // 흙에 묻은 글에 위기 표현 → 안부 자리에 109 한 줄 (그날 하루 동안)
        crisisSlot.removeAllViews();
        if (mark.crisisNoteId != null && mark.crisisNoteId == DayMark.BURIED_NOTE) {
            TextView line = CrisisLine.build(requireContext());
            line.setGravity(Gravity.CENTER);
            crisisSlot.addView(line);
        }

        // 이번 주 / 오늘 카드
        buildWeek(today);
        card.bind(key, true);
    }

    @Override
    public void onResume() {
        super.onResume();

        // 매달 첫 실행: 지난 달 나무 심기 (한 달에 한 번)
        if (isHidden() || !Graph.isOnboarded()) {
            return;
        }
        handler.postDelayed(() -> {
            if (isAdded() && !isHidden()) {
                MonthRecapSheet.maybeShow(requireActivity());
            }
        }, 600);
    }

    private void buildReturnCard(String todayKey) {
        Context c = requireContext();
        returnSlot.removeAllViews();

        // 돌아온 날 아니거나 오늘 닫았으면 끝
        boolean closed = todayKey.equals(Graph.prefs().getString("return_card_closed", null));
        if (!Graph.returnedAfterGap() || closed) {
            return;
        }

        MaterialCardView card = Ui.card(c);
        card.setCardBackgroundColor(Palette.ACCENT_SOFT);
        card.setStrokeWidth(0);
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 20, 18);

        // 제목 + 닫기
        LinearLayout head = Ui.hbox(c);
        head.addView(Ui.heading(c, "오랜만이에요"), Ui.lpWeight(1));
        head.addView(Ui.iconButton(c, R.drawable.ic_close, "닫기", Palette.TEXT_SUB, v -> {
            Graph.prefs().edit().putString("return_card_closed", todayKey).apply();
            refresh();
        }));
        box.addView(head);
        Ui.add(box, Ui.body(c, "기록하지 않은 날은 '쉬는 날'로 표시돼요. 따로 채울 건 없어요."), 2);

        // 오늘 기분 아직 없으면 고르는 줄
        if (Graph.repo().moods(todayKey).isEmpty()) {
            Ui.add(box, Ui.sub(c, "원하면 지금 기분만 골라 둘 수 있어요"), 12);
            Ui.add(box, MoodPicker.horizontal(c, 1f, 0, m -> {
                Graph.prefs().edit().putString("return_card_closed", todayKey).apply();
                Graph.repo().addMood(Graph.now(), m, MoodEntry.ALONE);
                Ui.snack(requireView(), "오늘 기분을 남겼어요", inputBox);
            }), 4);
        }

        card.addView(box);
        Ui.add(returnSlot, card, 8);
    }

    // 세 번째 연 날쯤 한 번만: 안부 물어도 될지
    private void buildAskCard() {
        Context c = requireContext();
        askSlot.removeAllViews();
        if (!Hello.shouldAsk()) {
            return;
        }

        MaterialCardView card = Ui.card(c);
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 20, 16);

        // 종 + 제목
        LinearLayout head = Ui.hbox(c);
        android.widget.ImageView bell = new android.widget.ImageView(c);
        bell.setImageResource(R.drawable.ic_bell);
        bell.setImageTintList(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
        head.addView(bell, Ui.lp(Ui.dp(c, 22), Ui.dp(c, 22)));
        TextView t = Ui.heading(c, "알림을 받을까요?");
        t.setPadding(Ui.dp(c, 10), 0, 0, 0);
        head.addView(t, Ui.lpWeight(1));
        box.addView(head);
        Ui.add(box, Ui.sub(c, "하루 한 번 이하, 소리 없이 와요. 시간은 직접 정하고, 알림을 자주 넘기면 횟수가 줄어요."), 6);

        // 받지 않기 / 시간 정하기
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        row.addView(Ui.secondary(c, "받지 않기", v -> {
            Hello.markAsked();
            refresh();
            Ui.snack(requireView(), "설정에서 언제든 켤 수 있어요", inputBox);
        }), l);
        row.addView(Ui.primary(c, "시간 정하기", v -> HelloSetup.pickTime((MainActivity) requireActivity(), () -> {
            refresh();
            Ui.snack(requireView(), "매일 " + HelloSetup.timeLabel() + "쯤 알림을 보낼게요", inputBox);
        })), Ui.lpWeight(1));
        Ui.add(box, row, 12);

        card.addView(box);
        Ui.add(askSlot, card, 16);
    }

    // 작은 퀘스트: 누구나 할 수 있는 1~5분짜리가 하나씩 계속
    // 다른 거 / 담아두기 / 지금 하기. 담아둔 건 아래에 남음
    private void buildQuest() {
        if (questSlot == null || getContext() == null) {
            return;
        }

        Context c = requireContext();
        questSlot.removeAllViews();
        com.naite.app.data.QuestStore qs = Graph.quests();
        com.naite.app.data.model.Action q = qs.current();

        MaterialCardView card = Ui.card(c);
        LinearLayout box = Ui.vbox(c);
        Ui.pad(box, 20, 16);

        // 제목
        LinearLayout head = Ui.hbox(c);
        head.addView(Ui.label(c, "작은 미션"), Ui.lpWeight(1));
        head.addView(Ui.caption(c, "누구나 할 수 있는 1~5분짜리"));
        box.addView(head);

        // 지금 퀘스트
        if (q != null) {
            // 아이콘 + 이름 + 분·영역
            LinearLayout row = Ui.hbox(c);
            row.addView(Ui.categoryIcon(c, q.category, 44));
            LinearLayout texts = Ui.vbox(c);
            texts.setPadding(Ui.dp(c, 14), 0, 0, 0);
            TextView name = Ui.text(c, q.text, 18, Palette.TEXT);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            texts.addView(name);
            texts.addView(Ui.caption(c, q.minutes + "분 · " + com.naite.app.domain.Categories.name(q.category)));
            row.addView(texts, Ui.lpWeight(1));
            Ui.add(box, row, 12);

            // 지금 하기 (큰 글씨에서도 안 넘치게 한 줄 전체)
            final long qid = q.id;
            com.google.android.material.button.MaterialButton go = Ui.primary(c, "지금 하기", v -> doQuest(qid));
            go.setContentDescription(q.text + " 지금 하기");
            Ui.add(box, go, 12);

            // 다른 거 / 담아두기 (그 아래 반씩)
            LinearLayout buttons = Ui.hbox(c);
            buttons.addView(Ui.quiet(c, "다른 거", Palette.TEXT_SUB, v -> qs.skip()), Ui.lpWeight(1));
            boolean canSave = qs.canSave();
            com.google.android.material.button.MaterialButton save = Ui.quiet(c,
                    !canSave ? "5개 다 담았어요" : qs.saved().isEmpty() ? "담아두기"
                            : "담아두기 " + qs.saved().size() + "/" + com.naite.app.domain.QuestPicker.MAX_SAVED, Palette.ACCENT, v -> {
                        if (qs.saveCurrent()) {
                            Ui.snack(requireView(), "담아뒀어요. 아래 목록과 한 걸음 탭에서 할 수 있어요", inputBox);
                        }
                    });
            save.setEnabled(canSave);
            buttons.addView(save, Ui.lpWeight(1));
            Ui.add(box, buttons, 4);
        }

        // 담아둔 미션
        java.util.List<com.naite.app.data.model.Action> saved = qs.savedActions();
        if (!saved.isEmpty()) {
            Ui.add(box, Ui.divider(c), 12);
            Ui.add(box, Ui.label(c, "담아둔 미션 " + saved.size() + "/" + com.naite.app.domain.QuestPicker.MAX_SAVED), 12);
            for (com.naite.app.data.model.Action a : saved) {
                LinearLayout row = Ui.hbox(c);
                row.addView(Ui.categoryIcon(c, a.category, 32));
                TextView t = Ui.body(c, a.text);
                t.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 4), 0);
                row.addView(t, Ui.lpWeight(1));

                // 하기 / 빼기
                final long id = a.id;
                row.addView(Ui.quiet(c, "하기", Palette.ACCENT, v -> doQuest(id)));
                row.addView(Ui.iconButton(c, R.drawable.ic_close, a.text + " 빼기", Palette.TEXT_SUB,
                        v -> qs.removeSaved(id)));
                Ui.add(box, row, 6);
            }
        }

        card.addView(box);
        Ui.add(questSlot, card, 12);
    }

    private void doQuest(long actionId) {
        Graph.quests().startDoing(actionId);
        ((MainActivity) requireActivity()).startStepWithAction(actionId);
    }

    // 작은 발견 (기록한 날 3일 이상, 날마다 한 문장)
    private void buildDiscovery(LocalDate today) {
        Context c = requireContext();
        discoverySlot.removeAllViews();
        String line = Insights.today(Graph.repo().allSteps(), Graph.repo().recordedDays(), today);
        if (line == null) {
            return;
        }

        MaterialCardView card = Ui.card(c);
        LinearLayout row = Ui.hbox(c);
        row.setGravity(Gravity.TOP);
        Ui.pad(row, 18, 16);

        // 잎 아이콘
        android.widget.ImageView leaf = new android.widget.ImageView(c);
        leaf.setImageResource(R.drawable.ic_leaf);
        leaf.setImageTintList(android.content.res.ColorStateList.valueOf(Palette.LEAF_SHADOW));
        LinearLayout.LayoutParams ll = Ui.lp(Ui.dp(c, 22), Ui.dp(c, 22));
        ll.topMargin = Ui.dp(c, 2);
        row.addView(leaf, ll);

        // 제목 + 문장
        LinearLayout texts = Ui.vbox(c);
        texts.setPadding(Ui.dp(c, 12), 0, 0, 0);
        texts.addView(Ui.label(c, "작은 발견"));
        Ui.add(texts, Ui.body(c, line), 2);
        row.addView(texts, Ui.lpWeight(1));

        card.addView(row);
        card.setContentDescription("작은 발견. " + line);
        Ui.add(discoverySlot, card, 12);
    }

    // 이번 주 (일 ~ 토) 일곱 칸
    private void buildWeek(LocalDate today) {
        Context c = requireContext();
        weekRow.removeAllViews();
        LocalDate sunday = today.minusDays(today.getDayOfWeek().getValue() % 7);
        RecordRepository repo = Graph.repo();
        LocalDate start = Graph.startDay();

        for (int i = 0; i < 7; i++) {
            LocalDate d = sunday.plusDays(i);
            boolean isToday = d.equals(today);

            // 쓰기 시작 전 날은 앞으로 올 날처럼 비움 (쉬는 날로 안 그림)
            boolean beforeStart = d.isBefore(start);
            boolean future = d.isAfter(today) || beforeStart;

            // 그날 기분 + 한 걸음 수
            String key = DayKey.of(d);
            List<MoodEntry> moods = future ? null : repo.moods(key);
            int mood = moods == null || moods.isEmpty() ? 0 : moods.get(0).mood;
            int steps = future ? 0 : repo.steps(key).size();

            // 요일 + 날짜
            LinearLayout cell = Ui.vbox(c);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            Ui.pad(cell, 0, 8);
            TextView wd = Ui.caption(c, d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.KOREAN));
            wd.setGravity(Gravity.CENTER);
            cell.addView(wd);
            TextView num = Ui.text(c, isToday ? "오늘" : String.valueOf(d.getDayOfMonth()), 13,
                    isToday ? Palette.ACCENT : Palette.TEXT);
            num.setGravity(Gravity.CENTER);
            if (isToday) {
                num.setTypeface(Typeface.DEFAULT_BOLD);
            }
            cell.addView(num);

            // 기분 원
            View token;
            if (future) {
                // 앞으로 올 날: 빈칸 + 흐리게
                token = new View(c);
                token.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30)));
                num.setAlpha(0.35f);
                wd.setAlpha(0.35f);
            } else if (mood > 0) {
                token = Ui.moodToken(c, mood, 30, false, 1f);
            } else if (isToday) {
                // 오늘 아직 안 고름: 점선 원
                token = new View(c);
                GradientDrawable dashed = new GradientDrawable();
                dashed.setShape(GradientDrawable.OVAL);
                dashed.setStroke(Ui.dp(c, 1.5f), Palette.TEXT_SUB, Ui.dp(c, 3), Ui.dp(c, 3));
                token.setBackground(dashed);
                token.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(c, 28), Ui.dp(c, 28)));
            } else {
                // 쉬는 날
                token = Ui.moodToken(c, 0, 30, false, 0.6f);
            }
            Ui.add(cell, token, 6);
            ((LinearLayout.LayoutParams) token.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;

            // 한 걸음 점
            LinearLayout dots = Ui.hbox(c);
            dots.setGravity(Gravity.CENTER);
            for (int k = 0; k < Math.min(3, steps); k++) {
                View dot = Ui.circle(c, Palette.LEAF_SHADOW, 4, false, 1f);
                ((LinearLayout.LayoutParams) dot.getLayoutParams()).setMargins(Ui.dp(c, 1.5f), 0, Ui.dp(c, 1.5f), 0);
                dots.addView(dot);
            }
            dots.setMinimumHeight(Ui.dp(c, 8));
            Ui.add(cell, dots, 3);

            // 오늘 바탕 + 누르기
            if (isToday) {
                cell.setBackground(Ui.rounded(c, Palette.ACCENT_SOFT, 14));
            }
            if (!future) {
                cell.setOnClickListener(v -> DaySheet.show(c, key, null));
                if (!isToday) {
                    Ui.ripple(cell);
                }
                cell.setContentDescription(DayCardView.dateLabel(d) + (isToday ? ", 오늘" : "") + ", "
                        + (mood > 0 ? Moods.label(mood) : isToday ? "아직 무게를 고르지 않았어요" : "쉬는 날")
                        + (steps > 0 ? ", 한 걸음 " + steps + "개" : "") + ". 누르면 그날을 꺼내 봐요");
            } else {
                cell.setContentDescription(DayCardView.dateLabel(d) + (beforeStart ? ", 무울을 쓰기 전" : ", 아직 오지 않은 날"));
            }

            LinearLayout.LayoutParams lp = Ui.lpWeight(1);
            lp.setMargins(Ui.dp(c, 1), 0, Ui.dp(c, 1), 0);
            weekRow.addView(cell, lp);
        }
    }

    private void onTreeTap() {
        // 이미 보이면 닫기
        if (peeking) {
            hidePeek();
            return;
        }

        // 나이테 비추기 (3초 뒤 닫힘)
        peeking = true;
        peek.setVisibility(View.VISIBLE);
        peek.animate().alpha(1f).setDuration(300).start();
        tree.animate().alpha(0.08f).setDuration(300).start();
        peekHint.setText("이번 달 나이테예요. 가운데가 1일, 바깥이 오늘");
        handler.postDelayed(hidePeek, 3000);
    }

    private void hidePeek() {
        handler.removeCallbacks(hidePeek);
        if (!peeking || peek == null) {
            return;
        }

        peeking = false;
        peekHint.setText("");
        peek.animate().alpha(0f).setDuration(300).withEndAction(() -> peek.setVisibility(View.INVISIBLE)).start();
        tree.animate().alpha(1f).setDuration(300).start();
    }

    private void keep() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }

        NoteActions.keep(text, Graph.todayKey(), Note.SAME_DAY, null);
        clearInput();
        Ui.snack(requireView(), "오늘 카드에 저장했어요", inputBox);
    }

    // 흙에 묻기: 글자가 흙으로 내려가 스며듦 (1.5초), 저장 안 함
    private void bury() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }

        inputActions.setVisibility(View.GONE);
        boolean still = Ui.reduceMotion(requireContext());
        input.animate()
                .alpha(0f)
                .translationY(still ? 0 : Ui.dp(requireContext(), 40))
                .scaleY(still ? 1f : 0.6f)
                .setDuration(still ? 600 : 1500)
                .withEndAction(() -> {
                    // 묻기 + 입력칸 되돌리기
                    NoteActions.bury(text, Graph.todayKey());
                    clearInput();
                    input.setAlpha(1f);
                    input.setTranslationY(0);
                    input.setScaleY(1f);
                    if (isAdded()) {
                        Ui.snack(requireView(), "저장하지 않고 지웠어요", inputBox);
                    }
                })
                .start();
    }

    private void clearInput() {
        // 글 + 임시 저장 지우기
        input.setText("");
        Graph.prefs().edit().remove(KEY_DRAFT).apply();

        // 키보드 내리기
        input.clearFocus();
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        }
    }
}
