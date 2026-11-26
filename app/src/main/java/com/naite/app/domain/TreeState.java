// app/src/main/java/com/naite/app/domain/TreeState.java
package com.naite.app.domain;

import com.naite.app.data.model.DayMark;

import java.time.LocalDate;
import java.time.Month;

// 나무 옆모습 부품 고르기: 줄기 단계, 잎 크기, 흙, 빛나는 겹
public final class TreeState {
    public enum Soil { BASE, BURIED, WET, BURIED_WET }

    // 잎 계절: 봄 3~5월, 여름 6~8월, 가을 9~11월, 겨울 12~2월
    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }

    // 1~5
    public final int trunkStage;

    // 1~3
    public final int leafSize;
    public final Soil soil;
    public final boolean glow;
    public final Season season;

    // 줄지 않는 성장: 새 (0~2), 꽃 (0~5). 이번 달 쌓인 것으로만
    public final int birds;
    public final int flowers;

    public TreeState(int trunkStage, Soil soil, boolean glow) {
        this(trunkStage, soil, glow, Season.SUMMER);
    }

    public TreeState(int trunkStage, Soil soil, boolean glow, Season season) {
        this(trunkStage, soil, glow, season, 0, 0);
    }

    public TreeState(int trunkStage, Soil soil, boolean glow, Season season, int birds, int flowers) {
        this.trunkStage = trunkStage;
        this.leafSize = leafSizeFor(trunkStage);
        this.soil = soil;
        this.glow = glow;
        this.season = season;
        this.birds = birds;
        this.flowers = flowers;
    }

    // 밝은 결 3일이면 새 한 마리, 8일이면 두 마리
    public static int birdsFor(int brightDays) {
        if (brightDays >= 8) {
            return 2;
        }
        if (brightDays >= 3) {
            return 1;
        }

        return 0;
    }

    // 한 걸음 3번마다 꽃 한 송이, 최대 5송이
    public static int flowersFor(int monthSteps) {
        return Math.max(0, Math.min(5, monthSteps / 3));
    }

    public static Season seasonOf(Month m) {
        switch (m) {
            case MARCH:
            case APRIL:
            case MAY:
                return Season.SPRING;
            case JUNE:
            case JULY:
            case AUGUST:
                return Season.SUMMER;
            case SEPTEMBER:
            case OCTOBER:
            case NOVEMBER:
                return Season.AUTUMN;
            default:
                return Season.WINTER;
        }
    }

    // 1~6일 / 7~12일 / 13~18일 / 19~24일 / 25일~말일
    public static int trunkStageFor(int dayOfMonth) {
        if (dayOfMonth <= 6) {
            return 1;
        }
        if (dayOfMonth <= 12) {
            return 2;
        }
        if (dayOfMonth <= 18) {
            return 3;
        }
        if (dayOfMonth <= 24) {
            return 4;
        }

        return 5;
    }

    // 작게(1,2단계) / 중간(3) / 크게(4,5)
    public static int leafSizeFor(int trunkStage) {
        if (trunkStage <= 2) {
            return 1;
        }
        if (trunkStage == 3) {
            return 2;
        }

        return 3;
    }

    public static Soil soilFor(DayMark mark) {
        if (mark == null) {
            return Soil.BASE;
        }

        // 묻음 / 물 받음
        boolean b = mark.buried();
        boolean w = mark.watered;
        if (b && w) {
            return Soil.BURIED_WET;
        }
        if (b) {
            return Soil.BURIED;
        }
        if (w) {
            return Soil.WET;
        }

        return Soil.BASE;
    }

    public static TreeState of(LocalDate day, DayMark mark, boolean grewToday) {
        return of(day, mark, grewToday, 0, 0);
    }

    public static TreeState of(LocalDate day, DayMark mark, boolean grewToday, int monthBrightDays, int monthSteps) {
        return new TreeState(
                trunkStageFor(day.getDayOfMonth()),
                soilFor(mark),
                grewToday,
                seasonOf(day.getMonth()),
                birdsFor(monthBrightDays),
                flowersFor(monthSteps)
        );
    }
}
