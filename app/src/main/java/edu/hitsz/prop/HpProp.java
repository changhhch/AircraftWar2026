package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 加血道具
 * 使英雄机恢复一定血量，但不超过初始最大值
 * @author hitsz
 */
public class HpProp extends AbstractProp {

    private int healAmount = 20;

    public HpProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft heroAircraft) {
        heroAircraft.increaseHp(healAmount);
        System.out.println("HpProp active! HP increased by " + healAmount);
    }
}
