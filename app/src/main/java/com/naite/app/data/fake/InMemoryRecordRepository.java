// app/src/main/java/com/naite/app/data/fake/InMemoryRecordRepository.java
package com.naite.app.data.fake;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.EmotionResult;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.SafetyPlanItem;
import com.naite.app.data.model.Step;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.domain.Categories;
import com.naite.app.domain.DayKey;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

// 목업 저장소 (메모리 + SnapshotStore가 JSON 파일로 저장). 나중에 Room + SQLCipher
public class InMemoryRecordRepository implements RecordRepository {
    private static final long THREE_DAYS = 3L * 24 * 60 * 60 * 1000;

    private final Map<Long, Action> actions = new LinkedHashMap<>();
    private final List<MoodEntry> moods = new ArrayList<>();
    private final List<Step> steps = new ArrayList<>();
    private final List<Note> notes = new ArrayList<>();
    private final Map<String, DayMark> marks = new HashMap<>();
    private final Map<Long, Long> shown = new HashMap<>();
    private final List<SafetyPlanItem> plan = new ArrayList<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private long nextId = 1;
    private long nextCustomActionId = 10_000;
    private boolean silent;

    public InMemoryRecordRepository(List<Action> seed) {
        for (Action a : seed) {
            actions.put(a.id, a);
        }
    }

    // 목업 데이터 넣는 동안 알림 막기
    public void setSilent(boolean silent) {
        this.silent = silent;
        if (!silent) {
            changed();
        }
    }

    private void changed() {
        if (silent) {
            return;
        }

        for (Runnable r : listeners) {
            r.run();
        }
    }

    // 행동 목록

    @Override
    public List<Action> actions() {
        return new ArrayList<>(actions.values());
    }

    @Override
    public Action action(long id) {
        return actions.get(id);
    }

    @Override
    public Action addCustomAction(String text) {
        // 모든 시간대
        Set<String> all = new HashSet<>();
        Collections.addAll(all, "morning", "day", "evening", "night");

        Action a = new Action(nextCustomActionId++, text, 1, 5, Categories.CUSTOM, all, "any", true);
        actions.put(a.id, a);
        changed();
        return a;
    }

    @Override
    public void setFavorite(long actionId, boolean favorite) {
        Action a = actions.get(actionId);
        if (a != null) {
            a.favorite = favorite;
            changed();
        }
    }

    @Override
    public void setHidden(long actionId, boolean hidden) {
        Action a = actions.get(actionId);
        if (a != null) {
            a.hidden = hidden;
            changed();
        }
    }

    // 기분 무게

    @Override
    public MoodEntry addMood(long at, int mood, String phase) {
        MoodEntry m = new MoodEntry(nextId++, DayKey.of(at), at, mood, null, phase);
        moods.add(m);
        changed();
        return m;
    }

    @Override
    public void linkMood(long moodId, long stepId, String phase) {
        for (MoodEntry m : moods) {
            if (m.id == moodId) {
                m.stepId = stepId;
                m.phase = phase;
            }
        }
        changed();
    }

    @Override
    public List<MoodEntry> moods(String dayKey) {
        // 그날 것만, 시간순
        List<MoodEntry> out = new ArrayList<>();
        for (MoodEntry m : moods) {
            if (m.dayKey.equals(dayKey)) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparingLong(m -> m.createdAt));
        return out;
    }

    // 한 걸음

    @Override
    public Step addStep(long at, Action action, String text, String category, int moodBefore) {
        Step s = new Step(
                nextId++,
                at,
                DayKey.of(at),
                action != null ? action.id : null,
                text,
                category,
                moodBefore
        );
        steps.add(s);
        changed();
        return s;
    }

    @Override
    public void updateStep(Step step) {
        // 메모리에서는 같은 객체를 고쳤으니 알리기만
        changed();
    }

    @Override
    public List<Step> steps(String dayKey) {
        // 그날 것만, 시간순
        List<Step> out = new ArrayList<>();
        for (Step s : steps) {
            if (s.dayKey.equals(dayKey)) {
                out.add(s);
            }
        }
        out.sort(Comparator.comparingLong(s -> s.createdAt));
        return out;
    }

    @Override
    public List<Step> allSteps() {
        List<Step> out = new ArrayList<>(steps);
        out.sort(Comparator.comparingLong(s -> s.createdAt));
        return out;
    }

    // 글

    @Override
    public Note addNote(long at, String dayKey, String text, String kind, Long stepId,
                        EmotionResult emotion) {
        Note n = new Note(nextId++, dayKey, at, text, kind, stepId, emotion);
        notes.add(n);
        changed();
        return n;
    }

    @Override
    public void correctEmotion(long noteId, String corrected) {
        for (Note n : notes) {
            if (n.id == noteId && n.emotion != null) {
                n.emotion.userCorrected = corrected;
            }
        }
        changed();
    }

    @Override
    public List<Note> notes(String dayKey) {
        // 그날 것만, 최신순
        List<Note> out = new ArrayList<>();
        for (Note n : notes) {
            if (n.dayKey.equals(dayKey)) {
                out.add(n);
            }
        }
        out.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
        return out;
    }

    @Override
    public void setNoteShared(long noteId, boolean shared) {
        for (Note n : notes) {
            if (n.id != noteId) {
                continue;
            }

            // 위기 글은 못 켬
            n.shared = shared && (n.emotion == null || !n.emotion.crisis);
        }
        changed();
    }

    @Override
    public List<Note> allNotes() {
        return new ArrayList<>(notes);
    }

    // 날마다 남는 표시

    @Override
    public DayMark dayMark(String dayKey) {
        DayMark m = marks.get(dayKey);
        if (m == null) {
            m = new DayMark(dayKey);
            marks.put(dayKey, m);
        }
        return m;
    }

    @Override
    public void bury(String dayKey) {
        dayMark(dayKey).buriedCount++;
        changed();
    }

    @Override
    public void setCrisisNote(String dayKey, long noteId) {
        // 처음 한 번만
        DayMark m = dayMark(dayKey);
        if (m.crisisNoteId == null) {
            m.crisisNoteId = noteId;
            changed();
        }
    }

    @Override
    public void setWatered(String dayKey) {
        dayMark(dayKey).watered = true;
        changed();
    }

    @Override
    public Set<String> recordedDays() {
        Set<String> out = new HashSet<>();
        for (MoodEntry m : moods) {
            out.add(m.dayKey);
        }
        for (Step s : steps) {
            out.add(s.dayKey);
        }
        return out;
    }

    // 추천에서 보여준 행동

    @Override
    public void markShown(Collection<Long> actionIds, long at) {
        // 보여준 시간 저장
        for (Long id : actionIds) {
            shown.put(id, at);
        }

        // 3일 지난 것 지우기
        Iterator<Map.Entry<Long, Long>> it = shown.entrySet().iterator();
        while (it.hasNext()) {
            if (at - it.next().getValue() > THREE_DAYS) {
                it.remove();
            }
        }
    }

    @Override
    public Map<Long, Long> lastShown() {
        return new HashMap<>(shown);
    }

    // 내 버팀목

    @Override
    public List<SafetyPlanItem> safetyPlan() {
        // 칸 → 순서
        List<SafetyPlanItem> out = new ArrayList<>(plan);
        out.sort(Comparator.<SafetyPlanItem>comparingInt(i -> i.section).thenComparingInt(i -> i.sortOrder));
        return out;
    }

    @Override
    public void addSafetyItem(int section, String text) {
        // 칸 안에서 맨 뒤
        int order = 0;
        for (SafetyPlanItem i : plan) {
            if (i.section == section) {
                order = Math.max(order, i.sortOrder + 1);
            }
        }

        plan.add(new SafetyPlanItem(nextId++, section, text, order));
        changed();
    }

    @Override
    public void removeSafetyItem(long id) {
        plan.removeIf(i -> i.id == id);
        changed();
    }

    // 파일 저장용

    // 지금 기록 전체 → JSON
    public synchronized JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("v", 1);
        o.put("nextId", nextId);
        o.put("nextCustomActionId", nextCustomActionId);

        // 행동 (시드 행동은 바뀐 것만)
        JSONArray acts = new JSONArray();
        for (Action a : actions.values()) {
            if (!a.custom && !a.favorite && !a.hidden) {
                continue;
            }

            JSONObject j = new JSONObject();
            j.put("id", a.id)
                    .put("custom", a.custom)
                    .put("fav", a.favorite)
                    .put("hidden", a.hidden);
            if (a.custom) {
                j.put("text", a.text);
            }
            acts.put(j);
        }
        o.put("actions", acts);

        // 기분
        JSONArray ms = new JSONArray();
        for (MoodEntry m : moods) {
            ms.put(new JSONObject()
                    .put("id", m.id)
                    .put("day", m.dayKey)
                    .put("at", m.createdAt)
                    .put("mood", m.mood)
                    .put("step", m.stepId == null ? JSONObject.NULL : m.stepId)
                    .put("phase", m.phase));
        }
        o.put("moods", ms);

        // 한 걸음
        JSONArray ss = new JSONArray();
        for (Step st : steps) {
            ss.put(new JSONObject()
                    .put("id", st.id)
                    .put("at", st.createdAt)
                    .put("day", st.dayKey)
                    .put("action", st.actionId == null ? JSONObject.NULL : st.actionId)
                    .put("text", st.actionText)
                    .put("cat", st.category)
                    .put("before", st.moodBefore)
                    .put("after", st.moodAfter == null ? JSONObject.NULL : st.moodAfter)
                    .put("done", st.completed)
                    .put("sec", st.durationSec));
        }
        o.put("steps", ss);

        // 글
        JSONArray ns = new JSONArray();
        for (Note n : notes) {
            JSONObject j = new JSONObject()
                    .put("id", n.id)
                    .put("day", n.dayKey)
                    .put("at", n.createdAt)
                    .put("text", n.text)
                    .put("kind", n.kind)
                    .put("step", n.stepId == null ? JSONObject.NULL : n.stepId)
                    .put("shared", n.shared);

            // 감정 결과
            if (n.emotion != null) {
                JSONObject e = new JSONObject()
                        .put("crisis", n.emotion.crisis)
                        .put("list", new JSONArray(n.emotion.emotions));
                if (n.emotion.userCorrected != null) {
                    e.put("fixed", n.emotion.userCorrected);
                }
                j.put("emotion", e);
            }
            ns.put(j);
        }
        o.put("notes", ns);

        // 날 표시 (빈 것 빼고)
        JSONArray mk = new JSONArray();
        for (DayMark m : marks.values()) {
            if (m.buriedCount == 0 && m.crisisNoteId == null && !m.watered) {
                continue;
            }

            mk.put(new JSONObject()
                    .put("day", m.dayKey)
                    .put("buried", m.buriedCount)
                    .put("crisis", m.crisisNoteId == null ? JSONObject.NULL : m.crisisNoteId)
                    .put("watered", m.watered));
        }
        o.put("marks", mk);

        // 보여준 행동
        JSONObject sh = new JSONObject();
        for (Map.Entry<Long, Long> e : shown.entrySet()) {
            sh.put(String.valueOf(e.getKey()), e.getValue());
        }
        o.put("shown", sh);

        // 버팀목
        JSONArray pl = new JSONArray();
        for (SafetyPlanItem i : plan) {
            pl.put(new JSONObject()
                    .put("id", i.id)
                    .put("sec", i.section)
                    .put("text", i.text)
                    .put("order", i.sortOrder));
        }
        o.put("plan", pl);

        return o;
    }

    // 저장해 둔 JSON 읽기 (빈 저장소에서 부름)
    public synchronized void loadJson(JSONObject o) throws JSONException {
        nextId = o.getLong("nextId");
        nextCustomActionId = o.getLong("nextCustomActionId");

        // 행동
        JSONArray acts = o.getJSONArray("actions");
        Set<String> all = new HashSet<>();
        Collections.addAll(all, "morning", "day", "evening", "night");
        for (int i = 0; i < acts.length(); i++) {
            JSONObject j = acts.getJSONObject(i);
            long id = j.getLong("id");
            Action a = actions.get(id);

            // 직접 쓴 행동은 새로 만들기
            if (j.getBoolean("custom")) {
                a = new Action(id, j.getString("text"), 1, 5, Categories.CUSTOM, all, "any", true);
                actions.put(id, a);
            }
            if (a == null) {
                continue;
            }

            a.favorite = j.getBoolean("fav");
            a.hidden = j.getBoolean("hidden");
        }

        // 기분
        JSONArray ms = o.getJSONArray("moods");
        for (int i = 0; i < ms.length(); i++) {
            JSONObject j = ms.getJSONObject(i);
            moods.add(new MoodEntry(
                    j.getLong("id"),
                    j.getString("day"),
                    j.getLong("at"),
                    j.getInt("mood"),
                    j.isNull("step") ? null : j.getLong("step"),
                    j.optString("phase", MoodEntry.ALONE)
            ));
        }

        // 한 걸음
        JSONArray ss = o.getJSONArray("steps");
        for (int i = 0; i < ss.length(); i++) {
            JSONObject j = ss.getJSONObject(i);
            Step st = new Step(
                    j.getLong("id"),
                    j.getLong("at"),
                    j.getString("day"),
                    j.isNull("action") ? null : j.getLong("action"),
                    j.getString("text"),
                    j.getString("cat"),
                    j.getInt("before")
            );
            st.moodAfter = j.isNull("after") ? null : j.getInt("after");
            st.completed = j.getBoolean("done");
            st.durationSec = j.getInt("sec");
            steps.add(st);
        }

        // 글
        JSONArray ns = o.getJSONArray("notes");
        for (int i = 0; i < ns.length(); i++) {
            JSONObject j = ns.getJSONObject(i);

            // 감정 결과
            EmotionResult er = null;
            if (j.has("emotion")) {
                JSONObject e = j.getJSONObject("emotion");
                List<String> list = new ArrayList<>();
                JSONArray la = e.getJSONArray("list");
                for (int k = 0; k < la.length(); k++) {
                    list.add(la.getString(k));
                }
                er = new EmotionResult(list, e.getBoolean("crisis"));
                if (e.has("fixed")) {
                    er.userCorrected = e.getString("fixed");
                }
            }

            Note note = new Note(
                    j.getLong("id"),
                    j.getString("day"),
                    j.getLong("at"),
                    j.getString("text"),
                    j.getString("kind"),
                    j.isNull("step") ? null : j.getLong("step"),
                    er
            );
            note.shared = j.optBoolean("shared", false);
            notes.add(note);
        }

        // 날 표시
        JSONArray mk = o.getJSONArray("marks");
        for (int i = 0; i < mk.length(); i++) {
            JSONObject j = mk.getJSONObject(i);
            DayMark m = dayMark(j.getString("day"));
            m.buriedCount = j.getInt("buried");
            m.crisisNoteId = j.isNull("crisis") ? null : j.getLong("crisis");
            m.watered = j.getBoolean("watered");
        }

        // 보여준 행동
        JSONObject sh = o.getJSONObject("shown");
        for (Iterator<String> it = sh.keys(); it.hasNext(); ) {
            String k = it.next();
            shown.put(Long.parseLong(k), sh.getLong(k));
        }

        // 버팀목
        JSONArray pl = o.getJSONArray("plan");
        for (int i = 0; i < pl.length(); i++) {
            JSONObject j = pl.getJSONObject(i);
            plan.add(new SafetyPlanItem(j.getLong("id"), j.getInt("sec"), j.getString("text"), j.getInt("order")));
        }
    }

    // 변경 알림

    @Override
    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    @Override
    public void removeListener(Runnable listener) {
        listeners.remove(listener);
    }
}
