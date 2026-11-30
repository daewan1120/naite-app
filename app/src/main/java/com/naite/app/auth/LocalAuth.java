// app/src/main/java/com/naite/app/auth/LocalAuth.java
package com.naite.app.auth;

import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

// 목업 로그인 (게스트는 진짜, 구글은 흐름만 확인하는 목업)
// Supabase 붙이면 signInWithGoogle만 Credential Manager + signInWithIdToken으로 교체
public class LocalAuth implements AuthService {
    private static final String K_KIND = "auth_kind";
    private static final String K_EMAIL = "auth_email";
    private static final String K_NAME = "auth_name";

    private final SharedPreferences prefs;

    public LocalAuth(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    @Override
    public Account current() {
        // 저장된 종류 (망가졌으면 NONE)
        Kind kind;
        try {
            kind = Kind.valueOf(prefs.getString(K_KIND, Kind.NONE.name()));
        } catch (IllegalArgumentException e) {
            kind = Kind.NONE;
        }

        return new Account(kind, prefs.getString(K_EMAIL, null), prefs.getString(K_NAME, null));
    }

    @Override
    public void continueAsGuest() {
        prefs.edit()
                .putString(K_KIND, Kind.GUEST.name())
                .remove(K_EMAIL)
                .remove(K_NAME)
                .apply();
    }

    @Override
    public void signInWithGoogle(Callback cb) {
        // 목업: 구글 창 대신 잠깐 기다렸다가 예시 계정으로 연결
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            prefs.edit()
                    .putString(K_KIND, Kind.GOOGLE.name())
                    .putString(K_EMAIL, "muul.test@gmail.com")
                    .putString(K_NAME, "무울 사용자")
                    .apply();
            cb.onResult(current(), null);
        }, 700);
    }

    @Override
    public void signOut() {
        continueAsGuest();
    }

    @Override
    public boolean isReal() {
        return false;
    }
}
