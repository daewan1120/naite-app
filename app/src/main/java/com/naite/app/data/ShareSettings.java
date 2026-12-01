// app/src/main/java/com/naite/app/data/ShareSettings.java
package com.naite.app.data;

import android.content.SharedPreferences;

import com.naite.app.domain.AnonName;

import java.security.SecureRandom;

// 함께 숲에 내 나무 심기 (동의 기반, 기본 꺼짐)
// 보냄: 이번 달 나이테 색·두께, 나무 모양, 익명 이름 / 안 보냄: 글, 감정, 한 걸음 이름, 계정
// 지금은 서버 전이라 이 폰에서 미리보기만 (Supabase 붙이면 켰을 때만 올리고 끄면 지움)
public class ShareSettings {
    private static final String K_ON = "share_on";
    private static final String K_WATER = "share_water";
    private static final String K_AGE = "share_age_ok";
    private static final String K_ID = "share_id";
    private static final String K_MISSIONS = "share_missions";
    private static final String K_HIDDEN = "share_hidden_notes";

    private final SharedPreferences prefs;

    public ShareSettings(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public boolean isSharing() {
        return prefs.getBoolean(K_ON, false);
    }

    public boolean receivesWater() {
        return prefs.getBoolean(K_WATER, true);
    }

    // 내가 한 미션 이름도 보여줄지 (기본 켜짐)
    public boolean sharesMissions() {
        return prefs.getBoolean(K_MISSIONS, true);
    }

    public void setSharesMissions(boolean on) {
        prefs.edit().putBoolean(K_MISSIONS, on).apply();
    }

    // 신고하거나 숨긴 다른 사람의 한마디
    public java.util.Set<String> hiddenNotes() {
        return new java.util.HashSet<>(prefs.getStringSet(K_HIDDEN, new java.util.HashSet<>()));
    }

    public void hideNote(String key) {
        java.util.Set<String> s = hiddenNotes();
        s.add(key);
        prefs.edit().putStringSet(K_HIDDEN, s).apply();
    }

    public boolean ageConfirmed() {
        return prefs.getBoolean(K_AGE, false);
    }

    public void start(boolean receiveWater) {
        prefs.edit()
                .putBoolean(K_ON, true)
                .putBoolean(K_WATER, receiveWater)
                .putBoolean(K_AGE, true)
                .apply();
    }

    public void stop() {
        prefs.edit().putBoolean(K_ON, false).apply();
    }

    // 이 기기 익명 이름 (처음 부를 때 무작위 번호 만듦)
    public String anonName() {
        long id = prefs.getLong(K_ID, 0);

        // 번호 없으면 새로 만들기
        if (id == 0) {
            id = new SecureRandom().nextLong();
            if (id == 0) {
                id = 1;
            }
            prefs.edit().putLong(K_ID, id).apply();
        }

        return AnonName.of(id);
    }

    // 익명 이름 새로 받기
    public void renewName() {
        prefs.edit().remove(K_ID).apply();
    }
}
