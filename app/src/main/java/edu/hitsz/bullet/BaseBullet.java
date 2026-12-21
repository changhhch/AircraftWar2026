package edu.hitsz.bullet;

import edu.hitsz.application.GameConfig;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.observer.PropObserver;

/**
 * 子弹基类。
 *
 * 同时充当观察者模式的具体观察者：当被注册到 {@link edu.hitsz.prop.BombProp}
 * 或 {@link edu.hitsz.prop.FreezeProp} 时，会响应炸弹/冰冻通知。
 * 仅敌机子弹会被游戏主类注册到道具上，英雄机子弹永远不会被通知。
 *
 * @author hitsz
 */
public abstract class BaseBullet extends AbstractFlyingObject implements PropObserver {

    /** 冰冻道具对敌机子弹的静止时长（ms） */
    private static final long FREEZE_MS = 5000;

    private int power = 0;

    public BaseBullet(int locationX, int locationY, int speedX, int speedY, int power) {
        super(locationX, locationY, speedX, speedY);
        this.power = power;
    }

    @Override
    public void forward() {
        super.forward();

        // 判定 x 轴出界
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            vanish();
        }

        // 判定 y 轴出界
        if (speedY > 0 && locationY >= GameConfig.WINDOW_HEIGHT ) {
            // 向下飞行出界
            vanish();
        }else if (locationY <= 0){
            // 向上飞行出界
            vanish();
        }
    }

    public int getPower() {
        return power;
    }

    /**
     * 炸弹反应：敌机子弹直接消失。子弹不贡献分数。
     */
    @Override
    public int onBomb() {
        vanish();
        return 0;
    }

    /**
     * 冰冻反应：静止 5 秒后恢复原速度。
     */
    @Override
    public void onFreeze() {
        final int savedSpeedX = speedX;
        final int savedSpeedY = speedY;
        speedX = 0;
        speedY = 0;
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(FREEZE_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (!notValid()) {
                speedX = savedSpeedX;
                speedY = savedSpeedY;
            }
        }, "Bullet-Freeze-Revert");
        t.setDaemon(true);
        t.start();
    }
}
