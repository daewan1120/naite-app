// app/src/test/java/com/naite/app/domain/RingCalculatorTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.fake.InMemoryRecordRepository;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Step;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class RingCalculatorTest {

    // 2026년 그날 그 시각
    private static long at(int month, int day, int hour) {
        return LocalDateTime.of(2026, month, day, hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    @Test
    public void thickness() {
        assertEquals(1.5f, RingCalculator.thicknessFor(0), 0f);
        assertEquals(3f, RingCalculator.thicknessFor(1), 0f);
        assertEquals(4f, RingCalculator.thicknessFor(2), 0f);
        assertEquals(5f, RingCalculator.thicknessFor(3), 0f);
        assertEquals(5f, RingCalculator.thicknessFor(9), 0f);
    }

    @Test
    public void everyDayGetsARingAndColorIsFirstMood() {
        // 11월 3일에 기분 두 번
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.addMood(at(11, 3, 9), 2, MoodEntry.ALONE);
        repo.addMood(at(11, 3, 20), 5, MoodEntry.ALONE);

        // 지난 달은 말일까지
        List<Ring> rings = RingCalculator.forMonth(YearMonth.of(2026, 11), LocalDate.of(2026, 12, 1), repo);
        assertEquals(30, rings.size());

        // 기록 없는 날도 겹
        assertTrue(rings.get(0).isRest());

        // 그날 처음 고른 무게 + 기분만 고른 날은 얇은 테
        assertEquals(2, rings.get(2).mood);
        assertEquals(1.5f, rings.get(2).thickness, 0f);
    }

    @Test
    public void daysBeforeStartGetNoRing() {
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        LocalDate today = LocalDate.of(2026, 12, 20);

        // 기록도 연 날도 없으면: 오늘 겹 하나만
        LocalDate start = RingCalculator.startDay(repo, new ArrayList<>(), today);
        assertEquals(today, start);
        assertEquals(1, RingCalculator.forMonth(YearMonth.of(2026, 12), today, repo, start).size());

        // 15일에 처음 열고 17일에 기분 고름: 15일부터
        repo.addMood(at(12, 17, 9), 3, MoodEntry.ALONE);
        java.util.List<String> opens = new ArrayList<>();
        opens.add("2026-12-15");
        start = RingCalculator.startDay(repo, opens, today);
        assertEquals(LocalDate.of(2026, 12, 15), start);

        // 15~20일
        List<Ring> rings = RingCalculator.forMonth(YearMonth.of(2026, 12), today, repo, start);
        assertEquals(6, rings.size());
        assertEquals(LocalDate.of(2026, 12, 15), rings.get(0).date);

        // 시작 전 달은 빈 나이테
        assertTrue(RingCalculator.forMonth(YearMonth.of(2026, 11), today, repo, start).isEmpty());
    }

    @Test
    public void currentMonthStopsAtTodayAndFutureIsEmpty() {
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        LocalDate today = LocalDate.of(2026, 12, 5);

        assertEquals(5, RingCalculator.forMonth(YearMonth.of(2026, 12), today, repo).size());
        assertTrue(RingCalculator.forMonth(YearMonth.of(2027, 1), today, repo).isEmpty());
    }

    @Test
    public void brightGrainWhenLighter() {
        // 10일: 2 → 3 가벼워짐 / 11일: 3 → 3 그대로
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        Step s = repo.addStep(at(11, 10, 10), null, "창문 열기", "light", 2);
        s.moodAfter = 3;
        Step s2 = repo.addStep(at(11, 11, 10), null, "창문 열기", "light", 3);
        s2.moodAfter = 3;

        // 확인
        Ring r10 = RingCalculator.forDay(LocalDate.of(2026, 11, 10), repo);
        Ring r11 = RingCalculator.forDay(LocalDate.of(2026, 11, 11), repo);
        assertTrue(r10.bright);
        assertFalse(r11.bright);
        assertEquals(3f, r10.thickness, 0f);
    }

    @Test
    public void dayChangesAtFiveAm() {
        // 11일 새벽 3시 → 아직 10일
        long lateNight = at(11, 11, 3);
        assertEquals("2026-11-10", DayKey.of(lateNight));
        assertEquals("2026-11-11", DayKey.of(at(11, 11, 5)));
    }

    @Test
    public void buriedAndWateredMarks() {
        // 흙에 묻고 물 받은 날
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.bury("2026-11-12");
        repo.setWatered("2026-11-12");

        Ring r = RingCalculator.forDay(LocalDate.of(2026, 11, 12), repo);
        assertTrue(r.buried);
        assertTrue(r.watered);
        assertEquals(TreeState.Soil.BURIED_WET, TreeState.soilFor(repo.dayMark("2026-11-12")));
    }

    @Test
    public void crisisNoteIsSetOncePerDay() {
        // 두 번 정해도 처음 것만
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.setCrisisNote("2026-11-12", 5);
        repo.setCrisisNote("2026-11-12", 9);

        assertEquals(Long.valueOf(5), repo.dayMark("2026-11-12").crisisNoteId);
    }
}
