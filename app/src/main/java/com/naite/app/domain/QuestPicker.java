// app/src/main/java/com/naite/app/domain/QuestPicker.java
package com.naite.app.domain;

import com.naite.app.data.model.Action;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

// 미션 고르기 (한 걸음 추천 + 하루 탭 미션)
// universal: 돈 안 들고 누구나 할 수 있는 것 (바깥, 사람 필요, 돈 드는 것, 가진 사람만 되는 것 제외)
// everyoneCan: universal 중 단계 1~2, 5분 이하
// 지금 시간대에 맞는 것만 새로 뽑고, 담아둔 것·최근 보여준 것은 다시 안 뽑음
public final class QuestPicker {
    public static final int MAX_SAVED = 5;

    // 최근 이만큼은 다시 안 보여줌
    public static final int RECENT = 12;

    private static final String[] NOT_FOR_EVERYONE = {
            // 돈이 드는 것
            "사 먹", "사다", "사기", "카페", "기부", "구매", "주문", "장 보", "장보기", "편의점", "가게",
            // 가진 사람만 할 수 있는 것
            "화분", "식물", "씨앗", "반려", "가족", "같이 사는", "친구", "계단", "잔디", "악기", "자전거",
            "목욕", "족욕", "청소기", "빨래 돌리", "침대 시트", "과일", "간식", "차 한 잔", "립밤",
            "핸드크림", "로션", "베란다", "현관", "알람", "SNS", "앱", "블로그", "리뷰", "댓글", "문자",
            "빵", "쿠키", "요리", "음식 차려", "앨범", "요가", "춤 동영상", "이불 햇볕",
            "향초", "디퓨저", "코드", "색칠", "말랑한", "게임", "나눔", "답장",
    };

    private QuestPicker() {}

    // 돈 안 들고 누구나 할 수 있는 것 (단계 상관없음)
    public static boolean universal(Action a) {
        // 직접 쓴 것 / 숨긴 것
        if (a.custom || a.hidden) {
            return false;
        }

        // 바깥 / 사람 필요
        if (a.isOutdoor()) {
            return false;
        }
        if ("people".equals(a.category)) {
            return false;
        }

        // 돈 드는 것 / 가진 사람만 되는 것
        for (String w : NOT_FOR_EVERYONE) {
            if (a.text.contains(w)) {
                return false;
            }
        }

        return true;
    }

    // 하루 탭 미션: universal 중 기운 적어도 되는 짧은 것
    public static boolean everyoneCan(Action a) {
        return universal(a) && a.level <= 2 && a.minutes <= 5;
    }

    public static boolean fits(Action a, TimeOfDay time) {
        return time == null || a.times.contains(time.key);
    }

    public static List<Action> pool(Collection<Action> all) {
        List<Action> out = new ArrayList<>();
        for (Action a : all) {
            if (everyoneCan(a)) {
                out.add(a);
            }
        }
        return out;
    }

    // 다음 퀘스트 (담아둔 것·지금 것·최근 것 빼고, 없으면 최근 것은 무시)
    public static Action next(Collection<Action> all, Collection<Long> saved, Collection<Long> recent,
                              Long current, Random rnd) {
        return next(all, saved, recent, current, null, rnd);
    }

    // time 있으면 그 시간대에 맞는 것만
    public static Action next(Collection<Action> all, Collection<Long> saved, Collection<Long> recent,
                              Long current, TimeOfDay time, Random rnd) {
        List<Action> pool = pool(all);

        // 시간대 맞는 것만 (하나도 없으면 전부)
        if (time != null) {
            List<Action> fit = new ArrayList<>();
            for (Action a : pool) {
                if (a.times.contains(time.key)) {
                    fit.add(a);
                }
            }
            if (!fit.isEmpty()) {
                pool = fit;
            }
        }

        // 담아둔 것·최근 것·지금 것 빼기
        List<Action> ok = new ArrayList<>();
        for (Action a : pool) {
            if (saved.contains(a.id) || recent.contains(a.id) || (current != null && current == a.id)) {
                continue;
            }
            ok.add(a);
        }

        // 다 빠졌으면 최근 것은 무시
        if (ok.isEmpty()) {
            for (Action a : pool) {
                if (saved.contains(a.id) || (current != null && current == a.id)) {
                    continue;
                }
                ok.add(a);
            }
        }

        if (ok.isEmpty()) {
            return null;
        }

        return ok.get(rnd.nextInt(ok.size()));
    }
}
