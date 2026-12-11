package com.example.android_pomodoro;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

/**
 * 主界面：倒计时 + 记录列表。计时用 CountDownTimer。
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQ_NOTIFY = 1001;

    private FocusRingView ring;
    private EditText etTask;
    private TextView tvSummary, tvStatus, tvEmpty;
    private Button btnStart, btnReset, btnClear;
    private RecyclerView recycler;
    private RecordAdapter adapter;

    private CountDownTimer timer;      // 计时器对象，暂停/重置时要 cancel
    private long totalMillis;          // 本轮总时长
    private long remainingMillis;      // 剩余时长，暂停时保存
    private boolean running = false;
    private boolean finished = false;

    private FocusDao dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 锁定竖屏：写在代码里，替代清单里的 android:screenOrientation
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        setContentView(R.layout.activity_main);   // 加载布局

        dao = App.db().focusDao();
        ring = findViewById(R.id.ring);
        etTask = findViewById(R.id.etTask);
        tvSummary = findViewById(R.id.tvSummary);
        tvStatus = findViewById(R.id.tvStatus);
        tvEmpty = findViewById(R.id.tvEmpty);
        btnStart = findViewById(R.id.btnStart);
        btnReset = findViewById(R.id.btnReset);
        btnClear = findViewById(R.id.btnClear);
        recycler = findViewById(R.id.recycler);

        // RecyclerView 必须设置 LayoutManager，否则不显示任何条目
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecordAdapter();
        recycler.setAdapter(adapter);

        totalMillis = 25 * 60 * 1000L;   // 默认 25 分钟
        remainingMillis = totalMillis;
        updateRing();

        // 三个时长按钮共用一个监听，靠 tag 区分分钟数
        View.OnClickListener durationClick = v -> {
            if (running) return;          // 计时中不允许改时长
            int min = Integer.parseInt(v.getTag().toString());
            totalMillis = min * 60 * 1000L;
            remainingMillis = totalMillis;
            updateRing();
        };
        findViewById(R.id.btn25).setOnClickListener(durationClick);
        findViewById(R.id.btn5).setOnClickListener(durationClick);
        findViewById(R.id.btn45).setOnClickListener(durationClick);

        btnStart.setOnClickListener(v -> {
            if (finished) {               // 上一轮结束后按钮变成"再来一轮"
                finished = false;
                remainingMillis = totalMillis;
                startTimer();
                return;
            }
            if (running) pauseTimer(); else startTimer();
        });
        btnReset.setOnClickListener(v -> resetTimer());
        btnClear.setOnClickListener(v -> confirmClear());

        createChannel();
        askNotificationPermission();
        refreshList();
    }

    /** 开始或继续计时 */
    private void startTimer() {
        running = true;
        finished = false;
        btnStart.setText("暂停");
        tvStatus.setText("专注中…手机放远一点");

        // 每 200ms 刷新一次界面
        timer = new CountDownTimer(remainingMillis, 200) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateRing();
            }

            @Override
            public void onFinish() {
                remainingMillis = 0;
                running = false;
                finished = true;
                updateRing();
                onFocusDone();
            }
        }.start();
    }

    private void pauseTimer() {
        if (timer != null) timer.cancel();  // cancel 后剩余时间由自己保存
        running = false;
        btnStart.setText("继续");
        tvStatus.setText("已暂停，随时可以继续");
    }

    private void resetTimer() {
        if (timer != null) timer.cancel();
        running = false;
        finished = false;
        remainingMillis = totalMillis;
        btnStart.setText("开始");
        tvStatus.setText("准备好就开始");
        updateRing();
    }

    /** 刷新圆环与文字 */
    private void updateRing() {
        long sec = remainingMillis / 1000;
        String time = String.format(Locale.getDefault(), "%02d:%02d", sec / 60, sec % 60);
        float progress = totalMillis == 0 ? 0 : 1f - (float) remainingMillis / totalMillis;
        ring.setProgress(progress, time, finished ? "完成一轮！" : (running ? "专注中" : "点击开始"));
    }

    /** 一轮结束时：落库 + 通知 + 刷新列表 */
    private void onFocusDone() {
        int minutes = (int) (totalMillis / 60000);
        String task = etTask.getText().toString().trim();
        if (TextUtils.isEmpty(task)) task = "未命名的专注";

        // 写库放到子线程，写完再回主线程刷新列表
        final String finalTask = task;
        final int finalMinutes = minutes;
        App.executor().execute(() -> {
            dao.insert(new FocusRecord(finalTask, finalMinutes, System.currentTimeMillis()));
            refreshList();
        });

        btnStart.setText("再来一轮");
        tvStatus.setText("已完成 " + minutes + " 分钟，休息 5 分钟吧");
        notifyDone(task, minutes);
        Toast.makeText(this, "完成一轮：" + task, Toast.LENGTH_SHORT).show();
    }

    /** 清空记录前先确认，避免误触 */
    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("清空记录")
                .setMessage("所有专注记录会被删除，无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("确定清空", (d, w) -> {
                    App.executor().execute(() -> {
                        dao.clear();
                        refreshList();
                    });
                    Toast.makeText(this, "记录已清空", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    /** 读数据库（子线程），回到主线程刷新统计、列表和空状态 */
    private void refreshList() {
        App.executor().execute(() -> {
            List<FocusRecord> list = dao.findAll();
            FocusSummary s = dao.summary();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;   // 页面已销毁就别再碰控件
                tvSummary.setText(String.format(Locale.getDefault(),
                        "累计专注 %d 分钟 · %d 次", s.minutes, s.count));
                adapter.submit(list);

                boolean empty = list.isEmpty();
                tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                btnClear.setVisibility(empty ? View.GONE : View.VISIBLE);
            });
        });
    }

    /** 通知渠道：Android 8.0 起必须先建渠道才能发通知 */
    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(
                "focus_done", "专注完成提醒", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("番茄钟结束时提醒");
        nm.createNotificationChannel(ch);
    }

    /** Android 13 起通知要动态申请权限 */
    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        }
    }

    private void notifyDone(String task, int minutes) {
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, "focus_done")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("专注完成")
                .setContentText(task + " · " + minutes + " 分钟")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(1, b.build());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFY && grantResults.length > 0
                && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "没给通知权限，结束时不会有提醒", Toast.LENGTH_SHORT).show();
        }
    }

    // Activity 销毁时取消计时器，避免泄漏
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
