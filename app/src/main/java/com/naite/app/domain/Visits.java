// app/src/main/java/com/naite/app/domain/Visits.java
package com.naite.app.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

// 재방문 지표 (기기 안에서만 계산). 매일 쓰는지 말고 "다시 돌아오는지"
public final class Visits {
    // 앱을 연 날 수
    public final int openDays;

    // 처음 연 날
    public final LocalDate first;

    // 처음 연 날 뒤 1~7일 안에 다시 열었는지
    public final boolean returnedWithin7;

    // 처음 연 날 뒤 8~30일 사이에 열었는지
    public final boolean returnedDay8to30;

    // 3일 이상 쉬었다가 다시 연 횟수
    public final int comebacks;

    // 최근 7일 중 연 날
    public final int last7;

    private Visits(int openDays, LocalDate first, boolean r7, boolean r30, int comebacks, int last7) {
        this.openDays = openDays;
        this.first = first;
        this.returnedWithin7 = r7;
        this.returnedDay8to30 = r30;
        this.comebacks = comebacks;
        this.last7 = last7;
    }

    public static Visits of(Set<String> dayKeys, LocalDate today) {
        // 날짜 정렬
        List<LocalDate> days = new ArrayList<>();
        for (String k : dayKeys) {
            days.add(LocalDate.parse(k));
        }
        Collections.sort(days);

        // 연 날 없음
        if (days.isEmpty()) {
            return new Visits(0, null, false, false, 0, 0);
        }

        LocalDate first = days.get(0);
        boolean r7 = false;
        boolean r30 = false;
        int comebacks = 0;
        int last7 = 0;

        // 날마다 확인
        for (int i = 0; i < days.size(); i++) {
            LocalDate d = days.get(i);
            long since = ChronoUnit.DAYS.between(first, d);

            // 처음 연 날 기준 재방문
            if (since >= 1 && since <= 7) {
                r7 = true;
            }
            if (since >= 8 && since <= 30) {
                r30 = true;
            }

            // 3일 이상 쉬고 돌아옴
            if (i > 0 && ChronoUnit.DAYS.between(days.get(i - 1), d) >= 3) {
                comebacks++;
            }

            // 최근 7일
            if (!d.isAfter(today) && ChronoUnit.DAYS.between(d, today) < 7) {
                last7++;
            }
        }

        return new Visits(days.size(), first, r7, r30, comebacks, last7);
    }
}
