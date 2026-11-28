// app/src/main/java/com/naite/app/Graph.java
package com.naite.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.naite.app.auth.AuthService;
import com.naite.app.auth.LocalAuth;
import com.naite.app.data.QuestStore;
import com.naite.app.data.ShareSettings;
import com.naite.app.data.fake.InMemoryRecordRepository;
import com.naite.app.data.fake.MockData;
import com.naite.app.data.fake.SnapshotStore;
import com.naite.app.data.repo.RecordRepository;
import com.naite.app.data.seed.ActionSeeder;
import com.naite.app.domain.DayKey;
import com.naite.app.domain.Recommender;
import com.naite.app.domain.Visits;
import com.naite.app.domain.emotion.MockEmotionAnalyzer;
import com.naite.app.widget.MuulWidget;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

// 앱 전체에서 같이 쓰는 것들 (DB·서버 붙일 때 여기서 구현만 바꿈)
// 위젯·알림에서도 불리니 화면 없이도 init 가능해야 함
public final class Graph {
    private static final String PREFS = "muul";
    private static final String KEY_LAST_OPEN = "last_open_day";
    private static final String KEY_ONBOARDED = "onboarded";
    private static final String KEY_OPEN_DAYS = "open_days";

    private static RecordRepository repo;
    private static SnapshotStore store;
    private static MockEmotionAnalyzer analyzer;
    private static Recommender recommender;
    private static SharedPreferences prefs;
    private static Context app;
    private static AuthService auth;
    private static QuestStore quests;
    private static ShareSettings share;

    // 이번 실행 전에 마지막으로 연 날 (처음이면 null)
    private static String previousOpenDay;

    private Graph() {}

    public static synchronized void init(Context context) {
        if (repo != null) {
            return;
        }

        app = context.getApplicationContext();
        prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        // 저장소 + 파일 저장
        InMemoryRecordRepository mem = new InMemoryRecordRepository(ActionSeeder.load(app));
        store = new SnapshotStore(app, mem);
        if (!store.load()) {
            // 처음 실행: 목업 기록(석 달) 채우고 저장
            MockData.populate(mem, now());
            store.saveNow();
        }

        // 바뀌면 저장 + 위젯 갱신
        mem.addListener(store::scheduleSave);
        mem.addListener(() -> MuulWidget.requestUpdate(app));
        repo = mem;

        // 분석기 / 추천
        analyzer = new MockEmotionAnalyzer();
        recommender = new Recommender(new Random());
        previousOpenDay = prefs.getString(KEY_LAST_OPEN, null);

        // 로그인 (Supabase 붙이면 여기서만 바꿈)
        auth = new LocalAuth(prefs);

        // 퀘스트 (위젯의 작은 미션도 같이 갱신)
        quests = new QuestStore(prefs, repo);
        quests.addListener(() -> MuulWidget.requestUpdate(app));

        share = new ShareSettings(prefs);
    }

    public static AuthService auth() {
        return auth;
    }

    public static QuestStore quests() {
        return quests;
    }

    public static ShareSettings share() {
        return share;
    }

    // 화면을 연 날 기록 (위젯 누르기는 "연 날"로 안 침)
    public static void recordOpen() {
        String today = todayKey();

        // 마지막으로 연 날 갱신
        if (!today.equals(prefs.getString(KEY_LAST_OPEN, null))) {
            String prev = prefs.getString(KEY_LAST_OPEN, null);
            if (prev != null && !prev.equals(today)) {
                previousOpenDay = prev;
            }
            prefs.edit().putString(KEY_LAST_OPEN, today).apply();
        }

        // 연 날 목록에 추가
        Set<String> days = new HashSet<>(prefs.getStringSet(KEY_OPEN_DAYS, new HashSet<>()));
        if (days.add(today)) {
            prefs.edit().putStringSet(KEY_OPEN_DAYS, days).apply();
        }
    }

    // 앱 쓰기 시작한 날 (이 날 전은 쉬는 날로 안 그림)
    public static java.time.LocalDate startDay() {
        return com.naite.app.domain.RingCalculator.startDay(repo, openDays(), today());
    }

    public static Set<String> openDays() {
        return new HashSet<>(prefs.getStringSet(KEY_OPEN_DAYS, new HashSet<>()));
    }

    public static Visits visits() {
        return Visits.of(openDays(), today());
    }

    // 위젯·알림처럼 화면 없이 기록한 뒤 바로 파일에 (프로세스가 곧 끝날 수 있음)
    public static void saveNow() {
        if (store != null) {
            store.saveBlocking();
        }
    }

    // 모아 둔 저장 바로 시작 (안 기다림)
    public static void flush() {
        if (store != null) {
            store.saveNow();
        }
    }

    public static long now() {
        return System.currentTimeMillis();
    }

    public static LocalDate today() {
        return DayKey.dateOf(now());
    }

    public static String todayKey() {
        return DayKey.of(now());
    }

    public static RecordRepository repo() {
        return repo;
    }

    public static MockEmotionAnalyzer analyzer() {
        return analyzer;
    }

    public static Recommender recommender() {
        return recommender;
    }

    public static SharedPreferences prefs() {
        return prefs;
    }

    public static boolean isOnboarded() {
        return prefs.getBoolean(KEY_ONBOARDED, false);
    }

    public static void setOnboarded() {
        prefs.edit().putBoolean(KEY_ONBOARDED, true).apply();
    }

    // 처음 연 날: 지난 실행 기록도 없고 오늘 이전 기록도 없을 때
    public static boolean isFirstOpen() {
        // 전에 다른 날 연 적 있음
        if (previousOpenDay != null && !previousOpenDay.equals(todayKey())) {
            return false;
        }

        // 오늘 이전 기록 있음
        for (String d : repo.recordedDays()) {
            if (d.compareTo(todayKey()) < 0) {
                return false;
            }
        }

        return previousOpenDay == null;
    }

    // 3일 이상 지나 돌아온 날
    public static boolean returnedAfterGap() {
        if (previousOpenDay == null) {
            return false;
        }

        long gap = ChronoUnit.DAYS.between(LocalDate.parse(previousOpenDay), today());
        return gap >= 3;
    }

    // 개발용 (설정 > 개발용)

    // 돌아온 날 화면 보기: 마지막으로 연 날을 나흘 전으로
    public static void simulateReturn() {
        previousOpenDay = DayKey.of(today().minusDays(4));
        prefs.edit().remove("return_card_closed").apply();
    }

    // 목업 기록과 설정을 처음으로 되돌리고 앱 다시 열기
    public static void resetAndRestart(Context c) {
        // 지우기
        store.delete();
        prefs.edit().clear().commit();

        // 다시 열기
        Intent i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        c.startActivity(i);
        Runtime.getRuntime().exit(0);
    }
}
