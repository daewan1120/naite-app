// app/src/main/java/com/naite/app/domain/MonthSummary.java
package com.naite.app.domain;

import com.naite.app.data.model.Note;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 한 달 요약 ("이번 달 이야기" + 매달 첫날 "숲에 심기"). 숫자는 사실로만, 목표·비교 없음
public final class MonthSummary {
    public final YearMonth month;
    public final List<Ring> rings;

    // 무게를 골랐거나 한 걸음을 한 날
    public final int recordedDays;

    // 한 걸음을 한 날
    public final int stepDays;

    // 한 걸음 뒤 가벼워진 날 (밝은 결)
    public final int brightDays;
    public final int steps;

    // 무거운 날(1·2) 글에서 자주 보인 감정 (두 번 이상일 때만)
    public final String heavyEmotion;

    // 전후 평균 변화가 큰 한 걸음 (최대 3개)
    public final List<String> goodSteps;

    private MonthSummary(YearMonth month, List<Ring> rings, int recordedDays, int stepDays, int brightDays,
                         int steps, String heavyEmotion, List<String> goodSteps) {
        this.month = month;
        this.rings = rings;
        this.recordedDays = recordedDays;
        this.stepDays = stepDays;
        this.brightDays = brightDays;
        this.steps = steps;
        this.heavyEmotion = heavyEmotion;
        this.goodSteps = goodSteps;
    }

    public static MonthSummary of(YearMonth month, LocalDate today, RecordRepository repo) {
        List<Ring> rings = RingCalculator.forMonth(month, today, repo);

        int recorded = 0;
        int stepDays = 0;
        int bright = 0;
        int steps = 0;
        Map<String, Integer> emotions = new HashMap<>();
        Map<String, int[]> change = new HashMap<>();

        // 날마다 세기
        for (Ring r : rings) {
            if (!r.isRest() || r.stepCount > 0) {
                recorded++;
            }
            if (r.stepCount > 0) {
                stepDays++;
            }
            if (r.bright) {
                bright++;
            }
            steps += r.stepCount;

            // 무거운 날 글의 감정
            if (!r.isRest() && r.mood <= 2) {
                for (Note n : repo.notes(r.dayKey())) {
                    if (n.emotion == null) {
                        continue;
                    }

                    if (n.emotion.userCorrected != null) {
                        emotions.merge(n.emotion.userCorrected, 1, Integer::sum);
                    } else {
                        for (String e : n.emotion.emotions) {
                            emotions.merge(e, 1, Integer::sum);
                        }
                    }
                }
            }

            // 한 걸음 전후 변화 (행동별 합계, 횟수)
            for (Step s : repo.steps(r.dayKey())) {
                if (s.moodAfter == null) {
                    continue;
                }

                int[] v = change.computeIfAbsent(s.actionText, k -> new int[2]);
                v[0] += s.moodAfter - s.moodBefore;
                v[1]++;
            }
        }

        // 가장 자주 보인 감정 (두 번 이상)
        String top = null;
        int best = 1;
        for (Map.Entry<String, Integer> e : emotions.entrySet()) {
            if (e.getValue() > best) {
                best = e.getValue();
                top = e.getKey();
            }
        }

        // 평균 변화 큰 순으로 3개
        List<Map.Entry<String, int[]>> list = new ArrayList<>(change.entrySet());
        list.removeIf(e -> e.getValue()[0] <= 0);
        list.sort((a, b) -> Double.compare(
                b.getValue()[0] / (double) b.getValue()[1],
                a.getValue()[0] / (double) a.getValue()[1]
        ));

        List<String> good = new ArrayList<>();
        for (int i = 0; i < Math.min(3, list.size()); i++) {
            good.add(list.get(i).getKey());
        }

        return new MonthSummary(month, rings, recorded, stepDays, bright, steps, top, good);
    }

    // "무거운 날 글에는 외로움이 자주 있었어요" (없으면 null)
    public String heavyEmotionLine() {
        if (heavyEmotion == null) {
            return null;
        }

        String particle = "은".equals(Categories.topicParticle(heavyEmotion)) ? "이" : "가";
        return "무거운 날 글에는 " + heavyEmotion + particle + " 자주 있었어요";
    }
}
