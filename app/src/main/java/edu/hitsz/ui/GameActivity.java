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

import androidx.appcompat.app.AppCompatActivity;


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
 *
 * @author hitsz
 */
public class GameActivity extends AppCompatActivity {

    private static final int MSG_GAME_OVER = 1;
    private BaseGame game;
    private String difficulty;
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

        // 游戏结束时由 BaseGame 回调，转发到 Handler
        game.setOnGameOverListener(score1 -> {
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

    }

    /**
     * 游戏结束处理：弹框输入姓名 → 写入排行榜 → 跳转排行榜页。
     */
    private void onGameOver(int score) {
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
        handler.removeCallbacksAndMessages(null);
        if (game != null) {
            game.releaseAudio();
        }
    }
}
