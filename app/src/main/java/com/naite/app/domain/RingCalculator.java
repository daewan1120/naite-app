// app/src/main/java/com/naite/app/domain/RingCalculator.java
package com.naite.app.domain;

import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// 기록 → 나이테 겹 목록 (나이테는 따로 저장 안 함)
public final class RingCalculator {

    private RingCalculator() {}

    // 한 걸음 수 → 두께
    public static float thicknessFor(int stepCount) {
        if (stepCount <= 0) {
            return 1.5f;
        }
        if (stepCount == 1) {
            return 3f;
        }
        if (stepCount == 2) {
            return 4f;
        }

        return 5f;
    }

    public static Ring forDay(LocalDate date, RecordRepository repo) {
        String key = date.toString();

        // 그날 처음 고른 기분 (시간순)
        List<MoodEntry> moods = repo.moods(key);
        int mood = moods.isEmpty() ? 0 : moods.get(0).mood;

        // 한 걸음 + 밝은 결
        List<Step> steps = repo.steps(key);
        boolean bright = false;
        for (Step s : steps) {
            if (s.gotLighter()) {
                bright = true;
            }
        }

        // 날 표시
        DayMark mark = repo.dayMark(key);

        return new Ring(
                date,
                mood,
                steps.size(),
                thicknessFor(steps.size()),
                bright,
                mark.buried(),
                mark.watered
        );
    }

    // 한 달 겹 (기록 없어도 쉬는 날 겹). 이번 달은 오늘까지, 지난 달은 말일까지, 앞으로 올 달은 빈 목록
    public static List<Ring> forMonth(YearMonth month, LocalDate today, RecordRepository repo) {
        return forMonth(month, today, repo, null);
    }

    // start(앱 쓰기 시작한 날)보다 앞선 날은 겹 안 만듦. null이면 1일부터
    public static List<Ring> forMonth(YearMonth month, LocalDate today, RecordRepository repo, LocalDate start) {
        List<Ring> rings = new ArrayList<>();

        // 앞으로 올 달
        if (month.isAfter(YearMonth.from(today))) {
            return rings;
        }

        // 첫날 ~ 마지막 날
        LocalDate last = month.equals(YearMonth.from(today)) ? today : month.atEndOfMonth();
        LocalDate first = month.atDay(1);
        if (start != null && start.isAfter(first)) {
            first = start;
        }

        // 하루씩 겹 만들기
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) {
            rings.add(forDay(d, repo));
        }

        return rings;
    }

    // 앱 쓰기 시작한 날: 가장 이른 기록 날, 처음 연 날, 오늘 중 가장 이른 날
    public static LocalDate startDay(RecordRepository repo, java.util.Collection<String> openDays, LocalDate today) {
        LocalDate start = today;

        // 기록한 날 + 연 날
        java.util.Set<String> keys = new java.util.HashSet<>(repo.recordedDays());
        if (openDays != null) {
            keys.addAll(openDays);
        }

        // 가장 이른 날 찾기
        for (String k : keys) {
            try {
                LocalDate d = LocalDate.parse(k);
                if (d.isBefore(start)) {
                    start = d;
                }
            } catch (Exception ignored) {
                // 망가진 날짜 키는 건너뜀
            }
        }

        return start;
    }
}
