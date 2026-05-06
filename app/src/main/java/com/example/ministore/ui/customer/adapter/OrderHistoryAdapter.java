package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.utils.CurrencyFormat;
import com.example.ministore.utils.DateUtils;
import java.util.ArrayList;
import java.util.List;

public class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.OrderHistoryViewHolder> {
    
    private List<Order> orderList;
    private OnOrderClickListener listener;
    
    public interface OnOrderClickListener {
        void onOrderClick(Order order);
    }
    
    public OrderHistoryAdapter(List<Order> orderList, OnOrderClickListener listener) {
        this.orderList = orderList != null ? new ArrayList<>(orderList) : new ArrayList<>();
        this.listener = listener;
    }
    
    public void updateOrders(List<Order> newOrders) {
        if (newOrders == null) {
            newOrders = new ArrayList<>();
        }
        
        List<Order> oldOrders = new ArrayList<>(this.orderList);
        this.orderList = new ArrayList<>(newOrders);
        
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new OrderDiffCallback(oldOrders, this.orderList));
        diffResult.dispatchUpdatesTo(this);
    }
    
    @NonNull
    @Override
    public OrderHistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_order_history, parent, false);
        return new OrderHistoryViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull OrderHistoryViewHolder holder, int position) {
        Order order = orderList.get(position);
        holder.bind(order);
    }
    
    @Override
    public int getItemCount() {
        return orderList != null ? orderList.size() : 0;
    }
    
    class OrderHistoryViewHolder extends RecyclerView.ViewHolder {
        private TextView tvOrderId;
        private TextView tvOrderDate;
        private TextView tvOrderStatus;
        private TextView tvOrderTotal;
        private TextView tvPaymentStatus;
        
        public OrderHistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tv_order_id);
            tvOrderDate = itemView.findViewById(R.id.tv_order_date);
            tvOrderStatus = itemView.findViewById(R.id.tv_order_status);
            tvOrderTotal = itemView.findViewById(R.id.tv_order_total);
            tvPaymentStatus = itemView.findViewById(R.id.tv_payment_status);
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onOrderClick(orderList.get(position));
                    }
                }
            });
        }
        
        public void bind(Order order) {
            String orderDisplayId = (order.orderNumber != null && !order.orderNumber.isEmpty())
                ? order.orderNumber
                : ((order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty())
                    ? order.firebaseDocumentId
                    : (order.id > 0 ? String.valueOf(order.id) : "N/A"));
            tvOrderId.setText("Đơn hàng #" + orderDisplayId);
            tvOrderTotal.setText(CurrencyFormat.format(order.totalAmount));
            String formattedDate = DateUtils.formatFullDate(order.orderDate);
            tvOrderDate.setText("Ngày đặt: " + formattedDate);
            String statusText = getStatusText(order.status);
            tvOrderStatus.setText(statusText);
            int statusColor = getStatusColor(order.status);
            tvOrderStatus.setTextColor(statusColor);
            if (tvPaymentStatus != null) {
                String paymentStatusText = getPaymentStatusText(order.paymentStatus);
                int paymentStatusColor = getPaymentStatusColor(order.paymentStatus);
                tvPaymentStatus.setText(paymentStatusText);
                tvPaymentStatus.setTextColor(paymentStatusColor);
            }
        }
        
        private String getPaymentStatusText(String paymentStatus) {
            if (paymentStatus == null || paymentStatus.isEmpty()) {
                return "Chưa xác định";
            }
            switch (paymentStatus.toUpperCase()) {
                case "PAID":
                    return "✓ Đã thanh toán";
                case "UNPAID":
                    return "Chưa thanh toán";
                default:
                    return "Chưa xác định";
            }
        }
        
        private int getPaymentStatusColor(String paymentStatus) {
            if (paymentStatus == null || paymentStatus.isEmpty()) {
                return ContextCompat.getColor(itemView.getContext(), android.R.color.darker_gray);
            }
            switch (paymentStatus.toUpperCase()) {
                case "PAID":
                    return ContextCompat.getColor(itemView.getContext(), R.color.color_text); // Green
                case "UNPAID":
                    return ContextCompat.getColor(itemView.getContext(), R.color.danger); // Red
                default:
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.darker_gray);
            }
        }
        
        private String getStatusText(String status) {
            if (status == null) return "Chờ xác nhận";
            String normalizedStatus = status.toUpperCase();
            
            switch (normalizedStatus) {
                case "PENDING":
                    return "Chờ xác nhận";
                case "CONFIRMED":
                    return "Đã xác nhận";
                case "SHIPPING":
                    return "Đang giao hàng";
                case "DELIVERED":
                    return "Đã giao";
                case "CANCELLED":
                    return "Đã hủy";
                default:
                    return "Chờ xác nhận";
            }
        }
        
        private int getStatusColor(String status) {
            if (status == null) {
                return ContextCompat.getColor(
                    itemView.getContext(), android.R.color.holo_orange_dark);
            }
            String normalizedStatus = status.toUpperCase();
            
            switch (normalizedStatus) {
                case "PENDING":
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_orange_dark);
                case "CONFIRMED":
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_blue_dark);
                case "SHIPPING":
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_purple);
                case "DELIVERED":
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_green_dark);
                case "CANCELLED":
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_red_dark);
                default:
                    return ContextCompat.getColor(
                        itemView.getContext(), android.R.color.holo_orange_dark);
            }
        }
    }
}