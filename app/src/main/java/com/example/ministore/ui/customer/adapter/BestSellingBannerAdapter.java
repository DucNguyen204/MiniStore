package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import java.util.ArrayList;
import java.util.List;

public class BestSellingBannerAdapter extends RecyclerView.Adapter<BestSellingBannerAdapter.VH> {
    private List<Product> products;
    private OnProductClickListener clickListener;
    
    public interface OnProductClickListener {
        void onProductClick(Product product);
    }
    
    public BestSellingBannerAdapter(List<Product> products, OnProductClickListener clickListener) {
        this.products = products != null ? products : new ArrayList<>();
        this.clickListener = clickListener;
    }
    
    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.customer_item_best_selling_banner, parent, false);
        return new VH(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Product product = products.get(position);
        if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                .load(product.imageUrl)
                .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                .placeholder(R.drawable.sample_banner)
                .error(R.drawable.sample_banner)
                .into(holder.imgBanner);
        } else {
            holder.imgBanner.setImageResource(R.drawable.sample_banner);
        }
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onProductClick(product);
            }
        });
    }
    
    @Override
    public int getItemCount() {
        return products.size();
    }
    
    public void updateProducts(List<Product> newProducts) {
        List<Product> oldProducts = this.products;
        this.products = newProducts != null ? newProducts : new ArrayList<>();
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new BestSellingBannerDiffCallback(oldProducts, this.products));
        diffResult.dispatchUpdatesTo(this);
    }
    
    static class VH extends RecyclerView.ViewHolder {
        ImageView imgBanner;
        
        VH(View itemView) {
            super(itemView);
            imgBanner = itemView.findViewById(R.id.img_banner);
        }
    }
}

