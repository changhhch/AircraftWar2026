package edu.hitsz.application;

import android.content.Context;

/**
 * 简单难度（模板方法模式 - ConcreteClass 角色）。
 *
 * <ul>
 *   <li>敌机最大数量较少，敌机出场速度慢；</li>
 *   <li>普通敌机占比高，王牌敌机占比低；</li>
 *   <li>不生成 Boss 敌机；</li>
 *   <li>难度不随时间递进。</li>
 * </ul>
 *
 * @author hitsz
 */
public class EasyGame extends BaseGame {

    public EasyGame(Context context) {
        super(context);
    }

    @Override
    protected void initParameters() {
        model.enemyMaxNumber = 3;
        model.enemyBulletLimit = 10;
        model.enemySpawnCycle = 50;
        model.heroShootCycle = 24;
        model.enemyShootCycle = 45;

        model.mobProb = 0.55;
        model.eliteProb = 0.30;
        model.elitePlusProb = 0.10;

        model.bossScoreThreshold = -1;

        model.progressInterval = 0;
        model.enemySpeedFactor = 1.0;
        model.enemyHpFactor = 1.0;
    }

    @Override
    protected String getDifficultyName() {
        return "EASY";
    }
}
