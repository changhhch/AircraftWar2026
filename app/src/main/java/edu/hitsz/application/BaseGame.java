package edu.hitsz.application;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.audio.AudioManager;
import edu.hitsz.basic.AbstractFlyingObject;

import java.util.List;

/**
 * 游戏主面板 - 抽象基类（模板方法模式 - AbstractClass 角色；MVC - View + Controller）。
 *
 * <p>Android 移植要点：</p>
 * <ul>
 *   <li>继承 {@link SurfaceView}，实现 {@link SurfaceHolder.Callback} 与 {@link Runnable}，
 *       在子线程中驱动游戏循环。</li>
 *   <li>模板方法 {@link #action()} 用 {@code final} 修饰，定义算法骨架不变；
 *       单帧逻辑委托给 {@link GameModel#tick()}（Model 层）。</li>
 *   <li>本类只负责「渲染」（{@link #paint(Canvas)}）与「输入」（{@link #onTouchEvent}），
 *       即 MVC 的 View + Controller 角色；游戏状态与业务逻辑在 {@link GameModel}（Model 层）。</li>
 * </ul>
 *
 * <p>差异化步骤交由子类（{@link EasyGame} / {@link NormalGame} / {@link HardGame}）
 * 通过覆盖钩子方法与初始化方法实现。</p>
 *
 * @author hitsz
 */
public abstract class BaseGame extends SurfaceView
        implements SurfaceHolder.Callback, Runnable, GameModel.GameConfigCallback {

    private static final String TAG = "BaseGame";

    /** Model 层：游戏状态与业务逻辑 */
    protected GameModel model;

    /** 绘制线程 */
    private Thread drawThread;
    private volatile boolean isRunning = false;
    private volatile boolean audioReleased = false;
    private volatile boolean gameStarted = false;

    private int backGroundTop = 0;
    private final Rect backgroundBounds = new Rect();

    /** 音频管理器 */
    protected final AudioManager audioManager;

    private android.graphics.Bitmap backgroundImage;

    private final Paint hudPaint;

    /** 游戏结束回调（切回主线程处理 UI） */
    public interface OnGameOverListener {
        void onGameOver(int score);
    }

    public interface OnScoreChangedListener {
        void onScoreChanged(int score);
    }

    private OnGameOverListener onGameOverListener;
    private OnScoreChangedListener onScoreChangedListener;
    private boolean waitingForOpponent;
    protected volatile boolean gameOverFlag = false;
    protected String difficulty;

    public BaseGame(Context context) {
        super(context);
        audioManager = new AudioManager(context);
        ImageManager.init(context);

        SurfaceHolder holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);

        hudPaint = new Paint();
        hudPaint.setColor(Color.RED);
        hudPaint.setTextSize(48);
        hudPaint.setAntiAlias(true);
        hudPaint.setFakeBoldText(true);

        // Model 层：传入音频管理器与难度配置回调（本类实现 GameConfigCallback）
        model = new GameModel(audioManager, this);

        // 模板方法：调用子类初始化参数
        initParameters();
        this.difficulty = getDifficultyName();
    }

    public void setOnGameOverListener(OnGameOverListener listener) {
        this.onGameOverListener = listener;
    }

    public void setOnScoreChangedListener(OnScoreChangedListener listener) {
        onScoreChangedListener = listener;
    }

    public void waitForOpponent() {
        waitingForOpponent = true;
    }

    public void startOnlineGame() {
        waitingForOpponent = false;
        if (gameStarted && getHolder().getSurface().isValid()) {
            action();
        }
    }

    // ===========================================================
    //                SurfaceHolder.Callback
    // ===========================================================

    /** 实验二：Surface 可用后读取游戏区域尺寸，并在首次创建时初始化英雄机。 */
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (getWidth() > 0 && getHeight() > 0) {
            GameConfig.WINDOW_WIDTH = getWidth();
            GameConfig.WINDOW_HEIGHT = getHeight();
        }
        if (!gameStarted) {
            initHero();
            gameStarted = true;
        }
        backgroundImage = ImageManager.getBackgroundByDifficulty(difficulty);
        action();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        GameConfig.WINDOW_WIDTH = width;
        GameConfig.WINDOW_HEIGHT = height;
        if (gameStarted && model.getHeroAircraft() != null) {
            model.getHeroAircraft().setLocation(width / 2f, model.getHeroAircraft().getLocationY());
        }
    }

    private void initHero() {
        int heroH = ImageManager.HERO_IMAGE != null ? ImageManager.HERO_IMAGE.getHeight() : 0;
        model.getHeroAircraft().init(
                GameConfig.WINDOW_WIDTH / 2,
                GameConfig.WINDOW_HEIGHT - heroH,
                0, 0, 100);
    }

    /** 实验二：通知游戏线程退出，避免页面离开后继续向已销毁的 Surface 绘制。 */
    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        isRunning = false;
        Thread t = drawThread;
        if (t != null) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            drawThread = null;
        }
        if (!audioReleased) {
            if (gameOverFlag) {
                audioManager.onGameOver();
            } else {
                audioManager.stopBgm();
            }
        }
    }

    // ===========================================================
    //                        模板方法
    // ===========================================================

    /**
     * 模板方法（final）：定义游戏主循环的固定算法骨架。
     */
    public final void action() {
        if (waitingForOpponent || gameOverFlag
                || (isRunning && drawThread != null && drawThread.isAlive())) {
            return;
        }
        audioManager.startBgm();
        isRunning = true;
        drawThread = new Thread(this, "game-action-thread");
        drawThread.start();
    }

    @Override
    public void run() {
        while (isRunning) {
            try {
                long start = System.currentTimeMillis();
                actionTick();
                long elapsed = System.currentTimeMillis() - start;
                long sleep = GameConfig.TIME_INTERVAL - elapsed;
                if (sleep > 0) {
                    Thread.sleep(sleep);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable t) {
                Log.e(TAG, "游戏线程异常", t);
                isRunning = false;
                break;
            }
        }
    }

    /**
     * 单帧：Model 逻辑 → View 重绘 → 结束判定。
     */
    private void actionTick() {
        // 帧内可能有多次击杀，向联机层发送这一帧更新后的总分。
        int previousScore = model.getScore();
        model.tick();
        int currentScore = model.getScore();
        if (currentScore != previousScore && onScoreChangedListener != null) {
            onScoreChangedListener.onScoreChanged(currentScore);
        }
        repaint();
        checkResultAction();
    }

    // ===========================================================
    //                抽象 / 钩子方法（差异化步骤）
    // ===========================================================

    protected abstract void initParameters();

    protected abstract String getDifficultyName();

    @Override
    public int getBossHp() {
        return 500;
    }

    @Override
    public void afterBossSpawn() {
    }

    @Override
    public void progressDifficulty() {
    }

    // ===========================================================
    //                       游戏结束判定
    // ===========================================================

    private void checkResultAction() {
        if (model.getHeroAircraft().getHp() <= 0 && !gameOverFlag) {
            isRunning = false;
            gameOverFlag = true;
            Log.i(TAG, "Game Over!");
            audioManager.onGameOver();
            if (onGameOverListener != null) {
                onGameOverListener.onGameOver(model.getScore());
            }
        }
    }

    public int getScore() {
        return model.getScore();
    }

    public boolean isGameOver() {
        return gameOverFlag;
    }

    public void releaseAudio() {
        audioReleased = true;
        isRunning = false;
        Thread t = drawThread;
        if (t != null) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            drawThread = null;
        }
        audioManager.release();
    }

    public void pauseAudio() {
        audioManager.pause();
    }

    public void resumeAudio() {
        if (!gameOverFlag) {
            audioManager.resume();
        }
    }

    // ===========================================================
    //                      触屏控制（Controller 输入）
    // ===========================================================
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (gameOverFlag) {
            return false;
        }
        float x = event.getX();
        float y = event.getY();
        if (x < 0 || x > GameConfig.WINDOW_WIDTH || y < 0 || y > GameConfig.WINDOW_HEIGHT) {
            return true;
        }
        model.setHeroLocation(x, y);
        return true;
    }

    // ===========================================================
    //                         Paint（View 渲染）
    // ===========================================================

    private void repaint() {
        SurfaceHolder holder = getHolder();
        Canvas canvas = null;
        try {
            // 锁定的 Canvas 由 finally 提交，即使绘制途中退出也能解锁。
            canvas = holder.lockCanvas();
            if (canvas == null) {
                return;
            }
            paint(canvas);
        } catch (Throwable t) {
            Log.w(TAG, "repaint 异常: " + t.getMessage());
        } finally {
            if (canvas != null) {
                try {
                    holder.unlockCanvasAndPost(canvas);
                } catch (Throwable t) {
                    Log.w(TAG, "unlockCanvasAndPost 异常: " + t.getMessage());
                }
            }
        }
    }

    private void paint(Canvas canvas) {
        android.graphics.Bitmap bg = backgroundImage != null ? backgroundImage : ImageManager.BACKGROUND_IMAGE;
        int width = canvas.getWidth();
        int height = canvas.getHeight();
        // 画布可能来自上一次交换的缓冲区，先清除残留像素。
        canvas.drawColor(Color.BLACK);
        if (bg != null && height > 0) {
            backGroundTop = (backGroundTop + 1) % height;
            // 两段背景各铺满一个画布高度，按同一滚动偏移首尾衔接。
            backgroundBounds.set(0, backGroundTop - height, width, backGroundTop);
            canvas.drawBitmap(bg, null, backgroundBounds, null);
            backgroundBounds.offset(0, height);
            canvas.drawBitmap(bg, null, backgroundBounds, null);
        }

        paintImageWithPositionRevised(canvas, model.getEnemyBullets());
        paintImageWithPositionRevised(canvas, model.getHeroBullets());
        paintImageWithPositionRevised(canvas, model.getEnemyAircrafts());
        paintImageWithPositionRevised(canvas, model.getProps());

        HeroAircraft hero = model.getHeroAircraft();
        android.graphics.Bitmap heroBmp = ImageManager.HERO_IMAGE;
        if (heroBmp != null) {
            canvas.drawBitmap(heroBmp,
                    hero.getLocationX() - heroBmp.getWidth() / 2f,
                    hero.getLocationY() - heroBmp.getHeight() / 2f, null);
        }

        paintScoreAndLife(canvas);
    }

    private void paintImageWithPositionRevised(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        if (objects.isEmpty()) {
            return;
        }
        for (AbstractFlyingObject object : objects) {
            android.graphics.Bitmap image = object.getImage();
            if (image == null) {
                continue;
            }
            canvas.drawBitmap(image,
                    object.getLocationX() - image.getWidth() / 2f,
                    object.getLocationY() - image.getHeight() / 2f, null);
        }
    }

    private void paintScoreAndLife(Canvas canvas) {
        canvas.drawText("SCORE: " + model.getScore(), 10, 50, hudPaint);
        canvas.drawText("LIFE: " + model.getHeroAircraft().getHp(), 10, 100, hudPaint);
    }
}
