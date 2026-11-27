// app/src/main/java/com/naite/app/domain/MoodCadence.java
package com.naite.app.domain;

import com.naite.app.data.model.MoodEntry;

import java.util.List;

// 기분 언제 물을지 (3시간에 한 번)
// 시작 전: 3시간 안에 고른 기분 있으면 그걸 씀
// 끝난 뒤: 완료 화면에 "선택" 한 줄로, 그것도 3시간에 한 번
public final class MoodCadence {
    public static final long WINDOW = 3L * 60 * 60 * 1000;

    private MoodCadence() {}

    // 오늘 기분 중 가장 최근 것 (없으면 null)
    public static MoodEntry latest(List<MoodEntry> today) {
        return today.isEmpty() ? null : today.get(today.size() - 1);
    }

    // 시작 전에 물어야 하는지
    public static boolean askBefore(List<MoodEntry> today, long now) {
        MoodEntry last = latest(today);
        return last == null || now - last.createdAt > WINDOW;
    }

    // 끝난 뒤 기분 한 줄 보여줄지 (3시간 안에 "끝난 뒤" 기분 고른 적 없을 때만)
    public static boolean askAfter(List<MoodEntry> today, long now) {
        for (MoodEntry m : today) {
            if (MoodEntry.AFTER.equals(m.phase) && now - m.createdAt <= WINDOW) {
                return false;
            }
        }

        return true;
    }
}
