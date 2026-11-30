// app/src/main/java/com/naite/app/widget/MuulWidget.java
package com.naite.app.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.SizeF;
import android.widget.RemoteViews;

import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;
import com.naite.app.data.model.Action;
import com.naite.app.data.model.MoodEntry;
import com.naite.app.domain.Moods;
import com.naite.app.domain.TodayTree;
import com.naite.app.ui.Ui;
import com.naite.app.ui.common.DayCardView;
import com.naite.app.ui.rings.TreeView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 홈 화면 위젯 (원 하나만 누르면 오늘 기분 저장)
// 작게: 한 줄 + 기분 원 / 가로: 나무 + 한 줄 + 기분 원 / 크게: 나무, 날짜, 한 줄, 기분 원, 작은 미션
// 기분 저장과 새벽 갱신은 외부에 안 열린 WidgetActionReceiver가 받음
public class MuulWidget extends AppWidgetProvider {
    public static final String ACTION_MOOD = "com.naite.app.widget.MOOD";
    public static final String ACTION_REFRESH = "com.naite.app.widget.REFRESH";
    public static final String EXTRA_MOOD = "mood";
    private static final int[] MOOD_IDS = {0, R.id.widget_mood_1, R.id.widget_mood_2, R.id.widget_mood_3,
            R.id.widget_mood_4, R.id.widget_mood_5};

    private static final int[] MOOD_PLAIN = {0, R.drawable.mood_1, R.drawable.mood_2, R.drawable.mood_3,
            R.drawable.mood_4, R.drawable.mood_5};
    private static final int[] MOOD_SELECTED = {0, R.drawable.mood_1_sel, R.drawable.mood_2_sel, R.drawable.mood_3_sel,
            R.drawable.mood_4_sel, R.drawable.mood_5_sel};

    private enum Size { SMALL, MEDIUM, LARGE }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Runnable pending;

    // 위젯에서 방금 남긴 날 (확인 한 줄을 그날만)
    private static String justRecordedDay;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        Graph.init(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views(context, manager, id));
        }
        scheduleDayRefresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        // 크기 바꾸면 (Android 11 이하) 그 크기 모양으로 다시
        Graph.init(context);
        manager.updateAppWidget(id, views(context, manager, id));
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) {
            am.cancel(refreshIntent(context));
        }
    }

    static void markJustRecorded(String dayKey) {
        justRecordedDay = dayKey;
    }

    // 기록 바뀌면 부름 (짧은 시간에 여러 번 불려도 한 번만 그림)
    public static void requestUpdate(Context context) {
        Context app = context.getApplicationContext();
        if (pending != null) {
            MAIN.removeCallbacks(pending);
        }
        pending = () -> updateAll(app);
        MAIN.postDelayed(pending, 500);
    }

    public static void updateAll(Context context) {
        // 붙어 있는 위젯
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, MuulWidget.class));
        if (ids == null || ids.length == 0) {
            return;
        }

        // 다시 그리기
        Graph.init(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views(context, manager, id));
        }
        scheduleDayRefresh(context);
    }

    public static boolean hasWidget(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, MuulWidget.class));
        return ids != null && ids.length > 0;
    }

    // 모양 고르기

    private static RemoteViews views(Context c, AppWidgetManager manager, int id) {
        Bitmap tree = TreeView.render(c, TodayTree.of(Graph.repo(), Graph.today()), 320);

        // Android 12+: 크기별 모양 한 번에 (시스템이 고름)
        if (Build.VERSION.SDK_INT >= 31) {
            Map<SizeF, RemoteViews> map = new HashMap<>();
            map.put(new SizeF(110f, 40f), build(c, Size.SMALL, tree));
            map.put(new SizeF(230f, 70f), build(c, Size.MEDIUM, tree));
            map.put(new SizeF(250f, 150f), build(c, Size.LARGE, tree));
            return new RemoteViews(map);
        }

        // 그 전: 위젯 크기 보고 고르기
        Bundle o = manager.getAppWidgetOptions(id);
        int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250);
        int h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180);
        Size size = w >= 250 && h >= 150 ? Size.LARGE : w >= 230 ? Size.MEDIUM : Size.SMALL;
        return build(c, size, tree);
    }

    private static RemoteViews build(Context c, Size size, Bitmap tree) {
        int layout = size == Size.LARGE ? R.layout.widget_large
                : size == Size.MEDIUM ? R.layout.widget_medium : R.layout.widget_small;
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        LocalDate today = Graph.today();
        String key = Graph.todayKey();
        PendingIntent open = openApp(c, null, 100);

        // 나무 / 날짜
        if (size != Size.SMALL) {
            v.setImageViewBitmap(R.id.widget_tree, tree);
            v.setOnClickPendingIntent(R.id.widget_tree, open);
        }
        if (size == Size.LARGE) {
            v.setTextViewText(R.id.widget_date, DayCardView.dateLabel(today));
            v.setOnClickPendingIntent(R.id.widget_date, open);
        }

        // 오늘 기분 한 줄
        List<MoodEntry> moods = Graph.repo().moods(key);
        int last = moods.isEmpty() ? 0 : moods.get(moods.size() - 1).mood;
        String line;
        if (key.equals(justRecordedDay) && last > 0) {
            line = "'" + Moods.label(last) + "'로 저장했어요";
        } else if (last > 0) {
            line = size == Size.SMALL ? "지금 '" + Moods.label(last) + "'"
                    : "지금 '" + Moods.label(last) + "' · 다시 고를 수 있어요";
        } else {
            line = size == Size.SMALL ? "오늘 기분은?" : "오늘 기분은? 누르면 바로 저장돼요";
        }
        v.setTextViewText(R.id.widget_line, line);

        // 기분 원 다섯 개 (누르면 외부에 안 열린 수신기로)
        for (int m = 1; m <= 5; m++) {
            int vid = MOOD_IDS[m];
            boolean on = m == last;

            // 고른 원은 테두리 그림으로 (칸이 좁아져도 타원으로 안 늘어나게)
            v.setImageViewResource(vid, on ? MOOD_SELECTED[m] : MOOD_PLAIN[m]);
            v.setInt(vid, "setImageAlpha", last == 0 || on ? 255 : 110);
            v.setContentDescription(vid, Moods.label(m) + (on ? ", 지금 고른 기분" : "") + ". 누르면 바로 저장돼요");

            // 누르기
            Intent i = new Intent(c, WidgetActionReceiver.class).setAction(ACTION_MOOD).putExtra(EXTRA_MOOD, m);
            v.setOnClickPendingIntent(vid, PendingIntent.getBroadcast(c, m, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }

        // 오늘의 작은 미션 (큰 위젯만, "하기" 누르면 앱에서 바로 그 미션)
        if (size == Size.LARGE) {
            Action q = Graph.quests().current();
            if (q == null) {
                v.setViewVisibility(R.id.widget_mission_row, android.view.View.GONE);
            } else {
                v.setViewVisibility(R.id.widget_mission_row, android.view.View.VISIBLE);
                v.setTextViewText(R.id.widget_mission, "작은 미션 · " + q.text);
                v.setImageViewResource(R.id.widget_mission_icon, Ui.categoryIconRes(q.category));
                v.setContentDescription(R.id.widget_mission_go, q.text + " 하기. 무울이 열려요");
                PendingIntent go = openApp(c, q.id, 200);
                v.setOnClickPendingIntent(R.id.widget_mission_go, go);
                v.setOnClickPendingIntent(R.id.widget_mission_row, go);
            }
        }

        return v;
    }

    private static PendingIntent openApp(Context c, Long actionId, int requestCode) {
        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        // 바로 할 미션
        if (actionId != null) {
            open.putExtra(MainActivity.EXTRA_START_ACTION, (long) actionId);
        }

        return PendingIntent.getActivity(c, requestCode, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // 새벽 5시 갱신 (날짜, 나무, "오늘 기분은?")

    private static PendingIntent refreshIntent(Context c) {
        Intent i = new Intent(c, WidgetActionReceiver.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(c, 300, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void scheduleDayRefresh(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) {
            return;
        }

        // 다음 5시 1분
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next = now.toLocalDate().atTime(5, 1);
        if (!now.isBefore(next)) {
            next = next.plusDays(1);
        }
        long at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        // 15분 창 (정확한 알람 권한 없이, 같은 PendingIntent라 안 겹침)
        am.setWindow(AlarmManager.RTC, at, 15 * 60_000L, refreshIntent(c));
    }
}
