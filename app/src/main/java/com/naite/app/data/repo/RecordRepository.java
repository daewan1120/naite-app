// app/src/main/java/com/naite/app/data/repo/RecordRepository.java
package com.naite.app.data.repo;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.EmotionResult;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.data.model.Note;
import com.naite.app.data.model.SafetyPlanItem;
import com.naite.app.data.model.Step;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 기록 저장소 (지금은 InMemoryRecordRepository 목업, 나중에 Room + SQLCipher)
// 시각(at)은 부르는 쪽에서 넘김 (테스트, 목업 데이터 만들기 쉽게)
public interface RecordRepository {

    // 행동 목록
    List<Action> actions();
    Action action(long id);
    Action addCustomAction(String text);
    void setFavorite(long actionId, boolean favorite);
    void setHidden(long actionId, boolean hidden);

    // 기분 무게
    MoodEntry addMood(long at, int mood, String phase);
    void linkMood(long moodId, long stepId, String phase);
    List<MoodEntry> moods(String dayKey);

    // 한 걸음
    Step addStep(long at, Action action, String text, String category, int moodBefore);
    void updateStep(Step step);
    List<Step> steps(String dayKey);
    List<Step> allSteps();

    // 글
    Note addNote(long at, String dayKey, String text, String kind, Long stepId, EmotionResult emotion);
    void correctEmotion(long noteId, String corrected);
    List<Note> notes(String dayKey);
    List<Note> allNotes();

    // 함께 숲에 보여줄지 (위기 글이면 무시)
    void setNoteShared(long noteId, boolean shared);

    // 날마다 남는 표시
    DayMark dayMark(String dayKey);
    void bury(String dayKey);

    // 같은 날 처음 한 번만
    void setCrisisNote(String dayKey, long noteId);
    void setWatered(String dayKey);

    // 기분이나 한 걸음 기록이 있는 날
    Set<String> recordedDays();

    // 추천에서 보여준 행동 (3일 지나면 지움)
    void markShown(Collection<Long> actionIds, long at);
    Map<Long, Long> lastShown();

    // 내 버팀목
    List<SafetyPlanItem> safetyPlan();
    void addSafetyItem(int section, String text);
    void removeSafetyItem(long id);

    // 변경 알림
    void addListener(Runnable listener);
    void removeListener(Runnable listener);
}
