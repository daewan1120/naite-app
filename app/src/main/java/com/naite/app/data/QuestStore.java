// app/src/main/java/com/naite/app/data/QuestStore.java
package com.naite.app.data;

import android.content.SharedPreferences;

import com.naite.app.data.model.Action;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.QuestPicker;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// 작은 퀘스트 상태 (폰에 저장): 지금 것 하나 + 담아둔 것 최대 5개 + 최근 보여준 것
// 넘기거나 담거나 하면 바로 다음 퀘스트. 담아둔 건 다시 안 뽑힘
public class QuestStore {
    private static final String K_CURRENT = "quest_current";
    private static final String K_SAVED = "quest_saved";
    private static final String K_RECENT = "quest_recent";

    private final SharedPreferences prefs;
    private final RecordRepository repo;
    private final Random rnd = new Random();
    private final List<Runnable> listeners = new ArrayList<>();

    public QuestStore(SharedPreferences prefs, RecordRepository repo) {
        this.prefs = prefs;
        this.repo = repo;
    }

    public void addListener(Runnable r) {
        listeners.add(r);
    }

    public void removeListener(Runnable r) {
        listeners.remove(r);
    }

    private void changed() {
        for (Runnable r : new ArrayList<>(listeners)) {
            r.run();
        }
    }

    // 지금 퀘스트 (없으면 새로 뽑기)
    public Action current() {
        long id = prefs.getLong(K_CURRENT, -1);
        Action a = id > 0 ? repo.action(id) : null;

        // 없거나, 조건 안 맞거나, 담아둔 것이거나, 시간대 바뀌었으면 새로 뽑기
        if (a == null || !QuestPicker.everyoneCan(a) || saved().contains(id)
                || !QuestPicker.fits(a, com.naite.app.domain.TimeOfDay.of(System.currentTimeMillis()))) {
            a = drawNext(null);
        }

        return a;
    }

    public List<Long> saved() {
        return readList(K_SAVED);
    }

    public List<Action> savedActions() {
        List<Action> out = new ArrayList<>();
        for (Long id : saved()) {
            Action a = repo.action(id);
            if (a != null) {
                out.add(a);
            }
        }
        return out;
    }

    // 담아둔 id 중 실제로 있는 것만 (사라진 id 정리)
    private List<Long> liveSaved() {
        List<Long> out = new ArrayList<>();
        for (Long id : saved()) {
            if (repo.action(id) != null) {
                out.add(id);
            }
        }
        return out;
    }

    public boolean canSave() {
        // 사라진 id가 자리 차지 안 하게 실제로 있는 것만 셈
        return savedActions().size() < QuestPicker.MAX_SAVED;
    }

    // 다른 거: 지금 것 넘기고 다음
    public void skip() {
        Action now = current();
        drawNext(now == null ? null : now.id);
        changed();
    }

    // 담아두기: 지금 것 담고 다음 (꽉 찼으면 아무것도 안 함)
    public boolean saveCurrent() {
        if (!canSave()) {
            return false;
        }

        Action now = current();
        if (now == null) {
            return false;
        }

        // 담기
        List<Long> s = liveSaved();
        s.add(now.id);
        writeList(K_SAVED, s);

        // 다음 퀘스트
        drawNext(now.id);
        changed();
        return true;
    }

    public boolean isSaved(long actionId) {
        return saved().contains(actionId);
    }

    // 한 걸음 추천에서 담아두기 (꽉 찼으면 false)
    public boolean saveAction(long actionId) {
        List<Long> s = liveSaved();
        if (s.contains(actionId)) {
            return true;
        }
        if (s.size() >= QuestPicker.MAX_SAVED) {
            return false;
        }

        // 담기
        s.add(actionId);
        writeList(K_SAVED, s);

        // 지금 퀘스트였으면 다음 것으로
        if (prefs.getLong(K_CURRENT, -1) == actionId) {
            drawNext(actionId);
        }
        changed();
        return true;
    }

    // 지금 하기: 하러 가면 목록에서 빠지고 다음이 나타남
    public void startDoing(long actionId) {
        removeSaved(actionId, false);
        if (prefs.getLong(K_CURRENT, -1) == actionId) {
            drawNext(actionId);
        }
        changed();
    }

    public void removeSaved(long actionId) {
        removeSaved(actionId, true);
    }

    private void removeSaved(long actionId, boolean notify) {
        List<Long> s = saved();
        if (s.remove(actionId)) {
            writeList(K_SAVED, s);

            // 뺀 것도 한동안 다시 안 뜨게
            remember(actionId);
        }

        if (notify) {
            changed();
        }
    }

    private Action drawNext(Long previous) {
        if (previous != null) {
            remember(previous);
        }

        // 다음 퀘스트 뽑아서 저장
        Action next = QuestPicker.next(
                repo.actions(),
                saved(),
                readList(K_RECENT),
                previous,
                com.naite.app.domain.TimeOfDay.of(System.currentTimeMillis()),
                rnd
        );
        prefs.edit().putLong(K_CURRENT, next == null ? -1 : next.id).apply();
        return next;
    }

    private void remember(long id) {
        // 맨 뒤로 옮기고 RECENT개만 남기기
        List<Long> r = readList(K_RECENT);
        r.remove(id);
        r.add(id);
        while (r.size() > QuestPicker.RECENT) {
            r.remove(0);
        }
        writeList(K_RECENT, r);
    }

    private List<Long> readList(String key) {
        List<Long> out = new ArrayList<>();
        String s = prefs.getString(key, "");
        if (s.isEmpty()) {
            return out;
        }

        // "1,2,3" → [1, 2, 3]
        for (String part : s.split(",")) {
            try {
                out.add(Long.parseLong(part));
            } catch (NumberFormatException ignored) {
                // 망가진 값은 건너뜀
            }
        }
        return out;
    }

    private void writeList(String key, List<Long> ids) {
        // [1, 2, 3] → "1,2,3"
        StringBuilder b = new StringBuilder();
        for (Long id : ids) {
            if (b.length() > 0) {
                b.append(',');
            }
            b.append(id);
        }
        prefs.edit().putString(key, b.toString()).apply();
    }
}
