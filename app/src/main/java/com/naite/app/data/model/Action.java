// app/src/main/java/com/naite/app/data/model/Action.java
package com.naite.app.data.model;

import java.util.Collections;
import java.util.Set;

// 한 걸음 행동 (시드 또는 직접 추가한 것)
public class Action {
    public final long id;
    public final String text;

    // 1 기운이 거의 없을 때 / 2 조금 움직일 수 있을 때 / 3 해볼 만할 때
    public final int level;
    public final int minutes;

    // light, move, nature, body, people, kindness, mastery, pleasure, mind, create, custom
    public final String category;

    // morning, day, evening, night
    public final Set<String> times;

    // in / out / any
    public final String place;
    public final boolean custom;
    public boolean hidden;
    public boolean favorite;

    public Action(long id, String text, int level, int minutes, String category,
                  Set<String> times, String place, boolean custom) {
        this.id = id;
        this.text = text;
        this.level = level;
        this.minutes = minutes;
        this.category = category;
        this.times = Collections.unmodifiableSet(times);
        this.place = place;
        this.custom = custom;
    }

    public boolean isOutdoor() {
        return "out".equals(place);
    }
}
