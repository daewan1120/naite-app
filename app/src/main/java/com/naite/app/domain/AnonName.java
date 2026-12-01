// app/src/main/java/com/naite/app/domain/AnonName.java
package com.naite.app.domain;

// 함께 숲 익명 이름: "조용한 참나무 #4821" (기기마다 무작위 번호로 정함, 계정과 연결 안 됨)
public final class AnonName {
    private static final String[] ADJ = {
            "조용한", "느긋한", "따뜻한", "단단한", "포근한", "잔잔한", "수줍은", "천천한",
            "부드러운", "고요한", "새벽의", "오후의", "바람 부는", "햇살 받은", "비 맞은", "별 보는",
    };
    private static final String[] TREE = {
            "참나무", "소나무", "자작나무", "느티나무", "은행나무", "단풍나무", "벚나무", "버드나무",
            "전나무", "감나무", "매화나무", "목련", "동백나무", "살구나무", "호두나무", "물푸레나무",
    };

    private AnonName() {}

    public static String of(long seed) {
        // 번호 섞기
        long s = Math.abs(seed ^ (seed >>> 21) ^ 0x5DEECE66DL);

        // 형용사 + 나무 + 숫자
        String adj = ADJ[(int) (s % ADJ.length)];
        String tree = TREE[(int) ((s / ADJ.length) % TREE.length)];
        int number = (int) ((s / (ADJ.length * TREE.length)) % 9000) + 1000;

        return adj + " " + tree + " #" + number;
    }
}
