package edu.hitsz.application;

/**
 * 游戏全局配置：屏幕宽高与帧间隔。
 *
 * <p>Swing 版这些常量位于 {@code Main.WINDOW_WIDTH/HEIGHT}（固定 512×768）。
 * Android 屏幕尺寸多样，改为运行时由 {@link BaseGame#surfaceChanged} 动态设置，
 * 逻辑层（碰撞、出界判定）通过本类静态字段读取，保持调用方式一致。</p>
 *
 * @author hitsz
 */
public final class GameConfig {

    private GameConfig() {
    }

    /** 逻辑屏幕宽度（px），由 SurfaceView 在 surfaceChanged 中写入 */
    public static int WINDOW_WIDTH = 512;

    /** 逻辑屏幕高度（px），由 SurfaceView 在 surfaceChanged 中写入 */
    public static int WINDOW_HEIGHT = 768;

    /** 帧间隔（ms），约 25fps，与 Swing 版 Timer 40ms 一致 */
    public static final int TIME_INTERVAL = 40;

    public static final int MAX_ENEMY_FALL_SPEED = 8;
    public static final int HERO_BULLET_SPEED = 14;
    public static final int ENEMY_BULLET_SPEED = 11;
}
