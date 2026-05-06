package com.example.ministore.ui.customer.dialog;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.ministore.R;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;

public class EditCartItemDialog extends Dialog {
    
    private OrderItem cartItem;
    private OnEditCartItemListener listener;
    private int currentQuantity;
    private String selectedSize;
    private String selectedColor;
    
    private TextView tvProductName;
    private FirebaseRepository firebaseRepository;
    private Spinner spinnerSize;
    private Spinner spinnerColor;
    private TextView tvQuantity;
    private TextView btnDecreaseQuantity;
    private TextView btnIncreaseQuantity;
    private Button btnCancel;
    private Button btnSave;
    
    public interface OnEditCartItemListener {
        void onSaveCartItem(OrderItem item, int newQuantity, String newSize, String newColor);
    }
    
    public EditCartItemDialog(@NonNull Context context, OrderItem cartItem) {
        super(context);
        this.cartItem = cartItem;
        this.currentQuantity = cartItem.quantity;
        // Use existing size if available, otherwise default to "M"
        this.selectedSize = (cartItem.size != null && !cartItem.size.isEmpty()) ? cartItem.size : "M";
        // Use existing color if available, otherwise default to "Đen"
        this.selectedColor = (cartItem.color != null && !cartItem.color.isEmpty()) ? cartItem.color : "Đen";
        this.firebaseRepository = FirebaseRepository.getInstance();
    }
    
    public void setOnEditCartItemListener(OnEditCartItemListener listener) {
        this.listener = listener;
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_edit_cart_item);
        
        initViews();
        setupSpinners();
        setupClickListeners();
        updateUI();
    }
    
    private void initViews() {
        tvProductName = findViewById(R.id.tv_product_name);
        spinnerSize = findViewById(R.id.spinner_size);
        spinnerColor = findViewById(R.id.spinner_color);
        tvQuantity = findViewById(R.id.tv_quantity);
        btnDecreaseQuantity = findViewById(R.id.btn_decrease_quantity);
        btnIncreaseQuantity = findViewById(R.id.btn_increase_quantity);
        btnCancel = findViewById(R.id.btn_cancel);
        btnSave = findViewById(R.id.btn_save);
    }
    
    // Constants for spinner options
    private static final String[] SIZES = {"XS", "S", "M", "L", "XL", "XXL"};
    private static final String[] COLORS = {"Đen", "Xanh", "Xanh nhạt", "Trắng"};
    
    private void setupSpinners() {
        setupSpinner(spinnerSize, SIZES, selectedSize);
        setupSpinner(spinnerColor, COLORS, selectedColor);
    }
    
    /**
     * Helper method to setup a spinner with options and default selection
     */
    private void setupSpinner(Spinner spinner, String[] options, String defaultSelection) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), 
            android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        
        // Set default selection
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(defaultSelection)) {
                spinner.setSelection(i);
                break;
            }
        }
    }
    
    private void setupClickListeners() {
        btnDecreaseQuantity.setOnClickListener(v -> {
            if (currentQuantity > 1) {
                currentQuantity--;
                updateQuantityDisplay();
            }
        });
        
        btnIncreaseQuantity.setOnClickListener(v -> {
            currentQuantity++;
            updateQuantityDisplay();
        });
        
        btnCancel.setOnClickListener(v -> dismiss());
        
        btnSave.setOnClickListener(v -> {
            if (listener != null) {
                String newSize = spinnerSize.getSelectedItem().toString();
                String newColor = spinnerColor.getSelectedItem().toString();
                listener.onSaveCartItem(cartItem, currentQuantity, newSize, newColor);
            }
            dismiss();
        });
    }
    
    private void updateUI() {
        tvProductName.setText("Đang tải...");
        updateQuantityDisplay();
        loadProductName();
    }
    
    /**
     * Load product name from Firebase
     */
    private void loadProductName() {
        String productIdToQuery = (cartItem.productFirebaseDocumentId != null && !cartItem.productFirebaseDocumentId.isEmpty()) 
            ? cartItem.productFirebaseDocumentId 
            : String.valueOf(cartItem.productId);
        
        firebaseRepository.getProductById(productIdToQuery, new FirebaseRepository.ProductCallback() {
            @Override
            public void onSuccess(Product product) {
                if (product != null) {
                    tvProductName.setText(product.name);
                } else {
                    setFallbackProductName();
                }
            }
            
            @Override
            public void onError(Exception e) {
                android.util.Log.e("EditCartItemDialog", "Error loading product", e);
                setFallbackProductName();
            }
        });
    }
    
    /**
     * Set fallback product name when product cannot be loaded
     */
    private void setFallbackProductName() {
        if (cartItem.productFirebaseDocumentId != null && !cartItem.productFirebaseDocumentId.isEmpty()) {
            tvProductName.setText("Sản phẩm: " + cartItem.productFirebaseDocumentId);
        } else {
            tvProductName.setText("Sản phẩm ID: " + cartItem.productId);
        }
    }
    
    private void updateQuantityDisplay() {
        tvQuantity.setText(String.valueOf(currentQuantity));
    }
}





