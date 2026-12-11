package com.example.android_pomodoro;

import androidx.room.Database;
import androidx.room.RoomDatabase;

/** 数据库容器：声明实体、版本号、是否导出 schema */
@Database(entities = {FocusRecord.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    /** 抽象方法，Room 自动实现，返回 DAO 实例 */
    public abstract FocusDao focusDao();
}
