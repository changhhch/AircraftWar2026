package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.strategy.ScatterShootStrategy;

/**
 * 王牌敌机
 * 可射击（扇形散射 3 颗子弹）、可左右移动、坠毁时可掉落道具（全部 5 种）。
 * 观察者模式反应：炸弹→掉血 50；冰冻→减速 5s 后恢复。
 * @author hitsz
 */
public class AceEnemy extends AbstractEnemyAircraft {

    /** 炸弹一次对王牌敌机造成的伤害 */
    private static final int BOMB_DAMAGE = 50;
    /** 冰冻减速持续时长（ms） */
    private static final long SLOW_MS = 5000;

    public AceEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.power = 30;
        // 扇形散射
        this.shootStrategy = new ScatterShootStrategy();
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    @Override
    public int getScoreValue() {
        return 40;
    }

    /**
     * 炸弹反应：掉血而非直接坠毁。仅当血量归零时才贡献分数。
     */
    @Override
    public int onBomb() {
        decreaseHp(BOMB_DAMAGE);
        if (notValid()) {
            return getScoreValue();
        }
        return 0;
    }

    /**
     * 冰冻反应：速度减半，5 秒后恢复原速度。
     */
    @Override
    public void onFreeze() {
        final int originalSpeedX = speedX;
        final int originalSpeedY = speedY;
        speedX = originalSpeedX / 2;
        speedY = originalSpeedY / 2;
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(SLOW_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (!notValid()) {
                speedX = originalSpeedX;
                speedY = originalSpeedY;
            }
        }, "AceEnemy-Slow-Revert");
        t.setDaemon(true);
        t.start();
    }
}
