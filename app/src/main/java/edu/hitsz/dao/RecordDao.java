package edu.hitsz.dao;

import java.util.List;

/**
 * 排行榜数据访问对象接口
 * 定义对玩家得分记录的所有标准操作
 * @author hitsz
 */
public interface RecordDao {

    /**
     * 获取当前难度下的所有得分记录（已按分数降序排序）
     */
    List<PlayerRecord> getAllRecords();

    /**
     * 新增一条得分记录并持久化
     */
    void addRecord(PlayerRecord record);

    /**
     * 按序号（榜单中从 1 开始的名次）删除一条记录
     * @return 删除是否成功
     */
    boolean deleteRecord(int rank);

    /**
     * 在控制台打印当前排行榜
     */
    void printRanking();
}
