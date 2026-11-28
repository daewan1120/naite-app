// app/src/main/java/com/naite/app/ui/Palette.java
package com.naite.app.ui;

// 디자인 색 값
public final class Palette {
    public static final int BG = 0xFFF5F1EA;
    public static final int CARD = 0xFFFFFDF9;
    public static final int LINE = 0xFFE4DCCF;
    public static final int TEXT = 0xFF2A231C;
    public static final int TEXT_SUB = 0xFF6B5F52;
    public static final int ACCENT = 0xFF6E4526;

    // 선택 표시 바탕 (하단 탭 알약, 세그먼트, 고른 날짜)
    public static final int ACCENT_SOFT = 0xFFEBDDC8;
    public static final int WHITE = 0xFFFFFFFF;

    // 기분 무게 1~5, 0은 쉬는 날
    public static final int[] MOOD = {0xFFEFE3CC, 0xFF6E4526, 0xFF9E6A3D, 0xFFC8935A, 0xFFE2B97F, 0xFFF3DDB0};
    public static final int BARK = 0xFF5B3B22;
    public static final int GRAIN = 0xFFFBF1DE;

    // 나무 / 흙 / 물
    public static final int TRUNK_LIGHT = 0xFF8E6444;
    public static final int TRUNK = 0xFF7A5236;
    public static final int TRUNK_SHADOW = 0xFF5B3B22;
    public static final int[] SOIL_BASE = {0xFF9A7A5E, 0xFF8A6A4F, 0xFF6E5440};
    public static final int[] SOIL_BURIED = {0xFF7E604A, 0xFF6B4F3B, 0xFF523C2C};
    public static final int WATER_LIGHT = 0xFFCFE2EA;
    public static final int WATER_MID = 0xFFB9D3E0;
    public static final int WATER = 0xFF5E8BA3;
    public static final int WATER_BG = 0xFFE4EEF2;
    public static final int GLOW = 0xFFF3DDB0;

    // 여름 잎: 밝은 면, 기본 면, 그림자 면
    public static final int LEAF_LIGHT = 0xFFA3B592;
    public static final int LEAF = 0xFF8FA37E;
    public static final int LEAF_SHADOW = 0xFF7F9570;
    public static final int HILL_BACK = 0xFFD9CDB8;
    public static final int HILL_FRONT = 0xFFCBBDA4;

    // 무거운 날 화면
    public static final int HEAVY_BG = 0xFF2B241E;
    public static final int HEAVY_TEXT = 0xFFF1E7DA;

    private Palette() {}

    public static int mood(int mood) {
        return mood >= 1 && mood <= 5 ? MOOD[mood] : MOOD[0];
    }

    // 밝기를 factor 배로 (1.03 = 3% 밝게)
    public static int shade(int color, float factor) {
        int a = color >>> 24;
        int r = clamp((int) (((color >> 16) & 0xFF) * factor));
        int g = clamp((int) (((color >> 8) & 0xFF) * factor));
        int b = clamp((int) ((color & 0xFF) * factor));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int color, float alpha) {
        return ((int) (alpha * 255) << 24) | (color & 0x00FFFFFF);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
