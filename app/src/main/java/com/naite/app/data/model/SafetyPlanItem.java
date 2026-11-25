// app/src/main/java/com/naite/app/data/model/SafetyPlanItem.java
package com.naite.app.data.model;

// 내 버팀목 한 줄
public class SafetyPlanItem {
    public static final String[] SECTION_TITLES = {
            "",
            "무너지기 시작할 때 나타나는 내 신호",
            "혼자 할 수 있는 것",
            "기분을 돌릴 수 있는 사람이나 장소",
            "도움을 청할 수 있는 사람",
            "위험한 물건을 멀리 두는 방법"
    };

    public final long id;

    // 1~5
    public final int section;
    public final String text;
    public final int sortOrder;

    public SafetyPlanItem(long id, int section, String text, int sortOrder) {
        this.id = id;
        this.section = section;
        this.text = text;
        this.sortOrder = sortOrder;
    }
}
