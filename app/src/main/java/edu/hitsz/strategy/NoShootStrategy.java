package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 不射击策略
 * 普通敌机使用
 * @author hitsz
 */
public class NoShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int x, int y, boolean isHero, int power) {
        return new LinkedList<>();
    }
}
