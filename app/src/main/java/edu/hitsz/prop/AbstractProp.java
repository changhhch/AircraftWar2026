package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.GameConfig;
import edu.hitsz.basic.AbstractFlyingObject;

/**
 * 所有道具的抽象父类
 * @author hitsz
 */
public abstract class AbstractProp extends AbstractFlyingObject {

    public AbstractProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    /**
     * 道具生效方法，由具体子类实现
     * @param heroAircraft 拾取道具的英雄机
     */
    public abstract void activate(HeroAircraft heroAircraft);
}
