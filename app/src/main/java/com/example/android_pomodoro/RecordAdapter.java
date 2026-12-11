package com.example.android_pomodoro;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView 适配器：造壳、填内容、复用。
 */
public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.VH> {

    private final List<FocusRecord> data = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());

    /** 外部刷新数据：先清空再添加，最后 notifyDataSetChanged */
    public void submit(List<FocusRecord> list) {
        data.clear();
        data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // 加载条目布局，不立即挂到父容器
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_record, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        FocusRecord r = data.get(position);
        holder.tvTask.setText(r.task);
        holder.tvMinutes.setText(r.minutes + " 分钟");
        holder.tvTime.setText(fmt.format(new Date(r.finishedAt)));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    /** ViewHolder：缓存 findViewById 的结果，避免滚动时反复查找 */
    static class VH extends RecyclerView.ViewHolder {
        TextView tvTask, tvMinutes, tvTime;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTask = itemView.findViewById(R.id.tvTask);
            tvMinutes = itemView.findViewById(R.id.tvMinutes);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }
}
