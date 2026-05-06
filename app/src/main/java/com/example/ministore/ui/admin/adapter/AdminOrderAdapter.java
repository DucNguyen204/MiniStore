package com.example.ministore.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.widget.AppCompatButton;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.utils.CurrencyFormat;
import com.example.ministore.utils.DateUtils;
import android.content.res.ColorStateList;

import java.util.List;

/**
 * Adapter cho RecyclerView hiển thị danh sách đơn hàng trong admin
 * Hiển thị: số đơn hàng, ngày đặt, tổng tiền, trạng thái
 * Chức năng: xem chi tiết đơn hàng, cập nhật trạng thái đơn hàng (PENDING -> CONFIRMED -> SHIPPING -> DELIVERED)
 * Đơn hàng DELIVERED không thể cập nhật trạng thái nữa
 */
public class AdminOrderAdapter extends RecyclerView.Adapter<AdminOrderAdapter.AdminOrderViewHolder> {
    
    private List<Order> orders;
    private OnOrderActionListener listener;
    
    /**
     * Interface để xử lý các hành động trên đơn hàng
     */
    public interface OnOrderActionListener {
        /**
         * Được gọi khi admin click vào đơn hàng để xem chi tiết
         */
        void onOrderClick(Order order);
        
        /**
         * Được gọi khi admin muốn cập nhật trạng thái đơn hàng
         * @param order Đơn hàng cần cập nhật
         * @param newStatus Trạng thái mới (CONFIRMED, SHIPPING, DELIVERED)
         */
        void onUpdateOrderStatus(Order order, String newStatus);
    }
    
    public AdminOrderAdapter(List<Order> orders) {
        this.orders = orders;
    }
    
    public void setOnOrderActionListener(OnOrderActionListener listener) {
        this.listener = listener;
    }
    
    /**
     * Cập nhật danh sách đơn hàng
     * @param newOrders Danh sách đơn hàng mới
     */
    public void updateOrders(List<Order> newOrders) {
        this.orders = newOrders;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public AdminOrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_order, parent, false);
        return new AdminOrderViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull AdminOrderViewHolder holder, int position) {
        Order order = orders.get(position);
        holder.bind(order);
    }
    
    @Override
    public int getItemCount() {
        return orders != null ? orders.size() : 0;
    }
    
    class AdminOrderViewHolder extends RecyclerView.ViewHolder {
        private TextView tvOrderNumber;
        private TextView tvOrderDate;
        private TextView tvOrderAmount;
        private TextView tvOrderStatus;
        private AppCompatButton btnUpdateStatus;
        
        public AdminOrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderNumber = itemView.findViewById(R.id.tv_order_number);
            tvOrderDate = itemView.findViewById(R.id.tv_order_date);
            tvOrderAmount = itemView.findViewById(R.id.tv_order_amount);
            tvOrderStatus = itemView.findViewById(R.id.tv_order_status);
            btnUpdateStatus = itemView.findViewById(R.id.btn_update_status);
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderClick(orders.get(getAdapterPosition()));
                }
            });
            
            btnUpdateStatus.setOnClickListener(v -> {
                if (listener != null) {
                    Order order = orders.get(getAdapterPosition());
                    String newStatus = getNextStatus(order.status);
                    listener.onUpdateOrderStatus(order, newStatus);
                }
            });
        }
        
        /**
         * Gắn dữ liệu đơn hàng vào view
         * Thiết lập màu trạng thái, cập nhật nút trạng thái
         * @param order Đơn hàng cần hiển thị
         */
        public void bind(Order order) {
            tvOrderNumber.setText("Đơn hàng: " + order.orderNumber);
            tvOrderDate.setText(DateUtils.formatDisplayDate(order.orderDate));
            tvOrderAmount.setText(CurrencyFormat.format(order.totalAmount));
            tvOrderStatus.setText(getStatusText(order.status));
            
            // Thiết lập màu trạng thái
            int statusColor = getStatusColor(order.status);
            tvOrderStatus.setTextColor(statusColor);
            
            // Cập nhật nút trạng thái
            String nextStatus = getNextStatus(order.status);
            btnUpdateStatus.setText(getNextStatusText(nextStatus));
            
            // Kiểm tra xem đơn hàng có phải DELIVERED không - nút sẽ bị vô hiệu hóa với màu xám
            boolean isDelivered = "DELIVERED".equals(order.status);
            btnUpdateStatus.setEnabled(!isDelivered);
            
            // Thiết lập màu nền nút dựa trên trạng thái
            android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
            drawable.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            
            if (isDelivered) {
                // Trạng thái vô hiệu hóa: màu xám nhạt
                drawable.setColor(0xFFBDBDBD); // #BDBDBD - Xám nhạt
                btnUpdateStatus.setTextColor(0xFF757575); // Chữ xám đậm hơn để tương phản tốt hơn
            } else {
                // Trạng thái hoạt động: màu xanh
                drawable.setColor(0xFF2196F3); // #2196F3 - Material Blue
                btnUpdateStatus.setTextColor(0xFFFFFFFF); // Chữ trắng
            }
            
            drawable.setCornerRadius(20 * itemView.getContext().getResources().getDisplayMetrics().density);
            
            // Chỉ thêm hiệu ứng ripple nếu nút được bật
            if (isDelivered) {
                btnUpdateStatus.setBackground(drawable);
            } else {
                android.graphics.drawable.RippleDrawable rippleDrawable = new android.graphics.drawable.RippleDrawable(
                    ColorStateList.valueOf(0xFFFFFFFF), // Ripple trắng
                    drawable,
                    null
                );
                btnUpdateStatus.setBackground(rippleDrawable);
            }
        }
        
        private String getStatusText(String status) {
            switch (status) {
                case "PENDING":
                    return "Chờ xác nhận";
                case "CONFIRMED":
                    return "Đã xác nhận";
                case "SHIPPING":
                    return "Đang giao hàng";
                case "DELIVERED":
                    return "Đã giao hàng";
                case "CANCELLED":
                    return "Đã hủy";
                default:
                    return status;
            }
        }
        
        private int getStatusColor(String status) {
            switch (status) {
                case "PENDING":
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.holo_orange_dark);
                case "CONFIRMED":
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.holo_blue_dark);
                case "SHIPPING":
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.holo_purple);
                case "DELIVERED":
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.holo_green_dark);
                case "CANCELLED":
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.holo_red_dark);
                default:
                    return ContextCompat.getColor(itemView.getContext(), android.R.color.black);
            }
        }
        
        private String getNextStatus(String currentStatus) {
            switch (currentStatus) {
                case "PENDING":
                    return "CONFIRMED";
                case "CONFIRMED":
                    return "SHIPPING";
                case "SHIPPING":
                    return "DELIVERED";
                default:
                    return currentStatus;
            }
        }
        
        private String getNextStatusText(String nextStatus) {
            switch (nextStatus) {
                case "CONFIRMED":
                    return "Xác nhận";
                case "SHIPPING":
                    return "Giao hàng";
                case "DELIVERED":
                    return "Hoàn thành";
                default:
                    return "Cập nhật";
            }
        }
    }
}
