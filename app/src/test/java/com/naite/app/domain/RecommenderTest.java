// app/src/test/java/com/naite/app/domain/RecommenderTest.java
package com.naite.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.Step;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class RecommenderTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final String[] CATS = {"light", "move", "nature", "body", "people",
            "kindness", "mastery", "pleasure", "mind", "create"};

    private static Set<String> times(String... t) {
        return new HashSet<>(Arrays.asList(t));
    }

    // 테스트용 행동 (시간대 안 주면 모든 시간대)
    private static Action action(long id, int level, String cat, String place, String... t) {
        return new Action(id, "행동" + id, level, 1, cat, times(t.length == 0
                ? new String[]{"morning", "day", "evening", "night"} : t), place, false);
    }

    // 영역 10개 × 단계 3개 × 실내/실외
    private static List<Action> catalog() {
        List<Action> list = new ArrayList<>();
        long id = 1;
        for (String cat : CATS) {
            for (int level = 1; level <= 3; level++) {
                list.add(action(id++, level, cat, "in"));
                list.add(action(id++, level, cat, "out", "morning", "day", "evening"));
            }
        }
        return list;
    }

    // 테스트용 한 걸음
    private static Step step(long id, Action a, long at, int before, Integer after) {
        Step s = new Step(id, at, "2027-01-15", a.id, a.text, a.category, before);
        s.moodAfter = after;
        s.completed = after != null;
        return s;
    }

    @Test
    public void levelsFollowMood() {
        assertEquals(Collections.singleton(1), Recommender.levelsFor(1));
        assertEquals(Collections.singleton(1), Recommender.levelsFor(2));
        assertEquals(new HashSet<>(Arrays.asList(1, 2)), Recommender.levelsFor(3));
        assertEquals(new HashSet<>(Arrays.asList(2, 3)), Recommender.levelsFor(4));
        assertEquals(new HashSet<>(Arrays.asList(2, 3)), Recommender.levelsFor(5));
    }

    @Test
    public void heavyMoodExcludesOutdoorAndHigherLevels() {
        // 무거운 날: 단계 1, 실내만
        for (Action a : Recommender.candidates(catalog(), 2, TimeOfDay.DAY, null)) {
            assertEquals(1, a.level);
            assertFalse(a.isOutdoor());
        }
    }

    @Test
    public void nightExcludesOutdoorAndWrongTimes() {
        // 아침 전용 하나 추가
        List<Action> list = catalog();
        list.add(action(999, 2, "light", "in", "morning"));

        // 밤: 실내 + 밤에 되는 것만
        for (Action a : Recommender.candidates(list, 5, TimeOfDay.NIGHT, null)) {
            assertFalse(a.isOutdoor());
            assertTrue(a.times.contains("night"));
        }
    }

    @Test
    public void hiddenAndExcludedAreFiltered() {
        // 0번 숨김, 2번 빼기
        List<Action> list = catalog();
        list.get(0).hidden = true;
        Set<Long> exclude = new HashSet<>(Collections.singletonList(list.get(2).id));

        List<Action> c = Recommender.candidates(list, 1, TimeOfDay.DAY, exclude);
        assertFalse(c.contains(list.get(0)));
        assertFalse(c.contains(list.get(2)));
    }

    @Test
    public void picksFourFromDifferentCategoriesWithAtMostOneOutdoor() {
        Recommender r = new Recommender(new Random(1));
        for (int i = 0; i < 200; i++) {
            List<Recommender.Pick> picks = r.recommend(catalog(), 4, NOW, TimeOfDay.DAY,
                    new ArrayList<>(), new HashMap<>(), null);
            assertEquals(Recommender.PICK_COUNT, picks.size());

            // 영역 겹치지 않음 + 바깥은 하나까지
            Set<String> cats = new HashSet<>();
            int out = 0;
            for (Recommender.Pick p : picks) {
                cats.add(p.action.category);
                if (p.action.isOutdoor()) {
                    out++;
                }
            }
            assertEquals(Recommender.PICK_COUNT, cats.size());
            assertTrue(out <= 1);
        }
    }

    @Test
    public void weightIsCapped() {
        // 즐겨찾기 + 평균 +4
        Action a = action(1, 2, "light", "in");
        a.favorite = true;
        List<Step> history = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            history.add(step(i, a, NOW - 10 * DAY, 1, 5));
        }

        // 최대값에서 멈춤
        Map<Long, Recommender.Effect> effects = Recommender.effects(history);
        double w = Recommender.weight(a, false, effects, new HashSet<>(), new HashMap<>(), new HashMap<>(), NOW);
        assertEquals(Recommender.WEIGHT_CAP, w, 1e-9);
    }

    @Test
    public void recentlyShownAndRecentlyDoneAreDamped() {
        Action a = action(1, 2, "move", "in");
        Set<String> recent = new HashSet<>(Collections.singletonList("move"));
        double base = Recommender.weight(a, false, new HashMap<>(), recent, new HashMap<>(), new HashMap<>(), NOW);

        // 1분 전에 보여줌 → 0.2배
        Map<Long, Long> shown = new HashMap<>();
        shown.put(1L, NOW - 60_000);
        double damped = Recommender.weight(a, false, new HashMap<>(), recent, shown, new HashMap<>(), NOW);
        assertEquals(base * 0.2, damped, 1e-9);

        // 하루 전에 함 → 0.5배
        Map<Long, Long> done = new HashMap<>();
        done.put(1L, NOW - DAY);
        double damped2 = Recommender.weight(a, false, new HashMap<>(), recent, new HashMap<>(), done, NOW);
        assertEquals(base * 0.5, damped2, 1e-9);
    }

    @Test
    public void newUserBoostsEasyBodyAndLight() {
        // 쉬운 몸 돌보기 vs 2단계 정리
        Action body1 = action(1, 1, "body", "in");
        Action mastery2 = action(2, 2, "mastery", "in");
        Set<String> all = new HashSet<>(Arrays.asList(CATS));

        double wb = Recommender.weight(body1, true, new HashMap<>(), all, new HashMap<>(), new HashMap<>(), NOW);
        double wm = Recommender.weight(mastery2, true, new HashMap<>(), all, new HashMap<>(), new HashMap<>(), NOW);
        assertEquals(1.3 * 1.3, wb, 1e-9);
        assertEquals(1.0, wm, 1e-9);
    }

    @Test
    public void effectReasonAppearsForExperiencedUser() {
        // 같은 행동 두 번 다 한 칸 가벼워짐 + 다른 기록 6개
        Action a = action(1, 2, "move", "in");
        List<Step> history = new ArrayList<>();
        history.add(step(1, a, NOW - 9 * DAY, 2, 3));
        history.add(step(2, a, NOW - 8 * DAY, 3, 4));
        for (int i = 0; i < 6; i++) {
            history.add(step(10 + i, action(50 + i, 2, "mind", "in"), NOW - 7 * DAY, 3, 3));
        }

        String reason = Recommender.reason(a, false, Recommender.effects(history), new HashSet<>());
        assertEquals("지난번엔 하고 나서 한 칸 가벼워졌어요", reason);
    }

    @Test
    public void restCategoryReasonUsesParticle() {
        Action people = action(1, 2, "people", "in");
        Action body = action(2, 2, "body", "in");

        // 최근 안 해본 영역
        assertEquals("최근에 안 해본 영역이에요",
                Recommender.reason(people, false, new HashMap<>(), new HashSet<>()));
        assertEquals("최근에 안 해본 영역이에요",
                Recommender.reason(body, false, new HashMap<>(), new HashSet<>()));

        // 처음 쓰는 사람은 이유 없음
        assertNull(Recommender.reason(body, true, new HashMap<>(), new HashSet<>()));
    }

    @Test
    public void excludingShownGivesDifferentPicks() {
        Recommender r = new Recommender(new Random(7));
        List<Action> list = catalog();

        // 첫 추천
        List<Recommender.Pick> first = r.recommend(list, 3, NOW, TimeOfDay.DAY, new ArrayList<>(), new HashMap<>(), null);
        Set<Long> ex = new HashSet<>();
        for (Recommender.Pick p : first) {
            ex.add(p.action.id);
        }

        // 첫 추천 빼고 다시 → 겹치지 않음
        List<Recommender.Pick> second = r.recommend(list, 3, NOW, TimeOfDay.DAY, new ArrayList<>(), new HashMap<>(), ex);
        for (Recommender.Pick p : second) {
            assertFalse(ex.contains(p.action.id));
        }
        assertNotEquals(0, second.size());
    }
}
