package edu.hitsz.aircraft;

import edu.hitsz.strategy.StraightShootStrategy;

/**
 * 英雄飞机，游戏玩家操控
 * 采用单例模式（懒汉式）保证全局唯一实例
 * 采用策略模式管理弹道
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {

    // 单例实例
    private static volatile HeroAircraft instance = null;

    /**
     * 私有构造函数，防止外部直接创建实例
     */
    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.power = 30;
        // 默认直射弹道
        this.shootStrategy = new StraightShootStrategy();
    }

    /**
     * 获取英雄机单例实例（懒汉式，双重检查锁定DCL）
     */
    public static HeroAircraft getInstance() {
        if (instance == null) {
            synchronized (HeroAircraft.class) {
                if (instance == null) {
                    instance = new HeroAircraft(0, 0, 0, 0, 100);
                }
            }
        }
        return instance;
    }

    /**
     * 初始化英雄机位置和属性（在Game中调用）
     */
    public void init(int locationX, int locationY, int speedX, int speedY, int hp) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
        this.hp = hp;
        this.maxHp = hp;
        this.isValid = true;
        // 重置为默认直射弹道
        this.shootStrategy = new StraightShootStrategy();
    }

    @Override
    public void forward() {
        // 英雄机由鼠标控制，不通过forward函数移动
    }

    public void increaseHp(int increase) {
        hp += increase;
        if (hp > maxHp) {
            hp = maxHp;
        }
    }

}
