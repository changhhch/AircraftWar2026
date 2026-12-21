package edu.hitsz.application;

import android.content.Context;

/**
 * 困难难度（模板方法模式 - ConcreteClass 角色）。
 *
 * <ul>
 *   <li>初始敌机数量多、出场密、敌机射击频繁；</li>
 *   <li>难度随时间递进：除了敌机生成周期/速度/血量，还会缩短英雄机与敌机射击周期；</li>
 *   <li>Boss 阈值 300，且每次召唤 Boss 时血量递增。</li>
 * </ul>
 *
 * @author hitsz
 */
public class HardGame extends BaseGame {

    private static final int BOSS_BASE_HP = 500;
    private static final int BOSS_HP_INCREMENT = 200;

    public HardGame(Context context) {
        super(context);
    }

    @Override
    protected void initParameters() {
        model.enemyMaxNumber = 5;
        model.enemyBulletLimit = 18;
        model.enemySpawnCycle = 32;
        model.heroShootCycle = 20;
        model.enemyShootCycle = 28;

        model.mobProb = 0.30;
        model.eliteProb = 0.30;
        model.elitePlusProb = 0.20;

        model.bossScoreThreshold = 300;

        model.progressInterval = 500;
        model.enemySpeedFactor = 1.0;
        model.enemyHpFactor = 1.0;
    }

    @Override
    protected String getDifficultyName() {
        return "HARD";
    }

    /**
     * 困难难度递进：除了敌机生成周期 / 速度 / 血量，还缩短英雄机与敌机射击周期。
     */
    @Override
    public void progressDifficulty() {
        model.enemySpawnCycle = Math.max(24, model.enemySpawnCycle * 0.92);
        model.enemySpeedFactor *= 1.08;
        model.enemyHpFactor *= 1.10;
        model.heroShootCycle = Math.max(16, model.heroShootCycle * 0.97);
        model.enemyShootCycle = Math.max(22, model.enemyShootCycle * 0.95);
    }

    /**
     * Boss 血量随召唤次数递增（500、700、900、...）。
     */
    @Override
    public int getBossHp() {
        return BOSS_BASE_HP + BOSS_HP_INCREMENT * model.bossSpawnCount;
    }

    @Override
    public void afterBossSpawn() {
        model.bossSpawnCount++;
    }
}
