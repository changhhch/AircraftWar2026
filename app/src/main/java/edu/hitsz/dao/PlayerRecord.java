package edu.hitsz.dao;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 玩家得分记录值对象（VO）
 * DAO 模式中的 ValueObject 角色，封装一条得分记录的全部字段
 * @author hitsz
 */
public class PlayerRecord implements Serializable, Comparable<PlayerRecord> {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private String playerName;
    private int score;
    private LocalDateTime recordTime;

    public PlayerRecord(String playerName, int score, LocalDateTime recordTime) {
        this.playerName = playerName;
        this.score = score;
        this.recordTime = recordTime;
    }

    public PlayerRecord(String playerName, int score) {
        this(playerName, score, LocalDateTime.now());
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public LocalDateTime getRecordTime() {
        return recordTime;
    }

    public void setRecordTime(LocalDateTime recordTime) {
        this.recordTime = recordTime;
    }

    public String getFormattedTime() {
        return recordTime.format(FORMATTER);
    }

    /**
     * 按分数降序排列；分数相同则按时间升序（早记录排前）
     */
    @Override
    public int compareTo(PlayerRecord o) {
        int diff = Integer.compare(o.score, this.score);
        if (diff != 0) {
            return diff;
        }
        return this.recordTime.compareTo(o.recordTime);
    }

    @Override
    public String toString() {
        return playerName + "," + score + "," + getFormattedTime();
    }
}
