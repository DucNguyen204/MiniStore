package com.example.ministore.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import com.example.ministore.R;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.repository.AuthRepository;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.ui.auth.RegisterActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.CartManager;
import com.example.ministore.utils.CartFirebaseHelper;
import com.example.ministore.utils.Result;
import com.example.ministore.utils.NotificationManager;
import com.example.ministore.data.model.OrderItem;
import android.view.View;
import java.util.List;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.bumptech.glide.request.RequestOptions;

public class ProfileActivity extends BaseActivity {
    
    private TextView tvUsername;
    private EditText etFullName;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etAddress;
    private EditText etWard;
    private EditText etDistrict;
    private EditText etCity;
    private Button btnUpdateProfile;
    private TextView btnViewOrders;
    private TextView btnChangePassword;
    private TextView btnLogout;
    private Button btnLogin;
    private Button btnRegister;
    
    // Các container view
    private android.view.ViewGroup profileInfoCard;
    private android.view.ViewGroup accountActionsCard;
    private android.view.ViewGroup loginRegisterCard;
    private android.view.ViewGroup headerSection;
    
    // Expandable profile info
    private android.view.ViewGroup profileInfoHeader;
    private android.view.ViewGroup profileInfoContent;
    private android.widget.ImageView ivExpandProfile;
    private boolean isProfileInfoExpanded = false;
    
    // Header views
    private android.widget.ImageView ivAvatar;
    private TextView tvAvatarFallback;
    private TextView tvFullNameHeader;
    private TextView tvEmailHeader;
    
    // Avatar URL input
    private EditText etAvatarUrl;
    
    // Toolbar
    private Toolbar toolbar;
    
    private AuthRepository authRepository;
    private FirebaseRepository firebaseRepository;
    private UserAccount currentUser;
    private Address currentAddress;
    
    @Override
    protected void setupUI() {
        setContentView(R.layout.customer_activity_profile);
        
        initViews();
        setupClickListeners();
        
        // Kiểm tra người dùng đã đăng nhập và cập nhật UI tương ứng
        boolean loggedIn = isLoggedIn();
        updateUIForLoginStatus(loggedIn);
        
        // Nếu đã đăng nhập, tải hồ sơ người dùng
        if (loggedIn) {
            authRepository = new AuthRepository(this);
            firebaseRepository = FirebaseRepository.getInstance();
            loadUserProfile();
            loadUserAddress();
        }
    }
    
    private void initViews() {
        tvUsername = findViewById(R.id.tv_username);
        etFullName = findViewById(R.id.et_full_name);
        etEmail = findViewById(R.id.et_email);
        etPhone = findViewById(R.id.et_phone);
        etAddress = findViewById(R.id.et_address);
        etWard = findViewById(R.id.et_ward);
        etDistrict = findViewById(R.id.et_district);
        etCity = findViewById(R.id.et_city);
        btnUpdateProfile = findViewById(R.id.btn_update_profile);
        btnViewOrders = findViewById(R.id.btn_view_orders);
        btnChangePassword = findViewById(R.id.btn_change_password);
        btnLogout = findViewById(R.id.btn_logout);
        btnLogin = findViewById(R.id.btn_login);
        btnRegister = findViewById(R.id.btn_register);
        
        // Tìm các container view
        profileInfoCard = findViewById(R.id.profile_info_card);
        accountActionsCard = findViewById(R.id.account_actions_card);
        loginRegisterCard = findViewById(R.id.login_register_card);
        headerSection = findViewById(R.id.header_section);
        
        // Expandable profile info
        profileInfoHeader = findViewById(R.id.profile_info_header);
        profileInfoContent = findViewById(R.id.profile_info_content);
        ivExpandProfile = findViewById(R.id.iv_expand_profile);
        
        // Header views
        ivAvatar = findViewById(R.id.iv_avatar);
        tvAvatarFallback = findViewById(R.id.tv_avatar_fallback);
        tvFullNameHeader = findViewById(R.id.tv_full_name_header);
        tvEmailHeader = findViewById(R.id.tv_email_header);
        
        // Avatar URL input
        etAvatarUrl = findViewById(R.id.et_avatar_url);
        
        // Toolbar
        toolbar = findViewById(R.id.toolbar);
        setupToolbar();
        
        // Thiết lập mở rộng/thu gọn cho thông tin hồ sơ
        profileInfoHeader.setOnClickListener(v -> toggleProfileInfo());
    }
    
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thông tin cá nhân");
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    private void setupClickListeners() {
        btnUpdateProfile.setOnClickListener(v -> updateProfile());
        btnViewOrders.setOnClickListener(v -> viewOrders());
        btnChangePassword.setOnClickListener(v -> changePassword());
        btnLogout.setOnClickListener(v -> logout());
        
        // Các mục menu (đã có hiệu ứng ripple từ layout)
        findViewById(R.id.item_view_orders).setOnClickListener(v -> viewOrders());
        findViewById(R.id.item_change_password).setOnClickListener(v -> changePassword());
        findViewById(R.id.item_logout).setOnClickListener(v -> logout());
        
        // Các nút Đăng nhập/Đăng ký
        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> {
                Intent intent = new Intent(this, LoginActivity.class);
                startActivity(intent);
            });
        }
        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> {
                Intent intent = new Intent(this, RegisterActivity.class);
                startActivity(intent);
            });
        }
    }
    
    /**
     * Toggle expand/collapse for profile info card
     */
    private void toggleProfileInfo() {
        isProfileInfoExpanded = !isProfileInfoExpanded;
        
        if (isProfileInfoExpanded) {
            // Mở rộng
            profileInfoContent.setVisibility(android.view.View.VISIBLE);
            ivExpandProfile.setRotation(180f);
        } else {
            // Thu gọn
            profileInfoContent.setVisibility(android.view.View.GONE);
            ivExpandProfile.setRotation(0f);
        }
    }
    
    /**
     * Update UI based on login status
     */
    private void updateUIForLoginStatus(boolean isLoggedIn) {
        if (isLoggedIn) {
            // Hiển thị thông tin hồ sơ và các hành động tài khoản
            if (headerSection != null) headerSection.setVisibility(View.VISIBLE);
            if (profileInfoCard != null) profileInfoCard.setVisibility(View.VISIBLE);
            if (accountActionsCard != null) accountActionsCard.setVisibility(View.VISIBLE);
            if (loginRegisterCard != null) loginRegisterCard.setVisibility(View.GONE);
        } else {
            // Chỉ hiển thị các nút đăng nhập/đăng ký
            if (headerSection != null) headerSection.setVisibility(View.GONE);
            if (profileInfoCard != null) profileInfoCard.setVisibility(View.GONE);
            if (accountActionsCard != null) accountActionsCard.setVisibility(View.GONE);
            if (loginRegisterCard != null) loginRegisterCard.setVisibility(View.VISIBLE);
        }
    }
    
    private void loadUserProfile() {
        // Tải hồ sơ người dùng từ Firebase
        // Ưu tiên dùng Firebase document ID từ session
        String firebaseDocId = getCurrentUserFirebaseDocId();
        String userIdString = null;
        
        if (firebaseDocId != null && !firebaseDocId.isEmpty()) {
            userIdString = firebaseDocId;
        } else {
            // Dự phòng: dùng userId từ session
            int userId = getCurrentUserId();
            if (userId <= 0) {
                showToast("Vui lòng đăng nhập để xem thông tin tài khoản");
                Intent intent = new Intent(this, LoginActivity.class);
                startActivity(intent);
                finish();
                return;
            }
            userIdString = String.valueOf(userId);
        }
        
        authRepository.getCurrentUser(userIdString, new com.example.ministore.data.repository.FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user != null) {
                    currentUser = user;
                    displayUserProfile();
                } else {
                    showToast("Không tìm thấy thông tin người dùng");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("ProfileActivity", "Error loading user profile", e);
                showToast("Lỗi khi tải thông tin người dùng: " + e.getMessage());
            }
        });
    }
    
    private void displayUserProfile() {
        if (currentUser != null) {
            // Cập nhật header
            if (tvFullNameHeader != null) {
                tvFullNameHeader.setText(currentUser.fullName != null ? currentUser.fullName : "");
            }
            if (tvEmailHeader != null) {
                tvEmailHeader.setText(currentUser.email != null ? currentUser.email : "");
            }
            
            // Tải và hiển thị avatar
            loadAvatar(currentUser.avatar, currentUser.fullName);
            
            // Cập nhật các trường form
            tvUsername.setText(currentUser.username != null ? currentUser.username : "");
            etFullName.setText(currentUser.fullName != null ? currentUser.fullName : "");
            etEmail.setText(currentUser.email != null ? currentUser.email : "");
            etPhone.setText(currentUser.phone != null ? currentUser.phone : "");
            etAvatarUrl.setText(currentUser.avatar != null ? currentUser.avatar : "");
        }
        
        // Cập nhật các trường địa chỉ nếu địa chỉ đã được tải
        if (currentAddress != null) {
            etAddress.setText(currentAddress.address != null ? currentAddress.address : "");
            etWard.setText(currentAddress.ward != null ? currentAddress.ward : "");
            etDistrict.setText(currentAddress.district != null ? currentAddress.district : "");
            etCity.setText(currentAddress.city != null ? currentAddress.city : "");
        }
    }
    
    /**
     * Load avatar from URL, fallback to first letter of full name
     * Optimized: single Glide call with listener
     */
    private void loadAvatar(String avatarUrl, String fullName) {
        if (ivAvatar == null || tvAvatarFallback == null) return;
        
        // Đặt text dự phòng (chữ cái đầu của tên đầy đủ hoặc username)
        String fallbackText = "";
        if (fullName != null && !fullName.isEmpty()) {
            fallbackText = fullName.substring(0, 1).toUpperCase();
        }
        tvAvatarFallback.setText(fallbackText);
        
        // Hiển thị dự phòng ban đầu
        tvAvatarFallback.setVisibility(View.VISIBLE);
        ivAvatar.setVisibility(View.GONE);
        
        // Tải avatar từ URL nếu có
        if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
            try {
                Glide.with(this)
                    .load(avatarUrl.trim())
                    .apply(RequestOptions.bitmapTransform(new CircleCrop()))
                    .placeholder(R.drawable.bg_circle_primary)
                    .error(R.drawable.bg_circle_primary)
                    .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                        @Override
                        public boolean onLoadFailed(@androidx.annotation.Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                            // Hiển thị dự phòng khi lỗi
                            if (tvAvatarFallback != null) {
                                tvAvatarFallback.setVisibility(View.VISIBLE);
                            }
                            if (ivAvatar != null) {
                                ivAvatar.setVisibility(View.GONE);
                            }
                            return false;
                        }
                        
                        @Override
                        public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            // Ẩn dự phòng khi hình ảnh tải thành công
                            if (tvAvatarFallback != null) {
                                tvAvatarFallback.setVisibility(View.GONE);
                            }
                            if (ivAvatar != null) {
                                ivAvatar.setVisibility(View.VISIBLE);
                            }
                            return false;
                        }
                    })
                    .into(ivAvatar);
            } catch (Exception e) {
                android.util.Log.e("ProfileActivity", "Error loading avatar", e);
                // Hiển thị dự phòng khi lỗi
                tvAvatarFallback.setVisibility(View.VISIBLE);
                ivAvatar.setVisibility(View.GONE);
            }
        } else {
            // Không có URL avatar, hiển thị dự phòng
            tvAvatarFallback.setVisibility(View.VISIBLE);
            ivAvatar.setVisibility(View.GONE);
        }
    }
    
    private void loadUserAddress() {
        // Lấy ID người dùng hiện tại
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        int userId = getCurrentUserId();
        
        // Sử dụng userId (int) cho collection địa chỉ
        String userIdentifier = (userId != -1) ? String.valueOf(userId) : userFirebaseDocId;
        
        if (userIdentifier == null || userIdentifier.isEmpty()) {
            return;
        }
        
        // Tải địa chỉ mặc định cho người dùng
        firebaseRepository.getDefaultAddressByUser(userIdentifier, new FirebaseRepository.AddressCallback() {
            @Override
            public void onSuccess(Address address) {
                if (address != null) {
                    currentAddress = address;
                    // Cập nhật UI với thông tin địa chỉ
                    if (etAddress != null) {
                        etAddress.setText(address.address != null ? address.address : "");
                    }
                    if (etWard != null) {
                        etWard.setText(address.ward != null ? address.ward : "");
                    }
                    if (etDistrict != null) {
                        etDistrict.setText(address.district != null ? address.district : "");
                    }
                    if (etCity != null) {
                        etCity.setText(address.city != null ? address.city : "");
                    }
                    // Chỉ cập nhật phone/fullName từ địa chỉ nếu dữ liệu hồ sơ người dùng không có sẵn
                    // Ưu tiên: Dữ liệu hồ sơ người dùng > Dữ liệu địa chỉ
                    if (etPhone != null && (currentUser == null || currentUser.phone == null || currentUser.phone.isEmpty())) {
                        if (etPhone.getText() == null || etPhone.getText().toString().isEmpty()) {
                            etPhone.setText(address.phone != null ? address.phone : "");
                        }
                    }
                    if (etFullName != null && (currentUser == null || currentUser.fullName == null || currentUser.fullName.isEmpty())) {
                        if (etFullName.getText() == null || etFullName.getText().toString().isEmpty()) {
                            etFullName.setText(address.fullName != null ? address.fullName : "");
                        }
                    }
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("ProfileActivity", "Error loading address", e);
                // Không hiển thị toast lỗi, địa chỉ là tùy chọn
            }
        });
    }
    
    private void updateProfile() {
        String fullName = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String avatarUrl = etAvatarUrl != null ? etAvatarUrl.getText().toString().trim() : "";
        String address = etAddress.getText().toString().trim();
        String ward = etWard.getText().toString().trim();
        String district = etDistrict.getText().toString().trim();
        String city = etCity.getText().toString().trim();
        
        // Kiểm tra đầu vào
        if (fullName.isEmpty()) {
            etFullName.setError("Vui lòng nhập họ và tên");
            etFullName.requestFocus();
            return;
        }
        
        if (email.isEmpty()) {
            etEmail.setError("Vui lòng nhập email");
            etEmail.requestFocus();
            return;
        }
        
        // Kiểm tra email cơ bản
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Email không hợp lệ");
            etEmail.requestFocus();
            return;
        }
        
        // Kiểm tra số điện thoại (tùy chọn nhưng nếu cung cấp, phải hợp lệ)
        if (!phone.isEmpty()) {
            // Loại bỏ khoảng trắng và ký tự đặc biệt để kiểm tra
            String phoneDigits = phone.replaceAll("[^0-9]", "");
            if (phoneDigits.length() < 10 || phoneDigits.length() > 11) {
                etPhone.setError("Số điện thoại phải có 10-11 chữ số");
                etPhone.requestFocus();
                return;
            }
        }
        
        // Vô hiệu hóa nút trong khi cập nhật
        btnUpdateProfile.setEnabled(false);
        btnUpdateProfile.setText("Đang cập nhật...");
        
        // Cập nhật hồ sơ người dùng
        currentUser.fullName = fullName;
        currentUser.email = email;
        currentUser.phone = phone;
        currentUser.avatar = avatarUrl;
        
        // Cập nhật người dùng trong Firebase
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        String userIdString = (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) 
            ? userFirebaseDocId 
            : String.valueOf(getCurrentUserId());
        
        firebaseRepository.updateUser(userIdString, currentUser, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                // Cập nhật địa chỉ
                int userId = getCurrentUserId();
                if (userId != -1) {
                    Address addressToUpdate = new Address();
                    addressToUpdate.fullName = fullName;
                    addressToUpdate.phone = phone;
                    addressToUpdate.address = address;
                    addressToUpdate.ward = ward;
                    addressToUpdate.district = district;
                    addressToUpdate.city = city;
                    
                    // Tạo hoặc cập nhật địa chỉ mặc định
                    firebaseRepository.createOrUpdateDefaultAddress(userId, addressToUpdate, new FirebaseRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                            // Cập nhật avatar ngay lập tức để cải thiện trải nghiệm người dùng
                            loadAvatar(avatarUrl, fullName);
                            
                            // Tải lại hồ sơ người dùng và địa chỉ
                            loadUserProfile();
                            loadUserAddress();
                            
                            // Tạo thông báo cho cập nhật hồ sơ
                            String userFirebaseDocId = getCurrentUserFirebaseDocId();
                            if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
                                NotificationManager notificationManager = NotificationManager.getInstance(ProfileActivity.this);
                                notificationManager.createProfileUpdateNotification(userFirebaseDocId);
                            }
                            
                            btnUpdateProfile.setEnabled(true);
                            btnUpdateProfile.setText("Cập nhật thông tin");
                            showToast("Cập nhật thông tin thành công!");
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            android.util.Log.e("ProfileActivity", "Error updating address", e);
                            // Người dùng được cập nhật thành công, nhưng cập nhật địa chỉ thất bại
                            loadUserProfile();
                            btnUpdateProfile.setEnabled(true);
                            btnUpdateProfile.setText("Cập nhật thông tin");
                            showToast("Cập nhật thông tin người dùng thành công, nhưng cập nhật địa chỉ thất bại");
                        }
                    });
                } else {
                    // Không có userId, chỉ tải lại hồ sơ người dùng
                    loadUserProfile();
                    
                    // Create notification for profile update
                    String userFirebaseDocId = getCurrentUserFirebaseDocId();
                    if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
                        NotificationManager notificationManager = NotificationManager.getInstance(ProfileActivity.this);
                        notificationManager.createProfileUpdateNotification(userFirebaseDocId);
                    }
                    
                    btnUpdateProfile.setEnabled(true);
                    btnUpdateProfile.setText("Cập nhật thông tin");
                    showToast("Cập nhật thông tin thành công!");
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("ProfileActivity", "Error updating profile", e);
                btnUpdateProfile.setEnabled(true);
                btnUpdateProfile.setText("Cập nhật thông tin");
                showToast("Cập nhật thất bại: " + e.getMessage());
            }
        });
    }
    
    private void viewOrders() {
        // Điều hướng đến activity lịch sử đơn hàng
        Intent intent = new Intent(this, OrderHistoryActivity.class);
        startActivity(intent);
    }
    
    private void changePassword() {
        // Điều hướng đến activity đổi mật khẩu
        Intent intent = new Intent(this, ChangePasswordActivity.class);
        startActivity(intent);
    }
    
    private void logout() {
        // Đồng bộ giỏ hàng với Firebase trước khi đăng xuất (để bảo toàn dữ liệu giỏ hàng)
        String firebaseDocId = getCurrentUserFirebaseDocId();
        if (firebaseDocId != null && !firebaseDocId.isEmpty()) {
            CartManager cartManager = CartManager.getInstance(this);
            CartFirebaseHelper cartFirebaseHelper = new CartFirebaseHelper();
            List<OrderItem> cartItems = cartManager.getCartItems();
            
            // Đồng bộ giỏ hàng với Firebase
            cartFirebaseHelper.saveCartToFirebase(firebaseDocId, cartItems, new CartFirebaseHelper.VoidCallback() {
                @Override
                public void onSuccess() {
                    android.util.Log.d("ProfileActivity", "Cart synced to Firebase before logout");
                    // Không xóa giỏ hàng local - giữ lại cho lần đăng nhập tiếp theo
                    // cartManager.clearCartForUser(userId); // Đã comment để bảo toàn giỏ hàng
                    performLogout();
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("ProfileActivity", "Error syncing cart to Firebase: " + e.getMessage());
                    // Vẫn đăng xuất ngay cả khi đồng bộ thất bại
                    performLogout();
                }
            });
        } else {
            // Không có Firebase doc ID, chỉ đăng xuất mà không đồng bộ
            performLogout();
        }
    }
    
    private void performLogout() {
        sessionManager.clearSession();
        // Cập nhật UI để hiển thị các nút đăng nhập/đăng ký
        updateUIForLoginStatus(false);
        // Xóa dữ liệu người dùng
        currentUser = null;
        // Xóa các trường hồ sơ
        if (tvUsername != null) tvUsername.setText("");
        if (etFullName != null) etFullName.setText("");
        if (etEmail != null) etEmail.setText("");
        if (etPhone != null) etPhone.setText("");
        // Xóa các trường địa chỉ
        if (etAddress != null) etAddress.setText("");
        if (etWard != null) etWard.setText("");
        if (etDistrict != null) etDistrict.setText("");
        if (etCity != null) etCity.setText("");
        // Xóa header
        if (tvFullNameHeader != null) tvFullNameHeader.setText("");
        if (tvEmailHeader != null) tvEmailHeader.setText("");
        if (tvAvatarFallback != null) tvAvatarFallback.setText("");
        if (ivAvatar != null) ivAvatar.setImageDrawable(null);
        if (etAvatarUrl != null) etAvatarUrl.setText("");
        // Xóa dữ liệu địa chỉ
        currentAddress = null;
        // Đặt lại trạng thái mở rộng
        isProfileInfoExpanded = false;
        if (profileInfoContent != null) profileInfoContent.setVisibility(View.GONE);
        if (ivExpandProfile != null) ivExpandProfile.setRotation(0f);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Kiểm tra lại trạng thái đăng nhập khi quay lại activity này
        // (ví dụ: sau khi đăng nhập từ LoginActivity)
        boolean loggedIn = isLoggedIn();
        updateUIForLoginStatus(loggedIn);
        
        // Nếu đã đăng nhập và hồ sơ người dùng chưa được tải, tải nó
        if (loggedIn) {
            if (authRepository == null) {
                authRepository = new AuthRepository(this);
            }
            if (firebaseRepository == null) {
                firebaseRepository = FirebaseRepository.getInstance();
            }
            if (currentUser == null) {
                loadUserProfile();
            }
            if (currentAddress == null) {
                loadUserAddress();
            }
        }
    }
}
