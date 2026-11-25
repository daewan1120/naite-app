// app/src/main/java/com/naite/app/domain/Moods.java
package com.naite.app.domain;

// 기분 무게 1~5 (좋다/나쁘다 말고 가볍다/무겁다)
public final class Moods {
    public static final int HEAVIEST = 1;
    public static final String[] LABELS = {"쉬는 날", "많이 무거워요", "무거워요", "그저 그래요", "괜찮아요", "가벼워요"};

    private Moods() {}

    public static String label(int mood) {
        return mood >= 1 && mood <= 5 ? LABELS[mood] : LABELS[0];
    }
}
