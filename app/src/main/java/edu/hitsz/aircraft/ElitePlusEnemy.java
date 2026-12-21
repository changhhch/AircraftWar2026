package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.strategy.DoubleShootStrategy;

/**
 * 精锐敌机
 * 可射击（双排直射）、可左右移动、坠毁时可掉落道具（4 种，不含冰冻）。
 * 观察者模式反应：炸弹→坠毁；冰冻→静止 3s 后恢复。
 * @author hitsz
 */
public class ElitePlusEnemy extends AbstractEnemyAircraft {

    public ElitePlusEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.power = 30;
        // 双排直射
        this.shootStrategy = new DoubleShootStrategy();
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
        return 30;
    }

    /**
     * 冰冻反应：静止 3 秒后恢复速度。
     */
    @Override
    public void onFreeze() {
        freezeForMillis(3000);
    }
}
