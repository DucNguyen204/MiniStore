package com.example.ministore.ui.customer.adapter;

import androidx.recyclerview.widget.DiffUtil;
import com.example.ministore.data.model.OrderItem;
import java.util.List;

public class CartItemDiffCallback extends DiffUtil.Callback {
    private final List<OrderItem> oldList;
    private final List<OrderItem> newList;
    
    public CartItemDiffCallback(List<OrderItem> oldList, List<OrderItem> newList) {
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
        OrderItem oldItem = oldList.get(oldItemPosition);
        OrderItem newItem = newList.get(newItemPosition);
        boolean sameProduct = false;
        if (oldItem.productFirebaseDocumentId != null && newItem.productFirebaseDocumentId != null) {
            sameProduct = oldItem.productFirebaseDocumentId.equals(newItem.productFirebaseDocumentId);
        } else {
            sameProduct = (oldItem.productId == newItem.productId && oldItem.productId > 0);
        }
        if (!sameProduct) {
            return false;
        }
        boolean sameSize = (oldItem.size == null && newItem.size == null) ||
                          (oldItem.size != null && oldItem.size.equals(newItem.size));
        boolean sameColor = (oldItem.color == null && newItem.color == null) ||
                           (oldItem.color != null && oldItem.color.equals(newItem.color));
        return sameSize && sameColor;
    }
    
    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        OrderItem oldItem = oldList.get(oldItemPosition);
        OrderItem newItem = newList.get(newItemPosition);
        boolean sizeEqual = (oldItem.size == null && newItem.size == null) ||
                           (oldItem.size != null && oldItem.size.equals(newItem.size));
        boolean colorEqual = (oldItem.color == null && newItem.color == null) ||
                            (oldItem.color != null && oldItem.color.equals(newItem.color));
        return oldItem.quantity == newItem.quantity &&
               oldItem.unitPrice == newItem.unitPrice &&
               oldItem.totalPrice == newItem.totalPrice &&
               sizeEqual && colorEqual;
    }
}

