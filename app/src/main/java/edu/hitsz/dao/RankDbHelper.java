package edu.hitsz.dao;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜数据库辅助类（SQLiteOpenHelper）。
 *
 * <p>Swing 版用文本文件 {@code records/records_<DIFF>.txt} 持久化；
 * Android 改用 SQLite 数据库，按难度区分记录。表结构：</p>
 * <pre>
 * score_record(
 *   _id          INTEGER PRIMARY KEY AUTOINCREMENT,
 *   difficulty   TEXT    NOT NULL,   -- EASY / NORMAL / HARD
 *   name         TEXT    NOT NULL,
 *   score        INTEGER NOT NULL,
 *   record_time  TEXT    NOT NULL     -- yyyy-MM-dd HH:mm:ss
 * )
 * </pre>
 *
 * @author hitsz
 */
public class RankDbHelper extends SQLiteOpenHelper {

    public static final String TABLE_NAME = "score_record";
    public static final String DB_NAME = "rank.db";
    private static final int DB_VERSION = 1;

    public static final String COL_ID = "_id";
    public static final String COL_DIFFICULTY = "difficulty";
    public static final String COL_NAME = "name";
    public static final String COL_SCORE = "score";
    public static final String COL_TIME = "record_time";

    private static final String CREATE_TABLE =
            "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + COL_DIFFICULTY + " VARCHAR NOT NULL, "
                    + COL_NAME + " VARCHAR NOT NULL, "
                    + COL_SCORE + " INTEGER NOT NULL, "
                    + COL_TIME + " VARCHAR NOT NULL"
                    + ")";

    private static volatile RankDbHelper instance;

    public static RankDbHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (RankDbHelper.class) {
                if (instance == null) {
                    instance = new RankDbHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private RankDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
        onCreate(db);
    }
}
