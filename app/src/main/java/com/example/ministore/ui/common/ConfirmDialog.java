package com.example.ministore.ui.common;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.ministore.R;

public class ConfirmDialog extends DialogFragment {
    
    private String title;
    private String message;
    private String positiveText;
    private String negativeText;
    private OnConfirmListener listener;
    
    public interface OnConfirmListener {
        void onConfirm();
        void onCancel();
    }
    
    public static ConfirmDialog newInstance(String title, String message) {
        return newInstance(title, message, "Xác nhận", "Hủy");
    }
    
    public static ConfirmDialog newInstance(String title, String message, String positiveText, String negativeText) {
        ConfirmDialog dialog = new ConfirmDialog();
        Bundle args = new Bundle();
        args.putString("title", title);
        args.putString("message", message);
        args.putString("positiveText", positiveText);
        args.putString("negativeText", negativeText);
        dialog.setArguments(args);
        return dialog;
    }
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            title = getArguments().getString("title", "");
            message = getArguments().getString("message", "");
            positiveText = getArguments().getString("positiveText", "Xác nhận");
            negativeText = getArguments().getString("negativeText", "Hủy");
        }
    }
    
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return super.onCreateDialog(savedInstanceState);
    }
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_confirm, container, false);
        
        TextView titleView = view.findViewById(R.id.dialog_title);
        TextView messageView = view.findViewById(R.id.dialog_message);
        Button positiveButton = view.findViewById(R.id.btn_positive);
        Button negativeButton = view.findViewById(R.id.btn_negative);
        
        titleView.setText(title);
        messageView.setText(message);
        positiveButton.setText(positiveText);
        negativeButton.setText(negativeText);
        
        positiveButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onConfirm();
            }
            dismiss();
        });
        
        negativeButton.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCancel();
            }
            dismiss();
        });
        
        return view;
    }
    
    public void setOnConfirmListener(OnConfirmListener listener) {
        this.listener = listener;
    }
}
