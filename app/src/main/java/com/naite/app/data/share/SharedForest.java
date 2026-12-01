// app/src/main/java/com/naite/app/data/share/SharedForest.java
package com.naite.app.data.share;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.AnonName;
import com.naite.app.domain.DayKey;
import com.naite.app.domain.QuestPicker;
import com.naite.app.domain.Ring;
import com.naite.app.domain.RingCalculator;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// 함께 숲 나무들: 익명 이름, 이번 달 나이테, 최근 미션, 공개로 고른 한마디
// 다른 사람 나무는 지금은 예시 (나중에 Supabase), 내 나무는 실제 기록
public final class SharedForest {

    // 나무 하나가 보여주는 미션 한 줄
    public static final class Mission {
        public final long actionId;
        public final String text;
        public final String category;
        public final String when;

        // 공개로 고른 한마디 (없으면 null)
        public final String note;

        // 신고·숨기기용 열쇠
        public final String key;

        Mission(long actionId, String text, String category, String when, String note, String key) {
            this.actionId = actionId;
            this.text = text;
            this.category = category;
            this.when = when;
            this.note = note;
            this.key = key;
        }
    }

    public static final class Tree {
        public final int id;
        public final String name;
        public final List<Ring> rings;
        public final List<Mission> missions;

        Tree(int id, String name, List<Ring> rings, List<Mission> missions) {
            this.id = id;
            this.name = name;
            this.rings = rings;
            this.missions = missions;
        }
    }

    // 예시 한마디 (담담하고, 위기 표현 없고, 조언 안 하는 말)
    private static final String[] SAMPLE_NOTES = {
            "생각보다 금방 끝났다", "조금 개운하다", "별로 달라진 건 없는데 했다는 게 좋다",
            "창밖이 밝았다", "오랜만에 몸을 움직였다", "하기 전엔 귀찮았는데 하고 나니 괜찮다",
            "그냥 했다", "따뜻했다", "생각이 조금 정리됐다", "내일도 해볼까 싶다",
    };
    private static final String[] WHEN = {"오늘", "오늘", "어제", "어제", "그저께"};

    private SharedForest() {}

    // 묶음(g)마다 나무 6그루 (같은 묶음은 늘 같은 나무)
    public static List<Tree> group(int g, List<Action> actions) {
        // 누구나 할 수 있는 미션만
        List<Action> pool = new ArrayList<>();
        for (Action a : actions) {
            if (QuestPicker.universal(a)) {
                pool.add(a);
            }
        }

        List<Tree> out = new ArrayList<>();
        Random rnd = new Random(100 + g);
        for (int i = 0; i < 6; i++) {
            int id = g * 10 + i;

            // 나이테 4~8겹
            List<Ring> rings = new ArrayList<>();
            int n = 4 + rnd.nextInt(5);
            LocalDate d = LocalDate.of(2026, 1, 1);
            for (int k = 0; k < n; k++) {
                int mood = g == 0 && k == n - 1 ? 1 + rnd.nextInt(2) : rnd.nextInt(6);
                int steps = rnd.nextInt(4);
                boolean bright = rnd.nextDouble() < 0.3;
                rings.add(new Ring(d.plusDays(k), mood, steps, RingCalculator.thicknessFor(steps), bright, false, false));
            }

            // 미션 1~3개
            List<Mission> missions = new ArrayList<>();
            int m = 1 + rnd.nextInt(3);
            for (int k = 0; k < m && !pool.isEmpty(); k++) {
                Action a = pool.get(rnd.nextInt(pool.size()));
                String note = rnd.nextDouble() < 0.6 ? SAMPLE_NOTES[rnd.nextInt(SAMPLE_NOTES.length)] : null;
                String when = WHEN[Math.min(k + rnd.nextInt(2), WHEN.length - 1)];
                missions.add(new Mission(a.id, a.text, a.category, when, note, "t" + id + "-" + k));
            }

            out.add(new Tree(id, AnonName.of(9000L + id), rings, missions));
        }

        return out;
    }

    // 내 나무가 다른 사람에게 보이는 모습: 최근 3일 마친 미션 (최대 3개) + 공개로 고른 한마디
    public static Tree mine(RecordRepository repo, LocalDate today, String name, boolean showMissions) {
        // 이번 달 나이테
        List<Ring> rings = RingCalculator.forMonth(
                YearMonth.from(today),
                today,
                repo,
                RingCalculator.startDay(repo, null, today)
        );

        // 최근 마친 미션
        List<Mission> missions = new ArrayList<>();
        if (showMissions) {
            for (int back = 0; back < 3 && missions.size() < 3; back++) {
                String key = DayKey.of(today.minusDays(back));
                List<Step> steps = repo.steps(key);

                // 최근 것부터
                for (int i = steps.size() - 1; i >= 0 && missions.size() < 3; i--) {
                    Step s = steps.get(i);

                    // 안 끝낸 것 / 직접 쓴 미션은 안 보여줌
                    if (!s.completed || s.actionId == null) {
                        continue;
                    }

                    // 이 한 걸음에 붙은 공개 한마디 (위기 글 빼고)
                    String note = null;
                    for (Note n : repo.notes(key)) {
                        if (n.stepId != null && n.stepId == s.id && n.shared
                                && (n.emotion == null || !n.emotion.crisis)) {
                            note = n.text;
                        }
                    }

                    missions.add(new Mission(
                            s.actionId,
                            s.actionText,
                            s.category,
                            WHEN[Math.min(back * 2, 4)],
                            note,
                            "me-" + s.id
                    ));
                }
            }
        }

        return new Tree(-1, name, rings, missions);
    }
}
