package edu.hitsz.server;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 云排行榜服务端（实验5 必做的"另一项网络功能"）。
 *
 * <p>用 JDK 内置 {@link HttpServer} 提供两个 HTTP 接口：</p>
 * <ul>
 *   <li>{@code POST /rank/upload} —— 上传一条得分记录（JSON: {name,score,difficulty}）</li>
 *   <li>{@code GET  /rank/list?difficulty=EASY} —— 查询指定难度的排行榜（返回 JSON 数组）</li>
 * </ul>
 *
 * <p>存储在内存中（演示用）；正式部署可换成数据库。可独立运行，
 * 也可由 {@link GameServer} 的 main 一并启动。</p>
 *
 * <p>运行：{@code java -cp gson.jar edu.hitsz.server.CloudRankServer}，监听 8080。</p>
 *
 * @author hitsz
 */
public class CloudRankServer {

    private static final int PORT = 8080;
    private static final Gson GSON = new Gson();
    private static final List<Map<String, Object>> STORE = new CopyOnWriteArrayList<>();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/rank/upload", new UploadHandler());
        server.createContext("/rank/list", new ListHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("CloudRankServer 启动，监听端口 " + PORT);
    }

    /** 上传得分记录 */
    static class UploadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, 0);
                exchange.close();
                return;
            }
            InputStream is = exchange.getRequestBody();
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            Type type = new TypeToken<Map<String, Object>>() {}.getType();
            Map<String, Object> record = GSON.fromJson(body, type);
            record.putIfAbsent("time", java.time.LocalDateTime.now().toString());
            STORE.add(record);
            System.out.println("上传记录: " + record);
            byte[] resp = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        }
    }

    /** 查询排行榜 */
    static class ListHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String difficulty = "EASY";
            if (query != null) {
                for (String kv : query.split("&")) {
                    String[] p = kv.split("=");
                    if (p.length == 2 && p[0].equals("difficulty")) {
                        difficulty = p[1];
                    }
                }
            }
            final String diff = difficulty;
            List<Map<String, Object>> filtered = new ArrayList<>();
            for (Map<String, Object> r : STORE) {
                if (diff.equalsIgnoreCase(String.valueOf(r.get("difficulty")))) {
                    filtered.add(r);
                }
            }
            // 先按请求的难度筛选，再对该难度的成绩降序排列。
            filtered.sort(Comparator.comparingInt(r -> -toInt(r.get("score"))));
            byte[] resp = GSON.toJson(filtered).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        }
    }

    private static int toInt(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).intValue();
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return 0; }
    }
}
