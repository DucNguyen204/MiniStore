package com.example.ministore.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Role;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.admin.adapter.AdminUserAdapter;
import com.example.ministore.ui.common.BaseActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersActivity extends BaseActivity implements NavigationView.OnNavigationItemSelectedListener {

    private RecyclerView rvUsers;
    private Toolbar toolbar;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private AdminUserAdapter userAdapter;
    private FirebaseRepository firebaseRepository;
    private List<UserAccount> users;

    @Override
    protected void setupUI() {
        if (!isLoggedIn() || sessionManager.getUserRole() != com.example.ministore.data.model.Role.ADMIN) {
            showToast("Bạn không có quyền truy cập");
            Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }
        
        setContentView(R.layout.admin_activity_users);

        initViews();
        setupToolbar();
        firebaseRepository = FirebaseRepository.getInstance();
        setupNavigationDrawer();
        setupRecyclerView();

        loadUsers();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.navigation_view);
        rvUsers = findViewById(R.id.rv_users);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Quản lý người dùng");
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
        navigationView.setCheckedItem(R.id.nav_users);
        com.example.ministore.ui.common.AdminNavigationHelper.updateNavigationHeader(
            navigationView, sessionManager, firebaseRepository);
    }

    private void setupRecyclerView() {
        users = new ArrayList<>();
        userAdapter = new AdminUserAdapter(users);
        String currentUserFirebaseDocId = getCurrentUserFirebaseDocId();
        if (currentUserFirebaseDocId != null && !currentUserFirebaseDocId.isEmpty()) {
            userAdapter.setCurrentUserFirebaseDocId(currentUserFirebaseDocId);
        }

        rvUsers.setLayoutManager(new LinearLayoutManager(this));
        rvUsers.setAdapter(userAdapter);

        userAdapter.setOnUserActionListener(new AdminUserAdapter.OnUserActionListener() {
            @Override
            public void onEditUser(UserAccount user) {
                navigateToEditUser(user);
            }

            @Override
            public void onDeleteUser(UserAccount user) {
                showDeleteConfirmDialog(user);
            }

            @Override
            public void onUpdateUserRole(UserAccount user, Role newRole) {
                updateUserRole(user, newRole);
            }
        });
    }

    private void loadUsers() {
        firebaseRepository.getAllUsers(new FirebaseRepository.UsersCallback() {
            @Override
            public void onSuccess(List<UserAccount> loadedUsers) {
                users = loadedUsers;
                userAdapter.updateUsers(users);
            }
            
            @Override
            public void onError(Exception e) {
                showToast("Lỗi khi tải danh sách người dùng: " + e.getMessage());
                users = new ArrayList<>();
                userAdapter.updateUsers(users);
            }
        });
    }

    private void navigateToEditUser(UserAccount user) {
        Intent intent = new Intent(this, AdminUserEditActivity.class);
        String userFirebaseId = (user.firebaseDocumentId != null && !user.firebaseDocumentId.isEmpty())
            ? user.firebaseDocumentId
            : String.valueOf(user.id);
        intent.putExtra("user_firebase_id", userFirebaseId);
        intent.putExtra("user_id", user.id);
        startActivityForResult(intent, 100);
    }

    private void showDeleteConfirmDialog(UserAccount user) {
        new AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Bạn có chắc chắn muốn xóa người dùng này?")
            .setPositiveButton("Xóa", (dialog, which) -> {
                deleteUser(user);
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void deleteUser(UserAccount user) {
        String userFirebaseId = (user.firebaseDocumentId != null && !user.firebaseDocumentId.isEmpty())
            ? user.firebaseDocumentId
            : String.valueOf(user.id);
        
        firebaseRepository.deleteUser(userFirebaseId, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                showToast("Xóa người dùng thành công");
                loadUsers();
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminUsersActivity", "Error deleting user", e);
                showToast("Lỗi khi xóa người dùng: " + e.getMessage());
            }
        });
    }

    private void updateUserRole(UserAccount user, Role newRole) {
        String userFirebaseId = (user.firebaseDocumentId != null && !user.firebaseDocumentId.isEmpty())
            ? user.firebaseDocumentId
            : String.valueOf(user.id);
        firebaseRepository.updateUserRole(userFirebaseId, newRole, new FirebaseRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                user.role = newRole;
                userAdapter.notifyDataSetChanged();
                String roleText = newRole == Role.ADMIN ? "quản trị" : "khách hàng";
                showToast("Cập nhật quyền thành " + roleText + " thành công!");
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("AdminUsersActivity", "Error updating user role", e);
                showToast("Lỗi khi cập nhật quyền: " + e.getMessage());
                loadUsers();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 100 && resultCode == RESULT_OK) {
            loadUsers();
        }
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
        } else if (id == R.id.nav_statistics) {
            navigateToActivity(AdminStatisticsActivity.class);
        } else if (id == R.id.nav_logout) {
            logout();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
    
    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
        finish();
    }

    private void logout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, com.example.ministore.ui.auth.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBackPressHandler() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    finish();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }
}
