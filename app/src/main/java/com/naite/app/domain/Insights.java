// app/src/main/java/com/naite/app/domain/Insights.java
package com.naite.app.domain;

import com.naite.app.data.model.Step;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 작은 발견 한 문장 (기록한 날 3일 이상부터, 날마다 돌아가며)
// 비교·평가·재촉 안 함. 가벼워진 경험만
public final class Insights {
    public static final int MIN_DAYS = 3;

    private Insights() {}

    // 오늘 보여줄 한 문장 (없으면 null)
    public static String today(List<Step> allSteps, Set<String> recordedDays, LocalDate today) {
        List<String> all = all(allSteps, recordedDays);
        if (all.isEmpty()) {
            return null;
        }

        // 날짜로 돌아가며 고르기
        int i = (int) Math.floorMod(today.toEpochDay(), (long) all.size());
        return all.get(i);
    }

    public static List<String> all(List<Step> allSteps, Set<String> recordedDays) {
        List<String> out = new ArrayList<>();
        if (recordedDays.size() < MIN_DAYS) {
            return out;
        }

        // 행동별 / 영역별 가벼워진 횟수 세기
        Map<String, int[]> byAction = new LinkedHashMap<>();
        Map<String, int[]> byCategory = new LinkedHashMap<>();
        int lighterAll = 0;
        int afterAll = 0;
        for (Step s : allSteps) {
            if (s.moodAfter == null) {
                continue;
            }

            int[] a = byAction.computeIfAbsent(s.actionText, k -> new int[2]);
            int[] c = byCategory.computeIfAbsent(s.category, k -> new int[2]);
            a[1]++;
            c[1]++;
            afterAll++;
            if (s.gotLighter()) {
                a[0]++;
                c[0]++;
                lighterAll++;
            }
        }

        // 1) 같은 행동: n번 중 k번 가벼워짐 (k ≥ 2)
        String bestAction = null;
        int[] best = null;
        for (Map.Entry<String, int[]> e : byAction.entrySet()) {
            int[] v = e.getValue();
            if (v[0] < 2) {
                continue;
            }

            if (best == null || v[0] * best[1] > best[0] * v[1] || (v[0] * best[1] == best[0] * v[1] && v[0] > best[0])) {
                best = v;
                bestAction = e.getKey();
            }
        }
        if (bestAction != null) {
            out.add("'" + bestAction + "'" + objectParticle(bestAction) + " 한 " + best[1] + "번 중 "
                    + best[0] + "번은 기분이 가벼워졌어요");
        }

        // 2) 영역: 가벼워진 한 걸음이 가장 많았던 영역
        String bestCat = null;
        int bestCatLighter = 1;
        for (Map.Entry<String, int[]> e : byCategory.entrySet()) {
            if (Categories.CUSTOM.equals(e.getKey())) {
                continue;
            }

            if (e.getValue()[0] > bestCatLighter) {
                bestCatLighter = e.getValue()[0];
                bestCat = e.getKey();
            }
        }
        if (bestCat != null) {
            String name = Categories.name(bestCat);
            out.add("'" + name + "' 영역의 한 걸음 뒤에 기분이 가벼워진 적이 가장 많아요");
        }

        // 3) 전체: 가벼워진 비율이 절반 이상
        if (afterAll >= 4 && lighterAll * 2 >= afterAll) {
            out.add("한 걸음 뒤에 다시 고른 기분이 절반 넘게 가벼워졌어요");
        }

        // 4) 기록한 날 수 (사실만)
        out.add("지금까지 " + recordedDays.size() + "일을 기록했어요");

        return out;
    }

    // 받침 있으면 "을", 없으면 "를"
    public static String objectParticle(String word) {
        return "은".equals(Categories.topicParticle(word)) ? "을" : "를";
    }
}
