// app/src/main/java/com/naite/app/domain/Categories.java
package com.naite.app.domain;

import java.util.LinkedHashMap;
import java.util.Map;

// 행동 영역 10개
public final class Categories {
    public static final String CUSTOM = "custom";
    public static final Map<String, String> NAMES = new LinkedHashMap<>();

    static {
        NAMES.put("light", "빛과 하루 리듬");
        NAMES.put("move", "몸 움직이기");
        NAMES.put("nature", "자연과 바깥");
        NAMES.put("body", "몸 돌보기");
        NAMES.put("people", "사람과 연결");
        NAMES.put("kindness", "작은 친절");
        NAMES.put("mastery", "작은 정리와 해냄");
        NAMES.put("pleasure", "즐거움과 감각");
        NAMES.put("mind", "마음 돌보기");
        NAMES.put("create", "만들고 표현하기");
    }

    private Categories() {}

    public static String name(String key) {
        String n = NAMES.get(key);
        return n != null ? n : "직접 쓴 것";
    }

    // 받침 있으면 "은", 없으면 "는"
    public static String topicParticle(String word) {
        if (word == null || word.isEmpty()) {
            return "는";
        }

        // 한글 아니면 "는"
        char c = word.charAt(word.length() - 1);
        if (c < 0xAC00 || c > 0xD7A3) {
            return "는";
        }

        // 받침 확인
        return ((c - 0xAC00) % 28) != 0 ? "은" : "는";
    }
}
