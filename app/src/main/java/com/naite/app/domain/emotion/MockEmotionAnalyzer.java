// app/src/main/java/com/naite/app/domain/emotion/MockEmotionAnalyzer.java
package com.naite.app.domain.emotion;

import com.naite.app.data.model.EmotionResult;

import java.util.ArrayList;
import java.util.List;

// 목업 분석기 (글 내용 안 읽고 글마다 정해진 감정 이름)
// 위기 화면 확인은 설정의 개발용 스위치로 forceCrisis 켜기
public class MockEmotionAnalyzer implements EmotionAnalyzer {
    private static final String[] NAMES = {"지침", "외로움", "답답함", "불안", "안도", "고마움", "허전함", "차분함"};

    private volatile boolean forceCrisis;

    public void setForceCrisis(boolean forceCrisis) {
        this.forceCrisis = forceCrisis;
    }

    public boolean isForceCrisis() {
        return forceCrisis;
    }

    @Override
    public EmotionResult analyze(String text) {
        // 글 해시
        int h = Math.abs(text == null ? 0 : text.hashCode());

        // 감정 1~2개 고르기
        List<String> names = new ArrayList<>();
        names.add(NAMES[h % NAMES.length]);
        if ((h / 7) % 2 == 0) {
            String second = NAMES[(h / 3) % NAMES.length];
            if (!second.equals(names.get(0))) {
                names.add(second);
            }
        }

        return new EmotionResult(names, forceCrisis);
    }
}
