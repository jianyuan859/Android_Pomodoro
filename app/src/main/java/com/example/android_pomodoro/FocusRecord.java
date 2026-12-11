package com.example.android_pomodoro;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** 一条专注记录（Room 实体，自动建表） */
@Entity(tableName = "focus_record")
public class FocusRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String task = "";          // 这一轮专注做的事，例如"复习 Vue 组件"

    public int minutes;               // 时长（分钟）

    public long finishedAt;           // 完成时间戳（毫秒）

    public FocusRecord(@NonNull String task, int minutes, long finishedAt) {
        this.task = task;
        this.minutes = minutes;
        this.finishedAt = finishedAt;
    }
}
