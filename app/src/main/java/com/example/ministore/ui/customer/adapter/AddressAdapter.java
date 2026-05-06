package com.example.ministore.ui.customer.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Address;

import java.util.List;

public class AddressAdapter extends RecyclerView.Adapter<AddressAdapter.AddressViewHolder> {
    
    private List<Address> addresses;
    private int selectedPosition = -1;
    private OnAddressSelectedListener listener;
    
    public interface OnAddressSelectedListener {
        void onAddressSelected(Address address, int position);
    }
    
    public AddressAdapter(List<Address> addresses) {
        this.addresses = addresses;
    }
    
    public void setOnAddressSelectedListener(OnAddressSelectedListener listener) {
        this.listener = listener;
    }
    
    public void updateAddresses(List<Address> newAddresses) {
        this.addresses = newAddresses != null ? newAddresses : new java.util.ArrayList<>();
        notifyDataSetChanged();
    }
    
    public Address getSelectedAddress() {
        if (selectedPosition >= 0 && selectedPosition < addresses.size()) {
            return addresses.get(selectedPosition);
        }
        return null;
    }
    
    public void setSelectedAddress(Address address) {
        if (address == null) {
            selectedPosition = -1;
            notifyDataSetChanged();
            return;
        }
        
        for (int i = 0; i < addresses.size(); i++) {
            if (addresses.get(i).firebaseDocumentId != null && 
                addresses.get(i).firebaseDocumentId.equals(address.firebaseDocumentId)) {
                selectedPosition = i;
                notifyDataSetChanged();
                return;
            }
        }
    }
    
    @NonNull
    @Override
    public AddressViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.customer_item_address, parent, false);
        return new AddressViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull AddressViewHolder holder, int position) {
        Address address = addresses.get(position);
        boolean isSelected = position == selectedPosition;
        boolean isSingleAddress = addresses.size() == 1;
        holder.bind(address, isSelected, isSingleAddress);
    }
    
    @Override
    public int getItemCount() {
        return addresses != null ? addresses.size() : 0;
    }
    
    class AddressViewHolder extends RecyclerView.ViewHolder {
        private RadioButton rbSelect;
        private TextView tvFullName;
        private TextView tvPhone;
        private TextView tvAddress;
        private TextView tvDefault;
        
        public AddressViewHolder(@NonNull View itemView) {
            super(itemView);
            rbSelect = itemView.findViewById(R.id.rb_select);
            tvFullName = itemView.findViewById(R.id.tv_full_name);
            tvPhone = itemView.findViewById(R.id.tv_phone);
            tvAddress = itemView.findViewById(R.id.tv_address);
            tvDefault = itemView.findViewById(R.id.tv_default);
            
            itemView.setOnClickListener(v -> {
                if (addresses.size() == 1) {
                    return;
                }
                
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    int previousPosition = selectedPosition;
                    selectedPosition = position;
                    if (previousPosition >= 0) {
                        notifyItemChanged(previousPosition);
                    }
                    notifyItemChanged(selectedPosition);
                    if (listener != null) {
                        listener.onAddressSelected(addresses.get(position), position);
                    }
                }
            });
            
            rbSelect.setOnClickListener(v -> {
                if (addresses.size() == 1) {
                    rbSelect.setChecked(true);
                    return;
                }
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    int previousPosition = selectedPosition;
                    selectedPosition = position;
                    if (previousPosition >= 0) {
                        notifyItemChanged(previousPosition);
                    }
                    notifyItemChanged(selectedPosition);
                    if (listener != null) {
                        listener.onAddressSelected(addresses.get(position), position);
                    }
                }
            });
        }
        
        public void bind(Address address, boolean isSelected, boolean isSingleAddress) {
            if (isSingleAddress) {
                rbSelect.setVisibility(View.GONE);
                rbSelect.setChecked(true);
            } else {
                rbSelect.setVisibility(View.VISIBLE);
                rbSelect.setChecked(isSelected);
            }
            
            tvFullName.setText(address.fullName != null ? address.fullName : "");
            tvPhone.setText(address.phone != null ? address.phone : "");
            StringBuilder addressBuilder = new StringBuilder();
            if (address.address != null && !address.address.isEmpty()) {
                addressBuilder.append(address.address);
            }
            if (address.ward != null && !address.ward.isEmpty()) {
                if (addressBuilder.length() > 0) addressBuilder.append(", ");
                addressBuilder.append(address.ward);
            }
            if (address.district != null && !address.district.isEmpty()) {
                if (addressBuilder.length() > 0) addressBuilder.append(", ");
                addressBuilder.append(address.district);
            }
            if (address.city != null && !address.city.isEmpty()) {
                if (addressBuilder.length() > 0) addressBuilder.append(", ");
                addressBuilder.append(address.city);
            }
            tvAddress.setText(addressBuilder.toString());
            if (address.isDefault) {
                tvDefault.setVisibility(View.VISIBLE);
            } else {
                tvDefault.setVisibility(View.GONE);
            }
        }
    }
}

