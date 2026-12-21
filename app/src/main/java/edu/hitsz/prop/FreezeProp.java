package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.observer.PropObserver;

/**
 * 冰冻道具（观察者模式 - 具体 Subject）。
 *
 * 拾取后通知所有已注册的观察者执行 {@link PropObserver#onFreeze()}，
 * 各观察者按自身规则永久静止 / 限时静止 / 减速 / 不受影响。
 *
 * @author hitsz
 */
public class FreezeProp extends PropSubject {

    public FreezeProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft heroAircraft) {
        System.out.println("FreezeSupply active!");
        notifyObservers();
    }

    @Override
    public void notifyObservers() {
        for (PropObserver observer : observers) {
            observer.onFreeze();
        }
    }
}
