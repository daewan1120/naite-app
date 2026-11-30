// app/src/main/java/com/naite/app/auth/AuthService.java
package com.naite.app.auth;

// 로그인 (지금은 LocalAuth 목업, 나중에 Supabase Auth 구글 OAuth)
// 게스트가 기본. 기록은 이 폰 안에만 (로그인해도 그대로 폰에)
public interface AuthService {

    enum Kind { NONE, GUEST, GOOGLE }

    final class Account {
        public final Kind kind;

        // 구글이면 이메일, 게스트면 null
        public final String email;
        public final String displayName;

        public Account(Kind kind, String email, String displayName) {
            this.kind = kind;
            this.email = email;
            this.displayName = displayName;
        }

        public boolean isGuest() {
            return kind == Kind.GUEST;
        }
    }

    interface Callback {
        void onResult(Account account, String error);
    }

    // 아직 안 골랐으면 kind == NONE
    Account current();

    void continueAsGuest();

    // 구글 로그인 (실패하면 error에 보여줄 한 줄)
    void signInWithGoogle(Callback cb);

    // 로그아웃 → 게스트로 (폰 기록은 안 지움)
    void signOut();

    // 실제 계정 서버 붙어 있는지 (목업이면 false)
    boolean isReal();
}
