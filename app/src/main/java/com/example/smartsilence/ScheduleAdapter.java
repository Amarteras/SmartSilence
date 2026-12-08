package com.example.smartsilence;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ViewHolder> {

    private List<ClassScheduleEntity> schedules;

    public ScheduleAdapter(List<ClassScheduleEntity> schedules) {
        this.schedules = schedules;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime;

        ViewHolder(View view) {
            super(view);
            tvTime = view.findViewById(android.R.id.text1);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        ClassScheduleEntity schedule = schedules.get(position);
        SimpleDateFormat format = new SimpleDateFormat("HH:mm dd/MM/yyyy");
        holder.tvTime.setText(format.format(new Date(schedule.startTime)) + " - " + format.format(new Date(schedule.endTime)) + " at " + (schedule.location != null ? schedule.location : "N/A"));
    }

    @Override
    public int getItemCount() {
        return schedules.size();
    }
}