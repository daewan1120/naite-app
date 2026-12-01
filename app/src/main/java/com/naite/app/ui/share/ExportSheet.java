// app/src/main/java/com/naite/app/ui/share/ExportSheet.java
package com.naite.app.ui.share;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDragHandleView;
import com.google.android.material.button.MaterialButton;
import com.naite.app.R;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;

// 내보낼 그림 미리보기 + 갤러리에 저장 / 공유하기
public final class ExportSheet {

    private ExportSheet() {}

    public static void show(Context c, Bitmap image, String fileName) {
        BottomSheetDialog sheet = new BottomSheetDialog(c);

        // 틀 + 손잡이
        LinearLayout box = Ui.vbox(c);
        box.setBackgroundColor(Palette.CARD);
        box.addView(new BottomSheetDragHandleView(c), Ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout inner = Ui.vbox(c);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        Ui.pad(inner, 24, 0);
        box.addView(inner);

        // 제목 + 설명
        TextView title = Ui.heading(c, "그림으로 내보내기");
        inner.addView(title, Ui.lp(Ui.MATCH, Ui.WRAP));
        TextView sub = Ui.sub(c, "색과 모양만 담겨요. 글, 감정 이름, 한 걸음 이름은 들어가지 않아요.");
        Ui.add(inner, sub, 4);
        sub.getLayoutParams().width = Ui.MATCH;

        // 미리보기
        ImageView preview = new ImageView(c);
        preview.setImageBitmap(image);
        preview.setAdjustViewBounds(true);
        preview.setBackground(Ui.rounded(c, Palette.BG, 16));
        preview.setClipToOutline(true);
        preview.setContentDescription("내보낼 그림 미리보기");
        Ui.add(inner, preview, 16);
        preview.getLayoutParams().width = Ui.dp(c, 240);

        // 갤러리에 저장
        LinearLayout row = Ui.hbox(c);
        LinearLayout.LayoutParams l = Ui.lpWeight(1);
        l.rightMargin = Ui.dp(c, 8);
        MaterialButton save = Ui.secondary(c, "갤러리에 저장", v -> {
            boolean ok = ExportImage.saveToGallery(c, image, fileName);
            if (ok) {
                Ui.snack(inner, "사진 › 무울 폴더에 저장했어요", null);
            } else {
                // Android 9 이하: 공유하기 창에서 "파일에 저장" 등으로
                ExportImage.share(c, image, fileName);
            }
        });
        save.setIconResource(R.drawable.ic_download);
        save.setIconTint(android.content.res.ColorStateList.valueOf(Palette.ACCENT));
        row.addView(save, l);

        // 공유하기
        MaterialButton share = Ui.primary(c, "공유하기", v -> ExportImage.share(c, image, fileName));
        share.setIconResource(R.drawable.ic_share);
        share.setIconTint(android.content.res.ColorStateList.valueOf(Palette.WHITE));
        row.addView(share, Ui.lpWeight(1));
        Ui.add(inner, row, 18);
        row.getLayoutParams().width = Ui.MATCH;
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
