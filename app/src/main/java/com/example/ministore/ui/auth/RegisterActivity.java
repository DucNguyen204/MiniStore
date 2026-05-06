package com.example.ministore.ui.auth;

import android.widget.Button;
import android.widget.EditText;
import java.io.IOException;

import com.example.ministore.R;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.AuthRepository;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.Result;
import com.example.ministore.utils.Validators;
import com.example.ministore.utils.EmailService;

public class RegisterActivity extends BaseActivity {
    
    private EditText etUsername;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etConfirmPassword;
    private EditText etFullName;
    private EditText etPhone;
    private EditText etAddress;
    private EditText etWard;
    private EditText etDistrict;
    private EditText etCity;
    private Button btnRegister;
    private Button btnBackToLogin;
    
    private AuthRepository authRepository;
    
    @Override
    protected void setupUI() {
        setContentView(R.layout.activity_register);
        
        initViews();
        setupClickListeners();
        authRepository = new AuthRepository(this);
    }
    
    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        etFullName = findViewById(R.id.et_full_name);
        etPhone = findViewById(R.id.et_phone);
        etAddress = findViewById(R.id.et_address);
        etWard = findViewById(R.id.et_ward);
        etDistrict = findViewById(R.id.et_district);
        etCity = findViewById(R.id.et_city);
        btnRegister = findViewById(R.id.btn_register);
        btnBackToLogin = findViewById(R.id.btn_back_to_login);
    }
    
    private void setupClickListeners() {
        btnRegister.setOnClickListener(v -> performRegister());
        btnBackToLogin.setOnClickListener(v -> finish());
    }
    
    private void performRegister() {
        String username = Validators.cleanString(etUsername.getText().toString());
        String email = Validators.cleanString(etEmail.getText().toString());
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();
        String fullName = Validators.cleanString(etFullName.getText().toString());
        String phone = Validators.cleanString(etPhone.getText().toString());
        String address = Validators.cleanString(etAddress.getText().toString());
        String ward = Validators.cleanString(etWard.getText().toString());
        String district = Validators.cleanString(etDistrict.getText().toString());
        String city = Validators.cleanString(etCity.getText().toString());
        if (!validateInput(username, email, password, confirmPassword, fullName, phone, address, ward, district, city)) {
            return;
        }
        btnRegister.setEnabled(false);
        btnRegister.setText("Đang đăng ký...");
        authRepository.register(username, email, password, fullName, phone, address, ward, district, city);
        authRepository.getRegisterResult().observe(this, result -> {
            handleRegisterResult(result);
        });
    }
    
    private boolean validateInput(String username, String email, String password, String confirmPassword, 
                                  String fullName, String phone, String address, String ward, String district, String city) {
        boolean isValid = true;
        clearAllErrors();
        
        if (username.isEmpty()) {
            etUsername.setError("Vui lòng nhập tên đăng nhập");
            etUsername.requestFocus();
            isValid = false;
        } else if (!Validators.isValidUsername(username)) {
            etUsername.setError("Tên đăng nhập phải có 3-20 ký tự, chỉ chữ và số");
            etUsername.requestFocus();
            isValid = false;
        }
        
        if (email.isEmpty()) {
            etEmail.setError("Vui lòng nhập email");
            etEmail.requestFocus();
            isValid = false;
        } else if (!Validators.isValidEmail(email)) {
            etEmail.setError("Email không hợp lệ");
            etEmail.requestFocus();
            isValid = false;
        }
        
        if (password.isEmpty()) {
            etPassword.setError("Vui lòng nhập mật khẩu");
            etPassword.requestFocus();
            isValid = false;
        } else if (!Validators.isValidPassword(password)) {
            etPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            etPassword.requestFocus();
            isValid = false;
        }
        
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            etConfirmPassword.requestFocus();
            isValid = false;
        }
        
        if (fullName.isEmpty()) {
            etFullName.setError("Vui lòng nhập họ tên");
            etFullName.requestFocus();
            isValid = false;
        } else if (!Validators.isValidFullName(fullName)) {
            etFullName.setError("Họ tên phải có ít nhất 2 từ");
            etFullName.requestFocus();
            isValid = false;
        }
        
        if (phone.isEmpty()) {
            etPhone.setError("Vui lòng nhập số điện thoại");
            etPhone.requestFocus();
            isValid = false;
        } else if (!Validators.isValidPhoneNumber(phone)) {
            etPhone.setError("Số điện thoại phải đúng 10 số");
            etPhone.requestFocus();
            isValid = false;
        }
        if (address.isEmpty()) {
            etAddress.setError("Vui lòng nhập địa chỉ");
            if (isValid) {
                etAddress.requestFocus();
            }
            isValid = false;
        }
        
        if (ward.isEmpty()) {
            etWard.setError("Vui lòng nhập phường/xã");
            if (isValid) {
                etWard.requestFocus();
            }
            isValid = false;
        }
        
        if (district.isEmpty()) {
            etDistrict.setError("Vui lòng nhập quận/huyện");
            if (isValid) {
                etDistrict.requestFocus();
            }
            isValid = false;
        }
        
        if (city.isEmpty()) {
            etCity.setError("Vui lòng nhập thành phố/tỉnh");
            if (isValid) {
                etCity.requestFocus();
            }
            isValid = false;
        }
        
        return isValid;
    }
    
    private void clearAllErrors() {
        etUsername.setError(null);
        etEmail.setError(null);
        etPassword.setError(null);
        etConfirmPassword.setError(null);
        etFullName.setError(null);
        etPhone.setError(null);
        etAddress.setError(null);
        etWard.setError(null);
        etDistrict.setError(null);
        etCity.setError(null);
    }
    
    private void handleRegisterResult(Result<UserAccount> result) {
        btnRegister.setEnabled(true);
        btnRegister.setText("Đăng ký");
        
        if (result.isSuccess()) {
            UserAccount user = result.getData();
            if (user != null) {
                String email = Validators.cleanString(etEmail.getText().toString());
                String username = Validators.cleanString(etUsername.getText().toString());
                String fullName = Validators.cleanString(etFullName.getText().toString());
                String phone = Validators.cleanString(etPhone.getText().toString());
                String address = Validators.cleanString(etAddress.getText().toString());
                String ward = Validators.cleanString(etWard.getText().toString());
                String district = Validators.cleanString(etDistrict.getText().toString());
                String city = Validators.cleanString(etCity.getText().toString());
                
                EmailService emailService = new EmailService();
                emailService.sendRegistrationEmailDetailed(
                    email,
                    username,
                    fullName,
                    phone,
                    address,
                    ward,
                    district,
                    city,
                    new okhttp3.Callback() {
                        @Override
                        public void onFailure(okhttp3.Call call, IOException e) {
                            android.util.Log.e("RegisterActivity", "Lỗi gửi email: " + e.getMessage());
                        }
                        @Override
                        public void onResponse(okhttp3.Call call, okhttp3.Response response) {
                            android.util.Log.d("RegisterActivity", "Email đăng ký đã được gửi");
                        }
                    }
                );
            }
            
            showToast("Đăng ký thành công! Vui lòng đăng nhập.");
            finish();
        } else {
            showToast(result.getError());
        }
    }
}
