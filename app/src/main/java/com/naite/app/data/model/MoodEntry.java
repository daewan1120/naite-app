// app/src/main/java/com/naite/app/data/model/MoodEntry.java
package com.naite.app.data.model;

// 기분 무게 고른 기록 (한 걸음 없이 고른 것도)
public class MoodEntry {
    public static final String ALONE = "alone";
    public static final String BEFORE = "before";
    public static final String AFTER = "after";

    public final long id;
    public final String dayKey;
    public final long createdAt;

    // 1(많이 무거워요) ~ 5(가벼워요)
    public final int mood;
    public Long stepId;
    public String phase;

    public MoodEntry(long id, String dayKey, long createdAt, int mood, Long stepId, String phase) {
        this.id = id;
        this.dayKey = dayKey;
        this.createdAt = createdAt;
        this.mood = mood;
        this.stepId = stepId;
        this.phase = phase;
    }
}
