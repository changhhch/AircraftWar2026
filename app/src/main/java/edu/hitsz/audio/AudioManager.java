package edu.hitsz.audio;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.IBinder;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;

/**
 * 音频统一管理类（Android 版）。
 *
 * <p>设计意图：把底层音频播放细节封装在此，仅向游戏主类暴露简洁的高层 API
 * （如 {@link #startBgm()}、{@link #playBulletHit()}），降低 Game 类与音频实现的耦合。</p>
 *
 * <p>实现（实验3）：</p>
 * <ul>
 *   <li>BGM（循环）：由 {@link MusicService}（Android Service）后台播放，
 *       满足实验三 Service 知识点。普通BGM与BossBGM两路独立，Boss出现时暂停普通BGM。</li>
 *   <li>短促音效：{@link SoundPool}。</li>
 *   <li>音频文件放 {@code res/raw/}。</li>
 * </ul>
 *
 * @author hitsz
 */
public class AudioManager {

    private static final String TAG = "AudioManager";

    private final Map<Integer, Integer> soundMap = new HashMap<>();
    private static final int SID_BULLET_HIT = 1;
    private static final int SID_BOMB_EXPLOSION = 2;
    private static final int SID_GET_SUPPLY = 3;
    private static final int SID_GAME_OVER = 4;

    private final Context context;
    private final SoundPool soundPool;
    private MusicService musicService;
    private boolean serviceBound = false;
    /** 绑定完成前若已请求播放 BGM，则置 true，绑定后补播 */
    private boolean pendingBgm = false;

    /** 是否静音（由主菜单音乐开关控制） */
    private static boolean muted = false;

    /** 绑定 MusicService */
    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            serviceBound = true;
            musicService.setMuted(muted);
            // 绑定前若已请求播放，补播
            if (pendingBgm) {
                pendingBgm = false;
                musicService.playBgm();
            }
            Log.i(TAG, "MusicService 已绑定");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            musicService = null;
            serviceBound = false;
        }
    };

    public AudioManager(Context context) {
        this.context = context.getApplicationContext();
        // blank final 必须在构造函数体内赋值（不能委托给方法）
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        // 实验三：短音效预加载进 SoundPool，避免命中等事件发生时才读取资源。
        this.soundPool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build();
        soundMap.put(SID_BULLET_HIT, soundPool.load(this.context, R.raw.bullet_hit, 1));
        soundMap.put(SID_BOMB_EXPLOSION, soundPool.load(this.context, R.raw.bomb_explosion, 1));
        soundMap.put(SID_GET_SUPPLY, soundPool.load(this.context, R.raw.get_supply, 1));
        soundMap.put(SID_GAME_OVER, soundPool.load(this.context, R.raw.game_over, 1));
        bindMusicService();
    }

    private void bindMusicService() {
        Intent intent = new Intent(context, MusicService.class);
        context.startService(intent);
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
    }

    public static void setMuted(boolean muted) {
        AudioManager.muted = muted;
    }

    public static boolean isMuted() {
        return muted;
    }

    // -----------------------------------------------------------
    // 背景音乐（委托 MusicService，循环 + 可停止）
    // -----------------------------------------------------------

    public void startBgm() {
        if (!serviceBound || musicService == null) {
            // 绑定未完成，标记待播，onServiceConnected 时补播
            pendingBgm = true;
            return;
        }
        musicService.setMuted(muted);
        musicService.playBgm();
    }

    public void stopBgm() {
        if (serviceBound && musicService != null) {
            musicService.stopMusic();
        }
    }

    public void startBossBgm() {
        if (serviceBound && musicService != null) {
            musicService.playBossBgm();
        }
    }

    public void stopBossBgm() {
        if (serviceBound && musicService != null) {
            musicService.stopBossBgm();
        }
    }

    // -----------------------------------------------------------
    // 一次性音效（SoundPool）
    // -----------------------------------------------------------

    public void playBulletHit() {
        playSound(SID_BULLET_HIT);
    }

    public void playBombExplosion() {
        playSound(SID_BOMB_EXPLOSION);
    }

    public void playGetSupply() {
        playSound(SID_GET_SUPPLY);
    }

    public void playGameOver() {
        playSound(SID_GAME_OVER);
    }

    private void playSound(int sid) {
        if (muted || soundPool == null) {
            return;
        }
        Integer soundId = soundMap.get(sid);
        if (soundId != null) {
            soundPool.play(soundId, 1f, 1f, 0, 0, 1f);
        }
    }

    /**
     * 游戏结束统一处理：停止所有循环音频，播一次 game over 音效。
     */
    public void onGameOver() {
        stopBgm();
        stopBossBgm();
        playGameOver();
    }

    /**
     * 暂停所有音频（Activity onPause 调用）。
     */
    public void pause() {
        stopBgm();
    }

    /**
     * 恢复 BGM（Activity onResume 调用，仅当游戏未结束）。
     */
    public void resume() {
        if (serviceBound && musicService != null) {
            musicService.playBgm();
        } else {
            pendingBgm = true;
        }
    }

    /**
     * 释放音频资源并停止 Service（Activity onDestroy 调用）。
     */
    public void release() {
        stopBgm();
        if (serviceBound) {
            try {
                context.unbindService(connection);
            } catch (Exception e) {
                Log.w(TAG, "unbindService: " + e.getMessage());
            }
            serviceBound = false;
        }
        // 停止 START_STICKY 的 Service，避免后台常驻
        try {
            context.stopService(new Intent(context, MusicService.class));
        } catch (Exception e) {
            Log.w(TAG, "stopService: " + e.getMessage());
        }
        if (soundPool != null) {
            soundPool.release();
        }
    }
}
