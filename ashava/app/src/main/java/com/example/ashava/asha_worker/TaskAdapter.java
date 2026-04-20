package com.example.ashava.asha_worker;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ashava.R;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.ViewHolder> {

    private List<HealthRequest> taskList;
    private OnTaskClickListener listener;
    private boolean isAsha;

    private static final int COLOR_ORANGE = Color.parseColor("#FF7043");
    private static final int COLOR_RED    = Color.parseColor("#D32F2F");

    public interface OnTaskClickListener {
        void onActionClick(HealthRequest request);
    }

    public TaskAdapter(List<HealthRequest> taskList, boolean isAsha, OnTaskClickListener listener) {
        this.taskList = taskList;
        this.isAsha   = isAsha;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HealthRequest task = taskList.get(position);

        holder.tvType.setText(task.getServiceType());
        holder.tvDesc.setText(task.getDescription());

        // 1. Theme color based on urgency
        boolean urgent = task.isUrgent();
        int accentColor = urgent ? COLOR_RED : COLOR_ORANGE;

        // Apply to Top Accent Bar
        holder.topBar.setBackgroundColor(accentColor);

        // Apply to Service Dot (Programmatic Oval)
        GradientDrawable dotShape = new GradientDrawable();
        dotShape.setShape(GradientDrawable.OVAL);
        dotShape.setColor(accentColor);
        holder.dot.setBackground(dotShape);

        // 2. Emergency Tag Styling
        if (urgent) {
            holder.tvEmergency.setVisibility(View.VISIBLE);
            GradientDrawable tagShape = new GradientDrawable();
            tagShape.setCornerRadius(dpToPx(holder.tvEmergency, 22f));
            tagShape.setColor(Color.parseColor("#FFEBEE")); // Light Red Fill
            tagShape.setStroke((int) dpToPx(holder.tvEmergency, 1.5f), COLOR_RED); // Red Border
            holder.tvEmergency.setBackground(tagShape);
            holder.tvEmergency.setTextColor(Color.parseColor("#B71C1C"));
        } else {
            holder.tvEmergency.setVisibility(View.GONE);
        }

        // 3. Role-based Logic
        String status = task.getStatus() != null ? task.getStatus() : "pending";

        if (!isAsha) {
            holder.btnAction.setVisibility(View.GONE);
            holder.tvTimestamp.setText("Status: " + status.toUpperCase());
            holder.tvTimestamp.setTextColor(getStatusColor(status));
            holder.tvTimestamp.setTypeface(null, Typeface.BOLD);
        } else {
            if ("pending".equals(status)) {
                holder.btnAction.setVisibility(View.VISIBLE);
                holder.btnAction.setText("Accept");
                holder.btnAction.setBackgroundTintList(ColorStateList.valueOf(accentColor));
            } else if ("in_progress".equals(status)) {
                holder.btnAction.setVisibility(View.VISIBLE);
                holder.btnAction.setText("Complete");
                holder.btnAction.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
            } else {
                holder.btnAction.setVisibility(View.GONE);
            }
        }

        holder.btnAction.setOnClickListener(v -> listener.onActionClick(task));
    }

    private int getStatusColor(String status) {
        switch (status.toLowerCase()) {
            case "completed": return Color.parseColor("#2E7D32");
            case "in_progress": return Color.parseColor("#1976D2");
            default: return Color.GRAY;
        }
    }

    private float dpToPx(View view, float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, view.getContext().getResources().getDisplayMetrics());
    }

    @Override
    public int getItemCount() { return taskList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvType, tvDesc, tvEmergency, tvTimestamp;
        View topBar, dot;
        MaterialButton btnAction;

        public ViewHolder(View itemView) {
            super(itemView);
            tvType      = itemView.findViewById(R.id.tvServiceType);
            tvDesc      = itemView.findViewById(R.id.tvDescription);
            tvEmergency = itemView.findViewById(R.id.tvEmergencyTag);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            topBar      = itemView.findViewById(R.id.topAccentBar);
            dot         = itemView.findViewById(R.id.serviceDot);
            btnAction   = itemView.findViewById(R.id.btnAccept);
        }
    }
}