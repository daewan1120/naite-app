// app/src/test/java/com/naite/app/domain/TreeStateAndGreetingTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;

import com.naite.app.data.model.DayMark;

import org.junit.Test;

public class TreeStateAndGreetingTest {

    @Test
    public void trunkStagesByDayOfMonth() {
        assertEquals(1, TreeState.trunkStageFor(1));
        assertEquals(1, TreeState.trunkStageFor(6));
        assertEquals(2, TreeState.trunkStageFor(7));
        assertEquals(3, TreeState.trunkStageFor(18));
        assertEquals(4, TreeState.trunkStageFor(19));
        assertEquals(5, TreeState.trunkStageFor(25));
        assertEquals(5, TreeState.trunkStageFor(31));
    }

    @Test
    public void leafSizeFollowsTrunk() {
        assertEquals(1, TreeState.leafSizeFor(2));
        assertEquals(2, TreeState.leafSizeFor(3));
        assertEquals(3, TreeState.leafSizeFor(4));
    }

    @Test
    public void seasonsByMonth() {
        assertEquals(TreeState.Season.WINTER, TreeState.seasonOf(java.time.Month.DECEMBER));
        assertEquals(TreeState.Season.WINTER, TreeState.seasonOf(java.time.Month.FEBRUARY));
        assertEquals(TreeState.Season.SPRING, TreeState.seasonOf(java.time.Month.MARCH));
        assertEquals(TreeState.Season.SUMMER, TreeState.seasonOf(java.time.Month.AUGUST));
        assertEquals(TreeState.Season.AUTUMN, TreeState.seasonOf(java.time.Month.NOVEMBER));
    }

    @Test
    public void decorationsOnlyGrow() {
        // 새
        assertEquals(0, TreeState.birdsFor(2));
        assertEquals(1, TreeState.birdsFor(3));
        assertEquals(2, TreeState.birdsFor(8));
        assertEquals(2, TreeState.birdsFor(30));

        // 꽃
        assertEquals(0, TreeState.flowersFor(2));
        assertEquals(1, TreeState.flowersFor(3));
        assertEquals(5, TreeState.flowersFor(40));
    }

    @Test
    public void greetingPriority() {
        // 물 받음 + 흙에 묻음
        DayMark mark = new DayMark("2026-12-01");
        mark.watered = true;
        mark.buriedCount = 1;

        // 처음 연 날 > 돌아온 날 > 물 받음
        assertEquals("오늘부터 하루에 한 겹씩 나이테가 생겨요.",
                Greeting.of(true, true, mark, true, TimeOfDay.MORNING));
        assertEquals("오랜만이에요. 그동안의 기록은 그대로 있어요.",
                Greeting.of(false, true, mark, true, TimeOfDay.MORNING));
        assertEquals("오늘 누군가 내 나무에 물을 줬어요.",
                Greeting.of(false, false, mark, true, TimeOfDay.MORNING));

        // 흙에 묻음
        mark.watered = false;
        assertEquals("흙에 묻은 글은 저장되지 않았어요.",
                Greeting.of(false, false, mark, true, TimeOfDay.MORNING));

        // 한 걸음 / 시간대 / 기분 고름
        mark.buriedCount = 0;
        assertEquals("오늘 한 걸음을 했어요.", Greeting.of(false, false, mark, true, TimeOfDay.NIGHT));
        assertEquals("자기 전에 오늘 기분을 남길 수 있어요.", Greeting.of(false, false, mark, false, TimeOfDay.NIGHT));
        assertEquals("기분만 골라도 오늘 기록이 돼요.", Greeting.of(false, false, mark, false, TimeOfDay.DAY));
        assertEquals("오늘 겹에 색이 들었어요.", Greeting.of(false, false, mark, false, true, TimeOfDay.NIGHT));
    }

    @Test
    public void timeOfDayBoundaries() {
        assertEquals(TimeOfDay.NIGHT, TimeOfDay.ofHour(4));
        assertEquals(TimeOfDay.MORNING, TimeOfDay.ofHour(5));
        assertEquals(TimeOfDay.DAY, TimeOfDay.ofHour(11));
        assertEquals(TimeOfDay.EVENING, TimeOfDay.ofHour(17));
        assertEquals(TimeOfDay.NIGHT, TimeOfDay.ofHour(21));
    }
}
