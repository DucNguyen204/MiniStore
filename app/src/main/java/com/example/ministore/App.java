package com.example.ministore;

import android.app.Application;
import android.util.Log;

import com.example.ministore.data.repository.FirebaseRepository;
import com.google.firebase.FirebaseApp;

public class App extends Application {
    
    private static final String TAG = "App";
    private static App instance;
    private FirebaseRepository firebaseRepository;
    
    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        
        // Khởi tạo Firebase (tự động khi có google-services.json)
        try {
            FirebaseApp.initializeApp(this);
            firebaseRepository = FirebaseRepository.getInstance();
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization failed. Make sure google-services.json is in app/ folder", e);
        }
        
        // Có thể thêm các initialization khác ở đây
        // Ví dụ: SharedPreferences, Network, etc.
    }
    
    public static App getInstance() {
        return instance;
    }
    
    public FirebaseRepository getFirebaseRepository() {
        return firebaseRepository;
    }
}
