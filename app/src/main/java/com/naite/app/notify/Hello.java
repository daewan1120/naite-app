// app/src/main/java/com/naite/app/notify/Hello.java
package com.naite.app.notify;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.naite.app.Graph;
import com.naite.app.MainActivity;
import com.naite.app.R;

import java.util.Calendar;

// 안부 알림 (기본 꺼짐, 소리·진동 없음)
// 세 번째 연 날쯤 한 번만 물어봄. 오늘 이미 열었으면 안 보냄
// 연달아 세 번 지나치면 덜 물음 (매일 → 이틀에 한 번 → 사흘에 한 번)
public final class Hello {
    public static final String CH_HELLO = "hello";
    public static final String CH_FOREST = "forest";
    public static final String EXTRA_FROM_HELLO = "from_hello";

    private static final String K_ENABLED = "notify_enabled";
    private static final String K_HOUR = "notify_hour";
    private static final String K_MIN = "notify_min";
    private static final String K_INTERVAL = "notify_interval";
    private static final String K_IGNORED = "notify_ignored";
    private static final String K_ASKED = "notify_asked";
    private static final String K_LAST_SENT = "notify_last_sent";
    private static final String K_OPENED_SINCE = "notify_opened_since_sent";

    // 날마다 바뀌는 문구 (재촉·죄책감 주는 말 없음)
    static final String[] LINES = {
            "오늘 기분을 골라 둘 수 있어요.",
            "기분만 골라도 오늘 나이테에 색이 들어요.",
            "1~5분이면 되는 작은 미션이 있어요.",
            "숨을 천천히 세 번 쉬어 볼 수 있어요.",
            "남기고 싶은 말이 있으면 적을 수 있어요.",
    };

    private Hello() {}

    private static SharedPreferences p() {
        return Graph.prefs();
    }

    public static boolean enabled() {
        return p().getBoolean(K_ENABLED, false);
    }

    public static int hour() {
        return p().getInt(K_HOUR, 21);
    }

    public static int minute() {
        return p().getInt(K_MIN, 0);
    }

    // 1 매일, 2 이틀에 한 번, 3 사흘에 한 번
    public static int interval() {
        return p().getInt(K_INTERVAL, 1);
    }

    public static String intervalLabel() {
        int i = interval();
        return i == 1 ? "매일" : i == 2 ? "이틀에 한 번" : "사흘에 한 번";
    }

    // 하루 탭에서 물어볼 때인지 (연 날 3일 이상, 안 물어봤고, 꺼져 있을 때)
    public static boolean shouldAsk() {
        return !enabled() && !p().getBoolean(K_ASKED, false) && Graph.openDays().size() >= 3;
    }

    public static void markAsked() {
        p().edit().putBoolean(K_ASKED, true).apply();
    }

    public static boolean permitted(Context c) {
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    public static void enable(Context c, int hour, int minute) {
        p().edit()
                .putBoolean(K_ENABLED, true)
                .putInt(K_HOUR, hour)
                .putInt(K_MIN, minute)
                .putInt(K_INTERVAL, 1)
                .putInt(K_IGNORED, 0)
                .putBoolean(K_ASKED, true)
                .apply();
        schedule(c);
    }

    public static void disable(Context c) {
        p().edit().putBoolean(K_ENABLED, false).apply();

        // 알람 끄기
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am != null) {
            am.cancel(alarmIntent(c));
        }
    }

    // 앱 열면 부름: 지나친 횟수 0으로
    public static void onAppOpened() {
        p().edit()
                .putInt(K_IGNORED, 0)
                .putBoolean(K_OPENED_SINCE, true)
                .apply();
    }

    public static void schedule(Context c) {
        if (!enabled()) {
            return;
        }

        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) {
            return;
        }

        // 다음 알림 시각 (지났으면 내일)
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour());
        next.set(Calendar.MINUTE, minute());
        next.set(Calendar.SECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }

        // 정확할 필요 없어서 inexact (배터리 부담 없게)
        am.setInexactRepeating(
                AlarmManager.RTC,
                next.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                alarmIntent(c)
        );
    }

    private static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, Receiver.class).setAction("com.naite.app.HELLO");
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }

        NotificationManager nm = c.getSystemService(NotificationManager.class);

        // 안부 채널
        NotificationChannel hello = new NotificationChannel(
                CH_HELLO,
                c.getString(R.string.channel_hello),
                NotificationManager.IMPORTANCE_LOW
        );
        hello.setDescription("하루 한 번 이하, 소리 없이 와요");

        // 함께 숲 채널
        NotificationChannel forest = new NotificationChannel(
                CH_FOREST,
                c.getString(R.string.channel_forest),
                NotificationManager.IMPORTANCE_LOW
        );
        forest.setDescription("누군가 내 나무에 물을 줬을 때");

        nm.createNotificationChannel(hello);
        nm.createNotificationChannel(forest);
    }

    // 알람 울리면: 보낼 날인지 보고 보냄
    static void onAlarm(Context c) {
        Graph.init(c);
        if (!enabled()) {
            return;
        }

        // 오늘 이미 들렀으면 안 물음
        String today = Graph.todayKey();
        if (Graph.openDays().contains(today)) {
            return;
        }

        // 간격 안 됐으면 안 보냄
        String last = p().getString(K_LAST_SENT, null);
        if (last != null) {
            long gap = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(last), Graph.today());
            if (gap < interval()) {
                return;
            }
        }

        // 지난번 알림 뒤로 앱 안 열었으면 "지나친" 것 (세 번이면 간격 늘리기)
        boolean opened = p().getBoolean(K_OPENED_SINCE, false);
        int ignored = p().getInt(K_IGNORED, 0) + (last != null && !opened ? 1 : 0);
        int interval = interval();
        if (ignored >= 3 && interval < 3) {
            interval++;
            ignored = 0;
        }
        p().edit()
                .putInt(K_IGNORED, ignored)
                .putInt(K_INTERVAL, interval)
                .putString(K_LAST_SENT, today)
                .putBoolean(K_OPENED_SINCE, false)
                .apply();

        // 오늘 문구로 보내기
        int idx = (int) Math.floorMod(Graph.today().toEpochDay(), (long) LINES.length);
        post(c, CH_HELLO, 10, "무울", LINES[idx]);
    }

    public static void post(Context c, String channel, int id, String title, String text) {
        if (!permitted(c)) {
            return;
        }
        ensureChannels(c);

        // 누르면 앱 열기
        Intent open = new Intent(c, MainActivity.class)
                .putExtra(EXTRA_FROM_HELLO, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // 알림 만들기 (소리 없음)
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(pi);

        try {
            NotificationManagerCompat.from(c).notify(id, b.build());
        } catch (SecurityException ignored) {
            // 권한 없으면 조용히 넘어감
        }
    }

    // 알람 + 재부팅 받는 곳
    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Graph.init(context);

            if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
                // 재부팅: 알람 다시 걸기
                schedule(context);

                // 위젯 새벽 5시 새로고침도 다시
                if (com.naite.app.widget.MuulWidget.hasWidget(context)) {
                    com.naite.app.widget.MuulWidget.scheduleDayRefresh(context);
                    com.naite.app.widget.MuulWidget.updateAll(context);
                }
            } else {
                onAlarm(context);
            }
        }
    }
}
