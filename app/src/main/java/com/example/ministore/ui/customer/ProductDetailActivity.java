package com.example.ministore.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.util.Log;

import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.ministore.R;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.model.Notification;
import com.example.ministore.data.model.Review;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.ui.auth.LoginActivity;
import com.example.ministore.ui.common.BaseActivity;
import com.example.ministore.utils.CartManager;
import com.example.ministore.utils.CartFirebaseHelper;
import com.example.ministore.utils.CurrencyFormat;
import com.example.ministore.utils.NotificationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity hiển thị chi tiết sản phẩm
 * Hiển thị: hình ảnh, tên, giá, mô tả, số lượng tồn kho, số lượng đã bán, đánh giá
 * Chức năng: chọn kích thước/màu sắc, thêm vào giỏ hàng, mua ngay
 * Tải thông tin sản phẩm từ Firebase sử dụng document ID
 */
public class ProductDetailActivity extends BaseActivity {
    
    private Toolbar toolbar;
    private ImageView ivProductImage;
    private TextView tvProductName;
    private TextView tvProductPrice;
    private TextView tvProductDescription;
    private TextView tvProductStock;
    private TextView tvProductSold;
    private Button btnAddToCart;
    private Button btnBuyNow;
    
    private RecyclerView rvProductReviews;
    private Button btnViewAllReviews;
    private TextView tvNoReviews;
    private ProductReviewAdapter reviewAdapter;
    
    private FirebaseRepository firebaseRepository;
    private NotificationManager notificationManager;
    private Product product;
    private int productId;
    
    private List<Review> allReviews = new ArrayList<>();
    private boolean showAllReviews = false;
    
    // Lựa chọn kích thước và màu sắc
    private String selectedSize = "M";
    private String selectedColor = "Đen";
    private TextView[] sizeButtons;
    private TextView[] colorButtons;
    
    @Override
    protected void setupUI() {
        setContentView(R.layout.customer_activity_product_detail);
        
        productId = getIntent().getIntExtra("product_id", -1);
        
        initViews();
        setupToolbar();
        setupSizeColorSelection();
        setupClickListeners();
        
        // Khởi tạo các manager
        firebaseRepository = FirebaseRepository.getInstance();
        notificationManager = NotificationManager.getInstance(this);
        
        loadProductDetails();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        ivProductImage = findViewById(R.id.iv_product_image);
        tvProductName = findViewById(R.id.tv_product_name);
        tvProductPrice = findViewById(R.id.tv_product_price);
        tvProductDescription = findViewById(R.id.tv_product_description);
        tvProductStock = findViewById(R.id.tv_product_stock);
        tvProductSold = findViewById(R.id.tv_product_sold);
        btnAddToCart = findViewById(R.id.btn_add_to_cart);
        btnBuyNow = findViewById(R.id.btn_buy_now);
        
        rvProductReviews = findViewById(R.id.rv_product_reviews);
        btnViewAllReviews = findViewById(R.id.btn_view_all_reviews);
        tvNoReviews = findViewById(R.id.tv_no_reviews);
        
        // Thiết lập RecyclerView cho đánh giá
        rvProductReviews.setLayoutManager(new LinearLayoutManager(this));
        reviewAdapter = new ProductReviewAdapter();
        rvProductReviews.setAdapter(reviewAdapter);
        
        // Thiết lập nút "Xem tất cả đánh giá"
        btnViewAllReviews.setOnClickListener(v -> {
            showAllReviews = !showAllReviews;
            updateReviewsDisplay();
        });
    }
    
    private void setupToolbar() {
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setDisplayShowHomeEnabled(true);
                getSupportActionBar().setTitle("Chi tiết sản phẩm");
            }
            toolbar.setNavigationOnClickListener(v -> finish());
        }
    }
    
    private void setupSizeColorSelection() {
        // Khởi tạo các nút kích thước
        sizeButtons = new TextView[]{
            findViewById(R.id.btn_size_xs),
            findViewById(R.id.btn_size_s),
            findViewById(R.id.btn_size_m),
            findViewById(R.id.btn_size_l),
            findViewById(R.id.btn_size_xl),
            findViewById(R.id.btn_size_xxl)
        };
        
        // Khởi tạo các nút màu sắc
        colorButtons = new TextView[]{
            findViewById(R.id.btn_color_black),
            findViewById(R.id.btn_color_blue),
            findViewById(R.id.btn_color_light_blue),
            findViewById(R.id.btn_color_white)
        };
        
        // Thiết lập click listener cho các nút kích thước
        for (TextView sizeBtn : sizeButtons) {
            sizeBtn.setOnClickListener(v -> selectSize(sizeBtn));
        }
        
        // Thiết lập click listener cho các nút màu sắc
        for (TextView colorBtn : colorButtons) {
            colorBtn.setOnClickListener(v -> selectColor(colorBtn));
        }
    }
    
    private void setupClickListeners() {
        btnAddToCart.setOnClickListener(v -> addToCart());
        btnBuyNow.setOnClickListener(v -> buyNow());
    }
    
    private void selectSize(TextView selectedBtn) {

        selectedSize = selectedBtn.getText().toString();

        for (TextView sizeBtn : sizeButtons) {
            if (sizeBtn == selectedBtn) {
                sizeBtn.setBackgroundResource(R.drawable.btn_size_selected);
                sizeBtn.setTextColor(getResources().getColor(android.R.color.white));
            } else {
                sizeBtn.setBackgroundResource(R.drawable.btn_size_unselected);
                sizeBtn.setTextColor(getResources().getColor(android.R.color.black));
            }
        }
    }
    
    private void selectColor(TextView selectedBtn) {
        // Cập nhật màu đã chọn dựa trên ID nút
        if (selectedBtn.getId() == R.id.btn_color_black) {
            selectedColor = "Đen";
        } else if (selectedBtn.getId() == R.id.btn_color_blue) {
            selectedColor = "Xanh";
        } else if (selectedBtn.getId() == R.id.btn_color_light_blue) {
            selectedColor = "Xanh nhạt";
        } else if (selectedBtn.getId() == R.id.btn_color_white) {
            selectedColor = "Trắng";
        }
        
        // Cập nhật giao diện các nút
        for (TextView colorBtn : colorButtons) {
            if (colorBtn == selectedBtn) {
                // Thiết lập background đã chọn dựa trên màu
                if (colorBtn.getId() == R.id.btn_color_black) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_black_selected);
                } else if (colorBtn.getId() == R.id.btn_color_blue) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_blue_selected);
                } else if (colorBtn.getId() == R.id.btn_color_light_blue) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_light_blue_selected);
                } else if (colorBtn.getId() == R.id.btn_color_white) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_white_selected);
                }
            } else {
                // Thiết lập background chưa chọn dựa trên màu
                if (colorBtn.getId() == R.id.btn_color_black) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_black_unselected);
                } else if (colorBtn.getId() == R.id.btn_color_blue) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_blue_unselected);
                } else if (colorBtn.getId() == R.id.btn_color_light_blue) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_light_blue_unselected);
                } else if (colorBtn.getId() == R.id.btn_color_white) {
                    colorBtn.setBackgroundResource(R.drawable.btn_color_white_unselected);
                }
            }
        }
    }
    
    /**
     * Tải chi tiết sản phẩm từ Firebase
     * Ưu tiên sử dụng Firebase document ID, dự phòng bằng productId (int)
     */
    private void loadProductDetails() {
        // Lấy product ID từ intent (ưu tiên Firebase document ID dạng string)
        String productIdString = getIntent().getStringExtra("product_id_string");
        productId = getIntent().getIntExtra("product_id", -1);
        
        if (productIdString == null || productIdString.isEmpty()) {
            if (productId == -1) {
                showToast("Không tìm thấy sản phẩm");
                finish();
                return;
            }
            productIdString = String.valueOf(productId);
        }
        
        Log.d("ProductDetailActivity", "Loading product details for Firebase Document ID: " + productIdString);
        
        // Lấy sản phẩm từ Firebase sử dụng document ID
        firebaseRepository.getProductById(productIdString, new FirebaseRepository.ProductCallback() {
            @Override
            public void onSuccess(Product loadedProduct) {
                if (loadedProduct != null) {
                    product = loadedProduct;
                    productId = loadedProduct.id; // Cập nhật productId
                    Log.d("ProductDetailActivity", "Product loaded: " + product.name + " - Image: " + product.imageUrl);
                    displayProductDetails();
                    loadSoldQuantity();
                    loadProductReviews();
                } else {
                    Log.e("ProductDetailActivity", "Product not found in Firebase");
                    showToast("Không tìm thấy sản phẩm trong Firebase");
                    finish();
                }
            }
            
            @Override
            public void onError(Exception e) {
                Log.e("ProductDetailActivity", "Error loading product: " + e.getMessage());
                e.printStackTrace();
                showToast("Lỗi khi tải thông tin sản phẩm");
                finish();
            }
        });
    }
    
    /**
     * Hiển thị thông tin chi tiết sản phẩm lên UI
     * Bao gồm: tên, giá, mô tả, số lượng tồn kho, hình ảnh, số lượng đã bán, đánh giá
     */
    private void displayProductDetails() {
        tvProductName.setText(product.name);
        tvProductPrice.setText(CurrencyFormat.format(product.price));
        tvProductDescription.setText(product.description);
        tvProductStock.setText("Còn: " + product.stock + " sản phẩm");
        
        // Tải hình ảnh sản phẩm bằng Glide
        Log.d("ProductDetailActivity", "Loading image for: " + product.name + " URL: " + product.imageUrl);
        if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
            try {
                Glide.with(this)
                    .load(product.imageUrl)
                    .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                    .placeholder(android.R.drawable.ic_menu_report_image)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(ivProductImage);
                Log.d("ProductDetailActivity", "Glide load started for: " + product.name);
            } catch (Exception e) {
                Log.e("ProductDetailActivity", "Error loading image: " + e.getMessage());
                ivProductImage.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        } else {
            Log.d("ProductDetailActivity", "No image URL for: " + product.name);
            ivProductImage.setImageResource(android.R.drawable.ic_menu_report_image);
        }
        
        // Cập nhật trạng thái nút dựa trên tồn kho
        boolean inStock = product.stock > 0;
        btnAddToCart.setEnabled(inStock);
        btnBuyNow.setEnabled(inStock);
        
        btnAddToCart.setText(inStock ? "Thêm vào giỏ hàng" : "Hết hàng");
        btnBuyNow.setText(inStock ? "Mua ngay" : "Hết hàng");
    }
    
    /**
     * Load số lượng sản phẩm đã bán
     */
    private void loadSoldQuantity() {
        if (product == null || product.firebaseDocumentId == null || product.firebaseDocumentId.isEmpty()) {
            tvProductSold.setText("Đã bán: 0");
            return;
        }
        
        firebaseRepository.getSoldQuantityByProduct(product.firebaseDocumentId, new FirebaseRepository.IntegerCallback() {
            @Override
            public void onSuccess(int soldQuantity) {
                runOnUiThread(() -> {
                    tvProductSold.setText("Đã bán: " + soldQuantity);
                });
            }
            
            @Override
            public void onError(Exception e) {
                Log.e("ProductDetailActivity", "Error loading sold quantity", e);
                runOnUiThread(() -> {
                    tvProductSold.setText("Đã bán: 0");
                });
            }
        });
    }
    
    /**
     * Load reviews của sản phẩm
     */
    private void loadProductReviews() {
        if (product == null || product.firebaseDocumentId == null || product.firebaseDocumentId.isEmpty()) {
            showNoReviews();
            return;
        }
        
        firebaseRepository.getReviewsByProduct(product.firebaseDocumentId, new FirebaseRepository.ReviewsCallback() {
            @Override
            public void onSuccess(List<Review> reviews) {
                runOnUiThread(() -> {
                    allReviews = reviews != null ? reviews : new ArrayList<>();
                    updateReviewsDisplay();
                });
            }
            
            @Override
            public void onError(Exception e) {
                Log.e("ProductDetailActivity", "Error loading reviews", e);
                runOnUiThread(() -> {
                    showNoReviews();
                });
            }
        });
    }
    
    /**
     * Cập nhật hiển thị reviews
     */
    private void updateReviewsDisplay() {
        if (allReviews == null || allReviews.isEmpty()) {
            showNoReviews();
            return;
        }
        
        // Hiển thị reviews
        rvProductReviews.setVisibility(View.VISIBLE);
        tvNoReviews.setVisibility(View.GONE);
        
        // Hiển thị 3 reviews gần nhất hoặc tất cả
        List<Review> reviewsToShow = showAllReviews ? allReviews : 
            allReviews.size() > 3 ? allReviews.subList(0, 3) : allReviews;
        
        reviewAdapter.setReviews(reviewsToShow);
        
        // Hiển thị nút "Xem tất cả" nếu có nhiều hơn 3 reviews
        if (allReviews.size() > 3) {
            btnViewAllReviews.setVisibility(View.VISIBLE);
            btnViewAllReviews.setText(showAllReviews ? "Ẩn bớt đánh giá" : "Xem tất cả đánh giá");
        } else {
            btnViewAllReviews.setVisibility(View.GONE);
        }
    }
    
    /**
     * Hiển thị thông báo không có reviews
     */
    private void showNoReviews() {
        rvProductReviews.setVisibility(View.GONE);
        btnViewAllReviews.setVisibility(View.GONE);
        tvNoReviews.setVisibility(View.VISIBLE);
    }
    
    /**
     * Thêm sản phẩm vào giỏ hàng
     * Kiểm tra đăng nhập, tạo OrderItem với kích thước/màu đã chọn, thêm vào CartManager và đồng bộ Firebase
     */
    private void addToCart() {
        if (product == null) return;
        
        // Kiểm tra người dùng đã đăng nhập chưa
        int userId = getCurrentUserId();
        Log.d("ProductDetailActivity", "addToCart - userId: " + userId + ", isLoggedIn: " + sessionManager.isLoggedIn());
        
        if (userId <= 0) {
            showToast("Vui lòng đăng nhập để thêm sản phẩm vào giỏ hàng");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            return;
        }
        
        // Tạo OrderItem cho giỏ hàng
        OrderItem cartItem = new OrderItem();
        cartItem.productId = product.id;
        cartItem.productFirebaseDocumentId = product.firebaseDocumentId;
        cartItem.quantity = 1;
        cartItem.unitPrice = product.price;
        cartItem.totalPrice = product.price;
        cartItem.size = selectedSize;
        cartItem.color = selectedColor;
        
        Log.d("ProductDetailActivity", "Creating cart item - productId: " + product.id + ", firebaseDocId: " + product.firebaseDocumentId);
        
        // Thêm vào giỏ hàng sử dụng CartManager
        CartManager cartManager = CartManager.getInstance(this);
        cartManager.initializeForUser(userId);
        cartManager.addToCart(cartItem);
        
        // Đồng bộ với Firebase
        String userFirebaseDocId = getCurrentUserFirebaseDocId();
        if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
            CartFirebaseHelper cartFirebaseHelper = new CartFirebaseHelper();
            List<OrderItem> currentCartItems = cartManager.getCartItems();
            cartFirebaseHelper.saveCartToFirebase(userFirebaseDocId, currentCartItems, new CartFirebaseHelper.VoidCallback() {
                @Override
                public void onSuccess() {
                    Log.d("ProductDetailActivity", "Cart synced to Firebase successfully");
                }
                
                @Override
                public void onError(Exception e) {
                    Log.e("ProductDetailActivity", "Error syncing cart to Firebase: " + e.getMessage());
                }
            });
        }
        
        showToast("Đã thêm " + product.name + " (Size: " + selectedSize + ", Màu: " + selectedColor + ") vào giỏ hàng");
        
        // Tạo thông báo sử dụng NotificationManager
        if (userFirebaseDocId != null && !userFirebaseDocId.isEmpty()) {
            notificationManager.createCartNotification(userFirebaseDocId, product.name);
        }

    }
    
    /**
     * Xử lý mua ngay - điều hướng đến trang thanh toán với sản phẩm hiện tại
     * Kiểm tra đăng nhập trước khi cho phép mua
     */
    private void buyNow() {
        if (product == null) return;
        
        // Kiểm tra xem người dùng đã đăng nhập chưa
        int userId = getCurrentUserId();
        if (userId <= 0) {
            showToast("Vui lòng đăng nhập để mua hàng");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            startActivity(loginIntent);
            return;
        }
        
        // Tạo Bundle cho checkout
        Bundle checkoutBundle = new Bundle();
        checkoutBundle.putInt("product_id", product.id);
        checkoutBundle.putString("product_firebase_doc_id", product.firebaseDocumentId); // Add Firebase document ID
        checkoutBundle.putString("product_name", product.name);
        checkoutBundle.putDouble("product_price", product.price);
        checkoutBundle.putString("product_image_url", product.imageUrl);
        checkoutBundle.putInt("quantity", 1);
        checkoutBundle.putDouble("total_amount", product.price * 1);
        checkoutBundle.putBoolean("is_single_product", true);
        checkoutBundle.putString("selected_size", selectedSize);
        checkoutBundle.putString("selected_color", selectedColor);
        
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtras(checkoutBundle);
        startActivity(intent);
    }
    
    /**
     * Adapter cho danh sách reviews
     */
    private class ProductReviewAdapter extends RecyclerView.Adapter<ProductReviewAdapter.ReviewViewHolder> {
        private List<Review> reviews = new ArrayList<>();
        
        public void setReviews(List<Review> reviews) {
            this.reviews = reviews != null ? reviews : new ArrayList<>();
            notifyDataSetChanged();
        }
        
        @Override
        public ReviewViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_product_review, parent, false);
            return new ReviewViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(ReviewViewHolder holder, int position) {
            Review review = reviews.get(position);
            holder.bind(review);
        }
        
        @Override
        public int getItemCount() {
            return reviews.size();
        }
        
        class ReviewViewHolder extends RecyclerView.ViewHolder {
            private TextView tvCustomerName;
            private TextView tvProductInfo;
            private RatingBar ratingBar;
            private TextView tvComment;
            
            ReviewViewHolder(View itemView) {
                super(itemView);
                tvCustomerName = itemView.findViewById(R.id.tv_customer_name);
                tvProductInfo = itemView.findViewById(R.id.tv_product_info);
                ratingBar = itemView.findViewById(R.id.rating_bar);
                tvComment = itemView.findViewById(R.id.tv_comment);
            }
            
            void bind(Review review) {
                // Load customer name
                if (review.userFirebaseDocumentId != null && !review.userFirebaseDocumentId.isEmpty()) {
                    firebaseRepository.getUserById(review.userFirebaseDocumentId, new FirebaseRepository.UserCallback() {
                        @Override
                        public void onSuccess(UserAccount user) {
                            runOnUiThread(() -> {
                                if (user != null) {
                                    tvCustomerName.setText(user.fullName != null && !user.fullName.isEmpty() 
                                        ? user.fullName : user.username);
                                } else {
                                    tvCustomerName.setText("Khách hàng");
                                }
                            });
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            runOnUiThread(() -> {
                                tvCustomerName.setText("Khách hàng");
                            });
                        }
                    });
                } else {
                    tvCustomerName.setText("Khách hàng");
                }
                
                // Load order info để lấy size và color
                if (review.orderFirebaseDocumentId != null && !review.orderFirebaseDocumentId.isEmpty()) {
                    firebaseRepository.getOrderById(review.orderFirebaseDocumentId, new FirebaseRepository.OrderCallback() {
                        @Override
                        public void onSuccess(Order order) {
                            if (order != null) {
                                // Load order items để tìm size và color
                                String orderId = order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()
                                    ? order.firebaseDocumentId : String.valueOf(order.id);
                                
                                firebaseRepository.getOrderItemsByOrderId(orderId, new FirebaseRepository.OrderItemsCallback() {
                                    @Override
                                    public void onSuccess(List<OrderItem> items) {
                                        runOnUiThread(() -> {
                                            String productInfo = product.name;
                                            // Tìm order item tương ứng với sản phẩm này
                                            for (OrderItem item : items) {
                                                if (product.firebaseDocumentId != null && 
                                                    product.firebaseDocumentId.equals(item.productFirebaseDocumentId)) {
                                                    productInfo += " - Size: " + (item.size != null ? item.size : "N/A");
                                                    productInfo += " - Màu: " + (item.color != null ? item.color : "N/A");
                                                    break;
                                                }
                                            }
                                            tvProductInfo.setText(productInfo);
                                        });
                                    }
                                    
                                    @Override
                                    public void onError(Exception e) {
                                        runOnUiThread(() -> {
                                            tvProductInfo.setText(product.name);
                                        });
                                    }
                                });
                            } else {
                                runOnUiThread(() -> {
                                    tvProductInfo.setText(product.name);
                                });
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            runOnUiThread(() -> {
                                tvProductInfo.setText(product.name);
                            });
                        }
                    });
                } else {
                    tvProductInfo.setText(product.name);
                }

                ratingBar.setRating(review.rating);

                if (review.comment != null && !review.comment.trim().isEmpty()) {
                    tvComment.setText(review.comment);
                    tvComment.setVisibility(View.VISIBLE);
                } else {
                    tvComment.setVisibility(View.GONE);
                }
            }
        }
    }
}
