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
 * 主菜单 Activity：难度选择 + 音乐开关。
 *
 * <p>对应 Swing 版 {@code StartMenu}。单机模式：选择难度后通过 Intent 携带难度名
 * 启动 {@link GameActivity}。</p>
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

        btnEasy.setOnClickListener(v -> startGame("EASY"));
        btnNormal.setOnClickListener(v -> startGame("NORMAL"));
        btnHard.setOnClickListener(v -> startGame("HARD"));
    }

    private void startGame(String difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("difficulty", difficulty);
        startActivity(intent);
    }
}
