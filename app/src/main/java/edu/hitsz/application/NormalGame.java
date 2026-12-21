package edu.hitsz.application;

import android.content.Context;

/**
 * 普通难度（模板方法模式 - ConcreteClass 角色）。
 *
 * <ul>
 *   <li>敌机出场更频繁，Boss 阈值 300；</li>
 *   <li>难度随时间递进：敌机生成周期、敌机速度、敌机血量逐步提升；</li>
 *   <li>每次召唤 Boss 时血量保持不变（默认 500）。</li>
 * </ul>
 *
 * @author hitsz
 */
public class NormalGame extends BaseGame {

    public NormalGame(Context context) {
        super(context);
    }

    @Override
    protected void initParameters() {
        model.enemyMaxNumber = 4;
        model.enemyBulletLimit = 14;
        model.enemySpawnCycle = 40;
        model.heroShootCycle = 22;
        model.enemyShootCycle = 35;

        model.mobProb = 0.40;
        model.eliteProb = 0.30;
        model.elitePlusProb = 0.15;

        model.bossScoreThreshold = 300;

        model.progressInterval = 500;
        model.enemySpeedFactor = 1.0;
        model.enemyHpFactor = 1.0;
    }

    @Override
    protected String getDifficultyName() {
        return "NORMAL";
    }

    /**
     * 普通难度递进：敌机生成周期变短、敌机速度变快、敌机血量提升。
     */
    @Override
    public void progressDifficulty() {
        model.enemySpawnCycle = Math.max(30, model.enemySpawnCycle * 0.95);
        model.enemySpeedFactor *= 1.05;
        model.enemyHpFactor *= 1.05;
    }
}
