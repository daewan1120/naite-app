// app/src/test/java/com/naite/app/domain/QuestAndAnonTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.model.Action;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class QuestAndAnonTest {
    private static final Set<String> ALL = new HashSet<>(Arrays.asList("morning", "day", "evening", "night"));

    // 테스트용 행동 (모든 시간대)
    private static Action a(long id, String text, int level, int minutes, String cat, String place) {
        return new Action(id, text, level, minutes, cat, ALL, place, false);
    }

    @Test
    public void onlyActionsEveryoneCanDo() {
        // 누구나 됨
        assertTrue(QuestPicker.everyoneCan(a(1, "물 한 잔 마시기", 1, 1, "body", "in")));

        // 바깥 / 사람 필요 / 가진 사람만 / 길고 어려움
        assertFalse(QuestPicker.everyoneCan(a(2, "동네 한 바퀴 걷기", 1, 5, "move", "out")));
        assertFalse(QuestPicker.everyoneCan(a(3, "가족에게 안부 묻기", 1, 2, "people", "in")));
        assertFalse(QuestPicker.everyoneCan(a(4, "화분에 물 주기", 1, 1, "nature", "in")));
        assertFalse(QuestPicker.everyoneCan(a(5, "30분 요리하기", 3, 30, "create", "in")));
    }

    @Test
    public void savedAndRecentNeverComeBack() {
        // 행동 6개, 1~3 담음
        List<Action> all = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            all.add(a(i, "숨 쉬기 " + i, 1, 1, "mind", "any"));
        }
        Set<Long> saved = new HashSet<>(Arrays.asList(1L, 2L, 3L));
        Random rnd = new Random(1);

        // 담은 것(1~3), 최근(4), 지금(5) 빼면 6만 남음
        for (int k = 0; k < 50; k++) {
            Action q = QuestPicker.next(all, saved, Collections.singletonList(4L), 5L, rnd);
            assertNotNull(q);
            assertEquals(6L, q.id);
        }
    }

    @Test
    public void fallsBackWhenRecentCoversEverything() {
        // 최근이 다 덮으면 최근은 무시
        List<Action> all = Arrays.asList(a(1, "숨 쉬기", 1, 1, "mind", "any"), a(2, "기지개", 1, 1, "move", "in"));
        Action q = QuestPicker.next(all, Collections.singletonList(1L), Arrays.asList(1L, 2L), null, new Random(2));

        assertEquals(2L, q.id);
    }

    @Test
    public void onlyQuestsForThisTimeOfDay() {
        // 밤 전용 하나 + 아무 때나 하나
        Set<String> night = new HashSet<>(Collections.singletonList("night"));
        List<Action> all = Arrays.asList(
                new Action(1, "조명 어둡게 하기", 1, 1, "light", night, "in", false),
                a(2, "물 한 잔 마시기", 1, 1, "body", "in"));

        // 아침엔 밤 전용 안 나옴
        for (int k = 0; k < 20; k++) {
            Action q = QuestPicker.next(all, Collections.emptyList(), Collections.emptyList(), null,
                    TimeOfDay.MORNING, new Random(k));
            assertEquals(2L, q.id);
        }
    }

    @Test
    public void anonNameIsStableAndAnonymous() {
        assertEquals(AnonName.of(42), AnonName.of(42));
        assertNotEquals(AnonName.of(42), AnonName.of(43));
        assertTrue(AnonName.of(123456789L).matches("[가-힣 ]+ #[0-9]{4}"));
    }
}
