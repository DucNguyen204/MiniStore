package com.example.ministore.ui.customer.adapter;

import androidx.recyclerview.widget.DiffUtil;
import com.example.ministore.data.model.Product;
import java.util.List;

public class ProductDiffCallback extends DiffUtil.Callback {
    private final List<Product> oldList;
    private final List<Product> newList;
    
    public ProductDiffCallback(List<Product> oldList, List<Product> newList) {
        this.oldList = oldList;
        this.newList = newList;
    }
    
    @Override
    public int getOldListSize() {
        return oldList != null ? oldList.size() : 0;
    }
    
    @Override
    public int getNewListSize() {
        return newList != null ? newList.size() : 0;
    }
    
    @Override
    public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        Product oldProduct = oldList.get(oldItemPosition);
        Product newProduct = newList.get(newItemPosition);
        if (oldProduct.firebaseDocumentId != null && newProduct.firebaseDocumentId != null) {
            return oldProduct.firebaseDocumentId.equals(newProduct.firebaseDocumentId);
        }
        return oldProduct.id == newProduct.id;
    }
    
    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        Product oldProduct = oldList.get(oldItemPosition);
        Product newProduct = newList.get(newItemPosition);
        return oldProduct.name != null && oldProduct.name.equals(newProduct.name) &&
               oldProduct.price == newProduct.price &&
               (oldProduct.imageUrl != null ? oldProduct.imageUrl.equals(newProduct.imageUrl) : newProduct.imageUrl == null);
    }
}

