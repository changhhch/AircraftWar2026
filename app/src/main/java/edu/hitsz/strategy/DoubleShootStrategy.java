package edu.hitsz.strategy;

import edu.hitsz.application.GameConfig;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 双排直射策略
 * 精锐敌机使用
 * @author hitsz
 */
public class DoubleShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int x, int y, boolean isHero, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int direction = isHero ? -1 : 1;
        int bulletY = y + direction * 2;
        int speedY = direction * (isHero ? GameConfig.HERO_BULLET_SPEED : GameConfig.ENEMY_BULLET_SPEED);
        if (isHero) {
            res.add(new HeroBullet(x - 10, bulletY, 0, speedY, power));
            res.add(new HeroBullet(x + 10, bulletY, 0, speedY, power));
        } else {
            res.add(new EnemyBullet(x - 10, bulletY, 0, speedY, power));
            res.add(new EnemyBullet(x + 10, bulletY, 0, speedY, power));
        }
        return res;
    }
}
