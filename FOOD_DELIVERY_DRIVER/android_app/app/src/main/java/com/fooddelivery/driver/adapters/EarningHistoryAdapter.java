package com.fooddelivery.driver.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.EarningsResponse;
import com.fooddelivery.driver.utils.FormatUtils;
import java.util.List;

public class EarningHistoryAdapter extends RecyclerView.Adapter<EarningHistoryAdapter.ViewHolder> {
    private final List<EarningsResponse.EarningHistoryItem> list;

    public EarningHistoryAdapter(List<EarningsResponse.EarningHistoryItem> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_earning, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EarningsResponse.EarningHistoryItem item = list.get(position);
        String code = item.getOrderCode() != null ? "#" + item.getOrderCode() : "Thu nhập giao hàng";
        holder.tvCode.setText(code);
        holder.tvTime.setText(FormatUtils.formatDateTime(item.getEarnedAt()));
        holder.tvAmount.setText("+" + FormatUtils.formatCurrency(item.getAmount()));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCode, tvTime, tvAmount;
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCode = itemView.findViewById(R.id.tvEarningCode);
            tvTime = itemView.findViewById(R.id.tvEarningTime);
            tvAmount = itemView.findViewById(R.id.tvEarningAmount);
        }
    }
}
