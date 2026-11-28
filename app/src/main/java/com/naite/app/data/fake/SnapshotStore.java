// app/src/main/java/com/naite/app/data/fake/SnapshotStore.java
package com.naite.app.data.fake;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// 목업 저장소를 앱 안 파일(files/records.json)에 저장 (Room으로 바꾸면 지움)
// 바뀌면 0.4초 모았다가 한 번 씀. JSON 만들기는 메인 스레드, 파일 쓰기는 뒤에서
public final class SnapshotStore {
    private static final String TAG = "SnapshotStore";
    private static final String FILE = "records.json";

    private final File file;
    private final InMemoryRecordRepository repo;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Runnable saveNow = this::saveNow;

    public SnapshotStore(Context context, InMemoryRecordRepository repo) {
        this.file = new File(context.getFilesDir(), FILE);
        this.repo = repo;
    }

    // 저장된 기록 있으면 읽고 true
    public boolean load() {
        if (!file.exists()) {
            return false;
        }

        try {
            // 파일 읽기
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);

            // 저장소에 넣기 (알림 없이)
            repo.setSilent(true);
            repo.loadJson(new JSONObject(text));
            repo.setSilent(false);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "기록 파일을 읽지 못했어요. 목업 기록으로 새로 시작해요", e);
            return false;
        }
    }

    // 기록 바뀔 때마다 부름
    public void scheduleSave() {
        main.removeCallbacks(saveNow);
        main.postDelayed(saveNow, 400);
    }

    public void saveNow() {
        String text = snapshot();
        if (text != null) {
            io.execute(() -> write(text));
        }
    }

    // 바로 쓰고 끝날 때까지 기다림 (위젯처럼 프로세스가 곧 끝날 수 있을 때)
    public void saveBlocking() {
        String text = snapshot();
        if (text == null) {
            return;
        }

        try {
            // 앞서 맡긴 쓰기 끝난 뒤 순서대로
            io.submit(() -> write(text)).get();
        } catch (Exception e) {
            Log.w(TAG, "기록을 저장하지 못했어요", e);
        }
    }

    private String snapshot() {
        main.removeCallbacks(saveNow);
        try {
            return repo.toJson().toString();
        } catch (Exception e) {
            Log.w(TAG, "기록을 저장하지 못했어요", e);
            return null;
        }
    }

    private void write(String text) {
        // 임시 파일에 쓰기
        File tmp = new File(file.getParentFile(), FILE + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (Exception e) {
            Log.w(TAG, "기록을 저장하지 못했어요", e);
            return;
        }

        // 원래 파일로 바꾸기
        if (!tmp.renameTo(file)) {
            file.delete();
            tmp.renameTo(file);
        }
    }

    public void delete() {
        main.removeCallbacks(saveNow);
        file.delete();
    }
}
