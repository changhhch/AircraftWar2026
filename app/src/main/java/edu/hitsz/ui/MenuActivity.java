package edu.hitsz.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.R;
import edu.hitsz.audio.AudioManager;

/**
 * 主菜单 Activity：难度选择 + 音乐开关 + 联机对战入口。
 *
 * <p>对应 Swing 版 {@code StartMenu}。单机模式：选择难度后通过 Intent 携带难度名
 * 启动 {@link GameActivity}。联机模式（实验5）：输入服务器地址后启动联机对战。</p>
 *
 * @author hitsz
 */
public class MenuActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        CheckBox cbMusic = findViewById(R.id.cbMusic);
        cbMusic.setChecked(!AudioManager.isMuted());
        // 实验三：先更新音乐开关状态，之后进入游戏时由音频管理器读取。
        cbMusic.setOnCheckedChangeListener((buttonView, isChecked) ->
                AudioManager.setMuted(!isChecked));

        Button btnEasy = findViewById(R.id.btnEasy);
        Button btnNormal = findViewById(R.id.btnNormal);
        Button btnHard = findViewById(R.id.btnHard);
        Button btnOnline = findViewById(R.id.btnOnline);

        btnEasy.setOnClickListener(v -> startGame("EASY", false, null));
        btnNormal.setOnClickListener(v -> startGame("NORMAL", false, null));
        btnHard.setOnClickListener(v -> startGame("HARD", false, null));
        btnOnline.setOnClickListener(v -> showOnlineDialog());
    }

    /**
     * 单机 / 联机统一启动入口。
     *
     * @param difficulty 难度 EASY/NORMAL/HARD
     * @param online     是否联机
     * @param host       联机服务器地址（online=true 时必填）
     */
    private void startGame(String difficulty, boolean online, String host) {
        Intent intent = new Intent(this, GameActivity.class);
        // 游戏页根据 Intent 中的难度选择对应子类，联机时额外传服务器地址。
        intent.putExtra("difficulty", difficulty);
        intent.putExtra("online", online);
        if (host != null) {
            intent.putExtra("host", host);
        }
        startActivity(intent);
    }

    /**
     * 联机对战：先输入服务器地址，再选择难度。
     */
    private void showOnlineDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.enter_host);
        // 模拟器默认填本机回环地址，方便测试
        input.setText("10.0.2.2");

        new AlertDialog.Builder(this)
                .setTitle(R.string.online_mode)
                .setView(input)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    String host = input.getText().toString().trim();
                    if (host.isEmpty()) {
                        Toast.makeText(this, R.string.enter_host, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    showOnlineDifficultyDialog(host);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * 选择联机难度。
     */
    private void showOnlineDifficultyDialog(String host) {
        String[] items = {getString(R.string.easy), getString(R.string.normal), getString(R.string.hard)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.select_difficulty_online)
                .setItems(items, (dialog, which) -> {
                    String diff = which == 0 ? "EASY" : which == 1 ? "NORMAL" : "HARD";
                    startGame(diff, true, host);
                })
                .show();
    }
}
