// app/src/main/java/com/naite/app/ui/rings/MonthCalendarView.java
package com.naite.app.ui.rings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.customview.widget.ExploreByTouchHelper;

import com.naite.app.domain.Moods;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.art.Art;
import com.naite.app.ui.common.DayCardView;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

// 달력 (날짜마다 그날 처음 고른 기분 원)
// 얇은 테 대신 날짜 칸(약 46 × 60dp)을 눌러 그날 꺼내기. 좌우로 밀면 달 바뀜
public class MonthCalendarView extends View {

    public interface Listener {
        void onDayTap(LocalDate date);

        // -1 지난 달, +1 다음 달
        void onSwipeMonth(int direction);
    }

    // 하루 칸에 보여줄 것
    public static final class Day {
        public final int mood;
        public final int stepCount;
        public final boolean recorded;

        // 쓰기 시작하기 전 날 (원 없음, 못 누름)
        public final boolean beforeStart;

        public Day(int mood, int stepCount, boolean recorded) {
            this(mood, stepCount, recorded, false);
        }

        public Day(int mood, int stepCount, boolean recorded, boolean beforeStart) {
            this.mood = mood;
            this.stepCount = stepCount;
            this.recorded = recorded;
            this.beforeStart = beforeStart;
        }
    }

    private static final String[] WEEK = {"일", "월", "화", "수", "목", "금", "토"};

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint img = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GestureDetector gestures;
    private final Helper helper;

    private YearMonth month = YearMonth.now();
    private LocalDate today = LocalDate.now();
    private List<Day> days;
    private LocalDate selected;
    private Listener listener;

    private final float headerH;
    private final float rowH;
    private final float token;

    public MonthCalendarView(Context c) {
        super(c);

        // 칸 크기 (글자 sp에 맞춰 커짐)
        headerH = Math.max(Ui.dp(c, 30), Ui.sp(c, 14) * 2f);
        token = Ui.dp(c, 32);
        rowH = token + Ui.sp(c, 15) * 1.4f + Ui.dp(c, 18);

        // 붓
        text.setTextAlign(Paint.Align.CENTER);
        dash.setStyle(Paint.Style.STROKE);
        dash.setStrokeWidth(Ui.dp(c, 1.5f));
        dash.setColor(Palette.TEXT_SUB);
        dash.setPathEffect(new DashPathEffect(new float[]{Ui.dp(c, 3), Ui.dp(c, 3)}, 0));

        // 탭 / 밀기
        gestures = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                LocalDate d = dateAt(e.getX(), e.getY());
                if (d != null && tappable(d) && listener != null) {
                    playSoundEffect(android.view.SoundEffectConstants.CLICK);
                    listener.onDayTap(d);
                }
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, @NonNull MotionEvent e2, float vx, float vy) {
                if (e1 == null || listener == null) {
                    return false;
                }

                // 가로로 충분히 밀었을 때만
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) > Ui.dp(getContext(), 60) && Math.abs(vx) > Math.abs(vy) * 1.5f) {
                    listener.onSwipeMonth(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });

        // 낭독기
        helper = new Helper(this);
        ViewCompat.setAccessibilityDelegate(this, helper);
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    // days: 1일 ~ 말일 (앞으로 올 날도 포함, 기록 없음)
    public void setMonth(YearMonth month, LocalDate today, List<Day> days) {
        this.month = month;
        this.today = today;
        this.days = days;
        requestLayout();
        invalidate();
        helper.invalidateRoot();
    }

    public void setSelected(LocalDate d) {
        selected = d;
        invalidate();
        helper.invalidateRoot();
    }

    // 1일의 칸 (일요일 = 0)
    private int firstColumn() {
        return month.atDay(1).getDayOfWeek().getValue() % 7;
    }

    private int rows() {
        return (int) Math.ceil((firstColumn() + month.lengthOfMonth()) / 7.0);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, Math.round(headerH + rows() * rowH));
    }

    private boolean tappable(LocalDate d) {
        return !d.isAfter(today) && !beforeStart(d);
    }

    private boolean beforeStart(LocalDate d) {
        if (days == null || !d.getMonth().equals(month.getMonth()) || d.getYear() != month.getYear()) {
            return false;
        }

        int i = d.getDayOfMonth() - 1;
        return i < days.size() && days.get(i).beforeStart;
    }

    private RectF cellRect(int day) {
        int idx = firstColumn() + day - 1;
        float cw = getWidth() / 7f;
        float x = (idx % 7) * cw;
        float y = headerH + (idx / 7) * rowH;
        return new RectF(x, y, x + cw, y + rowH);
    }

    private LocalDate dateAt(float x, float y) {
        // 요일 줄
        if (y < headerH) {
            return null;
        }

        // 칸 → 날짜
        float cw = getWidth() / 7f;
        int col = (int) (x / cw);
        int row = (int) ((y - headerH) / rowH);
        int day = row * 7 + col - firstColumn() + 1;
        if (day < 1 || day > month.lengthOfMonth()) {
            return null;
        }

        return month.atDay(day);
    }

    @Override
    protected void onDraw(Canvas c) {
        float cw = getWidth() / 7f;

        // 요일
        text.setTextSize(Ui.sp(getContext(), 14));
        text.setTypeface(Typeface.DEFAULT);
        text.setColor(Palette.TEXT_SUB);
        for (int i = 0; i < 7; i++) {
            c.drawText(WEEK[i], cw * (i + 0.5f), headerH * 0.62f, text);
        }

        // 날짜 칸
        int len = month.lengthOfMonth();
        float pad = Ui.dp(getContext(), 2);
        for (int d = 1; d <= len; d++) {
            LocalDate date = month.atDay(d);
            RectF r = cellRect(d);

            // 앞으로 올 날 / 쓰기 전 날은 흐리게, 원 없음
            boolean future = date.isAfter(today) || beforeStart(date);
            boolean isToday = date.equals(today);
            Day info = days != null && d - 1 < days.size() ? days.get(d - 1) : null;

            // 고른 날 바탕
            if (date.equals(selected)) {
                fill.setColor(Palette.ACCENT_SOFT);
                c.drawRoundRect(new RectF(r.left + pad, r.top + pad, r.right - pad, r.bottom - pad),
                        Ui.dp(getContext(), 14), Ui.dp(getContext(), 14), fill);
            }

            // 날짜 숫자
            text.setTextSize(Ui.sp(getContext(), 15));
            text.setTypeface(isToday ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            text.setColor(isToday ? Palette.ACCENT : Palette.TEXT);
            text.setAlpha(future ? 90 : 255);
            float numberBase = r.top + Ui.dp(getContext(), 4) + Ui.sp(getContext(), 15);
            c.drawText(isToday ? "오늘" : String.valueOf(d), r.centerX(), numberBase, text);
            text.setAlpha(255);
            if (future) {
                continue;
            }

            // 기분 원
            float cx = r.centerX();
            float cy = numberBase + Ui.dp(getContext(), 6) + token / 2;
            RectF t = new RectF(cx - token / 2, cy - token / 2, cx + token / 2, cy + token / 2);
            if (info != null && info.mood > 0) {
                Bitmap b = Art.mood(getContext(), info.mood);
                if (b != null) {
                    c.drawBitmap(b, null, t, img);
                }
            } else if (isToday) {
                // 오늘 아직 안 고름: 점선 빈 원 (재촉 안 하게 조용히)
                c.drawCircle(cx, cy, token / 2 - Ui.dp(getContext(), 2), dash);
            } else {
                // 쉬는 날: 쉬는 날 색으로 흐리게
                Bitmap b = Art.mood(getContext(), 0);
                img.setAlpha(150);
                if (b != null) {
                    c.drawBitmap(b, null, t, img);
                }
                img.setAlpha(255);
            }

            // 한 걸음 한 날: 원 아래 작은 점 (최대 3)
            if (info != null && info.stepCount > 0) {
                int n = Math.min(3, info.stepCount);
                float dot = Ui.dp(getContext(), 2.2f);
                float gap = Ui.dp(getContext(), 6);
                float sx = cx - gap * (n - 1) / 2f;
                fill.setColor(Palette.LEAF_SHADOW);
                for (int k = 0; k < n; k++) {
                    c.drawCircle(sx + gap * k, cy + token / 2 + Ui.dp(getContext(), 5), dot, fill);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        boolean handled = gestures.onTouchEvent(e);
        if (e.getAction() == MotionEvent.ACTION_UP) {
            performClick();
        }
        return handled || super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    public boolean dispatchHoverEvent(MotionEvent e) {
        return helper.dispatchHoverEvent(e) || super.dispatchHoverEvent(e);
    }

    // 낭독기용 날짜 설명
    String describe(int day) {
        LocalDate date = month.atDay(day);
        StringBuilder b = new StringBuilder(DayCardView.dateLabel(date));
        if (date.equals(today)) {
            b.append(", 오늘");
        }

        // 앞으로 올 날 / 쓰기 전
        if (date.isAfter(today)) {
            return b.append(", 아직 오지 않은 날").toString();
        }
        if (beforeStart(date)) {
            return b.append(", 무울을 쓰기 전").toString();
        }

        // 기분
        Day info = days != null && day - 1 < days.size() ? days.get(day - 1) : null;
        if (info != null && info.mood > 0) {
            b.append(", ").append(Moods.label(info.mood));
        } else if (date.equals(today)) {
            b.append(", 아직 무게를 고르지 않았어요");
        } else {
            b.append(", 쉬는 날");
        }

        // 한 걸음 / 선택
        if (info != null && info.stepCount > 0) {
            b.append(", 한 걸음 ").append(info.stepCount).append("개");
        }
        if (date.equals(selected)) {
            b.append(", 선택됨");
        }

        return b.toString();
    }

    // 낭독기에서 날짜 칸 하나하나를 버튼처럼
    private final class Helper extends ExploreByTouchHelper {
        Helper(View host) {
            super(host);
        }

        @Override
        protected int getVirtualViewAt(float x, float y) {
            LocalDate d = dateAt(x, y);
            return d == null ? INVALID_ID : d.getDayOfMonth();
        }

        @Override
        protected void getVisibleVirtualViews(List<Integer> ids) {
            for (int d = 1; d <= month.lengthOfMonth(); d++) {
                ids.add(d);
            }
        }

        @Override
        protected void onPopulateNodeForVirtualView(int id, @NonNull AccessibilityNodeInfoCompat node) {
            node.setContentDescription(describe(id));
            RectF r = cellRect(id);
            node.setBoundsInParent(new Rect((int) r.left, (int) r.top, (int) r.right, (int) r.bottom));
            if (tappable(month.atDay(id))) {
                node.addAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
                node.setClickable(true);
            }
        }

        @Override
        protected boolean onPerformActionForVirtualView(int id, int action, Bundle args) {
            if (action == AccessibilityNodeInfoCompat.ACTION_CLICK && listener != null
                    && tappable(month.atDay(id))) {
                listener.onDayTap(month.atDay(id));
                return true;
            }
            return false;
        }
    }
}
