// app/src/main/java/com/naite/app/ui/safety/SafetyPlanFragment.java
package com.naite.app.ui.safety;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.card.MaterialCardView;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.data.model.SafetyPlanItem;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.Overlay;

// 내 버팀목 (안전 계획). 여유 있는 날 미리 적어두는 목록, 모든 칸 비워둬도 됨
public class SafetyPlanFragment extends Fragment {
    private final Runnable onChange = this::refresh;
    private LinearLayout sections;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();

        // 틀 + 설명
        LinearLayout[] parts = Overlay.build(c, (MainActivity) requireActivity(), "내 버팀목");
        Ui.add(parts[1], Ui.sub(c, "여유 있을 때 적어두는 나만의 목록이에요. 모든 칸은 비워둬도 돼요."), 6);

        // 칸들
        sections = Ui.vbox(c);
        parts[1].addView(sections);

        return parts[0];
    }

    @Override
    public void onStart() {
        super.onStart();
        Graph.repo().addListener(onChange);
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        Graph.repo().removeListener(onChange);
    }

    private void refresh() {
        if (sections == null) {
            return;
        }

        Context c = requireContext();
        sections.removeAllViews();

        // 칸 5개
        for (int s = 1; s <= 5; s++) {
            final int section = s;
            MaterialCardView card = Ui.card(c);
            LinearLayout box = Ui.vbox(c);
            Ui.pad(box, 16);

            // 칸 제목
            TextView title = Ui.text(c, s + ". " + SafetyPlanItem.SECTION_TITLES[s], 15, Palette.TEXT);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            box.addView(title);

            // 적어둔 줄 + 지우기 버튼
            for (SafetyPlanItem item : Graph.repo().safetyPlan()) {
                if (item.section != s) {
                    continue;
                }

                LinearLayout line = Ui.hbox(c);
                TextView t = Ui.body(c, "· " + item.text);
                line.addView(t, Ui.lpWeight(1));
                line.addView(Ui.iconButton(c, R.drawable.ic_close, item.text + " 지우기", Palette.TEXT_SUB, v ->
                        new AlertDialog.Builder(c)
                                .setMessage("이 줄을 지울까요?")
                                .setPositiveButton("지우기", (d, w) -> Graph.repo().removeSafetyItem(item.id))
                                .setNegativeButton("두기", null)
                                .show()));
                Ui.add(box, line, 0);
            }

            // 입력칸 + 더하기
            LinearLayout row = Ui.hbox(c);
            EditText input = new EditText(c);
            input.setHint("적어두기");
            input.setTextSize(17);
            input.setSingleLine(true);
            input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
            Runnable add = () -> {
                String text = input.getText().toString().trim();
                if (!text.isEmpty()) {
                    Graph.repo().addSafetyItem(section, text);
                }
            };
            input.setOnEditorActionListener((v, actionId, e) -> {
                add.run();
                return true;
            });
            row.addView(input, Ui.lpWeight(1));
            row.addView(Ui.quiet(c, "더하기", Palette.ACCENT, v -> add.run()));
            Ui.add(box, row, 4);

            card.addView(box);
            Ui.add(sections, card, 14);
        }
    }
}
