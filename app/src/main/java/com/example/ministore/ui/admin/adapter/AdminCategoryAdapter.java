package com.example.ministore.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.ministore.R;
import com.example.ministore.data.model.Category;

import java.util.List;

/**
 * Adapter cho RecyclerView hiển thị danh sách danh mục trong admin
 * Hiển thị: hình ảnh, tên danh mục, trạng thái
 * Chức năng: chỉnh sửa, xóa, chuyển đổi trạng thái danh mục (thông qua long click menu)
 */
public class AdminCategoryAdapter extends RecyclerView.Adapter<AdminCategoryAdapter.AdminCategoryViewHolder> {
    
    private List<Category> categories;
    private OnCategoryActionListener listener;
    
    /**
     * Interface để xử lý các hành động trên danh mục
     */
    public interface OnCategoryActionListener {
        /**
         * Được gọi khi admin muốn chỉnh sửa danh mục
         */
        void onEditCategory(Category category);
        
        /**
         * Được gọi khi admin muốn xóa danh mục
         */
        void onDeleteCategory(Category category);
        
        /**
         * Được gọi khi admin muốn chuyển đổi trạng thái danh mục (hoạt động/tạm dừng)
         */
        void onToggleCategoryStatus(Category category);
    }
    
    public AdminCategoryAdapter(List<Category> categories) {
        this.categories = categories;
    }
    
    public void setOnCategoryActionListener(OnCategoryActionListener listener) {
        this.listener = listener;
    }
    
    /**
     * Cập nhật danh sách danh mục
     * @param newCategories Danh sách danh mục mới
     */
    public void updateCategories(List<Category> newCategories) {
        this.categories = newCategories;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public AdminCategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_category, parent, false);
        return new AdminCategoryViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull AdminCategoryViewHolder holder, int position) {
        Category category = categories.get(position);
        holder.bind(category);
    }
    
    @Override
    public int getItemCount() {
        return categories != null ? categories.size() : 0;
    }
    
    class AdminCategoryViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivCategoryImage;
        private TextView tvCategoryName;
        private TextView tvCategoryStatus;
        
        public AdminCategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryImage = itemView.findViewById(R.id.iv_category_image);
            tvCategoryName = itemView.findViewById(R.id.tv_category_name);
            tvCategoryStatus = itemView.findViewById(R.id.tv_category_status);
            
            // Thiết lập long click listener cho context menu
            itemView.setOnLongClickListener(v -> {
                showPopupMenu(v, getAdapterPosition());
                return true;
            });
        }
        
        /**
         * Gắn dữ liệu danh mục vào view
         * @param category Danh mục cần hiển thị
         */
        public void bind(Category category) {
            tvCategoryName.setText(category.name != null ? category.name : "");
            
            // Trạng thái
            tvCategoryStatus.setText(category.isActive ? "Hoạt động" : "Tạm dừng");
            tvCategoryStatus.setTextColor(category.isActive ? 
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_green_dark) :
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_red_dark));
            
            // Tải hình ảnh danh mục
            if (category.imageUrl != null && !category.imageUrl.isEmpty()) {
                Glide.with(itemView.getContext())
                    .load(category.imageUrl)
                    .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                    .placeholder(R.drawable.ic_product_placeholder)
                    .error(R.drawable.ic_product_placeholder)
                    .into(ivCategoryImage);
            } else {
                ivCategoryImage.setImageResource(R.drawable.ic_product_placeholder);
            }
        }
        
        /**
         * Hiển thị popup menu khi long click vào danh mục
         * @param view View được click
         * @param position Vị trí của danh mục trong danh sách
         */
        private void showPopupMenu(View view, int position) {
            if (position == RecyclerView.NO_POSITION || listener == null) {
                return;
            }
            
            Category category = categories.get(position);
            PopupMenu popupMenu = new PopupMenu(view.getContext(), view);
            popupMenu.getMenuInflater().inflate(R.menu.admin_category_item_menu, popupMenu.getMenu());
            
            // Update menu item text based on status
            MenuItem toggleItem = popupMenu.getMenu().findItem(R.id.action_toggle_status);
            if (toggleItem != null) {
                toggleItem.setTitle(category.isActive ? "Tạm ngưng" : "Kích hoạt");
            }
            
            popupMenu.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == R.id.action_edit) {
                    listener.onEditCategory(category);
                    return true;
                } else if (id == R.id.action_delete) {
                    listener.onDeleteCategory(category);
                    return true;
                } else if (id == R.id.action_toggle_status) {
                    listener.onToggleCategoryStatus(category);
                    return true;
                }
                return false;
            });
            
            popupMenu.show();
        }
    }
}

