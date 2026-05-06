package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Notification;
import com.example.ministore.utils.DateUtils;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {
    private List<Notification> data;
    private final OnNotificationClickListener clickListener;
    
    public interface OnNotificationClickListener {
        void onNotificationClick(Notification notification);
    }
    
    public NotificationAdapter(List<Notification> data, OnNotificationClickListener clickListener) { 
        this.data = data; 
        this.clickListener = clickListener;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vType) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.customer_item_notification, p, false);
        return new VH(v);
    }
    
    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Notification notification = data.get(pos);
        h.tvTitle.setText(notification.title);
        h.tvMessage.setText(notification.message);
        h.tvTime.setText(DateUtils.getTimeAgo(notification.createdAt));
        int iconRes = getIconForType(notification.type);
        h.imgIcon.setImageResource(iconRes);
        if (notification.isRead) {
            h.itemView.setAlpha(0.7f);
            h.viewUnreadIndicator.setVisibility(View.GONE);
        } else {
            h.itemView.setAlpha(1.0f);
            h.viewUnreadIndicator.setVisibility(View.VISIBLE);
        }
        h.itemView.setOnClickListener(v -> {
            try {
                if (clickListener != null) {
                    clickListener.onNotificationClick(notification);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
    
    @Override public int getItemCount() { return data.size(); }
    
    public void updateNotifications(List<Notification> newNotifications) {
        this.data = newNotifications;
        notifyDataSetChanged();
    }
    
    private int getIconForType(String type) {
        if (type == null) {
            return android.R.drawable.ic_dialog_info;
        }
        
        switch (type) {
            case "cart":
                return android.R.drawable.ic_menu_add;
            case "order":
                return android.R.drawable.ic_menu_send;
            case "order_status":
                return android.R.drawable.ic_menu_info_details;
            case "payment":
                return android.R.drawable.ic_menu_agenda;
            case "profile":
                return android.R.drawable.ic_menu_myplaces;
            case "password":
                return android.R.drawable.ic_lock_lock;
            case "promotion":
                return android.R.drawable.ic_menu_share;
            default:
                return android.R.drawable.ic_dialog_info;
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView imgIcon;
        TextView tvTitle, tvMessage, tvTime;
        View viewUnreadIndicator;
        
        VH(View v) { 
            super(v); 
            imgIcon = v.findViewById(R.id.img_icon);
            tvTitle = v.findViewById(R.id.tv_title);
            tvMessage = v.findViewById(R.id.tv_message);
            tvTime = v.findViewById(R.id.tv_time);
            viewUnreadIndicator = v.findViewById(R.id.view_unread_indicator);
        }
    }
}
