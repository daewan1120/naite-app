// app/src/main/java/com/naite/app/domain/HeavySignal.java
package com.naite.app.domain;

import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;

import java.time.LocalDate;
import java.util.List;

// 무거운 정도 점수 (앱 안에서만, 숫자로 안 보여줌. 진단 도구 아님)
// 미션보다 쉬어가기를 먼저 보여줄지만 정함. OFFER_REST(5점) 이상이면 쉬어가기 먼저
public final class HeavySignal {
    public static final int OFFER_REST = 5;

    public final int score;
    public final boolean crisis;

    private HeavySignal(int score, boolean crisis) {
        this.score = score;
        this.crisis = crisis;
    }

    public boolean offerRest() {
        return score >= OFFER_REST;
    }

    // 하루 대표 기분: 그날 가장 무거웠던 기분 (기록 없으면 0)
    static int heaviest(List<MoodEntry> moods) {
        int m = 0;
        for (MoodEntry e : moods) {
            if (m == 0 || e.mood < m) {
                m = e.mood;
            }
        }
        return m;
    }

    public static HeavySignal of(RecordRepository repo, LocalDate today) {
        int score = 0;

        // 오늘 최근 기분 (많이 무거워요 +3, 무거워요 +1)
        List<MoodEntry> todayMoods = repo.moods(DayKey.of(today));
        MoodEntry last = MoodCadence.latest(todayMoods);
        if (last != null) {
            if (last.mood == 1) {
                score += 3;
            } else if (last.mood == 2) {
                score += 1;
            }
        }

        // 무거운 날 3일 이상 이어짐 +2 (오늘부터 거꾸로)
        int streak = 0;
        for (int i = 0; i < 14; i++) {
            int m = heaviest(repo.moods(DayKey.of(today.minusDays(i))));
            if (m >= 1 && m <= 2) {
                streak++;
            } else if (i == 0 && m == 0) {
                // 오늘 아직 기록 없으면 어제부터 셈
                continue;
            } else {
                break;
            }
        }
        if (streak >= 3) {
            score += 2;
        }

        // 지난 7일(오늘 빼고) 무거운 날 4일 이상 +2, 2일 이상 +1
        int heavyDays = 0;
        for (int i = 1; i <= 7; i++) {
            int m = heaviest(repo.moods(DayKey.of(today.minusDays(i))));
            if (m >= 1 && m <= 2) {
                heavyDays++;
            }
        }
        if (heavyDays >= 4) {
            score += 2;
        } else if (heavyDays >= 2) {
            score += 1;
        }

        // 오늘 한 걸음 뒤 더 무거워짐 +1
        for (Step s : repo.steps(DayKey.of(today))) {
            if (s.moodAfter != null && s.moodAfter < s.moodBefore) {
                score += 1;
                break;
            }
        }

        // 오늘 글에 위기 표현 +4
        boolean crisis = repo.dayMark(DayKey.of(today)).crisisNoteId != null;
        if (!crisis) {
            for (Note n : repo.notes(DayKey.of(today))) {
                if (n.emotion != null && n.emotion.crisis) {
                    crisis = true;
                }
            }
        }
        if (crisis) {
            score += 4;
        }

        return new HeavySignal(score, crisis);
    }
}
