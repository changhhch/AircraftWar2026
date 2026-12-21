package edu.hitsz.dao;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 云排行榜客户端（实验5 必做的"另一项网络功能"）。
 *
 * <p>通过 HTTP 与 {@code CloudRankServer} 交互：</p>
 * <ul>
 *   <li>{@link #upload(String, int, String)} —— 上传得分到云端</li>
 *   <li>{@link #fetch(String)} —— 拉取云端排行榜</li>
 * </ul>
 *
 * <p>所有网络请求必须在子线程调用（Android 主线程禁止网络 IO）。
 * 调用方自行处理回调，本类只负责同步收发。</p>
 *
 * @author hitsz
 */
public class CloudRankClient {

    private static final String TAG = "CloudRankClient";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private final String baseUrl;

    public CloudRankClient(String host) {
        this.baseUrl = "http://" + host + ":8080";
        this.client = new OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build();
    }

    /**
     * 上传一条得分记录到云端。必须在子线程调用。
     *
     * @return 是否成功
     */
    // HTTP 请求是同步的，由游戏页在后台线程调用，避免阻塞结算界面。
    public boolean upload(String name, int score, String difficulty) {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        body.addProperty("score", score);
        body.addProperty("difficulty", difficulty);
        RequestBody rb = RequestBody.create(body.toString(), JSON);
        Request request = new Request.Builder()
                .url(baseUrl + "/rank/upload")
                .post(rb)
                .build();
        try (Response response = client.newCall(request).execute()) {
            return response.isSuccessful();
        } catch (IOException e) {
            Log.w(TAG, "upload 失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 拉取指定难度的云端排行榜。必须在子线程调用。
     *
     * @return 记录列表（每项含 name/score/time）；失败返回空列表
     */
    public List<PlayerRecord> fetch(String difficulty) {
        Request request = new Request.Builder()
                .url(baseUrl + "/rank/list?difficulty=" + difficulty)
                .get()
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return new ArrayList<>();
            }
            String json = response.body().string();
            Type type = new TypeToken<List<JsonObject>>() {}.getType();
            List<JsonObject> arr = gson.fromJson(json, type);
            List<PlayerRecord> records = new ArrayList<>();
            if (arr == null) return records;
            for (JsonObject o : arr) {
                String name = o.has("name") ? o.get("name").getAsString() : "Player";
                int score = o.has("score") ? o.get("score").getAsInt() : 0;
                records.add(new PlayerRecord(name, score));
            }
            return records;
        } catch (Exception e) {
            Log.w(TAG, "fetch 失败: " + e.getMessage());
            return new ArrayList<>();
        }
    }
}
