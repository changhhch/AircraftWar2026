package edu.hitsz.application;

import android.graphics.Bitmap;
import android.util.Log;

import java.util.LinkedList;
import java.util.List;
import java.util.Random;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.AceEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.audio.AudioManager;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.factory.AceEnemyFactory;
import edu.hitsz.factory.BossEnemyFactory;
import edu.hitsz.factory.EliteEnemyFactory;
import edu.hitsz.factory.ElitePlusEnemyFactory;
import edu.hitsz.factory.EnemyFactory;
import edu.hitsz.factory.MobEnemyFactory;
import edu.hitsz.factory.PropFactory;
import edu.hitsz.observer.PropObserver;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.FreezeProp;
import edu.hitsz.prop.PropSubject;

/**
 * 游戏模型层（MVC - Model）。
 *
 * <p>承载游戏全部状态与业务逻辑：实体对象列表、敌机生成、射击、移动、碰撞检测、
 * 计分、道具生效、Boss 控制、难度递进。与渲染（View）和控制（Controller）解耦，
 * View 只读取本类的状态进行绘制，Controller 只通过 {@link #setHeroLocation} 接收输入。</p>
 *
 * <p>模板方法模式：本类提供 {@link #tick()} 作为单帧逻辑入口，差异化步骤
 * （初始参数、难度递进、Boss 血量）由 {@link BaseGame} 的子类通过钩子方法配置本 Model 字段实现。</p>
 *
 * @author hitsz
 */
public class GameModel {

    private static final String TAG = "GameModel";

    final HeroAircraft heroAircraft;
    final List<AbstractAircraft> enemyAircrafts;
    final List<BaseBullet> heroBullets;
    final List<BaseBullet> enemyBullets;
    final List<AbstractProp> props;

    // 敌机工厂（工厂方法模式）
    private final EnemyFactory mobEnemyFactory = new MobEnemyFactory();
    private final EnemyFactory eliteEnemyFactory = new EliteEnemyFactory();
    private final EnemyFactory elitePlusEnemyFactory = new ElitePlusEnemyFactory();
    private final EnemyFactory aceEnemyFactory = new AceEnemyFactory();
    private final EnemyFactory bossEnemyFactory = new BossEnemyFactory();

    // 可由子类初始化 / 调整的关卡参数
    int enemyMaxNumber = 3;
    int enemyBulletLimit = 10;
    double enemySpawnCycle = 20;
    double heroShootCycle = 20;
    double enemyShootCycle = 20;
    int bossScoreThreshold = -1;
    double mobProb = 0.4;
    double eliteProb = 0.3;
    double elitePlusProb = 0.15;
    int progressInterval = 0;
    double enemySpeedFactor = 1.0;
    double enemyHpFactor = 1.0;

    // 内部状态
    private int enemySpawnCounter = 0;
    private int heroShootCounter = 0;
    private int enemyShootCounter = 0;
    private int tickCount = 0;
    private int nextEnemyShooter;

    int score = 0;
    boolean bossAlive = false;
    int bossSpawnCount = 0;

    private final Random random = new Random();
    private final AudioManager audioManager;

    /** 难度配置回调（由 BaseGame 子类的钩子方法提供） */
    private final GameConfigCallback configCallback;

    private static final String[] ELITE_PROP_TYPES = {"hp", "fire", "superFire"};
    private static final String[] ELITE_PLUS_PROP_TYPES = {"hp", "fire", "superFire", "bomb"};
    private static final String[] ALL_PROP_TYPES = {"hp", "fire", "superFire", "bomb", "freeze"};

    public interface GameConfigCallback {
        /** 本次召唤 Boss 的血量 */
        int getBossHp();

        /** Boss 召唤后回调 */
        void afterBossSpawn();

        /** 难度递进 */
        void progressDifficulty();
    }

    public GameModel(AudioManager audioManager, GameConfigCallback configCallback) {
        this.audioManager = audioManager;
        this.configCallback = configCallback;
        this.heroAircraft = HeroAircraft.getInstance();
        this.enemyAircrafts = new LinkedList<>();
        this.heroBullets = new LinkedList<>();
        this.enemyBullets = new LinkedList<>();
        this.props = new LinkedList<>();
    }

    public HeroAircraft getHeroAircraft() {
        return heroAircraft;
    }

    public List<AbstractAircraft> getEnemyAircrafts() {
        return enemyAircrafts;
    }

    public List<BaseBullet> getHeroBullets() {
        return heroBullets;
    }

    public List<BaseBullet> getEnemyBullets() {
        return enemyBullets;
    }

    public List<AbstractProp> getProps() {
        return props;
    }

    public int getScore() {
        return score;
    }

    /** 单帧逻辑（原 Swing 版 TimerTask.run() 的全部内容） */
    public void tick() {
        tickCount++;
        checkProgress();

        enemySpawnCounter++;
        if (enemySpawnCounter >= enemySpawnCycle) {
            enemySpawnCounter = 0;
            if (enemyAircrafts.size() < enemyMaxNumber) {
                if (bossScoreThreshold >= 0 && !bossAlive && score >= bossScoreThreshold) {
                    spawnBoss();
                } else {
                    spawnEnemy();
                }
            }
        }

        // 先推进实体，再用本帧的新位置做碰撞检测，最后统一清除失效对象。
        shootAction();
        bulletsMoveAction();
        aircraftsMoveAction();
        propsMoveAction();
        crashCheckAction();
        postProcessAction();
    }

    private void checkProgress() {
        if (progressInterval > 0 && tickCount > 0 && tickCount % progressInterval == 0) {
            configCallback.progressDifficulty();
            Log.i(TAG, String.format("当前敌机生成周期：%.2f，敌机速度：%.2f，敌机血量提升因子：%.2f",
                    enemySpawnCycle * GameConfig.TIME_INTERVAL / 1000.0,
                    Math.min(GameConfig.MAX_ENEMY_FALL_SPEED, 6.0 * enemySpeedFactor),
                    enemyHpFactor));
        }
    }

    private void spawnEnemy() {
        double choice = random.nextDouble();
        if (choice < mobProb) {
            spawn(mobEnemyFactory, ImageManager.MOB_ENEMY_IMAGE, 0, 6, 30);
        } else if (choice < mobProb + eliteProb) {
            spawn(eliteEnemyFactory, ImageManager.ELITE_ENEMY_IMAGE, 0, 5, 60);
        } else if (choice < mobProb + eliteProb + elitePlusProb) {
            spawn(elitePlusEnemyFactory, ImageManager.ELITE_PLUS_ENEMY_IMAGE, 2, 4, 90);
        } else {
            spawn(aceEnemyFactory, ImageManager.ACE_ENEMY_IMAGE, 2, 3, 120);
        }
    }

    private void spawn(EnemyFactory factory, Bitmap image, int speedX, int baseSpeed, int baseHp) {
        int width = image.getWidth();
        int height = image.getHeight();
        int x = GameConfig.WINDOW_WIDTH < width ? GameConfig.WINDOW_WIDTH / 2
                : width / 2 + random.nextInt(GameConfig.WINDOW_WIDTH - width + 1);
        int y = height / 2 + Math.min(110, GameConfig.WINDOW_HEIGHT / 12);
        for (AbstractAircraft other : enemyAircrafts) {
            if (!other.notValid()
                    && Math.abs(x - other.getLocationX()) < (width + other.getWidth()) / 2
                    && Math.abs(y - other.getLocationY()) < (height + other.getHeight()) / 2) {
                return;
            }
        }

        // 后期提高敌机速度时仍限制下落速度，避免直射敌弹被飞机追上。
        int fallSpeed = Math.min(GameConfig.MAX_ENEMY_FALL_SPEED,
                (int) Math.round(baseSpeed * enemySpeedFactor));
        int direction = random.nextBoolean() ? 1 : -1;
        enemyAircrafts.add(factory.createEnemy(x, y, direction * speedX, fallSpeed,
                (int) (baseHp * enemyHpFactor)));
    }

    private void spawnBoss() {
        int hp = configCallback.getBossHp();
        int y = ImageManager.BOSS_ENEMY_IMAGE.getHeight() / 2
                + Math.min(110, GameConfig.WINDOW_HEIGHT / 12);
        AbstractAircraft boss = bossEnemyFactory.createEnemy(
                GameConfig.WINDOW_WIDTH / 2, y, 4, 0, hp);
        enemyAircrafts.add(boss);
        bossAlive = true;
        audioManager.startBossBgm();
        Log.i(TAG, "产生BOSS敌机, 血量：" + hp);
        configCallback.afterBossSpawn();
    }

    private void shootAction() {
        heroShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }
        enemyShootCounter++;
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            fireEnemyVolley();
        }
    }

    /** 每个射击周期只让一架敌机开火，避免整屏同时齐射。 */
    private void fireEnemyVolley() {
        int remaining = enemyBulletLimit - enemyBullets.size();
        int count = enemyAircrafts.size();
        for (int i = 0; i < count && remaining > 0; i++) {
            nextEnemyShooter %= count;
            AbstractAircraft enemy = enemyAircrafts.get(nextEnemyShooter++);
            if (enemy.notValid()) {
                continue;
            }
            List<BaseBullet> volley = enemy.shoot();
            // 弹量不足时跳过这一轮，避免把双排或环形弹幕截成半组。
            if (!volley.isEmpty() && volley.size() <= remaining) {
                enemyBullets.addAll(volley);
                return;
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }

    private void propsMoveAction() {
        for (AbstractProp prop : props) {
            prop.forward();
        }
    }

    private void crashCheckAction() {
        // 敌机子弹攻击英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet) || bullet.crash(heroAircraft)) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }

        // 英雄机子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    audioManager.playBulletHit();
                    if (enemyAircraft.notValid()) {
                        if (enemyAircraft instanceof BossEnemy) {
                            score += 100;
                            bossAlive = false;
                            bossScoreThreshold += 300;
                            audioManager.stopBossBgm();
                            generateProps(enemyAircraft, ALL_PROP_TYPES, 3, 1.0);
                        } else if (enemyAircraft instanceof AceEnemy) {
                            score += 40;
                            generateProps(enemyAircraft, ALL_PROP_TYPES, 1, 0.6);
                        } else if (enemyAircraft instanceof ElitePlusEnemy) {
                            score += 30;
                            generateProps(enemyAircraft, ELITE_PLUS_PROP_TYPES, 1, 0.5);
                        } else if (enemyAircraft instanceof EliteEnemy) {
                            score += 20;
                            generateProps(enemyAircraft, ELITE_PROP_TYPES, 1, 0.3);
                        } else {
                            score += 10;
                        }
                    }
                }
            }
        }

        // 英雄机 与 敌机 相撞
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft.notValid()) {
                continue;
            }
            if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                enemyAircraft.vanish();
                heroAircraft.decreaseHp(Integer.MAX_VALUE);
            }
        }

        // 我方获得道具，道具生效（炸弹/冰冻走观察者模式）
        for (AbstractProp prop : props) {
            if (prop.notValid()) {
                continue;
            }
            if (heroAircraft.crash(prop) || prop.crash(heroAircraft)) {
                if (prop instanceof BombProp bombProp) {
                    audioManager.playBombExplosion();
                    registerAllObservers(bombProp);
                    bombProp.activate(heroAircraft);
                    score += bombProp.getTotalScore();
                } else if (prop instanceof FreezeProp freezeProp) {
                    audioManager.playGetSupply();
                    registerAllObservers(freezeProp);
                    freezeProp.activate(heroAircraft);
                } else {
                    audioManager.playGetSupply();
                    prop.activate(heroAircraft);
                }
                prop.vanish();
            }
        }
    }

    private void registerAllObservers(PropSubject subject) {
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (enemy.notValid()) {
                continue;
            }
            if (enemy instanceof PropObserver po) {
                subject.register(po);
            }
        }
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            subject.register(bullet);
        }
    }

    private void generateProps(AbstractAircraft aircraft, String[] propTypes, int count, double probability) {
        if (random.nextDouble() > probability) {
            return;
        }
        for (int i = 0; i < count; i++) {
            String type = propTypes[random.nextInt(propTypes.length)];
            int offsetX = (count > 1) ? (i - count / 2) * 30 : 0;
            AbstractProp prop = PropFactory.createProp(type,
                    aircraft.getLocationX() + offsetX,
                    aircraft.getLocationY(), 0, 5);
            props.add(prop);
        }
    }

    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
    }

    /** 设置英雄机位置（Controller 输入） */
    public void setHeroLocation(float x, float y) {
        float halfWidth = Math.min(heroAircraft.getWidth(), GameConfig.WINDOW_WIDTH) / 2f;
        float halfHeight = Math.min(heroAircraft.getHeight(), GameConfig.WINDOW_HEIGHT) / 2f;
        heroAircraft.setLocation(
                Math.max(halfWidth, Math.min(GameConfig.WINDOW_WIDTH - halfWidth, x)),
                Math.max(halfHeight, Math.min(GameConfig.WINDOW_HEIGHT - halfHeight, y)));
    }
}
