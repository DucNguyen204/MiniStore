package com.example.ministore.ui.customer.adapter;

import androidx.recyclerview.widget.DiffUtil;
import com.example.ministore.data.model.Order;
import java.util.List;

public class OrderDiffCallback extends DiffUtil.Callback {
    
    private final List<Order> oldList;
    private final List<Order> newList;
    
    public OrderDiffCallback(List<Order> oldList, List<Order> newList) {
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
        Order oldOrder = oldList.get(oldItemPosition);
        Order newOrder = newList.get(newItemPosition);
        if (oldOrder.firebaseDocumentId != null && !oldOrder.firebaseDocumentId.isEmpty() &&
            newOrder.firebaseDocumentId != null && !newOrder.firebaseDocumentId.isEmpty()) {
            return oldOrder.firebaseDocumentId.equals(newOrder.firebaseDocumentId);
        }
        return oldOrder.id == newOrder.id && oldOrder.id != 0;
    }
    
    @Override
    public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        Order oldOrder = oldList.get(oldItemPosition);
        Order newOrder = newList.get(newItemPosition);
        
        return oldOrder.id == newOrder.id &&
               oldOrder.totalAmount == newOrder.totalAmount &&
               oldOrder.orderDate == newOrder.orderDate &&
               (oldOrder.status != null ? oldOrder.status.equals(newOrder.status) : newOrder.status == null);
    }
}

