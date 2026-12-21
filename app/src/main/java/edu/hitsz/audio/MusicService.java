package edu.hitsz.audio;

import android.app.Service;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;

import edu.hitsz.R;

/**
 * 背景音乐服务（实验3 - Android Service）。
 *
 * <p>PDF 实验三明确要求用 Service 实现后台背景音乐播放。本 Service 采用
 * "启动服务 + 绑定服务"混合模式：Activity 通过 {@link MusicBinder} 获取引用，
 * 调用 {@link #playBgm()} / {@link #playBossBgm()} / {@link #stopMusic()} 控制
 * BGM 切换；MediaPlayer 在 Service 内部管理，与 Activity 生命周期解耦。</p>
 *
 * <p>对应 Swing 版 {@code MusicThread(loop=true)} 的循环 BGM，以及 Boss 出场时
 * 普通BGM暂停、BossBGM接管的逻辑。</p>
 *
 * @author hitsz
 */
public class MusicService extends Service {

    private static final String TAG = "MusicService";

    /** 当前播放模式 */
    private static final int MODE_NONE = 0;
    private static final int MODE_BGM = 1;
    private static final int MODE_BOSS = 2;

    private int mode = MODE_NONE;
    private MediaPlayer bgmPlayer;
    private MediaPlayer bossBgmPlayer;

    /** 是否被静音 */
    private boolean muted = false;

    public class MusicBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }

    private final IBinder binder = new MusicBinder();

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    /** 播放普通 BGM（循环） */
    // 播放器由 Service 持有，切换或释放时通过同步方法串行修改播放状态。
    public synchronized void playBgm() {
        if (muted) {
            return;
        }
        stopMusic();
        if (bgmPlayer == null) {
            bgmPlayer = MediaPlayer.create(this, R.raw.bgm);
            if (bgmPlayer != null) {
                bgmPlayer.setLooping(true);
            }
        }
        if (bgmPlayer != null) {
            try {
                bgmPlayer.start();
                mode = MODE_BGM;
            } catch (IllegalStateException e) {
                Log.w(TAG, "playBgm start: " + e.getMessage());
            }
        }
    }

    /** 播放 Boss BGM（循环），自动暂停普通 BGM */
    public synchronized void playBossBgm() {
        if (muted) {
            return;
        }
        // 暂停普通BGM
        if (bgmPlayer != null) {
            try {
                if (bgmPlayer.isPlaying()) {
                    bgmPlayer.pause();
                }
            } catch (IllegalStateException e) {
                Log.w(TAG, "playBossBgm pause bgm: " + e.getMessage());
            }
        }
        if (bossBgmPlayer == null) {
            bossBgmPlayer = MediaPlayer.create(this, R.raw.bgm_boss);
            if (bossBgmPlayer != null) {
                bossBgmPlayer.setLooping(true);
            }
        }
        if (bossBgmPlayer != null) {
            try {
                bossBgmPlayer.start();
                mode = MODE_BOSS;
            } catch (IllegalStateException e) {
                Log.w(TAG, "playBossBgm start: " + e.getMessage());
            }
        }
    }

    /** 停止 Boss BGM，恢复普通 BGM */
    public synchronized void stopBossBgm() {
        if (bossBgmPlayer != null) {
            try {
                if (bossBgmPlayer.isPlaying()) {
                    bossBgmPlayer.pause();
                    bossBgmPlayer.seekTo(0);
                }
            } catch (IllegalStateException e) {
                Log.w(TAG, "stopBossBgm: " + e.getMessage());
            }
        }
        if (mode == MODE_BOSS) {
            mode = MODE_NONE;
        }
        // 恢复普通BGM
        if (!muted && bgmPlayer != null) {
            try {
                if (!bgmPlayer.isPlaying()) {
                    bgmPlayer.start();
                    mode = MODE_BGM;
                }
            } catch (IllegalStateException e) {
                Log.w(TAG, "stopBossBgm resume bgm: " + e.getMessage());
            }
        }
    }

    /** 停止所有音乐 */
    public synchronized void stopMusic() {
        if (bgmPlayer != null) {
            try {
                if (bgmPlayer.isPlaying()) {
                    bgmPlayer.pause();
                }
            } catch (IllegalStateException e) {
                Log.w(TAG, "stopMusic bgm: " + e.getMessage());
            }
        }
        if (bossBgmPlayer != null) {
            try {
                if (bossBgmPlayer.isPlaying()) {
                    bossBgmPlayer.pause();
                }
            } catch (IllegalStateException e) {
                Log.w(TAG, "stopMusic boss: " + e.getMessage());
            }
        }
        mode = MODE_NONE;
    }

    public synchronized void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            stopMusic();
        } else if (mode == MODE_NONE) {
            playBgm();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (bgmPlayer != null) {
            bgmPlayer.release();
            bgmPlayer = null;
        }
        if (bossBgmPlayer != null) {
            bossBgmPlayer.release();
            bossBgmPlayer = null;
        }
    }
}
