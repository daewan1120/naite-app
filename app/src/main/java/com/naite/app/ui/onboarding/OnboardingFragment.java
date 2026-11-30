// app/src/main/java/com/naite/app/ui/onboarding/OnboardingFragment.java
package com.naite.app.ui.onboarding;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.domain.TreeState;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.rings.TreeView;

// 첫 실행 3장 (언제든 건너뛰기, 이름·나이·이메일 안 물음)
// 장 넘길 때마다 새싹 → 어린나무 → 자란 나무
public class OnboardingFragment extends Fragment {
    private static final String[] TITLES = {
            "하루에 한 겹, 나이테가 생겨요",
            "필요한 만큼만 쓰면 돼요",
            "기록은 이 폰에만 있어요",
    };
    private static final String[] BODIES = {
            "기분 무게를 고르면 그날 겹에 색이 들고,\n작은 행동을 하면 겹이 조금 두꺼워져요.",
            "기분만 고르고 닫아도 돼요.\n연속 기록이나 목표는 없어요.",
            "이름이나 이메일 없이 시작할 수 있어요.\n밖으로 보내는 기능은 직접 켤 때만 동작해요.",
    };

    private int page;
    private TreeView tree;
    private TextView title;
    private TextView body;
    private MaterialButton next;
    private LinearLayout dots;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        LinearLayout root = Ui.vbox(c);
        root.setBackgroundColor(Palette.BG);
        root.setClickable(true);
        Ui.pad(root, 24, 12);

        // 건너뛰기
        LinearLayout top = Ui.hbox(c);
        top.setGravity(Gravity.END);
        top.addView(Ui.quiet(c, "건너뛰기", Palette.TEXT_SUB, v -> finish()));
        root.addView(top, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 나무
        tree = new TreeView(c);
        FrameLayout treeBox = new FrameLayout(c);
        treeBox.addView(tree, new FrameLayout.LayoutParams(Ui.dp(c, 280), Ui.dp(c, 280), Gravity.CENTER));
        root.addView(treeBox, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 장 표시 점
        dots = Ui.hbox(c);
        dots.setGravity(Gravity.CENTER);
        root.addView(dots, Ui.lp(Ui.MATCH, Ui.WRAP));

        // 제목 + 본문
        title = Ui.display(c, "");
        title.setGravity(Gravity.CENTER);
        Ui.add(root, title, 20);
        body = Ui.text(c, "", 16, Palette.TEXT_SUB);
        body.setGravity(Gravity.CENTER);
        body.setMinLines(3);
        Ui.add(root, body, 10);

        // 다음 / 시작하기
        next = Ui.primary(c, "", v -> {
            if (page < TITLES.length - 1) {
                page++;
                show(true);
            } else {
                finish();
            }
        });
        Ui.add(root, next, 28);

        show(false);
        return root;
    }

    // 시스템 뒤로: 앞 장으로, 첫 장이면 건너뛰기
    public void back() {
        if (page > 0) {
            page--;
            show(true);
        } else {
            finish();
        }
    }

    private void show(boolean animate) {
        // 장마다 나무 크기
        if (page == 0) {
            tree.setSeedling();
        } else {
            tree.setState(new TreeState(page == 1 ? 2 : 5, TreeState.Soil.BASE, page == 2, TreeState.Season.SPRING));
        }

        // 글자
        title.setText(TITLES[page]);
        body.setText(BODIES[page]);
        next.setText(page < TITLES.length - 1 ? "다음" : "시작하기");

        // 자라는 움직임
        if (animate && !Ui.reduceMotion(requireContext())) {
            tree.setAlpha(0f);
            tree.setScaleX(0.94f);
            tree.setScaleY(0.94f);
            tree.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(450).start();
        }

        // 점 다시 그리기
        Context c = requireContext();
        dots.removeAllViews();
        for (int i = 0; i < TITLES.length; i++) {
            View d = new View(c);
            d.setBackground(Ui.rounded(c, i == page ? Palette.ACCENT : Palette.LINE, 4));
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(Ui.dp(c, i == page ? 20 : 8), Ui.dp(c, 8));
            l.setMargins(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
            dots.addView(d, l);
        }
        dots.setContentDescription((page + 1) + "/" + TITLES.length + "장");
    }

    private void finish() {
        Graph.setOnboarded();
        MainActivity a = (MainActivity) requireActivity();
        a.pop();

        // 다음: 시작 방법 고르기 (게스트 / 구글)
        if (Graph.auth().current().kind == com.naite.app.auth.AuthService.Kind.NONE) {
            a.push(new com.naite.app.ui.auth.WelcomeFragment());
        }
    }
}
