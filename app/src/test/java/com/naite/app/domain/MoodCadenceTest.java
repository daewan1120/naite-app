// app/src/test/java/com/naite/app/domain/MoodCadenceTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.model.MoodEntry;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MoodCadenceTest {
    private static final long H = 60L * 60 * 1000;
    private static final long NOW = 100 * H;

    @Test
    public void asksBeforeOnlyWhenNoRecentMood() {
        // 기분 없음 → 물음
        assertTrue(MoodCadence.askBefore(new ArrayList<>(), NOW));

        // 2시간 전 기분 → 안 물음
        List<MoodEntry> recent = Arrays.asList(new MoodEntry(1, "d", NOW - 2 * H, 3, null, MoodEntry.ALONE));
        assertFalse(MoodCadence.askBefore(recent, NOW));

        // 4시간 전 기분 → 물음
        List<MoodEntry> old = Arrays.asList(new MoodEntry(1, "d", NOW - 4 * H, 3, null, MoodEntry.ALONE));
        assertTrue(MoodCadence.askBefore(old, NOW));
    }

    @Test
    public void asksAfterAtMostOncePerWindow() {
        // 시작 전 기분만 → 물음
        List<MoodEntry> today = new ArrayList<>();
        today.add(new MoodEntry(1, "d", NOW - H, 3, 5L, MoodEntry.BEFORE));
        assertTrue(MoodCadence.askAfter(today, NOW));

        // 끝난 뒤 기분 30분 전 → 안 물음
        today.add(new MoodEntry(2, "d", NOW - H / 2, 4, 5L, MoodEntry.AFTER));
        assertFalse(MoodCadence.askAfter(today, NOW));

        // 4시간 지나면 → 물음
        assertTrue(MoodCadence.askAfter(today, NOW + 4 * H));
    }
}
