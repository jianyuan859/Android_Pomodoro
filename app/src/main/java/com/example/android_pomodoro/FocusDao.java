package com.example.android_pomodoro;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/** DAO：SQL 写成注解，Room 编译期生成实现 */
@Dao
public interface FocusDao {

    @Insert
    long insert(FocusRecord record);

    /** 按完成时间倒序，最新的在最上面 */
    @Query("SELECT * FROM focus_record ORDER BY finishedAt DESC")
    List<FocusRecord> findAll();

    /** 统计总分钟数与总次数，结果映射到 FocusSummary 的同名字段 */
    @Query("SELECT IFNULL(SUM(minutes),0) AS minutes, COUNT(*) AS count FROM focus_record")
    FocusSummary summary();

    @Query("DELETE FROM focus_record")
    void clear();
}
