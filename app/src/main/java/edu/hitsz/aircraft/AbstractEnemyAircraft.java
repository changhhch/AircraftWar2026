package edu.hitsz.aircraft;

import edu.hitsz.observer.PropObserver;

/**
 * 敌机抽象基类（观察者模式 - 抽象具体观察者）。
 *
 * 继承自 {@link AbstractAircraft}，并实现 {@link PropObserver} 接口，
 * 提供"炸弹坠毁 / 冰冻永久静止"的默认反应，由各类敌机按规则重写。
 *
 * @author hitsz
 */
public abstract class AbstractEnemyAircraft extends AbstractAircraft implements PropObserver {

    public AbstractEnemyAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
    }

    /**
     * 该敌机被击毁后英雄机所得分数（用于炸弹道具计分）。
     */
    public abstract int getScoreValue();

    /**
     * 默认炸弹反应：坠毁并返回得分（普通 / 精英 / 精锐敌机走默认实现）。
     */
    @Override
    public int onBomb() {
        int score = getScoreValue();
        vanish();
        return score;
    }

    /**
     * 默认冰冻反应：永久静止（普通敌机走默认实现）。
     */
    @Override
    public void onFreeze() {
        speedX = 0;
        speedY = 0;
    }

    /**
     * 工具方法：限时静止——先归零速度，到时后若仍存活则恢复原速度。
     * 供 EliteEnemy / ElitePlusEnemy 复用。
     *
     * @param durationMs 静止持续毫秒数
     */
    protected void freezeForMillis(long durationMs) {
        final int savedSpeedX = speedX;
        final int savedSpeedY = speedY;
        speedX = 0;
        speedY = 0;
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(durationMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (!notValid()) {
                speedX = savedSpeedX;
                speedY = savedSpeedY;
            }
        }, "Enemy-Freeze-Revert");
        t.setDaemon(true);
        t.start();
    }
}
