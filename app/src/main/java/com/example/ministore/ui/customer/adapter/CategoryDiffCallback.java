package com.example.ministore.ui.customer.adapter;

import androidx.recyclerview.widget.DiffUtil;
import com.example.ministore.data.model.Category;
import java.util.List;

public class CategoryDiffCallback extends DiffUtil.Callback {
    private final List<Category> oldList;
    private final List<Category> newList;
    
    public CategoryDiffCallback(List<Category> oldList, List<Category> newList) {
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
        Category oldCategory = oldList.get(oldItemPosition);
        Category newCategory = newList.get(newItemPosition);
        if (oldCategory.firebaseDocumentId != null && newCategory.firebaseDocumentId != null) {
            return oldCategory.firebaseDocumentId.equals(newCategory.firebaseDocumentId);
        }
        return oldCategory.id == newCategory.id;
    }
    
    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        Category oldCategory = oldList.get(oldItemPosition);
        Category newCategory = newList.get(newItemPosition);
        return oldCategory.name != null && oldCategory.name.equals(newCategory.name) &&
               (oldCategory.imageUrl != null ? oldCategory.imageUrl.equals(newCategory.imageUrl) : newCategory.imageUrl == null);
    }
}

