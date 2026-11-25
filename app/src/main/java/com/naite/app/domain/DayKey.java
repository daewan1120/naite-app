// app/src/main/java/com/naite/app/domain/DayKey.java
package com.naite.app.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

// 하루는 새벽 5시에 바뀜. dayKey = yyyy-MM-dd
public final class DayKey {
    public static final int DAY_START_HOUR = 5;

    private DayKey() {}

    public static LocalDate dateOf(long millis, ZoneId zone) {
        // 5시간 빼서 날짜 구하기
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone);
        return t.minusHours(DAY_START_HOUR).toLocalDate();
    }

    public static LocalDate dateOf(long millis) {
        return dateOf(millis, ZoneId.systemDefault());
    }

    public static String of(long millis) {
        return dateOf(millis).toString();
    }

    public static String of(LocalDate date) {
        return date.toString();
    }

    public static LocalDate parse(String dayKey) {
        return LocalDate.parse(dayKey);
    }

    public static YearMonth monthOf(String dayKey) {
        return YearMonth.from(parse(dayKey));
    }

    // 0~5시: 아직 "어제의 밤"
    public static boolean isLateNight(long millis) {
        int h = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).getHour();
        return h < DAY_START_HOUR;
    }
}
