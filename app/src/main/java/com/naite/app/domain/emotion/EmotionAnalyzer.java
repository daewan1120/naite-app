// app/src/main/java/com/naite/app/domain/emotion/EmotionAnalyzer.java
package com.naite.app.domain.emotion;

import com.naite.app.data.model.EmotionResult;

// 글 감정 분석 (지금은 MockEmotionAnalyzer, 나중에 서버 LLM)
public interface EmotionAnalyzer {
    EmotionResult analyze(String text);
}
