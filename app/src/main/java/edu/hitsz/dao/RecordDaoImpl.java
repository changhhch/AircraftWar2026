package edu.hitsz.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RecordDao 的 SQLite 实现（Android 版）。
 *
 * <p>Swing 版用文本文件按难度持久化（{@code records/records_<DIFF>.txt}）；
 * Android 改为 SQLite（{@link RankDbHelper}），按 {@code difficulty} 列区分。
 * {@link RecordDao} 接口签名保持不变，仅实现层替换——面向接口编程的价值。</p>
 *
 * @author hitsz
 */
public class RecordDaoImpl implements RecordDao {

    private static final String TAG = "RecordDaoImpl";
    private static final DateTimeFormatter DB_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String difficulty;
    private final RankDbHelper dbHelper;

    public RecordDaoImpl(Context context, String difficulty) {
        this.difficulty = difficulty == null ? "DEFAULT" : difficulty.toUpperCase();
        this.dbHelper = RankDbHelper.getInstance(context);
    }

    @Override
    public List<PlayerRecord> getAllRecords() {
        List<PlayerRecord> records = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        // 实验四：同一张表按难度筛选，分数相同则按记录时间从早到晚排列。
        Cursor cursor = db.query(
                RankDbHelper.TABLE_NAME,
                new String[]{RankDbHelper.COL_NAME, RankDbHelper.COL_SCORE, RankDbHelper.COL_TIME},
                RankDbHelper.COL_DIFFICULTY + "=?",
                new String[]{difficulty},
                null, null,
                RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_TIME + " ASC");
        try {
            while (cursor.moveToNext()) {
                String name = cursor.getString(0);
                int score = cursor.getInt(1);
                LocalDateTime time;
                try {
                    time = LocalDateTime.parse(cursor.getString(2), DB_FORMATTER);
                } catch (Exception e) {
                    time = LocalDateTime.now();
                }
                records.add(new PlayerRecord(name, score, time));
            }
        } finally {
            cursor.close();
        }
        // 与 Swing 版一致：内存中再排一次，保证分数降序、同分时间升序
        Collections.sort(records);
        return records;
    }

    @Override
    public void addRecord(PlayerRecord record) {
        if (record == null) {
            return;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(RankDbHelper.COL_DIFFICULTY, difficulty);
        cv.put(RankDbHelper.COL_NAME, record.getPlayerName());
        cv.put(RankDbHelper.COL_SCORE, record.getScore());
        cv.put(RankDbHelper.COL_TIME, record.getRecordTime().format(DB_FORMATTER));
        db.insert(RankDbHelper.TABLE_NAME, null, cv);
        Log.i(TAG, "新增记录: " + record);
    }

    /**
     * 按序号（榜单中从 1 开始的名次）删除一条记录。
     */
    @Override
    public boolean deleteRecord(int rank) {
        List<PlayerRecord> records = getAllRecords();
        // 界面名次从 1 开始，先换成当前难度的有序结果中的索引。
        int index = rank - 1;
        if (index < 0 || index >= records.size()) {
            return false;
        }
        PlayerRecord target = records.get(index);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(RankDbHelper.TABLE_NAME,
                RankDbHelper.COL_DIFFICULTY + "=? AND " + RankDbHelper.COL_NAME + "=? AND "
                        + RankDbHelper.COL_SCORE + "=? AND " + RankDbHelper.COL_TIME + "=?",
                new String[]{
                        difficulty,
                        target.getPlayerName(),
                        String.valueOf(target.getScore()),
                        target.getRecordTime().format(DB_FORMATTER)
                });
        return rows > 0;
    }

    @Override
    public void printRanking() {
        List<PlayerRecord> records = getAllRecords();
        Log.i(TAG, "**************************************");
        Log.i(TAG, "              得分排行榜  [" + difficulty + "]");
        Log.i(TAG, "**************************************");
        if (records.isEmpty()) {
            Log.i(TAG, "(暂无记录)");
            return;
        }
        for (int i = 0; i < records.size(); i++) {
            PlayerRecord r = records.get(i);
            Log.i(TAG, "第" + (i + 1) + "名: " + r.getPlayerName()
                    + "," + r.getScore() + "," + r.getFormattedTime());
        }
    }

    public String getDifficulty() {
        return difficulty;
    }
}
