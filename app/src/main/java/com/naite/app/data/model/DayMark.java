// app/src/main/java/com/naite/app/data/model/DayMark.java
package com.naite.app.data.model;

// 날마다 남는 표시 (흙에 묻은 글 내용은 안 남음)
public class DayMark {
    // 흙에 묻은 글에서 위기 표현이 보였을 때 crisisNoteId 값
    public static final long BURIED_NOTE = -1L;

    public final String dayKey;
    public int buriedCount;

    // 그날 109 한 줄 붙인 글 (없으면 null, 묻은 글이면 BURIED_NOTE)
    public Long crisisNoteId;
    public boolean watered;

    public DayMark(String dayKey) {
        this.dayKey = dayKey;
    }

    public boolean buried() {
        return buriedCount > 0;
    }
}
