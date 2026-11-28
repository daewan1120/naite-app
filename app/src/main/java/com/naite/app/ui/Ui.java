// app/src/main/java/com/naite/app/ui/Ui.java
package com.naite.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.naite.app.domain.Moods;
import com.naite.app.ui.art.Art;

// 화면을 코드로 조립할 때 쓰는 도구들 (목업이라 XML 대신 코드)
// 글자 크기: display 28 · title 24 · heading 19 · body 17 · sub 15 · label 14 · caption 14 (sp)
// 한글 줄 간격 1.35배, 터치 영역 최소 48dp
public final class Ui {
    public static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    public static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private Ui() {}

    // sp → 픽셀 (Canvas에 글자 그릴 때, 시스템 글자 크기 따름)
    public static float sp(Context c, float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics());
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static TextView text(Context c, CharSequence s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.35f);
        koreanBreaks(t);
        return t;
    }

    // 한글 어절 단위 줄 바꿈 (Android 13+)
    public static void koreanBreaks(TextView t) {
        // 글자 언어가 한국어일 때만 동작 (기기 언어가 영어여도)
        t.setTextLocale(java.util.Locale.KOREAN);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            t.setLineBreakWordStyle(android.graphics.text.LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE);
        }
    }

    public static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static Typeface soft;

    // 큰 제목 글꼴: 고운돋움 (못 읽으면 기본 굵은 글꼴)
    public static Typeface soft(Context c) {
        if (soft == null) {
            try {
                soft = androidx.core.content.res.ResourcesCompat.getFont(c, com.naite.app.R.font.gowun_dodum);
            } catch (Exception ignored) {
                // 아래에서 기본 글꼴로
            }
            if (soft == null) {
                soft = Typeface.DEFAULT_BOLD;
            }
        }
        return soft;
    }

    public static TextView body(Context c, CharSequence s) {
        return text(c, s, 17, Palette.TEXT);
    }

    public static TextView sub(Context c, CharSequence s) {
        return text(c, s, 15, Palette.TEXT_SUB);
    }

    public static TextView caption(Context c, CharSequence s) {
        return text(c, s, 14, Palette.TEXT_SUB);
    }

    public static TextView title(Context c, CharSequence s) {
        TextView t = text(c, s, 24, Palette.TEXT);
        t.setTypeface(soft(c));
        t.setLineSpacing(0, 1.2f);
        return t;
    }

    public static TextView display(Context c, CharSequence s) {
        TextView t = text(c, s, 28, Palette.TEXT);
        t.setTypeface(soft(c));
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    public static TextView heading(Context c, CharSequence s) {
        TextView t = text(c, s, 19, Palette.TEXT);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    // 카드 안 작은 칸 제목 ("오늘의 무게" 등)
    public static TextView label(Context c, CharSequence s) {
        TextView t = text(c, s, 14, Palette.TEXT_SUB);
        t.setTypeface(MEDIUM);
        t.setLetterSpacing(0.02f);
        return t;
    }

    public static LinearLayout vbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout hbox(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpWeight(float weight) {
        return new LinearLayout.LayoutParams(0, WRAP, weight);
    }

    // 위쪽 여백(dp) 주고 붙이기
    public static void add(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams p = child.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) child.getLayoutParams()
                : lp(MATCH, WRAP);
        p.topMargin = dp(parent.getContext(), topDp);
        parent.addView(child, p);
    }

    public static void pad(View v, int dp) {
        int p = dp(v.getContext(), dp);
        v.setPadding(p, p, p, p);
    }

    public static void pad(View v, int h, int vert) {
        v.setPadding(dp(v.getContext(), h), dp(v.getContext(), vert), dp(v.getContext(), h), dp(v.getContext(), vert));
    }

    public static MaterialCardView card(Context c) {
        MaterialCardView card = new MaterialCardView(c);
        card.setCardBackgroundColor(Palette.CARD);
        card.setRadius(dp(c, 22));
        card.setStrokeColor(Palette.LINE);
        card.setStrokeWidth(dp(c, 1));
        card.setCardElevation(0);
        return card;
    }

    private static MaterialButton baseButton(Context c, CharSequence label, View.OnClickListener l) {
        MaterialButton b = new MaterialButton(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTypeface(MEDIUM);
        b.setCornerRadius(dp(c, 28));
        b.setMinHeight(dp(c, 52));
        b.setInsetTop(0);
        b.setInsetBottom(0);
        b.setElevation(0);
        b.setStateListAnimator(null);
        if (l != null) {
            b.setOnClickListener(l);
        }
        return b;
    }

    // 주 버튼: 깊은 호두색 + 흰 글자
    public static MaterialButton primary(Context c, CharSequence label, View.OnClickListener l) {
        MaterialButton b = baseButton(c, label, l);
        b.setBackgroundTintList(ColorStateList.valueOf(Palette.ACCENT));
        b.setTextColor(Palette.WHITE);
        return b;
    }

    public static MaterialButton secondary(Context c, CharSequence label, View.OnClickListener l) {
        MaterialButton b = baseButton(c, label, l);
        b.setBackgroundTintList(ColorStateList.valueOf(Palette.CARD));
        b.setTextColor(Palette.ACCENT);
        b.setStrokeColor(ColorStateList.valueOf(Palette.LINE));
        b.setStrokeWidth(dp(c, 1));
        return b;
    }

    // 무거운 날 화면(어두운 바탕)용: 옅은 테두리만
    public static MaterialButton heavy(Context c, CharSequence label, View.OnClickListener l) {
        MaterialButton b = baseButton(c, label, l);
        b.setBackgroundTintList(ColorStateList.valueOf(Palette.withAlpha(Palette.HEAVY_TEXT, 0.06f)));
        b.setTextColor(Palette.HEAVY_TEXT);
        b.setStrokeColor(ColorStateList.valueOf(Palette.withAlpha(Palette.HEAVY_TEXT, 0.35f)));
        b.setStrokeWidth(dp(c, 1));
        b.setRippleColor(ColorStateList.valueOf(Palette.withAlpha(Palette.HEAVY_TEXT, 0.12f)));
        return b;
    }

    // 작은 글자 버튼
    public static MaterialButton quiet(Context c, CharSequence label, int color, View.OnClickListener l) {
        MaterialButton b = baseButton(c, label, l);
        b.setBackgroundTintList(ColorStateList.valueOf(0x00000000));
        b.setTextColor(color);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setMinHeight(dp(c, 48));
        b.setTypeface(Typeface.DEFAULT);
        b.setRippleColor(ColorStateList.valueOf(Palette.withAlpha(color, 0.12f)));
        return b;
    }

    // 동그라미
    public static View circle(Context c, int color, int sizeDp, boolean outlined, float alpha) {
        View v = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        if (outlined) {
            d.setStroke(dp(c, 2), Palette.TEXT);
        }
        v.setBackground(d);
        v.setAlpha(alpha);
        int s = dp(c, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return v;
    }

    // 기분 무게 원 (작은 나무 단면). outlined면 고른 적 있는 무게
    public static ImageView moodToken(Context c, int mood, int sizeDp, boolean outlined, float alpha) {
        ImageView v = new ImageView(c);
        v.setImageResource(Art.moodRes(mood));
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setAlpha(alpha);

        // 테두리
        if (outlined) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setStroke(dp(c, 2), Palette.TEXT);
            v.setBackground(ring);
            int p = dp(c, 3);
            v.setPadding(p, p, p, p);
        }

        v.setContentDescription(Moods.label(mood));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int s = dp(c, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return v;
    }

    // 행동 영역 아이콘 (둥근 바탕 위)
    public static View categoryIcon(Context c, String category, int sizeDp) {
        int res = categoryIconRes(category);
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(Palette.ACCENT));

        // 둥근 바탕
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Palette.ACCENT_SOFT);
        v.setBackground(bg);
        int p = dp(c, sizeDp * 0.24f);
        v.setPadding(p, p, p, p);

        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int s = dp(c, sizeDp);
        v.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return v;
    }

    // 행동 영역 아이콘 리소스 (위젯에서도 씀)
    public static int categoryIconRes(String category) {
        int res;
        switch (category == null ? "" : category) {
            case "light":
                res = com.naite.app.R.drawable.ic_cat_light;
                break;
            case "move":
                res = com.naite.app.R.drawable.ic_cat_move;
                break;
            case "nature":
                res = com.naite.app.R.drawable.ic_cat_nature;
                break;
            case "body":
                res = com.naite.app.R.drawable.ic_cat_body;
                break;
            case "people":
                res = com.naite.app.R.drawable.ic_cat_people;
                break;
            case "kindness":
                res = com.naite.app.R.drawable.ic_cat_kindness;
                break;
            case "mastery":
                res = com.naite.app.R.drawable.ic_cat_mastery;
                break;
            case "pleasure":
                res = com.naite.app.R.drawable.ic_cat_pleasure;
                break;
            case "mind":
                res = com.naite.app.R.drawable.ic_cat_mind;
                break;
            case "create":
                res = com.naite.app.R.drawable.ic_cat_create;
                break;
            default:
                res = com.naite.app.R.drawable.ic_edit;
                break;
        }
        return res;
    }

    // 화면 바뀔 때 살짝 떠오르듯 (움직임 줄이기면 바로)
    public static void enter(View v) {
        if (reduceMotion(v.getContext())) {
            return;
        }

        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 10));
        v.animate()
                .alpha(1f)
                .translationY(0)
                .setDuration(220)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    // 아이콘 버튼: 아이콘 24dp, 터치 영역 48dp
    public static ImageButton iconButton(Context c, int iconRes, String description, int tint,
                                         View.OnClickListener l) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(iconRes);
        b.setImageTintList(ColorStateList.valueOf(tint));
        b.setContentDescription(description);

        // 둥근 물결 바탕
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
        b.setBackgroundResource(tv.resourceId);

        // 크기
        int s = dp(c, 48);
        b.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        b.setMinimumWidth(s);
        b.setMinimumHeight(s);

        if (l != null) {
            b.setOnClickListener(l);
        }
        return b;
    }

    // 둥근 바탕
    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    // 누르면 물결 퍼지는 바탕 (목록 줄, 날짜 칸)
    public static void ripple(View v) {
        TypedValue tv = new TypedValue();
        v.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        v.setBackgroundResource(tv.resourceId);
    }

    // 조용한 확인 한 줄 (소리·진동 없음)
    public static void snack(View anchorParent, CharSequence text, View anchor) {
        Snackbar s = Snackbar.make(anchorParent, text, Snackbar.LENGTH_SHORT);
        if (anchor != null && anchor.isShown()) {
            s.setAnchorView(anchor);
        }
        s.setBackgroundTint(Palette.TEXT);
        s.setTextColor(Palette.BG);
        s.show();
    }

    // 정해진 높이 빈칸 (WRAP 빈 View는 남은 공간을 다 차지해서 안 씀)
    public static View space(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(lp(MATCH, dp(c, heightDp)));
        return v;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Palette.LINE);
        v.setLayoutParams(lp(MATCH, dp(c, 1)));
        return v;
    }

    // 휴대폰 "움직임 줄이기"(애니메이션 끄기) 켜져 있는지
    public static boolean reduceMotion(Context c) {
        float scale = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        return scale == 0f;
    }
}
