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
import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.repository.FirebaseRepository;
import com.example.ministore.utils.CurrencyFormat;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.VH> {
    private List<Product> data;
    private final OnProductClickListener clickListener;
    private FirebaseRepository firebaseRepository;
    
    public interface OnProductClickListener {
        void onProductClick(Product product);
    }
    
    public ProductAdapter(List<Product> data, OnProductClickListener clickListener) { 
        this.data = data; 
        this.clickListener = clickListener;
    }
    
    public void setFirebaseRepository(FirebaseRepository firebaseRepository) {
        this.firebaseRepository = firebaseRepository;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vType) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.customer_item_product, p, false);
        return new VH(v);
    }
    
    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Product product = data.get(pos);
        h.tvName.setText(product.name);
        h.tvPrice.setText(CurrencyFormat.format(product.price));
        if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
            try {
                Glide.with(h.itemView.getContext())
                    .load(product.imageUrl)
                    .placeholder(android.R.drawable.ic_menu_report_image)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(h.img);
            } catch (Exception e) {
                android.util.Log.e("ProductAdapter", "Error loading image: " + e.getMessage());
                h.img.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        } else {
            h.img.setImageResource(android.R.drawable.ic_menu_report_image);
        }
        double rating = 4.0;
        h.setRating(rating);
        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onProductClick(product);
            }
        });
    }
    
    @Override public int getItemCount() { return data.size(); }
    
    public void updateProducts(List<Product> newProducts) {
        List<Product> oldProducts = this.data;
        this.data = newProducts != null ? newProducts : new java.util.ArrayList<>();
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new ProductDiffCallback(oldProducts, this.data));
        diffResult.dispatchUpdatesTo(this);
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img; 
        TextView tvName, tvPrice;
        ImageView[] starViews;
        
        VH(View v) {
            super(v);
            img = v.findViewById(R.id.imgProduct);
            tvName = v.findViewById(R.id.tvName);
            tvPrice = v.findViewById(R.id.tvPrice);
            starViews = new ImageView[5];
            View starBar = v.findViewById(R.id.starBar);
            if (starBar instanceof android.widget.LinearLayout) {
                android.widget.LinearLayout starLayout = (android.widget.LinearLayout) starBar;
                for (int i = 0; i < 5 && i < starLayout.getChildCount(); i++) {
                    starViews[i] = (ImageView) starLayout.getChildAt(i);
                }
            }
        }
        
        void setRating(double rating) {
            try {
                if (starViews == null) return;
                
                int fullStars = (int) rating;
                boolean hasHalfStar = (rating - fullStars) >= 0.5;
                
                for (int i = 0; i < 5; i++) {
                    if (starViews[i] != null) {
                        if (i < fullStars) {
                            starViews[i].setImageResource(android.R.drawable.btn_star_big_on);
                        } else if (i == fullStars && hasHalfStar) {
                            starViews[i].setImageResource(android.R.drawable.btn_star_big_on);
                        } else {
                            starViews[i].setImageResource(android.R.drawable.btn_star_big_off);
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
