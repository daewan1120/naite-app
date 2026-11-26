// app/src/main/java/com/naite/app/domain/TodayTree.java
package com.naite.app.domain;

import com.naite.app.data.model.DayMark;
import com.naite.app.data.repo.RecordRepository;

import java.time.LocalDate;
import java.time.YearMonth;

// 오늘의 나무 모습 (하루 탭 + 위젯)
public final class TodayTree {

    private TodayTree() {}

    public static TreeState of(RecordRepository repo, LocalDate today) {
        // 오늘 표시 + 한 걸음 했는지
        String key = DayKey.of(today);
        DayMark mark = repo.dayMark(key);
        boolean stepToday = !repo.steps(key).isEmpty();

        // 이번 달 밝은 결 + 한 걸음 수
        int bright = 0;
        int steps = 0;
        for (Ring r : RingCalculator.forMonth(YearMonth.from(today), today, repo)) {
            if (r.bright) {
                bright++;
            }
            steps += r.stepCount;
        }

        return TreeState.of(today, mark, stepToday, bright, steps);
    }
}
