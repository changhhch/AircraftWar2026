package edu.hitsz.strategy;

import edu.hitsz.application.GameConfig;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 环射策略（360度环形射击）
 * Boss敌机使用、英雄机获得超级火力道具后切换使用
 * @author hitsz
 */
public class CircleShootStrategy implements ShootStrategy {

    private int bulletNum;

    /**
     * @param bulletNum 一次环射的子弹数量
     */
    public CircleShootStrategy(int bulletNum) {
        this.bulletNum = bulletNum;
    }

    @Override
    public List<BaseBullet> shoot(int x, int y, boolean isHero, int power) {
        List<BaseBullet> res = new LinkedList<>();
        int speed = isHero ? GameConfig.HERO_BULLET_SPEED : GameConfig.ENEMY_BULLET_SPEED;
        for (int i = 0; i < bulletNum; i++) {
            double angle = 2 * Math.PI * i / bulletNum;
            int speedX = (int) Math.round(speed * Math.cos(angle));
            int speedY = (int) Math.round(speed * Math.sin(angle));
            if (isHero) {
                res.add(new HeroBullet(x, y, speedX, speedY, power));
            } else {
                res.add(new EnemyBullet(x, y, speedX, speedY, power));
            }
        }
        return res;
    }
}
