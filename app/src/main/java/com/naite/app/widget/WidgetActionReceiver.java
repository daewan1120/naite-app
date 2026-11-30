// app/src/main/java/com/naite/app/widget/WidgetActionReceiver.java
package com.naite.app.widget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.naite.app.Graph;
import com.naite.app.data.model.MoodEntry;

// 위젯 동작 받기: 기분 원 누르기, 새벽 5시 갱신 (exported=false라 다른 앱이 기분을 못 남김)
public class WidgetActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Graph.init(context);

        // 기분 원 누름
        if (MuulWidget.ACTION_MOOD.equals(action)) {
            int mood = intent.getIntExtra(MuulWidget.EXTRA_MOOD, 0);
            if (mood < 1 || mood > 5) {
                return;
            }

            // 기록 + 바로 파일에 (프로세스가 곧 끝날 수 있음)
            Graph.repo().addMood(Graph.now(), mood, MoodEntry.ALONE);
            Graph.saveNow();

            // 위젯 다시 그리기
            MuulWidget.markJustRecorded(Graph.todayKey());
            MuulWidget.updateAll(context);
        } else if (MuulWidget.ACTION_REFRESH.equals(action)) {
            // 새벽 5시 갱신
            MuulWidget.updateAll(context);
        }
    }
}
