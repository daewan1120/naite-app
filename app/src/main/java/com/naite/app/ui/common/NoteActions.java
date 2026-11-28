// app/src/main/java/com/naite/app/ui/common/NoteActions.java
package com.naite.app.ui.common;

import android.content.Context;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.naite.app.Graph;
import com.naite.app.data.model.DayMark;
import com.naite.app.data.model.EmotionResult;
import com.naite.app.data.model.Note;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.ui.Ui;

// 글 간직하기 / 흙에 묻기 (둘 다 위기 표현 판단 거침)
public final class NoteActions {

    public interface OnText {
        void onText(String text);
    }

    private NoteActions() {}

    public static Note keep(String text, String dayKey, String kind, Long stepId) {
        RecordRepository repo = Graph.repo();

        // 감정 분석 + 저장
        EmotionResult r = Graph.analyzer().analyze(text);
        Note note = repo.addNote(Graph.now(), dayKey, text, kind, stepId, r);

        // 위기면 그날 표시
        if (r.crisis) {
            repo.setCrisisNote(dayKey, note.id);
        }

        return note;
    }

    // 글은 저장 안 함, 묻은 횟수만
    public static void bury(String text, String dayKey) {
        RecordRepository repo = Graph.repo();

        // 감정 분석 + 묻기
        EmotionResult r = Graph.analyzer().analyze(text);
        repo.bury(dayKey);

        // 위기면 그날 표시
        if (r.crisis) {
            repo.setCrisisNote(dayKey, DayMark.BURIED_NOTE);
        }
    }

    // 한 줄 입력 창
    public static void ask(Context c, String title, String hint, String okLabel, OnText cb) {
        // 입력칸
        EditText input = new EditText(c);
        input.setHint(hint);
        input.setMinLines(2);
        input.setTextSize(17);
        FrameLayout wrap = new FrameLayout(c);
        Ui.pad(wrap, 20, 8);
        wrap.addView(input);

        // 창
        AlertDialog dialog = new AlertDialog.Builder(c)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton(okLabel, (d, w) -> {
                    String s = input.getText().toString().trim();
                    if (!s.isEmpty()) {
                        cb.onText(s);
                    }
                })
                .setNegativeButton("닫기", null)
                .create();

        // 뜨면 바로 키보드
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }

        // 비어 있으면 확인 버튼 막기
        dialog.setOnShowListener(d -> {
            input.requestFocus();
            android.widget.Button ok = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            ok.setEnabled(false);
            input.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int e) {}

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int e) {}

                @Override
                public void afterTextChanged(android.text.Editable s) {
                    ok.setEnabled(!s.toString().trim().isEmpty());
                }
            });
        });

        dialog.show();
    }
}
