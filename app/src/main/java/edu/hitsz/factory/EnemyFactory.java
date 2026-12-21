package edu.hitsz.factory;

import edu.hitsz.aircraft.AbstractAircraft;

/**
 * 敌机工厂接口
 * 采用工厂模式创建敌机
 * @author hitsz
 */
public interface EnemyFactory {

    /**
     * 创建敌机
     * @param locationX x坐标
     * @param locationY y坐标
     * @param speedX x轴速度
     * @param speedY y轴速度
     * @param hp 生命值
     * @return 敌机实例
     */
    AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp);
}
