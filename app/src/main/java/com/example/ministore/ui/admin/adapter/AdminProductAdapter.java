package com.example.ministore.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.widget.AppCompatButton;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.request.RequestOptions;
import com.example.ministore.R;
import com.example.ministore.data.model.Product;
import com.example.ministore.utils.CurrencyFormat;

import java.util.List;

/**
 * Adapter cho RecyclerView hiển thị danh sách sản phẩm trong admin
 * Hiển thị: hình ảnh, tên, giá, tồn kho, trạng thái
 * Chức năng: chỉnh sửa, xóa, chuyển đổi trạng thái sản phẩm
 * Hỗ trợ hiển thị dạng lưới hoặc danh sách
 */
public class AdminProductAdapter extends RecyclerView.Adapter<AdminProductAdapter.AdminProductViewHolder> {
    
    private List<Product> products;
    private OnProductActionListener listener;
    private boolean isGridView = true;
    
    /**
     * Interface để xử lý các hành động trên sản phẩm
     */
    public interface OnProductActionListener {
        /**
         * Được gọi khi admin muốn chỉnh sửa sản phẩm
         */
        void onEditProduct(Product product);
        
        /**
         * Được gọi khi admin muốn xóa sản phẩm
         */
        void onDeleteProduct(Product product);
        
        /**
         * Được gọi khi admin muốn chuyển đổi trạng thái sản phẩm (hoạt động/tạm dừng)
         */
        void onToggleProductStatus(Product product);
    }
    
    public AdminProductAdapter(List<Product> products, boolean isGridView) {
        this.products = products;
        this.isGridView = isGridView;
    }
    
    public void setOnProductActionListener(OnProductActionListener listener) {
        this.listener = listener;
    }
    
    public void setGridView(boolean isGridView) {
        if (this.isGridView != isGridView) {
            this.isGridView = isGridView;
            notifyDataSetChanged();
        }
    }
    
    /**
     * Cập nhật danh sách sản phẩm
     * @param newProducts Danh sách sản phẩm mới
     */
    public void updateProducts(List<Product> newProducts) {
        this.products = newProducts;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public AdminProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_product, parent, false);
        return new AdminProductViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull AdminProductViewHolder holder, int position) {
        Product product = products.get(position);
        holder.bind(product, isGridView);
    }
    
    @Override
    public int getItemCount() {
        return products != null ? products.size() : 0;
    }
    
    class AdminProductViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivProductImage;
        private TextView tvProductName;
        private TextView tvProductPrice;
        private TextView tvProductStock;
        private TextView tvProductStatus;
        private TextView btnEdit;
        private TextView btnDelete;
        private TextView btnToggleStatus;
        
        public AdminProductViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProductImage = itemView.findViewById(R.id.iv_product_image);
            tvProductName = itemView.findViewById(R.id.tv_product_name);
            tvProductPrice = itemView.findViewById(R.id.tv_product_price);
            tvProductStock = itemView.findViewById(R.id.tv_product_stock);
            tvProductStatus = itemView.findViewById(R.id.tv_product_status);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
            btnToggleStatus = itemView.findViewById(R.id.btn_toggle_status);
            
            // Thiết lập click listeners
            btnEdit.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onEditProduct(products.get(position));
                    }
                }
            });
            
            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onDeleteProduct(products.get(position));
                    }
                }
            });
            
            btnToggleStatus.setOnClickListener(v -> {
                if (listener != null) {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION) {
                        listener.onToggleProductStatus(products.get(position));
                    }
                }
            });
        }
        
        /**
         * Gắn dữ liệu sản phẩm vào view
         * @param product Sản phẩm cần hiển thị
         * @param isGridView true nếu hiển thị dạng lưới, false nếu hiển thị dạng danh sách
         */
        public void bind(Product product, boolean isGridView) {
            tvProductName.setText(product.name);
            tvProductPrice.setText(CurrencyFormat.format(product.price));
            tvProductStock.setText("Tồn kho: " + product.stock);
            
            // Trạng thái
            tvProductStatus.setText(product.isActive ? "Hoạt động" : "Tạm dừng");
            tvProductStatus.setTextColor(product.isActive ? 
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_green_dark) :
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_red_dark));
            
            // Văn bản nút chuyển đổi trạng thái
            btnToggleStatus.setText(product.isActive ? "Tạm dừng" : "Kích hoạt");
            
            // Điều chỉnh chiều cao hình ảnh dựa trên loại view
            ViewGroup.LayoutParams params = ivProductImage.getLayoutParams();
            if (isGridView) {
                params.height = (int) (180 * itemView.getContext().getResources().getDisplayMetrics().density);
            } else {
                params.height = (int) (120 * itemView.getContext().getResources().getDisplayMetrics().density);
            }
            ivProductImage.setLayoutParams(params);
            
            // Tải hình ảnh sản phẩm
            if (product.imageUrl != null && !product.imageUrl.isEmpty()) {
                Glide.with(itemView.getContext())
                    .load(product.imageUrl)
                    .apply(RequestOptions.bitmapTransform(new RoundedCorners(16)))
                    .placeholder(R.drawable.ic_product_placeholder)
                    .error(R.drawable.ic_product_placeholder)
                    .into(ivProductImage);
            } else {
                ivProductImage.setImageResource(R.drawable.ic_product_placeholder);
            }
        }
    }
}
