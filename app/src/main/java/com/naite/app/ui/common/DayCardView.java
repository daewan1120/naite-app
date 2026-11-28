// app/src/main/java/com/naite/app/ui/common/DayCardView.java
package com.naite.app.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.naite.app.Graph;
import com.naite.app.R;
import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.Categories;
import com.naite.app.domain.DayKey;
import com.naite.app.domain.Moods;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

// 하루카드 (하루 탭 오늘 + 나이테 탭 고른 날)
// 칸마다 작은 제목 (오늘의 무게 / 한 걸음 / 간직한 글). 기록 바뀌면 bind() 다시
public class DayCardView extends LinearLayout {
    private String dayKey;
    private boolean today;

    // 오늘 무게 이미 골랐을 때 "다시 고르기" 줄 펼쳤는지
    private boolean repick;

    public DayCardView(Context context) {
        super(context);
        setOrientation(VERTICAL);
    }

    // "12월 2일 수요일"
    public static String dateLabel(LocalDate d) {
        return d.getMonthValue() + "월 " + d.getDayOfMonth() + "일 "
                + d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN);
    }

    public void bind(String dayKey, boolean today) {
        bind(dayKey, today, !today);
    }

    public void bind(String dayKey, boolean today, boolean showDate) {
        // 다른 날로 바뀌면 다시 고르기 접기
        if (!dayKey.equals(this.dayKey)) {
            repick = false;
        }
        this.dayKey = dayKey;
        this.today = today;
        removeAllViews();

        // 그날 기록
        Context c = getContext();
        RecordRepository repo = Graph.repo();
        List<MoodEntry> moods = repo.moods(dayKey);
        List<Step> steps = repo.steps(dayKey);
        List<Note> notes = repo.notes(dayKey);
        DayMark mark = repo.dayMark(dayKey);
        boolean first = true;

        // 날짜
        if (showDate) {
            TextView title = Ui.heading(c, today ? "오늘 · " + dateLabel(DayKey.parse(dayKey)) : dateLabel(DayKey.parse(dayKey)));
            addView(title);
            first = false;
        }

        // 기분 무게
        Ui.add(this, Ui.label(c, today ? "오늘의 무게" : "그날의 무게"), first ? 0 : 14);
        if (moods.isEmpty()) {
            if (today) {
                // 오늘 아직 안 고름 → 고르는 줄
                Ui.add(this, Ui.sub(c, "지금 무게를 고르면 오늘 겹에 색이 들어요"), 4);
                Ui.add(this, MoodPicker.horizontal(c, 0.85f, 0,
                        m -> repo.addMood(Graph.now(), m, MoodEntry.ALONE)), 8);
            } else {
                // 지난 날 → 쉬는 날
                LinearLayout row = Ui.hbox(c);
                row.addView(Ui.moodToken(c, 0, 28, false, 1f));
                TextView t = Ui.body(c, "쉬는 날");
                t.setPadding(Ui.dp(c, 12), 0, 0, 0);
                row.addView(t);
                row.setContentDescription("쉬는 날");
                Ui.add(this, row, 8);
            }
        } else {
            // 원 흐름 (여러 번 골랐으면 처음 것 + 최근 두 개만)
            LinearLayout row = Ui.hbox(c);
            int n = moods.size();
            for (int i = 0; i < n; i++) {
                if (n > 4 && i > 0 && i < n - 2) {
                    if (i == 1) {
                        row.addView(Ui.sub(c, " → … "));
                    }
                    continue;
                }

                if (i > 0 && !(n > 4 && i == n - 2)) {
                    row.addView(Ui.sub(c, " → "));
                }
                row.addView(Ui.moodToken(c, moods.get(i).mood, i == 0 ? 32 : 20, false, 1f));
            }

            // 낭독기 설명
            int last = moods.get(moods.size() - 1).mood;
            StringBuilder desc = new StringBuilder("기분 무게 ").append(Moods.label(moods.get(0).mood));
            if (moods.size() > 1) {
                desc.append("에서 ").append(Moods.label(last));
            }

            if (moods.size() == 1) {
                // 한 번만 골랐으면 원 옆에 이름
                TextView label = Ui.body(c, Moods.label(last));
                label.setPadding(Ui.dp(c, 12), 0, 0, 0);
                row.addView(label, Ui.lpWeight(1));
                if (today) {
                    row.addView(repickButton(c, showDate));
                }
                row.setContentDescription(desc);
                Ui.add(this, row, 8);
            } else {
                // 여러 번 골랐으면 원 흐름 한 줄 + 아래에 지금 기분과 다시 고르기
                row.setContentDescription(desc);
                Ui.add(this, row, 8);
                LinearLayout now = Ui.hbox(c);
                now.addView(Ui.body(c, "지금 " + Moods.label(last)), Ui.lpWeight(1));
                if (today) {
                    now.addView(repickButton(c, showDate));
                }
                Ui.add(this, now, 2);
            }

            // 다시 고르기 펼침
            if (today && repick) {
                Ui.add(this, MoodPicker.horizontal(c, 1f, last, m -> {
                    repick = false;
                    repo.addMood(Graph.now(), m, MoodEntry.ALONE);
                }), 6);
                Ui.add(this, Ui.caption(c, "처음 고른 무게가 오늘 겹의 색이 되고, 다시 고른 건 흐름으로 남아요"), 2);
            }
        }

        // 흙과 물 (지난 날만)
        if (!today && (mark.buried() || mark.watered)) {
            LinearLayout row = Ui.hbox(c);
            if (mark.buried()) {
                row.addView(Ui.circle(c, Palette.SOIL_BURIED[1], 12, false, 1f));
                TextView t = Ui.sub(c, "흙에 묻은 글이 있는 날");
                t.setPadding(Ui.dp(c, 6), 0, Ui.dp(c, 14), 0);
                row.addView(t);
            }
            if (mark.watered) {
                row.addView(Ui.circle(c, Palette.WATER, 12, false, 1f));
                TextView t = Ui.sub(c, "물을 받은 날");
                t.setPadding(Ui.dp(c, 6), 0, 0, 0);
                row.addView(t);
            }
            Ui.add(this, row, 12);
        }

        // 한 걸음들 (없으면 칸 자체를 안 보여줌)
        if (!steps.isEmpty()) {
            Ui.add(this, Ui.divider(c), 16);
            Ui.add(this, Ui.label(c, "한 걸음"), 14);
            for (Step s : steps) {
                // 이름 + 전후 기분
                LinearLayout row = Ui.hbox(c);
                TextView name = Ui.body(c, s.actionText);
                name.setMaxLines(2);
                name.setEllipsize(TextUtils.TruncateAt.END);
                row.addView(name, Ui.lpWeight(1));
                row.addView(Ui.moodToken(c, s.moodBefore, 18, false, 1f));
                if (s.moodAfter != null) {
                    row.addView(Ui.sub(c, " → "));
                    row.addView(Ui.moodToken(c, s.moodAfter, 18, false, 1f));
                } else if (!s.completed) {
                    TextView t = Ui.caption(c, "  여기까지");
                    row.addView(t);
                }
                row.setContentDescription(s.actionText + ", " + Moods.label(s.moodBefore)
                        + (s.moodAfter != null ? "에서 " + Moods.label(s.moodAfter) : ""));
                Ui.add(this, row, 10);

                // 이 한 걸음에 남긴 한마디
                for (Note n : notes) {
                    if (n.stepId == null || n.stepId != s.id) {
                        continue;
                    }

                    TextView said = Ui.text(c, "“" + n.text + "”", 15, Palette.TEXT_SUB);
                    said.setPadding(Ui.dp(c, 12), 0, 0, 0);
                    Ui.add(this, said, 2);
                }
            }
        }

        // 간직한 글 (한 걸음에 붙은 한마디 빼고)
        java.util.List<Note> kept = new java.util.ArrayList<>();
        java.util.Set<Long> stepIds = new java.util.HashSet<>();
        for (Step s : steps) {
            stepIds.add(s.id);
        }
        for (Note n : notes) {
            if (n.stepId == null || !stepIds.contains(n.stepId)) {
                kept.add(n);
            }
        }
        if (!kept.isEmpty()) {
            Ui.add(this, Ui.divider(c), 16);
            Ui.add(this, Ui.label(c, "간직한 글"), 14);
            for (Note n : kept) {
                addNote(c, repo, n, mark);
            }
        }

        // 기록 없는 지난 날
        if (!today && moods.isEmpty() && steps.isEmpty() && notes.isEmpty()) {
            Ui.add(this, Ui.sub(c, "이날은 기록이 없어요."), 10);
        }

        // 지난 날: 지금 생각 덧붙이기 (그날 기분은 안 바꿈)
        if (!today) {
            View add = Ui.secondary(c, "지금 생각 덧붙이기", v ->
                    NoteActions.ask(c, "이날에 덧붙이기", "지금 드는 생각", "덧붙이기",
                            text -> NoteActions.keep(text, dayKey, Note.LATER, null)));
            com.google.android.material.button.MaterialButton mb = (com.google.android.material.button.MaterialButton) add;
            mb.setIconResource(R.drawable.ic_edit);
            mb.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
            mb.setIconSize(Ui.dp(c, 18));
            mb.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START);
            Ui.add(this, add, 18);
        }
    }

    private View repickButton(Context c, boolean showDate) {
        return Ui.quiet(c, repick ? "접기" : "다시 고르기", Palette.ACCENT, v -> {
            repick = !repick;
            bind(this.dayKey, this.today, showDate);
        });
    }

    private void addNote(Context c, RecordRepository repo, Note n, DayMark mark) {
        LinearLayout box = Ui.vbox(c);
        if (Note.LATER.equals(n.kind)) {
            box.addView(Ui.caption(c, "나중에 덧붙인 글"));
        }

        // 본문 (누르면 펼치기 / 접기)
        TextView body = Ui.body(c, n.text);
        body.setMaxLines(3);
        body.setEllipsize(TextUtils.TruncateAt.END);
        body.setOnClickListener(v -> {
            boolean collapsed = body.getMaxLines() == 3;
            body.setMaxLines(collapsed ? Integer.MAX_VALUE : 3);
        });
        box.addView(body);

        // 읽힌 감정 + "아니에요"
        if (n.emotion != null) {
            LinearLayout row = Ui.hbox(c);
            String label = n.emotion.label();
            TextView e = Ui.text(c, "글에서 읽힌 감정: " + label, 15, Palette.TEXT_SUB);
            e.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
            row.addView(e, Ui.lpWeight(1));
            row.addView(Ui.quiet(c, "아니에요", Palette.TEXT_SUB, v ->
                    NoteActions.ask(c, "어떤 감정에 더 가까워요?", "예: 서운함", "고치기",
                            text -> repo.correctEmotion(n.id, text))));
            Ui.add(box, row, 0);
        }

        // 위기 글이면 109 한 줄
        if (mark.crisisNoteId != null && mark.crisisNoteId == n.id) {
            box.addView(CrisisLine.build(c));
        }

        Ui.add(this, box, 10);
    }

    // 받침 있으면 "이", 없으면 "가"
    static String subjectParticle(String word) {
        return "은".equals(Categories.topicParticle(word)) ? "이" : "가";
    }

    public String dayKey() {
        return dayKey;
    }

    public boolean isToday() {
        return today;
    }
}
