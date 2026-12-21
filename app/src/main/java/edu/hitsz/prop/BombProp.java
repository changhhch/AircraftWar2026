package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.observer.PropObserver;

/**
 * 炸弹道具（观察者模式 - 具体 Subject）。
 *
 * 拾取后通知所有已注册的观察者执行 {@link PropObserver#onBomb()}，
 * 各观察者按自身规则坠毁 / 减血 / 不受影响。
 * 炸弹道具坠毁敌机的分数会通过 {@link #getTotalScore()} 累计后由游戏主类统一加入得分。
 *
 * @author hitsz
 */
public class BombProp extends PropSubject {

    /** 本次炸弹引起的累计得分 */
    private int totalScore = 0;

    public BombProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft heroAircraft) {
        System.out.println("BombSupply active!");
        notifyObservers();
    }

    @Override
    public void notifyObservers() {
        for (PropObserver observer : observers) {
            totalScore += observer.onBomb();
        }
    }

    /** 获取本次炸弹引起的累计得分（炸毁敌机的分数总和） */
    public int getTotalScore() {
        return totalScore;
    }
}
