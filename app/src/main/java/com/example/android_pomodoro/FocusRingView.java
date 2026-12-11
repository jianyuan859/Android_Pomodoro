package com.example.android_pomodoro;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * 自定义 View：圆形进度环 + 中间时间文字。
 * 绘制流程：构造 → onMeasure → onSizeChanged → onDraw；坐标单位是 px。
 * 颜色全部从主题属性取，浅色 / 深色自动适配。
 */
public class FocusRingView extends View {

    private Paint trackPaint;      // 底环画笔
    private Paint progressPaint;   // 进度画笔
    private Paint textPaint;       // 文字画笔
    private RectF arcRect = new RectF(); // 画弧用的矩形范围

    private int colorTextMain;     // 时间文字颜色
    private int colorTextHint;     // 副标题颜色

    private float progress = 0f;   // 0~1，已完成比例
    private String timeText = "25:00";
    private String hintText = "点击开始，专注 25 分钟";

    public FocusRingView(Context context) {
        super(context);
        init();
    }

    public FocusRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FocusRingView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    /** 从当前主题解析颜色属性，返回实际色值 */
    private int themeColor(int attrRes, int fallback) {
        TypedValue tv = new TypedValue();
        if (getContext().getTheme().resolveAttribute(attrRes, tv, true)) {
            if (tv.resourceId != 0) {
                return getContext().getColor(tv.resourceId);
            }
            if (tv.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return tv.data;
            }
        }
        return fallback;
    }

    /** 初始化三支画笔 */
    private void init() {
        float density = getResources().getDisplayMetrics().density; // 1dp = density px

        int colorTrack = themeColor(com.google.android.material.R.attr.colorSurfaceVariant, 0xFFE8EAF6);
        int colorProgress = themeColor(com.google.android.material.R.attr.colorPrimary, 0xFF4F46E5);
        colorTextMain = themeColor(com.google.android.material.R.attr.colorOnSurface, 0xFF0F172A);
        colorTextHint = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF64748B);

        trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG); // 抗锯齿，否则圆边有毛刺
        trackPaint.setColor(colorTrack);
        trackPaint.setStyle(Paint.Style.STROKE);       // 只画描边，不填充
        trackPaint.setStrokeWidth(18 * density);

        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setColor(colorProgress);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(18 * density);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(colorTextMain);
        textPaint.setTextAlign(Paint.Align.CENTER);   // 以 x 为中心对齐
        textPaint.setTextSize(40 * density);
        textPaint.setFakeBoldText(true);
    }

    /** 外部调用：更新进度（0~1）与文字 */
    public void setProgress(float p, String time, String hint) {
        this.progress = Math.max(0f, Math.min(1f, p));
        this.timeText = time;
        this.hintText = hint;
        invalidate();   // 请求重绘：不调用它，画面不会变
    }

    /** onMeasure：画成正方形，取宽高较小值 */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int size = Math.min(w, h);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float stroke = 18 * getResources().getDisplayMetrics().density;
        float inset = stroke;   // 留出描边宽度，否则圆弧会被裁掉一半
        arcRect.set(inset, inset, w - inset, h - inset);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;

        // 1) 底环：画一个整圆（起始角 -90 度 = 12 点方向）
        canvas.drawArc(arcRect, -90f, 360f, false, trackPaint);

        // 2) 进度弧：sweepAngle 为正表示顺时针
        canvas.drawArc(arcRect, -90f, 360f * progress, false, progressPaint);

        // 3) 中间时间
        textPaint.setTextSize(40 * getResources().getDisplayMetrics().density);
        textPaint.setFakeBoldText(true);
        textPaint.setColor(colorTextMain);
        canvas.drawText(timeText, cx, cy + 10, textPaint);

        // 4) 副标题：字小一点、颜色浅一点
        textPaint.setTextSize(15 * getResources().getDisplayMetrics().density);
        textPaint.setFakeBoldText(false);
        textPaint.setColor(colorTextHint);
        canvas.drawText(hintText, cx, cy + 48, textPaint);
    }
}