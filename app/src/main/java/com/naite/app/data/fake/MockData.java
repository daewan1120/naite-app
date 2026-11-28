// app/src/main/java/com/naite/app/data/fake/MockData.java
package com.naite.app.data.fake;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.domain.Recommender;
import com.naite.app.domain.emotion.MockEmotionAnalyzer;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// 목업 기록: 석 달 전 1일 ~ 어제 (오늘은 직접 눌러보게 비워 둠)
// 같은 시드라 실행할 때마다 같은 모습
public final class MockData {
    private static final String[] SAMPLE_NOTES = {
            "아침에 일어나기가 너무 힘들었다. 그래도 커튼은 열었다.",
            "오늘은 아무하고도 말을 안 했다.",
            "산책하고 오니까 조금 나아졌다.",
            "할 일이 쌓여 있는데 손이 안 간다.",
            "친구한테 연락이 와서 반가웠다.",
            "그냥 피곤하다. 이유는 모르겠다.",
            "햇빛이 좋아서 잠깐 앉아 있었다.",
            "밤에 잠이 안 와서 한참 뒤척였다.",
    };

    private MockData() {}

    public static void populate(InMemoryRecordRepository repo, long now) {
        ZoneId zone = ZoneId.systemDefault();
        Random rnd = new Random(42);
        MockEmotionAnalyzer analyzer = new MockEmotionAnalyzer();
        List<Action> actions = repo.actions();

        // 기간
        LocalDate today = com.naite.app.domain.DayKey.dateOf(now);
        LocalDate start = today.withDayOfMonth(1).minusMonths(3);
        int mood = 3;

        repo.setSilent(true);
        for (LocalDate d = start; d.isBefore(today); d = d.plusDays(1)) {
            // 쉬는 날
            if (rnd.nextDouble() < 0.12) {
                continue;
            }

            // 기분 (하루하루 조금씩 오르내림)
            mood = clamp(mood + rnd.nextInt(3) - 1);
            long t = d.atTime(9 + rnd.nextInt(10), rnd.nextInt(60)).atZone(zone).toInstant().toEpochMilli();
            MoodEntry first = repo.addMood(t, mood, MoodEntry.ALONE);

            // 한 걸음
            int stepCount = pickStepCount(rnd, mood);
            int current = mood;
            for (int i = 0; i < stepCount; i++) {
                long at = t + (i + 1) * 40L * 60 * 1000;
                Action a = pickAction(rnd, actions, current);
                Step s = repo.addStep(at, a, a.text, a.category, current);

                // 시작 전 기분 연결
                if (i == 0) {
                    repo.linkMood(first.id, s.id, MoodEntry.BEFORE);
                } else {
                    MoodEntry before = repo.addMood(at, current, MoodEntry.BEFORE);
                    repo.linkMood(before.id, s.id, MoodEntry.BEFORE);
                }

                // "오늘은 여기까지" / 끝까지 함
                if (rnd.nextDouble() < 0.1) {
                    s.completed = false;
                } else {
                    s.completed = true;
                    s.durationSec = a.minutes * 60;

                    // 끝난 뒤 기분
                    int after = current;
                    double r = rnd.nextDouble();
                    if (r < 0.45) {
                        after = clamp(current + 1);
                    } else if (r < 0.52) {
                        after = clamp(current - 1);
                    }
                    s.moodAfter = after;
                    MoodEntry me = repo.addMood(at + a.minutes * 60_000L, after, MoodEntry.AFTER);
                    repo.linkMood(me.id, s.id, MoodEntry.AFTER);
                    current = after;
                }
            }

            // 글 / 흙에 묻기 / 물 받기
            String key = d.toString();
            if (rnd.nextDouble() < 0.3) {
                String text = SAMPLE_NOTES[rnd.nextInt(SAMPLE_NOTES.length)];
                repo.addNote(t + 3L * 60 * 60 * 1000, key, text, Note.SAME_DAY, null, analyzer.analyze(text + key));
            }
            if (rnd.nextDouble() < 0.1) {
                repo.bury(key);
            }
            if (rnd.nextDouble() < 0.08) {
                repo.setWatered(key);
            }
        }

        // 내 버팀목 예시 (목업에서만)
        repo.addSafetyItem(1, "밥을 거르고 하루 종일 누워 있게 될 때");
        repo.addSafetyItem(2, "따뜻한 물로 샤워하기");
        repo.addSafetyItem(2, "좋아하는 노래 세 곡 듣기");
        repo.addSafetyItem(3, "동네 도서관 창가 자리");
        repo.addSafetyItem(4, "언니");
        repo.setSilent(false);
    }

    private static int clamp(int m) {
        return Math.max(1, Math.min(5, m));
    }

    private static int pickStepCount(Random rnd, int mood) {
        double r = rnd.nextDouble();

        // 많이 무거운 날은 0~1개
        if (mood == 1) {
            return r < 0.6 ? 0 : 1;
        }

        if (r < 0.25) {
            return 0;
        }
        if (r < 0.65) {
            return 1;
        }
        if (r < 0.9) {
            return 2;
        }

        return 3;
    }

    private static Action pickAction(Random rnd, List<Action> actions, int mood) {
        // 지금 추천과 같게: 돈 안 들고 누구나 집에서 할 수 있는 것만
        List<Action> ok = new ArrayList<>();
        for (Action a : actions) {
            if (!a.custom && com.naite.app.domain.QuestPicker.universal(a)
                    && Recommender.levelsFor(mood).contains(a.level)) {
                ok.add(a);
            }
        }

        return ok.get(rnd.nextInt(ok.size()));
    }
}
