// app/src/main/java/com/naite/app/MainActivity.java
package com.naite.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.naite.app.notify.Hello;
import com.naite.app.ui.Palette;
import com.naite.app.ui.Ui;
import com.naite.app.ui.day.DayFragment;
import com.naite.app.ui.onboarding.OnboardingFragment;
import com.naite.app.ui.rings.RingsFragment;
import com.naite.app.ui.step.StepFragment;

// Single Activity. 탭 세 개(한 걸음 · 하루 · 나이테)는 숨겼다 보였다 하며 상태 유지
// 설정·내 버팀목 같은 화면은 위에 쌓음 (push)
public class MainActivity extends AppCompatActivity {
    public static final int TAB_STEP = 1;
    public static final int TAB_DAY = 2;
    public static final int TAB_RINGS = 3;
    private static final String KEY_TAB = "tab";

    // 위젯 작은 미션 "하기": 이 행동으로 한 걸음 바로 시작
    public static final String EXTRA_START_ACTION = "start_action";
    private static final String TAG_STEP = "tab_step";
    private static final String TAG_DAY = "tab_day";
    private static final String TAG_RINGS = "tab_rings";

    private BottomNavigationView nav;
    private boolean imeVisible;
    private Runnable afterPermission;
    private final ActivityResultLauncher<String> notifyPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                Runnable r = afterPermission;
                afterPermission = null;
                if (r != null) {
                    r.run();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Graph.init(this);
        Graph.recordOpen();
        Hello.onAppOpened();

        // 밝은 상태 표시줄
        if (android.os.Build.VERSION.SDK_INT >= 27) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        // 화면 틀: 내용 + 하단 탭
        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(Palette.BG);
        FrameLayout container = new FrameLayout(this);
        container.setId(R.id.container);
        root.addView(container, new LinearLayout.LayoutParams(Ui.MATCH, 0, 1f));
        nav = buildNav();
        root.addView(nav, Ui.lp(Ui.MATCH, Ui.WRAP));
        setContentView(root);

        // 시스템 바 / 키보드 여백
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            v.setPadding(sys.left, sys.top, sys.right, Math.max(sys.bottom, ime.bottom));
            updateNavVisibility();
            return WindowInsetsCompat.CONSUMED;
        });

        // 첫 화면 (하루 탭만 먼저, 나머지는 처음 열 때)
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            fm.beginTransaction()
                    .add(R.id.container, new DayFragment(), TAG_DAY)
                    .commitNow();
            switchTo(TAB_DAY);

            // 첫 실행 / 시작 방법 고르기 (업데이트 전부터 쓰던 사람도 한 번)
            if (!Graph.isOnboarded()) {
                push(new OnboardingFragment());
            } else if (Graph.auth().current().kind == com.naite.app.auth.AuthService.Kind.NONE) {
                push(new com.naite.app.ui.auth.WelcomeFragment());
            }
        }

        // 쌓인 화면 닫고 돌아오면 하루 탭 다시 그리기 (설정에서 바꾼 것 반영)
        fm.addOnBackStackChangedListener(() -> {
            updateNavVisibility();
            if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
                Fragment d = getSupportFragmentManager().findFragmentByTag(TAG_DAY);
                if (d instanceof DayFragment && !d.isHidden()) {
                    ((DayFragment) d).refreshNow();
                }
            }
        });

        // 다시 만들어졌을 때 (회전, 어두운 모드, 프로세스 복원): 보던 탭으로
        if (savedInstanceState != null) {
            int tab = savedInstanceState.getInt(KEY_TAB, TAB_DAY);
            nav.setSelectedItemId(tab);
            if (fm.getBackStackEntryCount() == 0) {
                switchTo(tab);
            }
        }

        // 하단 탭 누르기
        nav.setOnItemSelectedListener(item -> {
            switchTo(item.getItemId());
            return true;
        });
        updateNavVisibility();

        // 위젯 "하기"로 열렸을 때 (다시 만들어진 경우는 또 시작 안 함)
        if (savedInstanceState == null) {
            handleStartAction(getIntent());
        }

        // 시스템 뒤로: 쌓인 화면 → 한 걸음 단계 → 나이테 전환 → 하루 탭 → 앱 닫기
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (handleBack()) {
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
    }

    @Override
    protected void onStop() {
        super.onStop();

        // 앱 떠날 때 모아 둔 저장 바로 내보내기
        Graph.flush();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (nav != null) {
            outState.putInt(KEY_TAB, nav.getSelectedItemId());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleStartAction(intent);
    }

    // 위젯 미션 "하기"로 열렸으면 그 미션으로 (첫 실행 전이면 무시)
    private void handleStartAction(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_START_ACTION) || !Graph.isOnboarded()) {
            return;
        }

        // 화면 돌려도 다시 시작 안 하게 지우기
        long id = intent.getLongExtra(EXTRA_START_ACTION, -1);
        intent.removeExtra(EXTRA_START_ACTION);
        if (id <= 0) {
            return;
        }

        // 쌓인 화면 닫고 한 걸음 탭으로
        getSupportFragmentManager().popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Graph.quests().startDoing(id);
        startStepWithAction(id);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // 밤 넘겨 다시 열었을 때도 "연 날"로
        Graph.recordOpen();
        Hello.onAppOpened();

        // 날짜 바뀌었을 수 있으니 위젯도 다시
        com.naite.app.widget.MuulWidget.requestUpdate(this);
    }

    // 안부 알림 켤 때: Android 13부터 알림 권한 먼저 (결과 상관없이 then 실행)
    public void requestNotificationPermission(Runnable then) {
        if (Hello.permitted(this) || android.os.Build.VERSION.SDK_INT < 33) {
            then.run();
            return;
        }

        afterPermission = then;
        notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
    }

    private boolean handleBack() {
        FragmentManager fm = getSupportFragmentManager();

        // 쌓인 화면
        if (fm.getBackStackEntryCount() > 0) {
            Fragment top = fm.findFragmentById(R.id.container);
            if (top instanceof OnboardingFragment) {
                ((OnboardingFragment) top).back();
            } else if (top instanceof com.naite.app.ui.auth.WelcomeFragment) {
                ((com.naite.app.ui.auth.WelcomeFragment) top).chooseGuest();
            } else {
                fm.popBackStack();
            }
            return true;
        }

        // 한 걸음 탭 단계
        int tab = nav.getSelectedItemId();
        if (tab == TAB_STEP) {
            Fragment f = fm.findFragmentByTag(TAG_STEP);
            if (f instanceof StepFragment && ((StepFragment) f).handleBack()) {
                return true;
            }
        }

        // 나이테 탭 전환
        if (tab == TAB_RINGS) {
            Fragment f = fm.findFragmentByTag(TAG_RINGS);
            if (f instanceof RingsFragment && ((RingsFragment) f).handleBack()) {
                return true;
            }
        }

        // 하루 탭으로
        if (tab != TAB_DAY) {
            showTab(TAB_DAY);
            return true;
        }

        return false;
    }

    private BottomNavigationView buildNav() {
        BottomNavigationView n = new BottomNavigationView(this);

        // 탭 세 개
        Menu m = n.getMenu();
        m.add(Menu.NONE, TAB_STEP, 0, "한 걸음").setIcon(R.drawable.ic_tab_step);
        m.add(Menu.NONE, TAB_DAY, 1, "하루").setIcon(R.drawable.ic_tab_day);
        m.add(Menu.NONE, TAB_RINGS, 2, "나이테").setIcon(R.drawable.ic_tab_rings);

        // 모양
        n.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        n.setItemTextAppearanceInactive(R.style.TextAppearance_Naite_Nav);
        n.setItemTextAppearanceActive(R.style.TextAppearance_Naite_Nav_Active);
        ColorStateList tint = new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{Palette.ACCENT, Palette.TEXT_SUB});
        n.setItemIconTintList(tint);
        n.setItemTextColor(tint);
        n.setBackgroundColor(Palette.CARD);
        n.setItemActiveIndicatorColor(ColorStateList.valueOf(Palette.ACCENT_SOFT));
        n.setElevation(0);
        n.setSelectedItemId(TAB_DAY);

        return n;
    }

    private void updateNavVisibility() {
        // 쌓인 화면 있거나 키보드 떠 있으면 숨김
        boolean covered = getSupportFragmentManager().getBackStackEntryCount() > 0;
        nav.setVisibility(covered || imeVisible ? View.GONE : View.VISIBLE);
    }

    private void switchTo(int tab) {
        FragmentManager fm = getSupportFragmentManager();
        String tag = tab == TAB_STEP ? TAG_STEP : tab == TAB_RINGS ? TAG_RINGS : TAG_DAY;
        androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.tab_in, R.anim.tab_out);

        // 다른 탭 숨기기
        for (String t : new String[]{TAG_STEP, TAG_DAY, TAG_RINGS}) {
            Fragment f = fm.findFragmentByTag(t);
            if (f != null && !t.equals(tag)) {
                tx.hide(f);
            }
        }

        // 고른 탭 보이기 (없으면 만들기, 탭은 쌓인 화면 없을 때만 바뀜)
        Fragment target = fm.findFragmentByTag(tag);
        if (target == null) {
            target = tab == TAB_STEP ? new StepFragment() : tab == TAB_RINGS ? new RingsFragment() : new DayFragment();
            tx.add(R.id.container, target, tag);
        } else {
            tx.show(target);
        }

        tx.commitNow();
    }

    // 다른 탭으로 (하단 탭 표시도 같이)
    public void showTab(int tab) {
        if (nav.getSelectedItemId() == tab) {
            switchTo(tab);
        } else {
            nav.setSelectedItemId(tab);
        }
    }

    private boolean heavy;

    // 무거운 날 화면(버티기·파도): 상태 표시줄과 하단 탭까지 어둡고 조용하게
    public void setHeavy(boolean on) {
        if (heavy == on) {
            return;
        }
        heavy = on;

        // 바탕
        View root = findViewById(android.R.id.content);
        ((View) nav.getParent()).setBackgroundColor(on ? Palette.HEAVY_BG : Palette.BG);
        nav.setBackgroundColor(on ? Palette.HEAVY_BG : Palette.CARD);

        // 하단 탭 색
        int sel = on ? Palette.HEAVY_TEXT : Palette.ACCENT;
        int off = on ? Palette.withAlpha(Palette.HEAVY_TEXT, 0.55f) : Palette.TEXT_SUB;
        ColorStateList tint = new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{sel, off});
        nav.setItemIconTintList(tint);
        nav.setItemTextColor(tint);
        nav.setItemActiveIndicatorColor(ColorStateList.valueOf(on ? Palette.withAlpha(Palette.HEAVY_TEXT, 0.12f) : Palette.ACCENT_SOFT));

        // 시스템 바
        getWindow().setNavigationBarColor(on ? Palette.HEAVY_BG : Palette.CARD);
        int flags = on ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | (android.os.Build.VERSION.SDK_INT >= 27 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
        getWindow().getDecorView().setSystemUiVisibility(flags);

        if (root != null) {
            root.invalidate();
        }
    }

    // 하루 탭 "달력 보기": 나이테 탭 이번 달 달력으로
    public void showMonth() {
        showTab(TAB_RINGS);
        Fragment f = getSupportFragmentManager().findFragmentByTag(TAG_RINGS);
        if (f instanceof RingsFragment) {
            ((RingsFragment) f).showThisMonth();
        }
    }

    // 월말 요약 "숲 보러 가기"
    public void showForest() {
        showTab(TAB_RINGS);
        Fragment f = getSupportFragmentManager().findFragmentByTag(TAG_RINGS);
        if (f instanceof RingsFragment) {
            ((RingsFragment) f).showForest();
        }
    }

    // 탭 위에 화면 쌓기 (설정, 내 버팀목 등)
    public void push(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .add(R.id.container, fragment)
                .addToBackStack(null)
                .commit();
    }

    public void pop() {
        getSupportFragmentManager().popBackStack();
    }

    // 함께 숲 "도움이 됐던 한 걸음"에서 바로 하기 화면으로
    public void startStepWithAction(long actionId) {
        showTab(TAB_STEP);
        Fragment f = getSupportFragmentManager().findFragmentByTag(TAG_STEP);
        if (f instanceof StepFragment) {
            ((StepFragment) f).startWithAction(actionId);
        }
    }
}
