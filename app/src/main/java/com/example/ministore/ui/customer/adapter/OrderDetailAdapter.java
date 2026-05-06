package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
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

public class OrderDetailAdapter extends RecyclerView.Adapter<OrderDetailAdapter.OrderDetailViewHolder> {

    private List<OrderItem> orderItems;
    private FirebaseRepository firebaseRepository;

    public OrderDetailAdapter(List<OrderItem> orderItems, FirebaseRepository firebaseRepository) {
        this.orderItems = orderItems;
        this.firebaseRepository = firebaseRepository;
    }

    @NonNull
    @Override
    public OrderDetailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_order_detail, parent, false);
        return new OrderDetailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderDetailViewHolder holder, int position) {
        holder.bind(orderItems.get(position));
    }

    @Override
    public int getItemCount() {
        return orderItems.size();
    }

    class OrderDetailViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProductImage;
        TextView tvProductName;
        TextView tvProductPrice;
        TextView tvQuantity;
        TextView tvTotalPrice;

        public OrderDetailViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_product_image);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvQuantity = itemView.findViewById(R.id.tv_quantity);
            tvTotalPrice = itemView.findViewById(R.id.tv_total_price);
        }

        public void bind(OrderItem orderItem) {
            tvProductName.setText("Đang tải...");
            tvProductPrice.setText(CurrencyFormat.format(orderItem.unitPrice));
            tvQuantity.setText("x" + orderItem.quantity);
            tvTotalPrice.setText(CurrencyFormat.format(orderItem.totalPrice));
            ivProductImage.setImageResource(R.drawable.ic_product_placeholder);
            if (firebaseRepository != null) {
                String productIdToQuery = (orderItem.productFirebaseDocumentId != null && !orderItem.productFirebaseDocumentId.isEmpty()) 
                    ? orderItem.productFirebaseDocumentId 
                    : String.valueOf(orderItem.productId);
                
                firebaseRepository.getProductById(productIdToQuery, new FirebaseRepository.ProductCallback() {
                    @Override
                    public void onSuccess(Product product) {
                        if (product != null) {
                            tvProductName.setText(product.name);
                            if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
                                Glide.with(itemView.getContext())
                                        .load(product.imageUrl)
                                        .apply(RequestOptions.bitmapTransform(new RoundedCorners(12)))
                                        .placeholder(R.drawable.ic_product_placeholder)
                                        .error(R.drawable.ic_product_placeholder)
                                        .into(ivProductImage);
                            }
                        } else {
                            tvProductName.setText("Sản phẩm #" + orderItem.productId);
                        }
                    }
                    
                    @Override
                    public void onError(Exception e) {
                        tvProductName.setText("Sản phẩm #" + orderItem.productId);
                    }
                });
            } else {
                tvProductName.setText("Sản phẩm #" + orderItem.productId);
            }
        }
    }
}





