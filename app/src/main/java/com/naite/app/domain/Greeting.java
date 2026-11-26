// app/src/main/java/com/naite/app/domain/Greeting.java
package com.naite.app.domain;

import com.naite.app.data.model.DayMark;

// 하루 탭 안부 한 줄 (우선순위 순서대로 하나만)
public final class Greeting {

    private Greeting() {}

    public static String of(boolean firstOpen, boolean returnedAfterGap, DayMark today,
                            boolean stepToday, TimeOfDay time) {
        return of(firstOpen, returnedAfterGap, today, stepToday, false, time);
    }

    public static String of(boolean firstOpen, boolean returnedAfterGap, DayMark today,
                            boolean stepToday, boolean moodToday, TimeOfDay time) {
        // 처음 연 날
        if (firstOpen) {
            return "오늘부터 하루에 한 겹씩 나이테가 생겨요.";
        }

        // 오랜만에 온 날
        if (returnedAfterGap) {
            return "오랜만이에요. 그동안의 기록은 그대로 있어요.";
        }

        // 오늘 표시 (물 받음 / 흙에 묻음)
        if (today != null && today.watered) {
            return "오늘 누군가 내 나무에 물을 줬어요.";
        }
        if (today != null && today.buried()) {
            return "흙에 묻은 글은 저장되지 않았어요.";
        }

        // 오늘 한 걸음
        if (stepToday) {
            return "오늘 한 걸음을 했어요.";
        }

        // 기분 이미 골랐으면 다시 고르라고 안 함
        if (moodToday) {
            return "오늘 겹에 색이 들었어요.";
        }

        // 시간대별
        if (time == TimeOfDay.MORNING) {
            return "오늘 기분은 어떤 무게인가요?";
        }
        if (time == TimeOfDay.NIGHT) {
            return "자기 전에 오늘 기분을 남길 수 있어요.";
        }

        return "기분만 골라도 오늘 기록이 돼요.";
    }
}
