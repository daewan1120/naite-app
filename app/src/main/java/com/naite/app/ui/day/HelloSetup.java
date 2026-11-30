// app/src/main/java/com/naite/app/ui/day/HelloSetup.java
package com.naite.app.ui.day;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.naite.app.MainActivity;
import com.naite.app.notify.Hello;

import java.util.Locale;

// 안부 알림 켜기: 시간 고르기 → 알림 권한 (Android 13+) → 켜기 (하루 탭 + 설정)
public final class HelloSetup {

    private HelloSetup() {}

    public static void pickTime(MainActivity activity, Runnable done) {
        // 시간 고르기
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(Hello.hour())
                .setMinute(Hello.minute())
                .setTitleText("알림 받을 시간")
                .setPositiveButtonText("저장")
                .setNegativeButtonText("닫기")
                .build();

        // 저장 → 권한 → 켜기
        picker.addOnPositiveButtonClickListener(v -> activity.requestNotificationPermission(() -> {
            Hello.enable(activity, picker.getHour(), picker.getMinute());
            if (done != null) {
                done.run();
            }
        }));

        picker.show(activity.getSupportFragmentManager(), "hello_time");
    }

    // "오후 9:00"
    public static String timeLabel() {
        int h = Hello.hour();
        int m = Hello.minute();
        String ampm = h < 12 ? "오전" : "오후";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return String.format(Locale.KOREAN, "%s %d:%02d", ampm, h12, m);
    }
}
