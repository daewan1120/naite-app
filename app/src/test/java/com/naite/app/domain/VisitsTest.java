// app/src/test/java/com/naite/app/domain/VisitsTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;

public class VisitsTest {
    @Test
    public void countsComebacksAndReturns() {
        // 연 날 4일
        Visits v = Visits.of(new HashSet<>(Arrays.asList(
                "2026-11-01", "2026-11-02", "2026-11-09", "2026-11-20")), LocalDate.of(2026, 11, 22));

        // 확인
        assertEquals(4, v.openDays);
        assertTrue(v.returnedWithin7);
        assertTrue(v.returnedDay8to30);
        assertEquals(2, v.comebacks);
        assertEquals(1, v.last7);
    }

    @Test
    public void empty() {
        // 연 날 없음
        Visits v = Visits.of(new HashSet<>(), LocalDate.of(2026, 11, 22));

        assertEquals(0, v.openDays);
        assertFalse(v.returnedWithin7);
    }
}
