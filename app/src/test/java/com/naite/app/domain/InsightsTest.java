// app/src/test/java/com/naite/app/domain/InsightsTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.model.Step;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class InsightsTest {

    // 테스트용 한 걸음
    private static Step step(long id, String text, String cat, int before, Integer after) {
        Step s = new Step(id, id, "2026-11-0" + (id % 9 + 1), 1L, text, cat, before);
        s.moodAfter = after;
        s.completed = after != null;
        return s;
    }

    @Test
    public void silentUntilThreeDays() {
        // 기록한 날 2일 → 없음
        Set<String> days = new HashSet<>(Arrays.asList("2026-11-01", "2026-11-02"));
        assertNull(Insights.today(new ArrayList<>(), days, LocalDate.of(2026, 12, 1)));
    }

    @Test
    public void findsActionThatHelped() {
        // 기록한 날 3일 + 창문 열기 3번 중 2번 가벼워짐
        Set<String> days = new HashSet<>(Arrays.asList("2026-11-01", "2026-11-02", "2026-11-03"));
        List<Step> steps = Arrays.asList(
                step(1, "창문 열기", "light", 2, 3),
                step(2, "창문 열기", "light", 2, 3),
                step(3, "창문 열기", "light", 3, 3),
                step(4, "물 마시기", "body", 3, null));

        // 첫 문장 / 마지막 문장
        List<String> all = Insights.all(steps, days);
        assertEquals("'창문 열기'를 한 3번 중 2번은 기분이 가벼워졌어요", all.get(0));
        assertTrue(all.get(all.size() - 1).equals("지금까지 3일을 기록했어요"));
    }

    @Test
    public void objectParticle() {
        assertEquals("를", Insights.objectParticle("창문 열기"));
        assertEquals("을", Insights.objectParticle("산책"));
    }
}
