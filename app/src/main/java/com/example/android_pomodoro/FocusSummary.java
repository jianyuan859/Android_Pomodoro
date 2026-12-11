package com.example.android_pomodoro;


/** 统计结果投影类：SQL 列名自动映射到同名字段 */
public class FocusSummary {
    public int minutes;   // 总专注分钟数，对应 SQL 别名 minutes
    public int count;     // 总次数，对应 SQL 别名 count
}

