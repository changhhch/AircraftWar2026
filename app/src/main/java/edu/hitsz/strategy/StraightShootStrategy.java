package edu.hitsz.strategy;

import edu.hitsz.application.GameConfig;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 直射策略（单排直射）
 * 英雄机默认弹道、精英敌机使用
 * @author hitsz
 */
public class StraightShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int x, int y, boolean isHero, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int direction = isHero ? -1 : 1;
        int bulletY = y + direction * 2;
        int speedY = direction * (isHero ? GameConfig.HERO_BULLET_SPEED : GameConfig.ENEMY_BULLET_SPEED);
        BaseBullet bullet;
        if (isHero) {
            bullet = new HeroBullet(x, bulletY, 0, speedY, power);
        } else {
            bullet = new EnemyBullet(x, bulletY, 0, speedY, power);
        }
        res.add(bullet);
        return res;
    }
}
