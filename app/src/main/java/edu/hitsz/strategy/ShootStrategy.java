package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;

import java.util.List;

/**
 * 射击策略接口
 * 采用策略模式实现不同弹道的发射逻辑
 * @author hitsz
 */
public interface ShootStrategy {

    /**
     * 执行射击
     * @param x 发射点x坐标
     * @param y 发射点y坐标
     * @param isHero 是否为英雄机（true向上发射，false向下发射）
     * @param power 子弹威力
     * @return 子弹列表
     */
    List<BaseBullet> shoot(int x, int y, boolean isHero, int power);
}
