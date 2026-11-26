// app/src/main/java/com/naite/app/domain/Ring.java
package com.naite.app.domain;

import java.time.LocalDate;

// 나이테 한 겹 (하루)
public final class Ring {
    public final LocalDate date;

    // 그날 처음 고른 기분 (안 골랐으면 0 = 쉬는 날 색)
    public final int mood;
    public final int stepCount;

    // 두께: 한 걸음 0개 1.5, 1개 3, 2개 4, 3개 이상 5
    public final float thickness;

    // 한 걸음 뒤 한 칸이라도 가벼워진 날 (밝은 결)
    public final boolean bright;
    public final boolean buried;
    public final boolean watered;

    public Ring(LocalDate date, int mood, int stepCount, float thickness, boolean bright,
                boolean buried, boolean watered) {
        this.date = date;
        this.mood = mood;
        this.stepCount = stepCount;
        this.thickness = thickness;
        this.bright = bright;
        this.buried = buried;
        this.watered = watered;
    }

    public boolean isRest() {
        return mood == 0;
    }

    public String dayKey() {
        return date.toString();
    }
}
