// app/src/main/java/com/naite/app/ui/auth/WelcomeFragment.java
package com.naite.app.ui.auth;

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

// 시작 방법 고르기 (첫 실행 다음). 게스트가 기본, 구글은 지금 목업
// 뒤로 가기는 게스트로 시작한 것으로 침
public class WelcomeFragment extends Fragment {
    private MaterialButton google;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Context c = requireContext();
        LinearLayout root = Ui.vbox(c);
        root.setBackgroundColor(Palette.BG);
        root.setClickable(true);
        Ui.pad(root, 24, 16);

        // 나무 그림
        TreeView tree = new TreeView(c);
        tree.setState(new TreeState(3, TreeState.Soil.BASE, true, TreeState.Season.SPRING));
        FrameLayout treeBox = new FrameLayout(c);
        treeBox.addView(tree, new FrameLayout.LayoutParams(Ui.dp(c, 220), Ui.dp(c, 220), Gravity.CENTER));
        root.addView(treeBox, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));

        // 제목
        TextView title = Ui.display(c, "어떻게 시작할까요?");
        title.setGravity(Gravity.CENTER);
        root.addView(title, Ui.lp(Ui.MATCH, Ui.WRAP));
        TextView sub = Ui.text(c, "로그인하지 않아도 모든 기능을 쓸 수 있어요.", 16, Palette.TEXT_SUB);
        sub.setGravity(Gravity.CENTER);
        Ui.add(root, sub, 8);

        // 게스트
        MaterialButton guest = Ui.primary(c, "게스트로 시작하기", v -> chooseGuest());
        Ui.add(root, guest, 28);
        TextView guestNote = Ui.caption(c, "기록은 이 폰에만 저장돼요. 이름이나 이메일은 묻지 않아요.");
        guestNote.setGravity(Gravity.CENTER);
        Ui.add(root, guestNote, 6);

        // 구글
        google = Ui.secondary(c, "Google 계정으로 계속하기", v -> chooseGoogle());
        Ui.add(root, google, 18);
        TextView googleNote = Ui.caption(c, Graph.auth().isReal()
                ? "다른 폰에서도 이어서 쓸 수 있어요."
                : "기록은 이 폰에 저장돼요. 다른 기기에서 이어 쓰는 기능은 준비 중이에요.");
        googleNote.setGravity(Gravity.CENTER);
        Ui.add(root, googleNote, 6);
        root.addView(Ui.space(c, 12));

        return root;
    }

    // 게스트로 (시스템 뒤로도 여기로)
    public void chooseGuest() {
        Graph.auth().continueAsGuest();
        close("게스트로 시작했어요");
    }

    private void chooseGoogle() {
        // 연결 중 표시
        google.setEnabled(false);
        google.setText("연결하는 중…");

        Graph.auth().signInWithGoogle((account, error) -> {
            if (!isAdded()) {
                return;
            }

            // 실패하면 버튼 되돌리기
            if (error != null) {
                google.setEnabled(true);
                google.setText("Google 계정으로 계속하기");
                Ui.snack(requireView(), error, null);
                return;
            }

            close(account.email + " 계정으로 로그인했어요");
        });
    }

    private void close(String message) {
        MainActivity a = (MainActivity) requireActivity();
        a.pop();

        // 닫고 알림 한 줄
        View root = a.findViewById(android.R.id.content);
        if (root != null) {
            Ui.snack(root, message, null);
        }
    }
}
