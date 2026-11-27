// app/src/main/java/com/naite/app/domain/Recommender.java
package com.naite.app.domain;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.Step;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// 한 걸음 추천 (설계/03_추천규칙.md)
// 1단계 거르기 → 2단계 가중치 → 3단계 서로 다른 영역에서 4개 뽑기
public final class Recommender {
    // 버티기 모드 고정 행동: "숨 천천히 세 번 쉬기"
    public static final long HOLD_ON_ACTION_ID = 153;
    public static final double WEIGHT_CAP = 4.0;
    public static final int NEW_USER_HISTORY = 7;
    public static final int PICK_COUNT = 4;

    private static final long HOUR = 60L * 60 * 1000;
    private static final long DAY = 24 * HOUR;

    // 추천 하나 + 이유 한 줄 (없으면 null)
    public static final class Pick {
        public final Action action;
        public final String reason;

        Pick(Action action, String reason) {
            this.action = action;
            this.reason = reason;
        }
    }

    // 행동별 내 기록 (전후 기분 다 있는 것만)
    static final class Effect {
        int count;
        int sumChange;
        int lastBefore;
        int lastAfter;

        double average() {
            return count == 0 ? 0 : (double) sumChange / count;
        }
    }

    private final Random random;

    public Recommender(Random random) {
        this.random = random;
    }

    // 1단계: 거르기

    // 기분 → 단계 (무거우면 1, 그저 그러면 1~2, 가벼우면 2~3)
    public static Set<Integer> levelsFor(int mood) {
        Set<Integer> s = new HashSet<>();
        if (mood <= 2) {
            s.add(1);
        } else if (mood == 3) {
            s.add(1);
            s.add(2);
        } else {
            s.add(2);
            s.add(3);
        }
        return s;
    }

    public static List<Action> candidates(List<Action> actions, int mood, TimeOfDay time, Set<Long> exclude) {
        Set<Integer> levels = levelsFor(mood);
        List<Action> out = new ArrayList<>();

        for (Action a : actions) {
            // 직접 쓴 것 / 숨긴 것 / 뺄 것
            if (a.custom || a.hidden) {
                continue;
            }
            if (exclude != null && exclude.contains(a.id)) {
                continue;
            }

            // 단계 / 시간대
            if (!levels.contains(a.level)) {
                continue;
            }
            if (!a.times.contains(time.key)) {
                continue;
            }

            // 무겁거나 밤이면 바깥 빼기
            if (a.isOutdoor() && (mood <= 2 || time == TimeOfDay.NIGHT)) {
                continue;
            }

            out.add(a);
        }

        return out;
    }

    // 2단계: 가중치

    static Map<Long, Effect> effects(List<Step> history) {
        Map<Long, Effect> map = new HashMap<>();
        for (Step s : history) {
            if (s.actionId == null || s.moodAfter == null) {
                continue;
            }

            Effect e = map.get(s.actionId);
            if (e == null) {
                e = new Effect();
                map.put(s.actionId, e);
            }
            e.count++;
            e.sumChange += s.moodAfter - s.moodBefore;
            e.lastBefore = s.moodBefore;
            e.lastAfter = s.moodAfter;
        }
        return map;
    }

    static boolean isNewUser(List<Step> history) {
        return history.size() < NEW_USER_HISTORY;
    }

    // 최근 5일 안에 한 번이라도 한 영역
    static Set<String> recentCategories(List<Step> history, long now) {
        Set<String> s = new HashSet<>();
        for (Step st : history) {
            if (now - st.createdAt <= 5 * DAY) {
                s.add(st.category);
            }
        }
        return s;
    }

    static Map<Long, Long> lastDone(List<Step> history) {
        Map<Long, Long> m = new HashMap<>();
        for (Step s : history) {
            if (s.actionId == null) {
                continue;
            }

            Long prev = m.get(s.actionId);
            if (prev == null || prev < s.createdAt) {
                m.put(s.actionId, s.createdAt);
            }
        }
        return m;
    }

    static double weight(Action a, boolean newUser, Map<Long, Effect> effects, Set<String> recentCats,
                         Map<Long, Long> lastShown, Map<Long, Long> lastDone, long now) {
        double w = 1.0;

        // 영역 기본 가중치
        switch (a.category) {
            case "light":
            case "people":
                w *= 1.3;
                break;
            case "kindness":
                w *= 1.2;
                break;
            default:
                break;
        }

        if (newUser) {
            // 처음 쓰는 사람: 쉬운 행동, 몸 돌보기, 빛과 리듬 조금 더
            if (a.level == 1) {
                w *= 1.3;
            }
            if ("body".equals(a.category)) {
                w *= 1.3;
            }
            if ("light".equals(a.category)) {
                w *= 1.3;
            }
        } else {
            // 해보고 가벼워졌던 행동
            Effect e = effects.get(a.id);
            if (e != null && e.count >= 2 && e.average() > 0) {
                w *= 1 + e.average();
            }
        }

        // 최근 안 한 영역 / 즐겨찾기
        if (!recentCats.contains(a.category)) {
            w *= 1.5;
        }
        if (a.favorite) {
            w *= 2.0;
        }

        // 하루 안에 보여줬으면 / 3일 안에 했으면 낮추기
        Long shown = lastShown.get(a.id);
        if (shown != null && now - shown < DAY) {
            w *= 0.2;
        }
        Long done = lastDone.get(a.id);
        if (done != null && now - done < 3 * DAY) {
            w *= 0.5;
        }

        return Math.min(w, WEIGHT_CAP);
    }

    // 3단계: 뽑기

    public List<Pick> recommend(List<Action> actions, int mood, long now, TimeOfDay time,
                                List<Step> history, Map<Long, Long> lastShown, Set<Long> exclude) {
        // 후보 + 내 기록
        List<Action> pool = candidates(actions, mood, time, exclude);
        boolean newUser = isNewUser(history);
        Map<Long, Effect> effects = effects(history);
        Set<String> recentCats = recentCategories(history, now);
        Map<Long, Long> done = lastDone(history);

        // 가중치
        List<Double> weights = new ArrayList<>(pool.size());
        for (Action a : pool) {
            weights.add(weight(a, newUser, effects, recentCats, lastShown, done, now));
        }

        // 서로 다른 영역에서 하나씩 (바깥은 하나만)
        List<Pick> picks = new ArrayList<>();
        Set<String> usedCats = new HashSet<>();
        boolean outUsed = false;
        Set<Integer> taken = new HashSet<>();
        while (picks.size() < PICK_COUNT) {
            // 남은 후보 가중치 합
            double total = 0;
            for (int i = 0; i < pool.size(); i++) {
                if (eligible(pool.get(i), i, taken, usedCats, outUsed)) {
                    total += weights.get(i);
                }
            }
            if (total <= 0) {
                break;
            }

            // 가중치 비례로 하나 고르기
            double r = random.nextDouble() * total;
            int chosen = -1;
            for (int i = 0; i < pool.size(); i++) {
                if (!eligible(pool.get(i), i, taken, usedCats, outUsed)) {
                    continue;
                }

                chosen = i;
                r -= weights.get(i);
                if (r < 0) {
                    break;
                }
            }

            // 고른 것 담기
            Action a = pool.get(chosen);
            taken.add(chosen);
            usedCats.add(a.category);
            if (a.isOutdoor()) {
                outUsed = true;
            }
            picks.add(new Pick(a, reason(a, newUser, effects, recentCats)));
        }

        return picks;
    }

    private static boolean eligible(Action a, int index, Set<Integer> taken, Set<String> usedCats, boolean outUsed) {
        if (taken.contains(index)) {
            return false;
        }
        if (usedCats.contains(a.category)) {
            return false;
        }

        return !(outUsed && a.isOutdoor());
    }

    // 화면에 붙는 한 줄 ("해야 해요", "놓쳤어요" 같은 말 안 씀)
    static String reason(Action a, boolean newUser, Map<Long, Effect> effects, Set<String> recentCats) {
        // 해보고 가벼워졌던 행동
        if (!newUser) {
            Effect e = effects.get(a.id);
            if (e != null && e.count >= 2 && e.average() > 0) {
                // 숫자 대신 말로: 몇 칸 가벼워졌는지
                int d = e.lastAfter - e.lastBefore;
                if (d > 0) {
                    return "지난번엔 하고 나서 " + new String[]{"", "한", "두", "세", "네"}[Math.min(d, 4)] + " 칸 가벼워졌어요";
                }
                return "해본 뒤 가벼워진 적이 있어요";
            }
        }

        // 바깥
        if (a.isOutdoor()) {
            return "밖에 나갈 수 있을 때";
        }

        // 최근 안 해본 영역
        if (!newUser && !recentCats.contains(a.category)) {
            String name = Categories.name(a.category);
            return "최근에 안 해본 영역이에요";
        }

        return null;
    }
}
