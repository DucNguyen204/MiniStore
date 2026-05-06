package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.ministore.R;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.utils.CurrencyFormat;

import java.util.List;

public class CartItemAdapter extends RecyclerView.Adapter<CartItemAdapter.CartItemViewHolder> {
    
    private List<OrderItem> cartItems;
    private OnCartItemClickListener listener;
    
    public interface OnCartItemClickListener {
        void onQuantityChange(OrderItem item, int newQuantity);
        void onRemoveItem(OrderItem item);
        void onEditItem(OrderItem item);
    }
    
    public CartItemAdapter(List<OrderItem> cartItems) {
        this.cartItems = cartItems;
    }
    
    public void setOnCartItemClickListener(OnCartItemClickListener listener) {
        this.listener = listener;
    }
    
    public void updateCartItems(List<OrderItem> newCartItems) {
        if (newCartItems == null) {
            newCartItems = new java.util.ArrayList<>();
        }
        List<OrderItem> oldCartItems = this.cartItems != null ? new java.util.ArrayList<>(this.cartItems) : new java.util.ArrayList<>();
        this.cartItems = new java.util.ArrayList<>(newCartItems);
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new CartItemDiffCallback(oldCartItems, this.cartItems));
        diffResult.dispatchUpdatesTo(this);
    }
    
    @NonNull
    @Override
    public CartItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_cart, parent, false);
        return new CartItemViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull CartItemViewHolder holder, int position) {
        OrderItem cartItem = cartItems.get(position);
        holder.bind(cartItem);
    }
    
    @Override
    public int getItemCount() {
        return cartItems != null ? cartItems.size() : 0;
    }
    
    class CartItemViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivProductImage;
        private TextView tvProductName;
        private TextView tvProductPrice;
        private TextView tvProductSize;
        private TextView tvProductColor;
        private TextView tvQuantity;
        private TextView tvTotalPrice;
        private TextView btnDecrease;
        private TextView btnIncrease;
        private TextView btnEdit;
        private TextView btnRemove;
        
        public CartItemViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_product_image);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvProductSize = itemView.findViewById(R.id.tv_product_size);
            tvProductColor = itemView.findViewById(R.id.tv_product_color);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvTotalPrice = itemView.findViewById(R.id.tv_total_price);
            btnDecrease = itemView.findViewById(R.id.btn_decrease);
            btnIncrease = itemView.findViewById(R.id.btn_increase);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnRemove = itemView.findViewById(R.id.btn_remove);
            
            btnDecrease.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= cartItems.size()) return;
                OrderItem item = cartItems.get(position);
                int newQuantity = Math.max(1, item.quantity - 1);
                if (listener != null) {
                    listener.onQuantityChange(item, newQuantity);
                }
            });
            
            btnIncrease.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= cartItems.size()) return;
                OrderItem item = cartItems.get(position);
                int newQuantity = item.quantity + 1;
                if (listener != null) {
                    listener.onQuantityChange(item, newQuantity);
                }
            });
            
            btnEdit.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= cartItems.size()) return;
                if (listener != null) {
                    listener.onEditItem(cartItems.get(position));
                }
            });
            
            btnRemove.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position == RecyclerView.NO_POSITION || position >= cartItems.size()) return;
                if (listener != null) {
                    listener.onRemoveItem(cartItems.get(position));
                }
            });
        }
        
        public void bind(OrderItem cartItem) {
            tvProductName.setText("Đang tải...");
            tvProductPrice.setText(CurrencyFormat.format(cartItem.unitPrice));
            tvQuantity.setText(String.valueOf(cartItem.quantity));
            tvTotalPrice.setText(CurrencyFormat.format(cartItem.totalPrice));
            ivProductImage.setImageResource(R.drawable.ic_product_placeholder);
            if (cartItem.size != null && !cartItem.size.isEmpty()) {
                tvProductSize.setText("Size: " + cartItem.size);
                tvProductSize.setVisibility(android.view.View.VISIBLE);
            } else {
                tvProductSize.setVisibility(android.view.View.GONE);
            }
            if (cartItem.color != null && !cartItem.color.isEmpty()) {
                tvProductColor.setText("Màu: " + cartItem.color);
                tvProductColor.setVisibility(android.view.View.VISIBLE);
            } else {
                tvProductColor.setVisibility(android.view.View.GONE);
            }
            try {
                FirebaseRepository firebaseRepository = FirebaseRepository.getInstance();
                String productIdToQuery = (cartItem.productFirebaseDocumentId != null && !cartItem.productFirebaseDocumentId.isEmpty()) 
                    ? cartItem.productFirebaseDocumentId 
                    : String.valueOf(cartItem.productId);
                
                firebaseRepository.getProductById(productIdToQuery, new FirebaseRepository.ProductCallback() {
                    @Override
                    public void onSuccess(Product product) {
                        if (product != null) {
                            tvProductName.setText(product.name);
                            if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
                                Glide.with(itemView.getContext())
                                    .load(product.imageUrl)
                                    .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                                    .placeholder(R.drawable.ic_product_placeholder)
                                    .error(R.drawable.ic_product_placeholder)
                                    .into(ivProductImage);
                            }
                        } else {
                            tvProductName.setText("Sản phẩm không tìm thấy");
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        android.util.Log.e("CartItemAdapter", "Error loading product", e);
                        tvProductName.setText("Sản phẩm #" + cartItem.productId);
                    }
                });
            } catch (Exception e) {
                android.util.Log.e("CartItemAdapter", "Unexpected error in bind", e);
                tvProductName.setText("Sản phẩm #" + cartItem.productId);
            }
        }
    }
}
