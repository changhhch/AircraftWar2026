package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import edu.hitsz.aircraft.AceEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.R;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.FireProp;
import edu.hitsz.prop.FreezeProp;
import edu.hitsz.prop.HpProp;
import edu.hitsz.prop.SuperFireProp;

import java.util.HashMap;
import java.util.Map;

/**
 * 综合管理图片的加载与访问（Android 版）。
 *
 * <p>Swing 版用 {@code ImageIO.read(new FileInputStream("src/images/xxx"))} 静态加载
 * {@code BufferedImage}；Android 改为 {@link BitmapFactory#decodeResource} 从
 * {@code res/drawable} 加载 {@link Bitmap}，需在游戏启动时通过 {@link #init(Context)}
 * 传入 Context 一次性加载并缓存。</p>
 *
 * @author hitsz
 */
public class ImageManager {

    private static final String TAG = "ImageManager";

    /**
     * 类名-图片 映射，存储各实体的图片。
     * 使用 CLASSNAME_IMAGE_MAP.get(obj.getClass().getName()) 获取对象对应图片。
     */
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_EASY;
    public static Bitmap BACKGROUND_NORMAL;
    public static Bitmap BACKGROUND_HARD;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ACE_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_BULLET_IMAGE;
    public static Bitmap PROP_BULLET_PLUS_IMAGE;
    public static Bitmap PROP_BOMB_IMAGE;
    public static Bitmap PROP_FREEZE_IMAGE;

    private static boolean initialized = false;

    /**
     * 初始化所有图片资源。使用 applicationContext 避免持有 Activity 导致泄漏。
     * 在 BaseGame.surfaceCreated 中调用。
     */
    public static synchronized void init(Context context) {
        if (initialized) {
            return;
        }
        Context app = context.getApplicationContext();

        BACKGROUND_IMAGE = decode(app, R.drawable.bg);
        BACKGROUND_EASY = decode(app, R.drawable.bg2);
        BACKGROUND_NORMAL = decode(app, R.drawable.bg3);
        BACKGROUND_HARD = decode(app, R.drawable.bg4);

        HERO_IMAGE = decode(app, R.drawable.hero);
        MOB_ENEMY_IMAGE = decode(app, R.drawable.mob);
        ELITE_ENEMY_IMAGE = decode(app, R.drawable.elite);
        ELITE_PLUS_ENEMY_IMAGE = decode(app, R.drawable.eliteplus);
        ACE_ENEMY_IMAGE = decode(app, R.drawable.elitepro);
        BOSS_ENEMY_IMAGE = decode(app, R.drawable.boss);
        HERO_BULLET_IMAGE = decode(app, R.drawable.bullet_hero);
        ENEMY_BULLET_IMAGE = decode(app, R.drawable.bullet_enemy);
        PROP_BLOOD_IMAGE = decode(app, R.drawable.prop_blood);
        PROP_BULLET_IMAGE = decode(app, R.drawable.prop_bullet);
        PROP_BULLET_PLUS_IMAGE = decode(app, R.drawable.prop_bulletplus);
        PROP_BOMB_IMAGE = decode(app, R.drawable.prop_bomb);
        PROP_FREEZE_IMAGE = decode(app, R.drawable.prop_freeze);

        // 实体按自身类型查找图像，绘制和碰撞尺寸都复用已解码的 Bitmap。
        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(ElitePlusEnemy.class.getName(), ELITE_PLUS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(AceEnemy.class.getName(), ACE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HpProp.class.getName(), PROP_BLOOD_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FireProp.class.getName(), PROP_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SuperFireProp.class.getName(), PROP_BULLET_PLUS_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombProp.class.getName(), PROP_BOMB_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeProp.class.getName(), PROP_FREEZE_IMAGE);

        initialized = true;
        Log.i(TAG, "图片资源加载完成");
    }

    private static Bitmap decode(Context app, int resId) {
        Bitmap bmp = BitmapFactory.decodeResource(app.getResources(), resId);
        if (bmp == null) {
            Log.e(TAG, "图片加载失败: resId=" + resId);
        }
        return bmp;
    }

    public static Bitmap get(String className) {
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }

    /**
     * 按难度获取游戏地图背景图。
     */
    public static Bitmap getBackgroundByDifficulty(String difficulty) {
        if (difficulty == null) {
            return BACKGROUND_IMAGE;
        }
        switch (difficulty.toUpperCase()) {
            case "EASY":
                return BACKGROUND_EASY;
            case "NORMAL":
                return BACKGROUND_NORMAL;
            case "HARD":
                return BACKGROUND_HARD;
            default:
                return BACKGROUND_IMAGE;
        }
    }
}
