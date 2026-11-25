// app/src/main/java/com/naite/app/data/model/Note.java
package com.naite.app.data.model;

// 간직한 글 (흙에 묻은 글은 저장 안 함)
public class Note {
    public static final String SAME_DAY = "same_day";
    public static final String LATER = "later";

    public final long id;
    public final String dayKey;
    public final long createdAt;
    public final String text;
    public final String kind;
    public final Long stepId;
    public EmotionResult emotion;

    // 함께 숲에 보여줄 한마디 (기본 false, 위기 글은 못 켬)
    public boolean shared;

    public Note(long id, String dayKey, long createdAt, String text, String kind, Long stepId,
                EmotionResult emotion) {
        this.id = id;
        this.dayKey = dayKey;
        this.createdAt = createdAt;
        this.text = text;
        this.kind = kind;
        this.stepId = stepId;
        this.emotion = emotion;
    }
}
