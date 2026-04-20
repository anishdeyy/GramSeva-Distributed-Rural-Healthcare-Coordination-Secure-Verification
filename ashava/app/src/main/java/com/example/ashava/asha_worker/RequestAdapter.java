package com.example.ashava.asha_worker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ashava.R;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Map;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.ViewHolder> {

    private List<Map<String, Object>> requests;
    private OnAcceptClickListener listener;

    public interface OnAcceptClickListener {
        void onAcceptClick(String requestId);
    }

    public RequestAdapter(List<Map<String, Object>> requests, OnAcceptClickListener listener) {
        this.requests = requests;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map<String, Object> request = requests.get(position);
        holder.tvServiceType.setText(String.valueOf(request.get("serviceType")));
        holder.tvDescription.setText(String.valueOf(request.get("description")));
        
        boolean isUrgent = Boolean.TRUE.equals(request.get("isUrgent"));
        holder.tvUrgentTag.setVisibility(isUrgent ? View.VISIBLE : View.GONE);

        holder.btnAccept.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAcceptClick(String.valueOf(request.get("requestId")));
            }
        });
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvServiceType, tvDescription, tvUrgentTag, tvTimestamp;
        MaterialButton btnAccept;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvServiceType = itemView.findViewById(R.id.tvServiceType);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvUrgentTag = itemView.findViewById(R.id.tvUrgentTag);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            btnAccept = itemView.findViewById(R.id.btnAccept);
        }
    }
}