// app/src/main/java/com/naite/app/ui/step/StepViewModel.java
package com.naite.app.ui.step;

import androidx.lifecycle.ViewModel;

import com.naite.app.data.model.Action;
import com.naite.app.data.model.Step;
import com.naite.app.domain.Recommender;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// 한 걸음 흐름 상태: 기분 → 추천 → 하기 → 다시 기분 → 완료 (+ 버티기, 파도)
public class StepViewModel extends ViewModel {

    public enum Stage { MOOD, PICK, DO, MOOD_AFTER, DONE, HOLD_ON, WAVE }

    public Stage stage = Stage.MOOD;
    public int moodBefore;

    // 이번 한 걸음 앞에 고른 기분 기록 ("하나 더"로 이어 하면 null)
    public Long moodEntryId;
    public List<Recommender.Pick> picks = new ArrayList<>();

    // "다른 거"로 이미 보여준 것
    public final Set<Long> excluded = new HashSet<>();

    // 고른 행동 (직접 쓴 경우 null)
    public Action action;
    public String actionText;
    public String category;
    public int minutes;
    public Step step;
    public long timerStartAt;

    // 하기 화면에 들어온 시각 (기록은 "했어요/여기까지" 누를 때)
    public long doStartedAt;
    public boolean endedEarly;
    public long waveStartAt;
    public boolean breathing;

    // "바꾸기"로 기분 다시 고르러 왔는지
    public boolean forceMood;

    // 쉬어가기를 스스로 골랐는지 (먼저 보여준 것과 문구 다름)
    public boolean restChosen;

    // 완료 화면에 "지금 기분도 남길까요?" 보여줄지 (3시간에 한 번)
    public boolean askAfter;

    // 완료 화면에서 남긴 한마디
    public String savedNote;

    public void reset() {
        restChosen = false;
        stage = Stage.MOOD;
        moodBefore = 0;
        moodEntryId = null;
        picks = new ArrayList<>();
        excluded.clear();
        action = null;
        actionText = null;
        category = null;
        minutes = 0;
        step = null;
        timerStartAt = 0;
        doStartedAt = 0;
        endedEarly = false;
        waveStartAt = 0;
        breathing = false;
        forceMood = false;
        askAfter = false;
        savedNote = null;
    }
}
