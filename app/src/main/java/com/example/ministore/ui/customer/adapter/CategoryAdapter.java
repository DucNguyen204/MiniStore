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
import com.example.ministore.data.model.Category;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
    private List<Category> data;
    private final OnCategoryClickListener clickListener;
    
    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }
    
    public CategoryAdapter(List<Category> data, OnCategoryClickListener clickListener) { 
        this.data = data; 
        this.clickListener = clickListener;
    }

    @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vType) {
        View v = LayoutInflater.from(p.getContext()).inflate(R.layout.customer_item_category, p, false);
        return new VH(v);
    }
    
    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        Category category = data.get(pos);
        h.tv.setText(category.name);
        if (category.imageUrl != null && !category.imageUrl.isEmpty()) {
            try {
                Glide.with(h.itemView.getContext())
                    .load(category.imageUrl)
                    .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(h.img);
            } catch (Exception e) {
                android.util.Log.e("CategoryAdapter", "Error loading category image: " + e.getMessage());
                h.img.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            h.img.setImageResource(android.R.drawable.ic_menu_gallery);
        }
        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                v.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(100)
                    .withEndAction(() -> {
                        v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .start();
                        clickListener.onCategoryClick(category);
                    })
                    .start();
            }
        });
    }
    
    @Override public int getItemCount() { return data.size(); }
    
    public void updateCategories(List<Category> newCategories) {
        List<Category> oldCategories = this.data;
        this.data = newCategories != null ? newCategories : new java.util.ArrayList<>();
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new CategoryDiffCallback(oldCategories, this.data));
        diffResult.dispatchUpdatesTo(this);
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img; 
        TextView tv;
        
        VH(View v) { 
            super(v); 
            img = v.findViewById(R.id.imgIcon); 
            tv = v.findViewById(R.id.tvName); 
        }
    }
}
