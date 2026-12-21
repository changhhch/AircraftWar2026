package edu.hitsz.prop;

import edu.hitsz.observer.PropObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * 道具主题抽象类（观察者模式 - Subject 角色）。
 *
 * 由具体的"通知型道具"（{@link BombProp}、{@link FreezeProp}）继承，
 * 负责维护观察者列表，并在道具生效时通过 {@link #notifyObservers()} 通知所有观察者。
 *
 * @author hitsz
 */
public abstract class PropSubject extends AbstractProp {

    /** 观察者列表（敌机、敌机子弹等） */
    protected final List<PropObserver> observers = new ArrayList<>();

    public PropSubject(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    /** 注册观察者 */
    public void register(PropObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /** 移除观察者 */
    public void remove(PropObserver observer) {
        observers.remove(observer);
    }

    /** 通知所有观察者（具体通知逻辑由子类实现） */
    public abstract void notifyObservers();
}
