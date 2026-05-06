package com.example.ministore.ui.admin;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import android.view.MenuItem;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.ministore.R;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.navigation.NavigationView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;


public class AdminStatisticsActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {
    
    private TextView tvTotalRevenue;
    private TextView tvTotalProducts;
    private TextView tvDateRange;
    private Button btnSelectDateRange;
    private BarChart chartWeekly;
    private BarChart chartMonthly;
    private Toolbar toolbar;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    
    private FirebaseRepository firebaseRepository;
    private long startDate;
    private long endDate;
    private Calendar selectedStartDate;
    private Calendar selectedEndDate;
    private Dialog dateRangeDialog;
    
    @Override
    protected void setupUI() {
        // Kiểm tra người dùng đã đăng nhập và là ADMIN
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_statistics);
        
        android.util.Log.d("AdminStatistics", "setupUI started");
        
        initViews();
        setupToolbar();

        firebaseRepository = FirebaseRepository.getInstance();
        
        setupNavigationDrawer();
        setupClickListeners();
        
        android.util.Log.d("AdminStatistics", "Firebase initialized: " + (firebaseRepository != null));
        
        // Đặt khoảng thời gian mặc định (30 ngày gần đây)
        Calendar calendar = Calendar.getInstance();
        endDate = calendar.getTimeInMillis();
        calendar.add(Calendar.DAY_OF_MONTH, -30);
        startDate = calendar.getTimeInMillis();
        
        android.util.Log.d("AdminStatistics", "Current time: " + System.currentTimeMillis());
        android.util.Log.d("AdminStatistics", "End date: " + endDate);
        android.util.Log.d("AdminStatistics", "Start date: " + startDate);
        
        android.util.Log.d("AdminStatistics", "Date range initialized: " + startDate + " to " + endDate);
        
        loadStatistics();
        loadCharts();
        
        // Thiết lập xử lý nút back
        setupBackPressHandler();
        
        android.util.Log.d("AdminStatistics", "setupUI completed");
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        tvTotalRevenue = findViewById(R.id.tv_total_revenue);
        tvTotalProducts = findViewById(R.id.tv_total_products);
        tvDateRange = findViewById(R.id.tv_date_range);
        btnSelectDateRange = findViewById(R.id.btn_select_date_range);
        chartWeekly = findViewById(R.id.chart_weekly);
        chartMonthly = findViewById(R.id.chart_monthly);

        if (toolbar == null || drawerLayout == null || navigationView == null ||
            tvTotalRevenue == null || tvTotalProducts == null || tvDateRange == null ||
            btnSelectDateRange == null || chartWeekly == null || chartMonthly == null) {
            android.util.Log.e("AdminStatistics", "Some views are null!");
            showToast("Lỗi khởi tạo giao diện");
            finish();
        }
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            // Tiêu đề đã được đặt trong XML layout
        }
    }

    private void setupNavigationDrawer() {
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        navigationView.setCheckedItem(R.id.nav_statistics);

        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }
    
    private void setupClickListeners() {
        btnSelectDateRange.setOnClickListener(v -> showDateRangeDialog());
    }
    
    private void showDateRangeDialog() {

        if (dateRangeDialog != null && dateRangeDialog.isShowing()) {
            dateRangeDialog.dismiss();
        }
        
        dateRangeDialog = new Dialog(this);
        dateRangeDialog.setContentView(R.layout.dialog_date_range_picker);
        dateRangeDialog.setTitle("Chọn khoảng thời gian");
        
        // Khởi tạo ngày đã chọn
        selectedStartDate = Calendar.getInstance();
        selectedEndDate = Calendar.getInstance();
        selectedStartDate.setTimeInMillis(startDate);
        selectedEndDate.setTimeInMillis(endDate);

        Button btn7Days = dateRangeDialog.findViewById(R.id.btn_7_days);
        Button btn30Days = dateRangeDialog.findViewById(R.id.btn_30_days);
        Button btn90Days = dateRangeDialog.findViewById(R.id.btn_90_days);
        Button btnStartDate = dateRangeDialog.findViewById(R.id.btn_start_date);
        Button btnEndDate = dateRangeDialog.findViewById(R.id.btn_end_date);
        Button btnCancel = dateRangeDialog.findViewById(R.id.btn_cancel);
        Button btnApply = dateRangeDialog.findViewById(R.id.btn_apply);
        

        if (btn7Days == null || btn30Days == null || btn90Days == null ||
            btnStartDate == null || btnEndDate == null || btnCancel == null || btnApply == null) {
            android.util.Log.e("AdminStatistics", "Dialog views are null!");
            showToast("Lỗi khởi tạo dialog");
            return;
        }

        updateDateButtonText(btnStartDate, selectedStartDate);
        updateDateButtonText(btnEndDate, selectedEndDate);

        btn7Days.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            selectedEndDate = (Calendar) cal.clone();
            selectedStartDate = (Calendar) cal.clone();
            selectedStartDate.add(Calendar.DAY_OF_MONTH, -7);
            updateDateButtonText(btnStartDate, selectedStartDate);
            updateDateButtonText(btnEndDate, selectedEndDate);
        });
        
        btn30Days.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            selectedEndDate = (Calendar) cal.clone();
            selectedStartDate = (Calendar) cal.clone();
            selectedStartDate.add(Calendar.DAY_OF_MONTH, -30);
            updateDateButtonText(btnStartDate, selectedStartDate);
            updateDateButtonText(btnEndDate, selectedEndDate);
        });
        
        btn90Days.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            selectedEndDate = (Calendar) cal.clone();
            selectedStartDate = (Calendar) cal.clone();
            selectedStartDate.add(Calendar.DAY_OF_MONTH, -90);
            updateDateButtonText(btnStartDate, selectedStartDate);
            updateDateButtonText(btnEndDate, selectedEndDate);
        });

        btnStartDate.setOnClickListener(v -> showDatePicker(selectedStartDate, btnStartDate));
        btnEndDate.setOnClickListener(v -> showDatePicker(selectedEndDate, btnEndDate));

        btnCancel.setOnClickListener(v -> {
            if (dateRangeDialog != null && dateRangeDialog.isShowing()) {
                dateRangeDialog.dismiss();
            }
        });
        
        btnApply.setOnClickListener(v -> {
            // Kiểm tra khoảng thời gian
            if (selectedStartDate.getTimeInMillis() > selectedEndDate.getTimeInMillis()) {
                showToast("Ngày bắt đầu phải nhỏ hơn hoặc bằng ngày kết thúc");
                return;
            }

            Calendar startCal = (Calendar) selectedStartDate.clone();
            startCal.set(Calendar.HOUR_OF_DAY, 0);
            startCal.set(Calendar.MINUTE, 0);
            startCal.set(Calendar.SECOND, 0);
            startCal.set(Calendar.MILLISECOND, 0);
            
            Calendar endCal = (Calendar) selectedEndDate.clone();
            endCal.set(Calendar.HOUR_OF_DAY, 23);
            endCal.set(Calendar.MINUTE, 59);
            endCal.set(Calendar.SECOND, 59);
            endCal.set(Calendar.MILLISECOND, 999);
            
            startDate = startCal.getTimeInMillis();
            endDate = endCal.getTimeInMillis();
            loadStatistics();
            
            if (dateRangeDialog != null && dateRangeDialog.isShowing()) {
                dateRangeDialog.dismiss();
            }
        });
        
        dateRangeDialog.show();
    }
    
    private void updateDateButtonText(Button button, Calendar calendar) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        button.setText(sdf.format(calendar.getTime()));
    }
    
    private void showDatePicker(Calendar calendar, Button button) {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
            this,
            (view, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth);
                updateDateButtonText(button, calendar);
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }
    
    /**
     * Tải thống kê cho khoảng thời gian đã chọn
     * Hiển thị tổng doanh thu và tổng số sản phẩm
     */
    private void loadStatistics() {
        android.util.Log.d("AdminStatistics", "Loading statistics for selected date range: " + startDate + " to " + endDate);
        
        // Cập nhật hiển thị khoảng thời gian
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        String dateRangeText = sdf.format(new Date(startDate)) + " - " + sdf.format(new Date(endDate));
        tvDateRange.setText(dateRangeText);
        
        // Lấy thống kê từ Firebase
        firebaseRepository.getTotalRevenue(startDate, endDate, new FirebaseRepository.RevenueCallback() {
            @Override
            public void onSuccess(double revenue, int totalProducts) {
                android.util.Log.d("AdminStatistics", "Revenue: " + revenue + ", Products: " + totalProducts);
                tvTotalRevenue.setText(String.format(Locale.getDefault(), "%,.0f ₫", revenue));
                tvTotalProducts.setText(String.valueOf(totalProducts));
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminStatistics", "Error loading statistics: " + e.getMessage());
                tvTotalRevenue.setText("0 ₫");
                tvTotalProducts.setText("0");
                showToast("Lỗi khi tải thống kê: " + e.getMessage());
            }
        });
    }
    
    /**
     * Tải cả 2 biểu đồ: tuần và tháng
     */
    private void loadCharts() {
        try {
            loadWeeklyChart();
            loadMonthlyChart();
        } catch (Exception e) {
            e.printStackTrace();
            showToast("Lỗi khi tải biểu đồ: " + e.getMessage());
        }
    }
    
    /**
     * Lấy thứ 2 của tuần chứa timestamp
     * @param timestamp Timestamp bất kỳ trong tuần
     * @return Timestamp của thứ 2 (00:00:00)
     */
    private long getMondayOfWeek(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);

        int daysToSubtract = (dayOfWeek == Calendar.SUNDAY) ? 6 : (dayOfWeek - Calendar.MONDAY);
        
        cal.add(Calendar.DAY_OF_MONTH, -daysToSubtract);
        return cal.getTimeInMillis();
    }
    

    private long getSundayOfWeek(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);

        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);

        int daysToAdd = (dayOfWeek == Calendar.SUNDAY) ? 0 : (Calendar.SATURDAY - dayOfWeek + 1);
        
        cal.add(Calendar.DAY_OF_MONTH, daysToAdd);
        return cal.getTimeInMillis();
    }
    

    private long getFirstDayOfMonth(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
    

    private long getLastDayOfMonth(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        int lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        cal.set(Calendar.DAY_OF_MONTH, lastDay);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }
    
    private void loadWeeklyChart() {
        android.util.Log.d("AdminStatistics", "Loading weekly chart (always latest 4 weeks)...");
        final List<BarEntry> entries = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        final int[] weekIndex = {0};

        long currentTime = System.currentTimeMillis();

        long currentWeekMonday = getMondayOfWeek(currentTime);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM", Locale.getDefault());
        for (int i = 3; i >= 0; i--) {
            long weekStart = currentWeekMonday - (i * 7 * 24 * 60 * 60 * 1000L);
            labels.add(sdf.format(new Date(weekStart)));
        }
        
        // Tải dữ liệu cho từng tuần
        for (int i = 3; i >= 0; i--) {
            // Tính thứ 2 và chủ nhật của tuần thứ i
            long weekStart = currentWeekMonday - (i * 7 * 24 * 60 * 60 * 1000L);
            long weekEnd = getSundayOfWeek(weekStart);
            
            final int currentIndex = 3 - i;
            firebaseRepository.getTotalRevenue(weekStart, weekEnd, new FirebaseRepository.RevenueCallback() {
                @Override
                public void onSuccess(double revenue, int totalProducts) {
                    android.util.Log.d("AdminStatistics", "Latest Week " + currentIndex + ": " + revenue);
                    entries.add(new BarEntry(currentIndex, (float) revenue));
                    weekIndex[0]++;
                    
                    // Khi tất cả tuần đã tải xong, cập nhật biểu đồ
                    if (weekIndex[0] == 4) {
                        updateWeeklyChart(entries, labels);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("AdminStatistics", "Error loading week " + currentIndex, e);
                    entries.add(new BarEntry(currentIndex, 0f));
                    weekIndex[0]++;
                    if (weekIndex[0] == 4) {
                        updateWeeklyChart(entries, labels);
                    }
                }
            });
        }
    }
    
    private void updateWeeklyChart(List<BarEntry> entries, List<String> labels) {
        try {
            android.util.Log.d("AdminStatistics", "Weekly entries count: " + entries.size());
            
            // Sắp xếp các entry theo giá trị X để đảm bảo thứ tự đúng
            entries.sort((e1, e2) -> Float.compare(e1.getX(), e2.getX()));
            
            BarDataSet dataSet = new BarDataSet(entries, "Doanh thu theo tuần");
            dataSet.setColor(ContextCompat.getColor(this, R.color.color_text2));
            dataSet.setValueTextSize(10f);
            dataSet.setValueTextColor(ContextCompat.getColor(this, R.color.ms_primary));
            
            BarData barData = new BarData(dataSet);
            barData.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return String.format(Locale.getDefault(), "%,.0f₫", value);
                }
            });
            
            chartWeekly.setData(barData);
            
            // Cấu hình biểu đồ
            chartWeekly.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            chartWeekly.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
            chartWeekly.getXAxis().setGranularity(1f);
            chartWeekly.getXAxis().setLabelCount(labels.size());
            chartWeekly.getXAxis().setTextSize(10f);
            
            chartWeekly.getAxisLeft().setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (value >= 1000000) {
                        return String.format(Locale.getDefault(), "%.1fM₫", value / 1000000);
                    } else if (value >= 1000) {
                        return String.format(Locale.getDefault(), "%.0fK₫", value / 1000);
                    } else {
                        return String.format(Locale.getDefault(), "%.0f₫", value);
                    }
                }
            });
            
            chartWeekly.getDescription().setEnabled(false);
            chartWeekly.getLegend().setEnabled(false);
            chartWeekly.setTouchEnabled(true);
            chartWeekly.setDragEnabled(true);
            chartWeekly.setScaleEnabled(true);
            chartWeekly.animateY(1000);
            chartWeekly.invalidate();
            
            android.util.Log.d("AdminStatistics", "Weekly chart loaded successfully");
            
        } catch (Exception e) {
            android.util.Log.e("AdminStatistics", "Error loading weekly chart: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void loadMonthlyChart() {
        android.util.Log.d("AdminStatistics", "Loading monthly chart (always latest 6 months)...");
        final List<BarEntry> entries = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        final int[] monthIndex = {0};
        
        // Tính 6 tháng gần đây, mỗi tháng từ ngày 1 đến ngày cuối tháng
        long currentTime = System.currentTimeMillis();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(currentTime);
        
        // Chuẩn bị nhãn trước
        SimpleDateFormat sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        for (int i = 5; i >= 0; i--) {
            // Tính tháng thứ i (0 = tháng hiện tại, 5 = tháng cách đây 5 tháng)
            cal.setTimeInMillis(currentTime);
            cal.add(Calendar.MONTH, -i);
            long monthReferenceTime = cal.getTimeInMillis();
            labels.add(sdf.format(new Date(monthReferenceTime)));
        }
        
        // Tải dữ liệu cho từng tháng
        for (int i = 5; i >= 0; i--) {
            // Tính tháng thứ i
            cal.setTimeInMillis(currentTime);
            cal.add(Calendar.MONTH, -i);
            long monthReferenceTime = cal.getTimeInMillis();
            long monthStart = getFirstDayOfMonth(monthReferenceTime);
            long monthEnd = getLastDayOfMonth(monthReferenceTime);
            
            final int currentIndex = 5 - i;
            firebaseRepository.getTotalRevenue(monthStart, monthEnd, new FirebaseRepository.RevenueCallback() {
                @Override
                public void onSuccess(double revenue, int totalProducts) {
                    android.util.Log.d("AdminStatistics", "Latest Month " + currentIndex + ": " + revenue);
                    entries.add(new BarEntry(currentIndex, (float) revenue));
                    monthIndex[0]++;
                    
                    // Khi tất cả tháng đã tải xong, cập nhật biểu đồ
                    if (monthIndex[0] == 6) {
                        updateMonthlyChart(entries, labels);
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("AdminStatistics", "Error loading month " + currentIndex, e);
                    entries.add(new BarEntry(currentIndex, 0f));
                    monthIndex[0]++;
                    if (monthIndex[0] == 6) {
                        updateMonthlyChart(entries, labels);
                    }
                }
            });
        }
    }

    private void updateMonthlyChart(List<BarEntry> entries, List<String> labels) {
        try {
            
            // Sắp xếp các entry theo giá trị X để đảm bảo thứ tự đúng
            entries.sort((e1, e2) -> Float.compare(e1.getX(), e2.getX()));
            
            BarDataSet dataSet = new BarDataSet(entries, "Doanh thu theo tháng");
            dataSet.setColor(ContextCompat.getColor(this, R.color.color_text2));
            dataSet.setValueTextSize(10f);
            dataSet.setValueTextColor(ContextCompat.getColor(this, R.color.ms_primary));
            
            BarData barData = new BarData(dataSet);
            barData.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    return String.format(Locale.getDefault(), "%,.0f₫", value);
                }
            });
            
            chartMonthly.setData(barData);
            
            // Cấu hình biểu đồ
            chartMonthly.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
            chartMonthly.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
            chartMonthly.getXAxis().setGranularity(1f);
            chartMonthly.getXAxis().setLabelCount(labels.size());
            chartMonthly.getXAxis().setTextSize(10f);
            
            chartMonthly.getAxisLeft().setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
                @Override
                public String getFormattedValue(float value) {
                    if (value >= 1000000) {
                        return String.format(Locale.getDefault(), "%.1fM₫", value / 1000000);
                    } else if (value >= 1000) {
                        return String.format(Locale.getDefault(), "%.0fK₫", value / 1000);
                    } else {
                        return String.format(Locale.getDefault(), "%.0f₫", value);
                    }
                }
            });
            
            chartMonthly.getDescription().setEnabled(false);
            chartMonthly.getLegend().setEnabled(false);
            chartMonthly.setTouchEnabled(true);
            chartMonthly.setDragEnabled(true);
            chartMonthly.setScaleEnabled(true);
            chartMonthly.animateY(1000);
            chartMonthly.invalidate();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public boolean onSupportNavigateUp() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            finish();
        }
        return true;
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.nav_dashboard) {
            navigateToActivity(AdminMainActivity.class);
        } else if (id == R.id.nav_products) {
            navigateToActivity(AdminProductsActivity.class);
        } else if (id == R.id.nav_categories) {
            navigateToActivity(AdminCategoriesActivity.class);
        } else if (id == R.id.nav_orders) {
            navigateToActivity(AdminOrdersActivity.class);
        } else if (id == R.id.nav_users) {
            navigateToActivity(AdminUsersActivity.class);
        } else if (id == R.id.nav_statistics) {
            // Đã ở trang thống kê, không làm gì
        } else if (id == R.id.nav_logout) {
            logout();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
    
    /**
     * Helper method để navigate đến activity
     */
    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
        finish(); // Đóng activity hiện tại
    }

    private void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Thiết lập xử lý nút back bằng OnBackPressedDispatcher (thay thế onBackPressed đã deprecated)
     */
    private void setupBackPressHandler() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    // Nếu drawer đang mở, đóng drawer
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    // Nếu drawer đã đóng, kết thúc activity
                    finish();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Đóng dialog nếu vẫn đang hiển thị để tránh rò rỉ bộ nhớ
        if (dateRangeDialog != null && dateRangeDialog.isShowing()) {
            dateRangeDialog.dismiss();
        }
        dateRangeDialog = null;
    }
}
