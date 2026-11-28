package com.fooddelivery.driver.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.utils.FormatUtils;
import com.google.android.material.button.MaterialButton;
import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    public interface OnOrderActionListener {
        void onOrderClick(Order order);
        void onAcceptClick(Order order);
        void onRejectClick(Order order);
    }

    private final Context context;
    private final List<Order> orders;
    private final boolean showActions;
    private final OnOrderActionListener listener;

    public OrderAdapter(Context context, List<Order> orders, boolean showActions, OnOrderActionListener listener) {
        this.context = context;
        this.orders = orders;
        this.showActions = showActions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = orders.get(position);
        holder.tvOrderCode.setText("#" + order.getOrderCode());
        String displayStatus = FormatUtils.getDisplayStatus(order);
        holder.tvOrderStatus.setText(FormatUtils.getStatusVietnamese(displayStatus));
        holder.tvOrderStatus.setTextColor(FormatUtils.getStatusColor(context, displayStatus));
        String restaurantLine = "🏪 " + order.getRestaurantName();
        if (order.getDistanceKm() != null) {
            restaurantLine += "  •  cách bạn " + FormatUtils.formatDistanceKm(order.getDistanceKm());
        }
        holder.tvRestaurantName.setText(restaurantLine);
        holder.tvDeliveryAddress.setText("📍 " + order.getDeliveryAddress());
        holder.tvCustomerInfo.setText("👤 " + order.getCustomerName() + " • " + order.getCustomerPhone());
        String feeLine = "Phí giao: " + FormatUtils.formatCurrency(order.getDeliveryFee());
        if (order.getDeliveryDistanceKm() != null) {
            feeLine += " • quãng giao ~" + FormatUtils.formatDistanceKm(order.getDeliveryDistanceKm());
        }
        holder.tvDeliveryFee.setText(feeLine);
        holder.tvTotalAmount.setText("Tổng đơn: " + FormatUtils.formatCurrency(order.getTotalAmount()));

        if (order.getNote() != null && !order.getNote().isEmpty()) {
            holder.tvNote.setVisibility(View.VISIBLE);
            holder.tvNote.setText("📝 Ghi chú: " + order.getNote());
        } else {
            holder.tvNote.setVisibility(View.GONE);
        }

        holder.layoutActions.setVisibility(showActions ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onOrderClick(order);
        });
        holder.btnAccept.setOnClickListener(v -> {
            if (listener != null) listener.onAcceptClick(order);
        });
        holder.btnReject.setOnClickListener(v -> {
            if (listener != null) listener.onRejectClick(order);
        });
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderCode, tvOrderStatus, tvRestaurantName, tvDeliveryAddress,
                tvCustomerInfo, tvDeliveryFee, tvTotalAmount, tvNote;
        LinearLayout layoutActions;
        MaterialButton btnAccept, btnReject;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderCode = itemView.findViewById(R.id.tvOrderCode);
            tvOrderStatus = itemView.findViewById(R.id.tvOrderStatus);
            tvRestaurantName = itemView.findViewById(R.id.tvRestaurantName);
            tvDeliveryAddress = itemView.findViewById(R.id.tvDeliveryAddress);
            tvCustomerInfo = itemView.findViewById(R.id.tvCustomerInfo);
            tvDeliveryFee = itemView.findViewById(R.id.tvDeliveryFee);
            tvTotalAmount = itemView.findViewById(R.id.tvTotalAmount);
            tvNote = itemView.findViewById(R.id.tvNote);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnAccept = itemView.findViewById(R.id.btnAccept);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
