package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.strategy.CircleShootStrategy;

/**
 * Boss 敌机
 * 悬浮于上方，仅左右移动，采用环射弹道（12 颗子弹）；击毁时掉落 3 个随机道具。
 * 观察者模式反应：炸弹/冰冻 均不受影响。
 * @author hitsz
 */
public class BossEnemy extends AbstractEnemyAircraft {

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.power = 20;
        this.shootStrategy = new CircleShootStrategy(12);
    }

    @Override
    public void forward() {
        // Boss 敌机仅左右移动，不向下移动
        locationX += speedX;
        int left = Math.min(getWidth(), GameConfig.WINDOW_WIDTH) / 2;
        int right = GameConfig.WINDOW_WIDTH - left;
        if ((locationX <= left && speedX < 0) || (locationX >= right && speedX > 0)) {
            locationX = Math.max(left, Math.min(right, locationX));
            speedX = -speedX;
        }
        // Boss 不向下移动，不出界
    }

    @Override
    public int getScoreValue() {
        return 100;
    }

    /**
     * Boss 不受炸弹影响。
     */
    @Override
    public int onBomb() {
        return 0;
    }

    /**
     * Boss 不受冰冻影响。
     */
    @Override
    public void onFreeze() {
        // 不做任何反应
    }
}
