package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.strategy.CircleShootStrategy;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.StraightShootStrategy;

/**
 * 超级火力道具：环射弹道
 *
 * 实验五增强：拾取后开启一条 Runnable 多线程，
 * 持续 {@link #DURATION_MS} 毫秒后自动恢复为直射策略。
 *
 * @author hitsz
 */
public class SuperFireProp extends AbstractProp {

    private static final long DURATION_MS = 6000;

    public SuperFireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft heroAircraft) {
        System.out.println("SuperFireSupply active! Hero switched to circle shoot.");
        ShootStrategy newStrategy = new CircleShootStrategy(12);
        heroAircraft.setShootStrategy(newStrategy);
        startAutoRevertThread(heroAircraft, newStrategy);
    }

    private void startAutoRevertThread(HeroAircraft hero, ShootStrategy markerStrategy) {
        Runnable revertTask = () -> {
            try {
                Thread.sleep(DURATION_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (hero.getShootStrategy() == markerStrategy) {
                hero.setShootStrategy(new StraightShootStrategy());
                System.out.println("SuperFireSupply expired! Hero reverted to straight shoot.");
            }
        };
        Thread thread = new Thread(revertTask, "SuperFireProp-Revert");
        thread.setDaemon(true);
        thread.start();
    }
}
