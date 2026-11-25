// app/src/main/java/com/naite/app/data/model/Step.java
package com.naite.app.data.model;

// 한 걸음 한 번
public class Step {
    public final long id;
    public final long createdAt;
    public final String dayKey;

    // 직접 쓴 행동이면 null
    public final Long actionId;
    public final String actionText;
    public final String category;
    public final int moodBefore;

    // 다시 안 골랐거나 중간에 멈추면 null
    public Integer moodAfter;
    public boolean completed;
    public int durationSec;

    public Step(long id, long createdAt, String dayKey, Long actionId, String actionText,
                String category, int moodBefore) {
        this.id = id;
        this.createdAt = createdAt;
        this.dayKey = dayKey;
        this.actionId = actionId;
        this.actionText = actionText;
        this.category = category;
        this.moodBefore = moodBefore;
    }

    // 한 칸이라도 가벼워졌는지 (나이테 밝은 결)
    public boolean gotLighter() {
        return moodAfter != null && moodAfter > moodBefore;
    }
}
