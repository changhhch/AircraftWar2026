package edu.hitsz.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Insets;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.InputType;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import edu.hitsz.R;
import edu.hitsz.application.BaseGame;
import edu.hitsz.application.EasyGame;
import edu.hitsz.application.HardGame;
import edu.hitsz.application.NormalGame;
import edu.hitsz.dao.PlayerRecord;
import edu.hitsz.dao.RecordDaoImpl;

/**
 * 游戏 Activity：按用户选择的难度装载对应 {@link BaseGame} 子类。
 *
 * <p>对应 Swing 版 {@code GameFrame} 的游戏卡片。游戏结束（子线程检测到英雄机血量归零）
 * 通过 {@link Handler} 切回主线程，弹出对话框输入玩家姓名，写入排行榜后跳转
 * {@link RankActivity}。</p>
 *
 * <p>联机模式（实验5）：若 Intent 带 {@code online=true}，启动子线程连接服务端，
 * 实时同步双方得分到 HUD。</p>
 *
 * @author hitsz
 */
public class GameActivity extends AppCompatActivity {

    private static final int MSG_GAME_OVER = 1;
    private static final int MSG_PEER_SCORE = 2;
    private static final int MSG_ONLINE_INFO = 3;
    private static final int MSG_ONLINE_RESULT = 4;

    private BaseGame game;
    private String difficulty;
    private TextView peerScoreView;
    private final BlockingQueue<String> onlineMessages = new LinkedBlockingQueue<>();
    private Socket onlineSocket;
    private Thread onlineThread;

    /** 主线程 Handler：接收游戏子线程的消息，切换到主线程更新 UI */
    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            // Activity 已销毁时不再处理 UI 消息，避免 BadTokenException
            if (isFinishing() || isDestroyed()) {
                return;
            }
            switch (msg.what) {
                case MSG_GAME_OVER:
                    int score = (Integer) msg.obj;
                    onGameOver(score);
                    break;
                case MSG_PEER_SCORE:
                    peerScoreView.setText(getString(R.string.online_peer_score, (int) msg.obj));
                    break;
                case MSG_ONLINE_INFO:
                    // 联机状态提示（如"等待对手"）
                    Toast.makeText(GameActivity.this, (String) msg.obj, Toast.LENGTH_SHORT).show();
                    break;
                case MSG_ONLINE_RESULT:
                    // 联机结算：msg.obj = "本方分数:对手分数:结果"
                    showOnlineResult((String) msg.obj);
                    break;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        setContentView(R.layout.activity_game);

        difficulty = getIntent().getStringExtra("difficulty");
        if (difficulty == null) {
            difficulty = "EASY";
        }

        // 按难度实例化对应子类（模板方法模式 - Client 选择 ConcreteClass）
        switch (difficulty.toUpperCase()) {
            case "HARD":
                game = new HardGame(this);
                break;
            case "NORMAL":
                game = new NormalGame(this);
                break;
            default:
                game = new EasyGame(this);
                break;
        }

        boolean online = getIntent().getBooleanExtra("online", false);
        if (online) {
            // 等服务端凑齐两名玩家并发出 START，再启动游戏循环。
            game.waitForOpponent();
            game.setOnScoreChangedListener(score -> onlineMessages.add("SCORE:" + score));
            peerScoreView = findViewById(R.id.tvPeerScore);
            peerScoreView.setText(getString(R.string.online_peer_score, 0));
            peerScoreView.setVisibility(android.view.View.VISIBLE);
        }

        // 游戏结束时由 BaseGame 回调，转发到 Handler
        game.setOnGameOverListener(score1 -> {
            if (online) {
                onlineMessages.add("GAMEOVER:" + score1);
            }
            Message m = Message.obtain();
            m.what = MSG_GAME_OVER;
            m.obj = score1;
            handler.sendMessage(m);
        });

        // 将 SurfaceView 加入布局
        FrameLayout container = findViewById(R.id.gameContainer);
        container.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safeArea = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });
        // 把游戏画布放到容器底层，让右上角的对手分数覆盖在画布上。
        container.addView(game, 0);
        container.requestApplyInsets();

        // 实验5 联机模式
        if (online) {
            startOnlineClient();
        }
    }

    /**
     * 游戏结束处理：弹框输入姓名 → 写入排行榜 → 跳转排行榜页。
     * 联机模式下不弹此框（结算由 showOnlineResult 处理），只静默写入榜单。
     */
    private void onGameOver(int score) {
        boolean online = getIntent().getBooleanExtra("online", false);
        if (online) {
            // 联机模式：静默写入本地榜+云端，等待服务端 RESULT 弹结算框
            writeRecord("Player", score);
            return;
        }
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.enter_name);

        new AlertDialog.Builder(this)
                .setTitle(R.string.game_over)
                .setMessage(getString(R.string.your_score, score))
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("确定", (DialogInterface dialog, int which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "Player";
                    }
                    writeRecord(name, score);

                    Intent intent = new Intent(this, RankActivity.class);
                    intent.putExtra("difficulty", difficulty);
                    intent.putExtra("host", getIntent().getStringExtra("host"));
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    /**
     * 写入本地排行榜（SQLite）并异步上传云端。
     */
    private void writeRecord(String name, int score) {
        RecordDaoImpl dao = new RecordDaoImpl(this, difficulty);
        dao.addRecord(new PlayerRecord(name, score));
        dao.printRanking();

        // 实验5：同步上传到云排行榜（另一项网络功能，子线程，不阻塞）
        final String playerName = name;
        final String host = getIntent().getStringExtra("host");
        new Thread(() -> {
            String h = host != null ? host : "10.0.2.2";
            edu.hitsz.dao.CloudRankClient cloud = new edu.hitsz.dao.CloudRankClient(h);
            cloud.upload(playerName, score, difficulty);
        }).start();
    }

    // ===========================================================
    // 实验5：联机对战客户端
    // ===========================================================

    /** 实验五：后台线程连接对战服务，按队列顺序发送比分和结束消息。 */
    private void startOnlineClient() {
        final String host = getIntent().getStringExtra("host");
        if (host == null || host.isEmpty()) {
            Toast.makeText(this, "未配置服务器地址", Toast.LENGTH_SHORT).show();
            return;
        }
        sendInfo(getString(R.string.online_waiting));
        onlineSocket = new Socket();
        Socket socket = onlineSocket;
        onlineThread = new Thread(() -> {
            try (Socket connection = socket) {
                connection.connect(new InetSocketAddress(host, 8888), 3000);
                connection.setTcpNoDelay(true);
                BufferedReader input = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));
                PrintWriter output = new PrintWriter(connection.getOutputStream(), true);
                Thread sender = Thread.currentThread();
                Thread receiver = new Thread(() -> {
                    try {
                        receiveOnlineMessages(input);
                    } catch (IOException | NumberFormatException e) {
                        if (!connection.isClosed()) {
                            sendInfo("联机连接中断");
                        }
                    } finally {
                        sender.interrupt();
                    }
                }, "online-receiver");
                receiver.start();
                while (!Thread.currentThread().isInterrupted()) {
                    // 队列为空时阻塞，不轮询。游戏线程只投递消息，不等待网络。
                    String message = onlineMessages.take();
                    output.println(message);
                    if (output.checkError()) {
                        throw new IOException("比分发送失败");
                    }
                    if (message.startsWith("GAMEOVER:")) {
                        // 本方结束后仍接收对手的比分，直到服务端发来最终结果。
                        receiver.join();
                        break;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                if (!Thread.currentThread().isInterrupted()) {
                    sendInfo("联机失败: " + e.getMessage());
                }
            }
        }, "online-client");
        onlineThread.start();
    }

    /** 接收端解析逐行协议，使用主线程 Handler 更新对手比分和结算界面。 */
    private void receiveOnlineMessages(BufferedReader input) throws IOException {
        String line;
        while ((line = input.readLine()) != null) {
            if (line.equals("START")) {
                handler.post(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        game.startOnlineGame();
                        sendInfo("对手已连接，开始对战！");
                    }
                });
            } else if (line.startsWith("PEER:")) {
                int peerScore = Integer.parseInt(line.substring("PEER:".length()));
                handler.obtainMessage(MSG_PEER_SCORE, peerScore).sendToTarget();
            } else if (line.startsWith("RESULT:")) {
                String[] scores = line.substring("RESULT:".length()).split(":");
                if (scores.length == 2) {
                    int mine = Integer.parseInt(scores[0]);
                    int peer = Integer.parseInt(scores[1]);
                    int resultId = mine > peer ? R.string.online_win
                            : mine < peer ? R.string.online_lose : R.string.online_draw;
                    handler.obtainMessage(MSG_ONLINE_RESULT,
                            mine + ":" + peer + ":" + getString(resultId)).sendToTarget();
                }
                return;
            }
        }
    }

    private void sendInfo(String info) {
        Message m = Message.obtain();
        m.what = MSG_ONLINE_INFO;
        m.obj = info;
        handler.sendMessage(m);
    }

    /**
     * 联机结算对话框。
     *
     * @param data "本方分数:对手分数:结果"
     */
    private void showOnlineResult(String data) {
        String[] parts = data.split(":");
        if (parts.length != 3) {
            return;
        }
        int mine = Integer.parseInt(parts[0]);
        int peer = Integer.parseInt(parts[1]);
        String result = parts[2];
        new AlertDialog.Builder(this)
                .setTitle(R.string.online_result)
                .setMessage(getString(R.string.online_final_score, mine, peer, result))
                .setCancelable(false)
                .setPositiveButton(R.string.confirm, (d, w) -> {
                    Intent intent = new Intent(this, RankActivity.class);
                    intent.putExtra("difficulty", difficulty);
                    intent.putExtra("host", getIntent().getStringExtra("host"));
                    startActivity(intent);
                    finish();
                })
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (game != null) {
            game.pauseAudio();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (game != null) {
            game.resumeAudio();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 退出页面时同时唤醒发送线程并关闭 Socket，让阻塞读也能退出。
        if (onlineThread != null) {
            onlineThread.interrupt();
        }
        if (onlineSocket != null) {
            try {
                onlineSocket.close();
            } catch (IOException ignored) {
                // 连接已退出。
            }
        }
        handler.removeCallbacksAndMessages(null);
        if (game != null) {
            game.releaseAudio();
        }
    }
}
