package edu.hitsz.factory;

import edu.hitsz.prop.*;

/**
 * 道具简单工厂类
 * 采用简单工厂模式创建道具
 * @author hitsz
 */
public class PropFactory {

    /**
     * 根据类型创建道具
     * @param type 道具类型："hp", "fire", "superFire", "bomb", "freeze"
     * @param locationX x坐标
     * @param locationY y坐标
     * @param speedX x轴速度
     * @param speedY y轴速度
     * @return 对应类型的道具实例
     */
    public static AbstractProp createProp(String type, int locationX, int locationY, int speedX, int speedY) {
        switch (type) {
            case "hp":
                return new HpProp(locationX, locationY, speedX, speedY);
            case "fire":
                return new FireProp(locationX, locationY, speedX, speedY);
            case "superFire":
                return new SuperFireProp(locationX, locationY, speedX, speedY);
            case "bomb":
                return new BombProp(locationX, locationY, speedX, speedY);
            case "freeze":
                return new FreezeProp(locationX, locationY, speedX, speedY);
            default:
                throw new IllegalArgumentException("Unknown prop type: " + type);
        }
    }
}
