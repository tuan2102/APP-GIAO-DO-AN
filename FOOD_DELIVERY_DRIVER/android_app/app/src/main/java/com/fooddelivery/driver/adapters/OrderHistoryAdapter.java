package com.fooddelivery.driver.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.OrderHistory;
import com.fooddelivery.driver.utils.FormatUtils;
import java.util.List;

public class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.ViewHolder> {
    private final Context context;
    private final List<OrderHistory> list;

    public OrderHistoryAdapter(Context context, List<OrderHistory> list) {
        this.context = context;
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_order_timeline, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderHistory h = list.get(position);
        holder.tvNote.setText(h.getNote() != null ? h.getNote() : FormatUtils.getStatusVietnamese(h.getStatus()));
        holder.tvTime.setText(FormatUtils.formatDateTime(h.getCreatedAt()));
        holder.viewDot.setBackgroundColor(FormatUtils.getStatusColor(context, h.getStatus()));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View viewDot;
        TextView tvNote, tvTime;
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            viewDot = itemView.findViewById(R.id.viewDot);
            tvNote = itemView.findViewById(R.id.tvHistoryNote);
            tvTime = itemView.findViewById(R.id.tvHistoryTime);
        }
    }
}
