package edu.hitsz.observer;

/**
 * 道具观察者接口（观察者模式 - Observer 角色）。
 *
 * 凡是会被炸弹/冰冻道具影响的对象（敌机、敌机子弹）均需要实现该接口，
 * 并由 {@link edu.hitsz.prop.PropSubject 道具主题} 在生效时统一通知。
 *
 * @author hitsz
 */
public interface PropObserver {

    /**
     * 炸弹道具生效时的反应。
     *
     * @return 该观察者被炸毁后应贡献给英雄机的分数（未被炸毁返回 0）
     */
    int onBomb();

    /**
     * 冰冻道具生效时的反应。
     */
    void onFreeze();
}
