package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.strategy.StraightShootStrategy;

/**
 * 精英敌机
 * 可射击（单排直射）、坠毁时可掉落道具。
 * 观察者模式反应：炸弹→坠毁；冰冻→静止 4s 后恢复。
 * @author hitsz
 */
public class EliteEnemy extends AbstractEnemyAircraft {

    public EliteEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.power = 30;
        // 单排直射
        this.shootStrategy = new StraightShootStrategy();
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
        return 20;
    }

    /**
     * 冰冻反应：静止 4 秒后恢复速度。
     */
    @Override
    public void onFreeze() {
        freezeForMillis(4000);
    }
}
