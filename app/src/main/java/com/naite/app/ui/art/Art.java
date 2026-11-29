// app/src/main/java/com/naite/app/ui/art/Art.java
package com.naite.app.ui.art;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import com.naite.app.R;
import com.naite.app.domain.TreeState;

// 그림 부품 (res/drawable-nodpi/*.webp, 설계/art/generate.js 로 만듦)
// 큰 그림이라 한 번 읽은 건 메모리에 잠깐 들고 있음. 작게 그리는 곳은 sample=2
public final class Art {
    private static final int[][] TREES = {
            {R.drawable.tree_spring_1, R.drawable.tree_spring_2, R.drawable.tree_spring_3, R.drawable.tree_spring_4, R.drawable.tree_spring_5},
            {R.drawable.tree_summer_1, R.drawable.tree_summer_2, R.drawable.tree_summer_3, R.drawable.tree_summer_4, R.drawable.tree_summer_5},
            {R.drawable.tree_autumn_1, R.drawable.tree_autumn_2, R.drawable.tree_autumn_3, R.drawable.tree_autumn_4, R.drawable.tree_autumn_5},
            {R.drawable.tree_winter_1, R.drawable.tree_winter_2, R.drawable.tree_winter_3, R.drawable.tree_winter_4, R.drawable.tree_winter_5},
    };
    private static final int[] MOODS = {R.drawable.mood_0, R.drawable.mood_1, R.drawable.mood_2,
            R.drawable.mood_3, R.drawable.mood_4, R.drawable.mood_5};

    // 약 24MB까지
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private Art() {}

    public static Bitmap tree(Context c, TreeState.Season season, int stage, int sample) {
        int s = Math.max(1, Math.min(5, stage)) - 1;
        return load(c, TREES[season.ordinal()][s], sample);
    }

    public static Bitmap seedling(Context c) {
        return load(c, R.drawable.tree_seedling, 1);
    }

    public static Bitmap soil(Context c, boolean buried, int sample) {
        return load(c, buried ? R.drawable.soil_buried : R.drawable.soil_base, sample);
    }

    public static Bitmap wet(Context c, int sample) {
        return load(c, R.drawable.soil_wet, sample);
    }

    public static Bitmap snow(Context c, int sample) {
        return load(c, R.drawable.soil_snow, sample);
    }

    public static Bitmap grain(Context c) {
        return load(c, R.drawable.ring_grain, 1);
    }

    public static Bitmap bird(Context c) {
        return load(c, R.drawable.deco_bird, 1);
    }

    public static Bitmap flower(Context c) {
        return load(c, R.drawable.deco_flower, 1);
    }

    public static Bitmap hills(Context c) {
        return load(c, R.drawable.forest_hills, 1);
    }

    // 기분 무게 원 (작은 나무 단면). 0은 쉬는 날
    public static int moodRes(int mood) {
        return MOODS[mood >= 1 && mood <= 5 ? mood : 0];
    }

    public static Bitmap mood(Context c, int mood) {
        return load(c, moodRes(mood), 1);
    }

    private static Bitmap load(Context c, int res, int sample) {
        // 캐시에 있으면 그대로
        String key = res + "@" + sample;
        Bitmap b = CACHE.get(key);
        if (b != null) {
            return b;
        }

        // 읽기 (sample배 작게)
        Resources r = c.getResources();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        o.inScaled = false;
        b = BitmapFactory.decodeResource(r, res, o);

        // 캐시에 넣기
        if (b != null) {
            CACHE.put(key, b);
        }

        return b;
    }
}
