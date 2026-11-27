// app/src/test/java/com/naite/app/domain/HeavySignalTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.fake.InMemoryRecordRepository;
import com.naite.app.data.model.MoodEntry;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;

public class HeavySignalTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    // 그날 정오
    private static long noon(LocalDate d) {
        return d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    @Test
    public void oneHeavyMoodAloneDoesNotOpenRest() {
        // 오늘 많이 무거움 하나만
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.addMood(noon(TODAY), 1, MoodEntry.ALONE);

        assertFalse(HeavySignal.of(repo, TODAY).offerRest());
    }

    @Test
    public void heavyStreakOpensRest() {
        // 사흘째 무거움
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.addMood(noon(TODAY.minusDays(2)), 2, MoodEntry.ALONE);
        repo.addMood(noon(TODAY.minusDays(1)), 1, MoodEntry.ALONE);
        repo.addMood(noon(TODAY), 1, MoodEntry.ALONE);

        assertTrue(HeavySignal.of(repo, TODAY).offerRest());
    }

    @Test
    public void lightDaysStayLow() {
        // 지난 7일 괜찮음 + 오늘 그저 그럼
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        for (int i = 1; i <= 7; i++) {
            repo.addMood(noon(TODAY.minusDays(i)), 4, MoodEntry.ALONE);
        }
        repo.addMood(noon(TODAY), 3, MoodEntry.ALONE);

        assertFalse(HeavySignal.of(repo, TODAY).offerRest());
    }

    @Test
    public void crisisAlwaysOpensRest() {
        // 무거움 + 위기 글
        InMemoryRecordRepository repo = new InMemoryRecordRepository(new ArrayList<>());
        repo.addMood(noon(TODAY), 2, MoodEntry.ALONE);
        repo.setCrisisNote(DayKey.of(noon(TODAY)), 99);

        assertTrue(HeavySignal.of(repo, TODAY).offerRest());
    }
}
