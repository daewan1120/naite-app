// app/src/main/java/com/naite/app/data/model/EmotionResult.java
package com.naite.app.data.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 글 감정 분석 결과 (지금은 목업, 나중에 LLM)
public class EmotionResult {
    public final List<String> emotions;

    // 죽음·자해 관련 표현
    public final boolean crisis;

    // 사용자가 "아니에요"로 고친 감정 (없으면 null)
    public String userCorrected;

    public EmotionResult(List<String> emotions, boolean crisis) {
        this.emotions = Collections.unmodifiableList(new ArrayList<>(emotions));
        this.crisis = crisis;
    }

    // 화면에 보일 이름: "지침, 외로움"
    public String label() {
        if (userCorrected != null) {
            return userCorrected;
        }

        return String.join(", ", emotions);
    }
}
