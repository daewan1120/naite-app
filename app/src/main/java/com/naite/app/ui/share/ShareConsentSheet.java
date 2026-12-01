// app/src/main/java/com/naite/app/ui/share/ShareConsentSheet.java
package com.naite.app.ui.share;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDragHandleView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.naite.app.Graph;
import com.naite.app.data.ShareSettings;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 함께 숲에 내 나무 심기 동의 (기본 꺼짐, 보이는 것/안 보이는 것 먼저 보여줌)
// 만 14세 이상 확인은 처음 켤 때. 언제든 끌 수 있음
public final class ShareConsentSheet {

    private ShareConsentSheet() {}

    public static void show(Context c, Runnable onChanged) {
        ShareSettings share = Graph.share();
        BottomSheetDialog sheet = new BottomSheetDialog(c);

        // 틀 + 손잡이
        LinearLayout box = Ui.vbox(c);
        box.setBackgroundColor(Palette.CARD);
        box.addView(new BottomSheetDragHandleView(c), Ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout inner = Ui.vbox(c);
        Ui.pad(inner, 24, 0);
        box.addView(inner);

        // 제목
        inner.addView(Ui.title(c, "함께 숲에 내 나무 심기"));
        Ui.add(inner, Ui.sub(c, "다른 사람들이 이름 없이 내 나무와 최근 한 미션을 보고, 물을 줄 수 있어요."), 6);

        // 익명 이름 + 다른 이름 받기
        LinearLayout name = Ui.vbox(c);
        name.setBackground(Ui.rounded(c, Palette.ACCENT_SOFT, 16));
        Ui.pad(name, 16, 12);
        name.addView(Ui.caption(c, "다른 사람에게 보이는 이름"));
        TextView anon = Ui.heading(c, share.anonName());
        Ui.add(name, anon, 2);
        MaterialButton renew = Ui.quiet(c, "다른 이름 받기", Palette.ACCENT, v -> {
            share.renewName();
            anon.setText(share.anonName());
        });
        name.addView(renew);
        Ui.add(inner, name, 14);

        // 보이는 것 / 안 보이는 것
        Ui.add(inner, Ui.label(c, "보이는 것"), 16);
        Ui.add(inner, Ui.body(c, "· 이번 달 나이테의 색과 두께\n· 나무 모양 (계절, 자란 정도, 새와 꽃)\n· 위의 익명 이름\n· 최근 3일 동안 마친 미션 (아래에서 끌 수 있어요)\n· 한 걸음 뒤 남긴 한마디 중 \"함께 숲에도 보여주기\"를 직접 고른 것만"), 4);
        Ui.add(inner, Ui.label(c, "보이지 않는 것"), 14);
        Ui.add(inner, Ui.body(c, "· 하루 탭에 쓴 글, 흙에 묻은 글, 감정 이름\n· 고르지 않은 한마디, 위기 표현이 있는 글\n· 직접 쓴 미션\n· 계정, 이메일, 위치, 연락처"), 4);

        // 물 받기
        SwitchMaterial water = new SwitchMaterial(c);
        water.setText("다른 사람이 물을 줄 수 있게");
        water.setTextColor(Palette.TEXT);
        water.setChecked(share.receivesWater());
        Ui.add(inner, water, 14);

        // 미션 보여주기
        SwitchMaterial missions = new SwitchMaterial(c);
        missions.setText("내가 한 미션 보여주기");
        missions.setTextColor(Palette.TEXT);
        missions.setChecked(share.sharesMissions());
        Ui.add(inner, missions, 4);

        // 만 14세 확인
        MaterialCheckBox age = new MaterialCheckBox(c);
        age.setText("만 14세 이상이에요");
        age.setTextColor(Palette.TEXT);
        age.setChecked(share.ageConfirmed());
        Ui.add(inner, age, 4);

        TextView mock = Ui.caption(c, "그만두면 함께 숲에서 바로 사라져요. 설정에서 언제든 바꿀 수 있어요.");
        Ui.add(inner, mock, 8);

        // 그만두기 / 안 할래요
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        row.addView(Ui.secondary(c, share.isSharing() ? "그만두기" : "안 할래요", v -> {
            if (share.isSharing()) {
                share.stop();
            }
            sheet.dismiss();
            if (onChanged != null) {
                onChanged.run();
            }
        }), l);

        // 심기 / 저장 (14세 확인해야 누를 수 있음)
        MaterialButton ok = Ui.primary(c, share.isSharing() ? "저장" : "심기", v -> {
            share.start(water.isChecked());
            share.setSharesMissions(missions.isChecked());
            sheet.dismiss();
            if (onChanged != null) {
                onChanged.run();
            }
        });
        ok.setEnabled(age.isChecked());
        age.setOnCheckedChangeListener((b, on) -> ok.setEnabled(on));
        row.addView(ok, Ui.lpWeight(1));
        Ui.add(inner, row, 18);
        inner.addView(Ui.space(c, 20));

        // 시트 띄우기
        ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        sheet.setContentView(scroll);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }
}
