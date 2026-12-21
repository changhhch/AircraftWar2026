package edu.hitsz.aircraft;

import edu.hitsz.application.GameConfig;
import edu.hitsz.strategy.NoShootStrategy;

/**
 * 普通敌机
 * 不可射击、不掉落道具。
 * 观察者模式反应：炸弹→坠毁；冰冻→永久静止（沿用基类默认实现）。
 * @author hitsz
 */
public class MobEnemy extends AbstractEnemyAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        // 普通敌机不射击
        this.shootStrategy = new NoShootStrategy();
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT ) {
            vanish();
        }
    }

    @Override
    public int getScoreValue() {
        return 10;
    }
}
