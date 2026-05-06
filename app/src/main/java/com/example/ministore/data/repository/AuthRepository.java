package com.example.ministore.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.model.Role;
import com.example.ministore.utils.Result;

import java.util.List;

/**
 * Repository xử lý logic xác thực và quản lý người dùng
 */
public class AuthRepository {
    
    private FirebaseRepository firebaseRepository;
    private MutableLiveData<Result<UserAccount>> loginResult = new MutableLiveData<>();
    private MutableLiveData<Result<UserAccount>> registerResult = new MutableLiveData<>();
    
    public AuthRepository(Context context) {
        this.firebaseRepository = FirebaseRepository.getInstance();
        android.util.Log.d("AuthRepository", "AuthRepository initialized with Firebase");
    }
    
    public LiveData<Result<UserAccount>> getLoginResult() {
        return loginResult;
    }
    
    public LiveData<Result<UserAccount>> getRegisterResult() {
        return registerResult;
    }
    
    public void login(String username, String password) {
                android.util.Log.d("AuthRepository", "Login attempt - Username: " + username);
        
        firebaseRepository.getUserByUsername(username, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                android.util.Log.d("AuthRepository", "User found: " + (user != null));
                if (user != null) {
                    android.util.Log.d("AuthRepository", "Stored password: " + user.password);
                    android.util.Log.d("AuthRepository", "Input password: " + password);
                    android.util.Log.d("AuthRepository", "Password match: " + user.password.equals(password));
                }
                
                if (user != null && user.password.equals(password)) {
                    if (!user.isActive) {
                        android.util.Log.d("AuthRepository", "Login failed - user account is inactive: " + user.username);
                        loginResult.postValue(Result.error("Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên."));
                        return;
                    }
                    android.util.Log.d("AuthRepository", "Login successful for user: " + user.username);
                    loginResult.postValue(Result.success(user));
                } else {
                    android.util.Log.d("AuthRepository", "Login failed - user: " + (user != null));
                    loginResult.postValue(Result.error("Tên đăng nhập hoặc mật khẩu không đúng"));
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AuthRepository", "Error during login", e);
                loginResult.postValue(Result.error("Lỗi đăng nhập: " + e.getMessage()));
            }
        });
    }
    
    public void register(String username, String email, String password, String fullName, String phone,
                         String address, String ward, String district, String city) {
        firebaseRepository.getUserByUsername(username, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount existingUser) {
                if (existingUser != null) {
                    registerResult.postValue(Result.error("Tên đăng nhập đã tồn tại"));
                    return;
                }
                
                firebaseRepository.getUserByEmail(email, new FirebaseRepository.UserCallback() {
                    @Override
                    public void onSuccess(UserAccount existingUserByEmail) {
                        if (existingUserByEmail != null) {
                            registerResult.postValue(Result.error("Email đã được sử dụng"));
                            return;
                        }
                        
                        firebaseRepository.getMaxUserId(new FirebaseRepository.UserCallback() {
                            @Override
                            public void onSuccess(UserAccount maxUser) {
                                int nextUserId = (maxUser != null && maxUser.id > 0) ? maxUser.id + 1 : 1;
                                createAndInsertUser(username, email, password, fullName, phone, 
                                                   address, ward, district, city, nextUserId);
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                android.util.Log.e("AuthRepository", "Error getting max user ID, using fallback", e);
                                int fallbackId = (int) (System.currentTimeMillis() % 1000000);
                                if (fallbackId <= 0) fallbackId = 1;
                                createAndInsertUser(username, email, password, fullName, phone, 
                                                   address, ward, district, city, fallbackId);
                            }
                        });
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("AuthRepository", "Error checking email", e);
                        registerResult.postValue(Result.error("Lỗi đăng ký: " + e.getMessage()));
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AuthRepository", "Error checking username", e);
                registerResult.postValue(Result.error("Lỗi đăng ký: " + e.getMessage()));
            }
        });
    }
    
    private void createAndInsertUser(String username, String email, String password, String fullName, String phone,
                                     String address, String ward, String district, String city, int userId) {
        UserAccount newUser = new UserAccount(username, email, password, Role.CUSTOMER);
        newUser.fullName = fullName;
        newUser.phone = phone;
        newUser.id = userId;
        
        firebaseRepository.insertUser(newUser, new FirebaseRepository.StringCallback() {
            @Override
            public void onSuccess(String firebaseDocId) {
                newUser.firebaseDocumentId = firebaseDocId;
                com.example.ministore.data.model.Address newAddress = new com.example.ministore.data.model.Address();
                newAddress.userId = newUser.id;
                newAddress.fullName = fullName;
                newAddress.phone = phone;
                newAddress.address = address;
                newAddress.ward = ward;
                newAddress.district = district;
                newAddress.city = city;
                newAddress.isDefault = true;
                firebaseRepository.createOrUpdateDefaultAddress(newUser.id, newAddress, new FirebaseRepository.VoidCallback() {
                    @Override
                    public void onSuccess() {
                        registerResult.postValue(Result.success(newUser));
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("AuthRepository", "Error creating address", e);
                        registerResult.postValue(Result.success(newUser));
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AuthRepository", "Error registering user", e);
                registerResult.postValue(Result.error("Lỗi đăng ký: " + e.getMessage()));
            }
        });
    }
    
    public void getCurrentUser(String userId, FirebaseRepository.UserCallback callback) {
        firebaseRepository.getUserById(userId, callback);
    }
    
    public void updateProfile(UserAccount user) {
                user.updatedAt = System.currentTimeMillis();
        String userId = (user.firebaseDocumentId != null && !user.firebaseDocumentId.isEmpty()) 
            ? user.firebaseDocumentId 
            : String.valueOf(user.id);
        firebaseRepository.updateUser(userId, user, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                registerResult.postValue(Result.success(user));
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AuthRepository", "Error updating profile: " + e.getMessage());
                registerResult.postValue(Result.error("Cập nhật thông tin thất bại: " + e.getMessage()));
            }
        });
    }
    
    public void verifyOldPassword(String userId, String oldPassword, PasswordVerificationCallback callback) {
        if (userId == null || userId.isEmpty()) {
            if (callback != null) callback.onError(new Exception("Thông tin người dùng không hợp lệ"));
            return;
        }
        
        if (oldPassword == null || oldPassword.isEmpty()) {
            if (callback != null) callback.onError(new Exception("Vui lòng nhập mật khẩu cũ"));
            return;
        }
        
        firebaseRepository.getUserById(userId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user == null) {
                    if (callback != null) callback.onError(new Exception("Không tìm thấy người dùng"));
                    return;
                }
                
                if (user.password == null || user.password.isEmpty()) {
                    if (callback != null) callback.onError(new Exception("Tài khoản chưa có mật khẩu. Vui lòng liên hệ quản trị viên."));
                    return;
                }
                
                if (!user.password.equals(oldPassword)) {
                    if (callback != null) callback.onError(new Exception("Mật khẩu cũ không đúng"));
                    return;
                }
                
                if (callback != null) callback.onSuccess();
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    String errorMessage = e != null ? e.getMessage() : "Lỗi không xác định";
                    callback.onError(new Exception("Lỗi xác thực: " + errorMessage));
                }
            }
        });
    }
    
    public void changePassword(String userId, String newPassword, PasswordChangeCallback callback) {
        firebaseRepository.updateUserPassword(userId, newPassword, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (callback != null) callback.onSuccess();
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) callback.onError(e);
            }
        });
    }
    
    public interface PasswordVerificationCallback {
        void onSuccess();
        void onError(Exception e);
    }
    
    public interface PasswordChangeCallback {
        void onSuccess();
        void onError(Exception e);
    }
    
    public void getAllUsers(FirebaseRepository.UsersCallback callback) {
        firebaseRepository.getAllUsers(callback);
    }
    
    public void updateUserRole(String userId, Role role) {
        firebaseRepository.getUserById(userId, new FirebaseRepository.UserCallback() {
            @Override
            public void onSuccess(UserAccount user) {
                if (user != null) {
                    user.role = role;
                    user.updatedAt = System.currentTimeMillis();
                    firebaseRepository.updateUser(userId, user, new FirebaseRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                    android.util.Log.d("AuthRepository", "User role updated successfully: " + userId + " to " + role);
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            android.util.Log.e("AuthRepository", "Error updating user role: " + e.getMessage());
                }
                    });
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AuthRepository", "Error getting user for role update: " + e.getMessage());
            }
        });
    }
}