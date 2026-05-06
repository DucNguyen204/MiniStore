package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.utils.CurrencyFormat;

import java.util.List;

public class CheckoutItemAdapter extends RecyclerView.Adapter<CheckoutItemAdapter.CheckoutItemViewHolder> {
    
    private List<OrderItem> checkoutItems;
    private String productSize = "M";
    private String productColor = "Đen";
    
    public CheckoutItemAdapter(List<OrderItem> checkoutItems) {
        this.checkoutItems = checkoutItems;
    }
    
    public void updateCheckoutItems(List<OrderItem> newCheckoutItems) {
        this.checkoutItems = newCheckoutItems;
        notifyDataSetChanged();
    }
    
    public void setProductVariantInfo(int productId, String size, String color) {
        this.productSize = size != null ? size : "M";
        this.productColor = color != null ? color : "Đen";
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public CheckoutItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_checkout, parent, false);
        return new CheckoutItemViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull CheckoutItemViewHolder holder, int position) {
        OrderItem checkoutItem = checkoutItems.get(position);
        holder.bind(checkoutItem);
    }
    
    @Override
    public int getItemCount() {
        return checkoutItems != null ? checkoutItems.size() : 0;
    }
    
    class CheckoutItemViewHolder extends RecyclerView.ViewHolder {
        private TextView tvProductName;
        private TextView tvProductVariant;
        private TextView tvProductQuantity;
        private TextView tvProductPrice;
        
        public CheckoutItemViewHolder(@NonNull View itemView) {
            super(itemView);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductVariant = itemView.findViewById(R.id.tv_product_variant);
            tvProductQuantity = itemView.findViewById(R.id.tv_product_quantity);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
        }
        
        public void bind(OrderItem checkoutItem) {
            tvProductName.setText("Đang tải...");
            String displaySize = (checkoutItem.size != null && !checkoutItem.size.isEmpty()) 
                ? checkoutItem.size : productSize;
            String displayColor = (checkoutItem.color != null && !checkoutItem.color.isEmpty()) 
                ? checkoutItem.color : productColor;
            tvProductVariant.setText("Size: " + displaySize + ", Màu: " + displayColor);
            tvProductQuantity.setText("Số lượng: " + checkoutItem.quantity);
            tvProductPrice.setText(CurrencyFormat.format(checkoutItem.totalPrice));
            FirebaseRepository firebaseRepository = FirebaseRepository.getInstance();
            String productIdToQuery = (checkoutItem.productFirebaseDocumentId != null && !checkoutItem.productFirebaseDocumentId.isEmpty()) 
                ? checkoutItem.productFirebaseDocumentId 
                : String.valueOf(checkoutItem.productId);
            
            firebaseRepository.getProductById(productIdToQuery, new FirebaseRepository.ProductCallback() {
                @Override
                public void onSuccess(Product product) {
                    if (product != null) {
                        tvProductName.setText(product.name);
                    } else {
                        tvProductName.setText("Sản phẩm không tìm thấy");
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    tvProductName.setText("Sản phẩm #" + checkoutItem.productId);
                }
            });
        }
    }
}
