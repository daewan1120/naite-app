// app/src/main/java/com/naite/app/domain/TimeOfDay.java
package com.naite.app.domain;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

// morning(05~11시), day(11~17시), evening(17~21시), night(21~05시)
public enum TimeOfDay {
    MORNING("morning"), DAY("day"), EVENING("evening"), NIGHT("night");

    public final String key;

    TimeOfDay(String key) {
        this.key = key;
    }

    public static TimeOfDay ofHour(int hour) {
        if (hour >= 5 && hour < 11) {
            return MORNING;
        }
        if (hour >= 11 && hour < 17) {
            return DAY;
        }
        if (hour >= 17 && hour < 21) {
            return EVENING;
        }

        return NIGHT;
    }

    public static TimeOfDay of(long millis) {
        LocalDateTime time = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
        return ofHour(time.getHour());
    }
}
