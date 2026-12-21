package edu.hitsz.strategy;

import edu.hitsz.application.GameConfig;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 散射策略（扇形散射3颗子弹）
 * 王牌敌机使用、英雄机获得火力道具后切换使用
 * @author hitsz
 */
public class ScatterShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(int x, int y, boolean isHero, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int direction = isHero ? -1 : 1;
        int bulletY = y + direction * 2;
        int baseSpeedY = direction * (isHero ? GameConfig.HERO_BULLET_SPEED : GameConfig.ENEMY_BULLET_SPEED);

        // 扇形散射：3颗子弹，左中右
        int[] speedXArr = {-3, 0, 3};
        for (int speedX : speedXArr) {
            if (isHero) {
                res.add(new HeroBullet(x, bulletY, speedX, baseSpeedY, power));
            } else {
                res.add(new EnemyBullet(x, bulletY, speedX, baseSpeedY, power));
            }
        }
        return res;
    }
}
