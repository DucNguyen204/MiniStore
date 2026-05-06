package com.example.ministore.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.customer.adapter.OrderHistoryAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.ui.auth.LoginActivity;
import java.util.ArrayList;
import java.util.List;

public class OrderHistoryActivity extends BaseActivity {

    private RecyclerView rvOrderHistory;
    private android.view.ViewGroup tvEmptyState; // LinearLayout, not TextView
    private android.widget.ProgressBar progressBarOrders;
    private OrderHistoryAdapter orderHistoryAdapter;
    private FirebaseRepository firebaseRepository;
    private List<Order> orderList;

    @Override
    protected void setupUI() {
        if (!isLoggedIn()) {
            showToast("Vui lòng đăng nhập để xem lịch sử đơn hàng");
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.customer_activity_order_history);

        initViews();
        setupRecyclerView();
        loadOrderHistory();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Lịch sử đơn hàng");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rvOrderHistory = findViewById(R.id.rv_order_history);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        progressBarOrders = findViewById(R.id.progress_bar_orders);
        
        firebaseRepository = FirebaseRepository.getInstance();
        orderList = new ArrayList<>();
    }

    private void setupRecyclerView() {
        orderHistoryAdapter = new OrderHistoryAdapter(orderList, this::onOrderClick);
        rvOrderHistory.setLayoutManager(new LinearLayoutManager(this));
        rvOrderHistory.setAdapter(orderHistoryAdapter);
    }

    private void loadOrderHistory() {
        if (progressBarOrders != null) progressBarOrders.setVisibility(View.VISIBLE);
        tvEmptyState.setVisibility(View.GONE);
        rvOrderHistory.setVisibility(View.GONE);
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        int userId = getCurrentUserId();
        
        if ((userFirebaseDocId == null || userFirebaseDocId.isEmpty()) && userId == -1) {
            if (progressBarOrders != null) progressBarOrders.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
            rvOrderHistory.setVisibility(View.GONE);
            return;
        }
        String userIdentifier = (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) 
            ? userFirebaseDocId 
            : String.valueOf(userId);
        
        android.util.Log.d("OrderHistoryActivity", "Loading orders for user: " + userIdentifier + " (firebaseDocId: " + userFirebaseDocId + ", userId: " + userId + ")");
        firebaseRepository.getOrdersByUser(userIdentifier, new FirebaseRepository.OrdersCallback() {
            @Override
            public void onSuccess(List<Order> orders) {
                android.util.Log.d("OrderHistoryActivity", "Orders loaded: " + (orders != null ? orders.size() : 0));
                if (progressBarOrders != null) progressBarOrders.setVisibility(View.GONE);
                if (orders != null && !orders.isEmpty()) {
                    orderHistoryAdapter.updateOrders(orders);
                    tvEmptyState.setVisibility(View.GONE);
                    rvOrderHistory.setVisibility(View.VISIBLE);
                } else {
                    orderHistoryAdapter.updateOrders(new ArrayList<>());
                    tvEmptyState.setVisibility(View.VISIBLE);
                    rvOrderHistory.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("OrderHistoryActivity", "Error loading orders: " + e.getMessage(), e);
                if (progressBarOrders != null) progressBarOrders.setVisibility(View.GONE);
                tvEmptyState.setVisibility(View.VISIBLE);
                rvOrderHistory.setVisibility(View.GONE);
                showToast("Lỗi khi tải đơn hàng. Vui lòng thử lại.");
            }
        });
    }

    private void onOrderClick(Order order) {
        Intent intent = new Intent(this, OrderDetailActivity.class);
        String orderIdString = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
            ? order.firebaseDocumentId 
            : String.valueOf(order.id);
        intent.putExtra("order_id", order.id);
        intent.putExtra("order_id_string", orderIdString);
        startActivityForResult(intent, 100);
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            loadOrderHistory();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
    
}