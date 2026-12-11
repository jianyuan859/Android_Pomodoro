package com.example.android_pomodoro;

import android.app.Application;

import androidx.room.Room;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application：进程入口。
 * 这里做两件事：初始化 Room 单例、提供全局单线程执行器（数据库读写都放子线程）。
 */
public class App extends Application {

    private static App instance;
    private AppDatabase db;

    /** 单线程池：Room 的读写统一排队执行，避免主线程卡顿，也天然避免并发写冲突 */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        // Room.databaseBuilder(上下文, 数据库类, 数据库文件名)
        db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, "focus.db")
                .fallbackToDestructiveMigration(true)
                .build();
    }

    public static AppDatabase db() {
        return instance.db;
    }

    /** 数据库操作统一用这个执行器，不要在主线程直接查 */
    public static ExecutorService executor() {
        return instance.executor;
    }
}