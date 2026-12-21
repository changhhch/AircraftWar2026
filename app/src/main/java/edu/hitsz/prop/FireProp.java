package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.strategy.ScatterShootStrategy;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.StraightShootStrategy;

/**
 * 火力道具：散射弹道
 *
 * 实验五增强：拾取后开启一条 Runnable 多线程，
 * 持续 {@link #DURATION_MS} 毫秒后自动把英雄机弹道恢复为直射策略。
 *
 * @author hitsz
 */
public class FireProp extends AbstractProp {

    /** 道具效果持续时长（毫秒） */
    private static final long DURATION_MS = 8000;

    public FireProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void activate(HeroAircraft heroAircraft) {
        System.out.println("FireSupply active! Hero switched to scatter shoot.");
        ShootStrategy newStrategy = new ScatterShootStrategy();
        heroAircraft.setShootStrategy(newStrategy);
        startAutoRevertThread(heroAircraft, newStrategy);
    }

    /**
     * 使用 Runnable + Lambda 表达式创建多线程：
     *   - 睡眠固定时长；
     *   - 若期间英雄机弹道未被其他道具覆盖，则恢复为直射策略；
     *   - 若已被其他道具覆盖（如 SuperFireProp），不打扰其后续逻辑。
     */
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
                System.out.println("FireSupply expired! Hero reverted to straight shoot.");
            }
        };
        Thread thread = new Thread(revertTask, "FireProp-Revert");
        thread.setDaemon(true);
        thread.start();
    }
}
