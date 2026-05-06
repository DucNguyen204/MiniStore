package com.example.ministore.ui.customer;

import android.content.Intent;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Notification;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.customer.adapter.NotificationAdapter;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.NotificationManager;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;

public class NotificationActivity extends BaseActivity {

    private RecyclerView rvNotifications;
    private View tvEmpty;
    private Button btnMarkAllRead;
    private Toolbar toolbar;
    private TabLayout tabLayout;
    private NotificationManager notificationManager;
    private FirebaseRepository firebaseRepository;
    private NotificationAdapter notificationAdapter;
    private String currentFilter = "all";
    private List<Notification> allNotifications = new ArrayList<>();

    @Override
    protected void setupUI() {
        if (!isLoggedIn()) {
            showToast("Vui lòng đăng nhập để xem thông báo");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_notifications);

        initViews();
        setupRecyclerView();
        setupTabs();
        setupClickListeners();
        loadNotifications();
    }

    private void initViews() {
        rvNotifications = findViewById(R.id.rv_notifications);
        tvEmpty = findViewById(R.id.tv_empty);
        btnMarkAllRead = findViewById(R.id.btn_mark_all_read);
        toolbar = findViewById(R.id.toolbar);
        tabLayout = findViewById(R.id.tab_layout);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thông báo");
        }
        notificationManager = NotificationManager.getInstance(this);
        firebaseRepository = FirebaseRepository.getInstance();
    }

    private void setupRecyclerView() {
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        notificationAdapter = new NotificationAdapter(new ArrayList<>(), this::onNotificationClick);
        rvNotifications.setAdapter(notificationAdapter);
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Tất cả"));
        tabLayout.addTab(tabLayout.newTab().setText("Giỏ hàng"));
        tabLayout.addTab(tabLayout.newTab().setText("Đơn hàng"));
        
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        currentFilter = "all";
                        break;
                    case 1:
                        currentFilter = "cart";
                        break;
                    case 2:
                        currentFilter = "order";
                        break;
                }
                loadNotifications();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupClickListeners() {
        btnMarkAllRead.setOnClickListener(v -> markAllAsRead());
    }

    private void loadNotifications() {
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            showEmptyState();
            return;
        }
        
        firebaseRepository.getNotificationsByUser(userFirebaseDocId, new FirebaseRepository.NotificationsCallback() {
            @Override
            public void onSuccess(List<Notification> notifications) {
                runOnUiThread(() -> {
                    allNotifications = notifications != null ? notifications : new ArrayList<>();
                    List<Notification> filteredNotifications = allNotifications;
                    if (!currentFilter.equals("all")) {
                        filteredNotifications = filterNotifications(allNotifications, currentFilter);
                    }
                    
                    if (filteredNotifications != null && !filteredNotifications.isEmpty()) {
                        notificationAdapter.updateNotifications(filteredNotifications);
                        rvNotifications.setVisibility(View.VISIBLE);
                        tvEmpty.setVisibility(View.GONE);
                        btnMarkAllRead.setVisibility(View.VISIBLE);
                    } else {
                        showEmptyState();
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("NotificationActivity", "Error loading notifications", e);
                runOnUiThread(() -> {
                    showEmptyState();
                });
            }
        });
    }
    
    private List<Notification> filterNotifications(List<Notification> notifications, String filter) {
        List<Notification> filtered = new ArrayList<>();
        for (Notification notification : notifications) {
            if (notification.type != null && notification.type.equals(filter)) {
                filtered.add(notification);
            } else if (filter.equals("order") && (notification.type != null && 
                (notification.type.equals("order") || notification.type.equals("order_status")))) {
                filtered.add(notification);
            }
        }
        return filtered;
    }
    
    
    private void showEmptyState() {
        rvNotifications.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
        btnMarkAllRead.setVisibility(View.GONE);
    }

    private void onNotificationClick(Notification notification) {
        if (!notification.isRead && notification.firebaseDocumentId != null && !notification.firebaseDocumentId.isEmpty()) {
            firebaseRepository.markNotificationAsRead(notification.firebaseDocumentId, new FirebaseRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        notification.isRead = true;
                        notificationAdapter.notifyDataSetChanged();
                    });
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("NotificationActivity", "Error marking notification as read", e);
                }
            });
        }
        if (notification.type != null) {
            switch (notification.type) {
                case "cart":
                    startActivity(new Intent(this, CartActivity.class));
                    break;
                case "order":
                case "order_status":
                case "payment":
                    startActivity(new Intent(this, OrderHistoryActivity.class));
                    break;
                case "profile":
                case "password":
                    startActivity(new Intent(this, ProfileActivity.class));
                    break;
                default:
                    break;
            }
        }
    }

    private void markAllAsRead() {
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId == null || userFirebaseDocId.isEmpty()) {
            showToast("Không thể đánh dấu đã đọc");
            return;
        }
        btnMarkAllRead.setEnabled(false);
        btnMarkAllRead.setText("Đang xử lý...");
        
        firebaseRepository.markAllNotificationsAsRead(userFirebaseDocId, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    showToast("Đã đánh dấu tất cả thông báo là đã đọc");
                    loadNotifications();
                    btnMarkAllRead.setEnabled(true);
                    btnMarkAllRead.setText("Đánh dấu tất cả đã đọc");
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("NotificationActivity", "Error marking all as read", e);
                runOnUiThread(() -> {
                    showToast("Lỗi khi đánh dấu đã đọc: " + e.getMessage());
                    btnMarkAllRead.setEnabled(true);
                    btnMarkAllRead.setText("Đánh dấu tất cả đã đọc");
                });
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }
    
}
