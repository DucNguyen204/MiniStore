package com.example.ministore.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.customer.adapter.ProductAdapter;
import com.example.ministore.ui.common.BaseActivity;
import java.util.ArrayList;
import java.util.List;

public class AllProductsActivity extends BaseActivity {

    private RecyclerView rvProducts;
    private TextView tvTitle;
    private Toolbar toolbar;
    private EditText etSearch;
    private FirebaseRepository firebaseRepository;
    private ProductAdapter productAdapter;
    private String currentSearchQuery = "";

    @Override
    protected void setupUI() {
        setContentView(R.layout.customer_activity_all_products);

        initViews();
        setupRecyclerView();
        setupSearchListener();
        loadProducts();
    }

    private void initViews() {
        rvProducts = findViewById(R.id.rv_products);
        tvTitle = findViewById(R.id.tv_title);
        toolbar = findViewById(R.id.toolbar);
        etSearch = findViewById(R.id.et_search);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Tất cả sản phẩm");
        }
        tvTitle.setText("Tất cả sản phẩm");
        firebaseRepository = FirebaseRepository.getInstance();
    }

    private void setupRecyclerView() {
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(new ArrayList<>(), this::onProductClick);
        productAdapter.setFirebaseRepository(firebaseRepository);
        rvProducts.setAdapter(productAdapter);
    }

    private void setupSearchListener() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().trim();
                loadProducts();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadProducts() {
        if (!currentSearchQuery.isEmpty()) {
            firebaseRepository.searchProducts(currentSearchQuery, new FirebaseRepository.ProductsCallback() {
                @Override
                public void onSuccess(List<Product> products) {
                    if (products != null && !products.isEmpty()) {
                        productAdapter.updateProducts(products);
                    } else {
                        productAdapter.updateProducts(new ArrayList<>());
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    e.printStackTrace();
                    productAdapter.updateProducts(new ArrayList<>());
                }
            });
        } else {
            firebaseRepository.getAllProducts(new FirebaseRepository.ProductsCallback() {
                @Override
                public void onSuccess(List<Product> products) {
                    if (products != null && !products.isEmpty()) {
                        productAdapter.updateProducts(products);
                    } else {
                        productAdapter.updateProducts(new ArrayList<>());
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    e.printStackTrace();
                    productAdapter.updateProducts(new ArrayList<>());
                }
            });
        }
    }

    private void onProductClick(Product product) {
        Intent intent = new Intent(this, ProductDetailActivity.class);
        if (product.firebaseDocumentId != null && !product.firebaseDocumentId.isEmpty()) {
            intent.putExtra("product_id_string", product.firebaseDocumentId);
        } else {
            intent.putExtra("product_id", product.id);
            intent.putExtra("product_id_string", String.valueOf(product.id));
        }
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
