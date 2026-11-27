// app/src/main/java/com/naite/app/data/seed/ActionSeeder.java
package com.naite.app.data.seed;

import android.content.Context;

import com.naite.app.data.model.Action;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// assets/actions_seed.json 행동 읽기
public final class ActionSeeder {
    public static final String ASSET = "actions_seed.json";

    private ActionSeeder() {}

    public static List<Action> load(Context context) {
        try (InputStream in = context.getAssets().open(ASSET)) {
            // 파일 전부 읽기
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }

            return parse(new String(out.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException | JSONException e) {
            throw new IllegalStateException("행동 시드를 읽지 못했어요", e);
        }
    }

    static List<Action> parse(String json) throws JSONException {
        JSONArray arr = new JSONObject(json).getJSONArray("actions");
        List<Action> list = new ArrayList<>(arr.length());

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);

            // times (JSON 배열)
            JSONArray t = o.getJSONArray("times");
            Set<String> times = new HashSet<>();
            for (int j = 0; j < t.length(); j++) {
                times.add(t.getString(j));
            }

            list.add(new Action(
                    o.getLong("id"),
                    o.getString("text"),
                    o.getInt("level"),
                    o.getInt("minutes"),
                    o.getString("category"),
                    times,
                    o.getString("place"),
                    false
            ));
        }

        return list;
    }
}
