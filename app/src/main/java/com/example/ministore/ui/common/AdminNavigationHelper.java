package com.example.ministore.ui.common;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.ministore.R;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.utils.SessionManager;
import com.google.android.material.navigation.NavigationView;
import com.bumptech.glide.Glide;

public class AdminNavigationHelper {
    
    public static void updateNavigationHeader(@NonNull NavigationView navigationView, 
                                             @NonNull SessionManager sessionManager,
                                             @NonNull FirebaseRepository firebaseRepository) {
        View headerView = navigationView.getHeaderView(0);
        if (headerView == null) return;
        
        TextView tvUsername = headerView.findViewById(R.id.nav_header_username);
        TextView tvEmail = headerView.findViewById(R.id.nav_header_email);
        ImageView ivAvatar = headerView.findViewById(R.id.nav_header_avatar);
        String username = sessionManager.getUsername();
        if (username != null && tvUsername != null) {
            tvUsername.setText(username);
        }
        String userFirebaseDocId = sessionManager.getFirebaseDocId();
        if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
            firebaseRepository.getUserById(userFirebaseDocId, new FirebaseRepository.UserCallback() {
                @Override
                public void onSuccess(UserAccount user) {
                    if (user != null) {
                        if (tvUsername != null) {
                            String displayName = user.fullName != null && !user.fullName.isEmpty()
                                ? user.fullName
                                : (user.username != null ? user.username : "Quản trị viên");
                            tvUsername.setText(displayName);
                        }
                        if (tvEmail != null) {
                            tvEmail.setText(user.email != null ? user.email : "");
                        }
                        if (ivAvatar != null && user.avatar != null && !user.avatar.isEmpty()) {
                            Glide.with(ivAvatar.getContext())
                                .load(user.avatar)
                                .placeholder(R.drawable.ic_admin_placeholder)
                                .error(R.drawable.ic_admin_placeholder)
                                .into(ivAvatar);
                        }
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    android.util.Log.e("AdminNavigationHelper", "Error loading user info", e);
                }
            });
        } else {
            if (tvUsername != null && username != null) {
                tvUsername.setText(username);
            }
            if (tvEmail != null) {
                tvEmail.setText("");
            }
        }
    }
}

