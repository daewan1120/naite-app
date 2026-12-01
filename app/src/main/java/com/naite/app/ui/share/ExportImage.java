// app/src/main/java/com/naite/app/ui/share/ExportImage.java
package com.naite.app.ui.share;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;

import androidx.core.content.FileProvider;

import com.naite.app.domain.Moods;
import com.naite.app.domain.Ring;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.art.Art;
import com.naite.app.ui.rings.ForestView;
import com.naite.app.ui.rings.RingView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.time.YearMonth;
import java.util.List;

// 나이테·내 숲을 그림 한 장으로 (1080 × 1350). 색과 모양만, 글·감정·한 걸음 이름 없음
public final class ExportImage {
    private static final int W = 1080;
    private static final int H = 1350;

    private ExportImage() {}

    private static Paint text(Context c, float px, int color, boolean soft) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setTextSize(px);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(soft ? Ui.soft(c) : android.graphics.Typeface.DEFAULT);
        return p;
    }

    // 바탕 + 제목 + 아래 서명
    private static Bitmap frame(Context c, String title, String sub) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(Palette.BG);

        // 제목
        cv.drawText(title, W / 2f, 150, text(c, 64, Palette.TEXT, true));
        if (sub != null) {
            cv.drawText(sub, W / 2f, 215, text(c, 34, Palette.TEXT_SUB, false));
        }

        // 서명
        cv.drawText("무울 · 하루에 한 겹씩", W / 2f, H - 70, text(c, 30, Palette.TEXT_SUB, false));
        return b;
    }

    // 한 달 나이테 + 색 뜻풀이
    public static Bitmap rings(Context c, YearMonth month, List<Ring> rings, String sub) {
        Bitmap b = frame(c, month.getYear() + "년 " + month.getMonthValue() + "월의 나이테", sub);
        Canvas cv = new Canvas(b);

        // 나이테
        RingView rv = new RingView(c);
        rv.setRings(rings);
        int size = 820;
        drawView(cv, rv, (W - size) / 2f, 270, size, size);

        // 색 뜻풀이: 가벼워요 ● ● ● ● ● 많이 무거워요
        float y = 270 + size + 90;
        Paint label = text(c, 30, Palette.TEXT_SUB, false);
        float token = 48;
        float gap = 18;
        float rowW = 5 * token + 4 * gap;
        float x0 = (W - rowW) / 2f;
        Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < 5; i++) {
            int m = 5 - i;
            float x = x0 + i * (token + gap);
            cv.drawBitmap(Art.mood(c, m), null, new RectF(x, y - token / 2, x + token, y + token / 2), img);
        }

        // 양 끝 글자
        label.setTextAlign(Paint.Align.RIGHT);
        cv.drawText(Moods.label(5), x0 - 24, y + 11, label);
        label.setTextAlign(Paint.Align.LEFT);
        cv.drawText(Moods.label(1), x0 + rowW + 24, y + 11, label);

        return b;
    }

    // 내 숲: 달마다 한 그루
    public static Bitmap forest(Context c, List<ForestView.Tree> trees, String sub) {
        Bitmap b = frame(c, "내 숲", sub);
        Canvas cv = new Canvas(b);

        // 하늘 그라데이션
        Paint sky = new Paint();
        sky.setShader(new android.graphics.LinearGradient(0, 280, 0, 1150, 0xFFEFE6D6, 0xFFF8F2E8,
                android.graphics.Shader.TileMode.CLAMP));
        RectF scene = new RectF(60, 280, W - 60, 1150);

        // 둥근 모서리 안에 숲 그리기
        cv.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(scene, 48, 48, android.graphics.Path.Direction.CW);
        cv.clipPath(clip);
        cv.drawRect(scene, sky);
        ForestView fv = new ForestView(c);
        fv.setTrees(trees);
        drawView(cv, fv, scene.left, scene.top, scene.width(), scene.height());
        cv.restore();

        return b;
    }

    // 화면에 안 붙인 View를 캔버스에 그리기
    private static void drawView(Canvas cv, View v, float x, float y, float w, float h) {
        v.measure(
                View.MeasureSpec.makeMeasureSpec((int) w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec((int) h, View.MeasureSpec.EXACTLY)
        );
        v.layout(0, 0, (int) w, (int) h);

        cv.save();
        cv.translate(x, y);
        v.draw(cv);
        cv.restore();
    }

    // 갤러리(사진/무울)에 저장. Android 10 미만이면 false (공유하기로 저장)
    public static boolean saveToGallery(Context c, Bitmap b, String name) {
        if (Build.VERSION.SDK_INT < 29) {
            return false;
        }

        // 파일 정보
        ContentResolver r = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, name + ".png");
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        v.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/무울");
        v.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) {
            return false;
        }

        // PNG 쓰기 (실패하면 지움)
        try (OutputStream out = r.openOutputStream(uri)) {
            if (out == null) {
                return false;
            }
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Exception e) {
            r.delete(uri, null, null);
            return false;
        }

        // 다 썼다고 표시
        v.clear();
        v.put(MediaStore.Images.Media.IS_PENDING, 0);
        r.update(uri, v, null, null);
        return true;
    }

    // 공유하기 (메신저, SNS, 파일로 저장 등)
    public static void share(Context c, Bitmap b, String name) {
        try {
            // 캐시 폴더에 PNG
            File dir = new File(c.getCacheDir(), "exports");
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File f = new File(dir, name + ".png");
            try (FileOutputStream out = new FileOutputStream(f)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, out);
            }

            // 공유 창
            Uri uri = FileProvider.getUriForFile(c, "com.naite.app.files", f);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(send, "그림 보내기"));
        } catch (Exception ignored) {
            // 공유할 앱이 없거나 저장 실패: 조용히 넘어감
        }
    }
}
