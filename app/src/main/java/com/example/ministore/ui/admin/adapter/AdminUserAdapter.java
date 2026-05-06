package com.example.ministore.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ministore.R;
import com.example.ministore.data.model.Role;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.utils.DateUtils;

import java.util.List;

/**
 * Adapter cho RecyclerView hiển thị danh sách người dùng trong admin
 * Hiển thị: username, họ tên, email, vai trò, ngày tạo
 * Chức năng: chỉnh sửa, xóa, cập nhật vai trò người dùng
 * Ẩn nút xóa cho người dùng hiện tại đã đăng nhập (không cho phép xóa chính mình)
 */
public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.AdminUserViewHolder> {

    private List<UserAccount> users;
    private OnUserActionListener listener;
    private String currentUserFirebaseDocId; // Firebase document ID của người dùng hiện tại đã đăng nhập

    /**
     * Interface để xử lý các hành động trên người dùng
     */
    public interface OnUserActionListener {
        /**
         * Được gọi khi admin muốn chỉnh sửa thông tin người dùng
         */
        void onEditUser(UserAccount user);
        
        /**
         * Được gọi khi admin muốn xóa người dùng
         */
        void onDeleteUser(UserAccount user);
        
        /**
         * Được gọi khi admin muốn cập nhật vai trò người dùng (ADMIN/CUSTOMER)
         * @param user Người dùng cần cập nhật
         * @param newRole Vai trò mới
         */
        void onUpdateUserRole(UserAccount user, Role newRole);
    }
    
    public AdminUserAdapter(List<UserAccount> users) {
        this.users = users;
    }

    public void setOnUserActionListener(OnUserActionListener listener) {
        this.listener = listener;
    }
    
    /**
     * Thiết lập Firebase document ID của người dùng hiện tại đã đăng nhập để ẩn nút xóa cho người dùng hiện tại
     */
    public void setCurrentUserFirebaseDocId(String firebaseDocId) {
        this.currentUserFirebaseDocId = firebaseDocId;
    }

    /**
     * Cập nhật danh sách người dùng
     * @param newUsers Danh sách người dùng mới
     */
    public void updateUsers(List<UserAccount> newUsers) {
        this.users = newUsers;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public AdminUserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.admin_item_user, parent, false);
        return new AdminUserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminUserViewHolder holder, int position) {
        UserAccount user = users.get(position);
        holder.bind(user);
    }

    @Override
    public int getItemCount() {
        return users != null ? users.size() : 0;
    }

    class AdminUserViewHolder extends RecyclerView.ViewHolder {
        private TextView tvUsername;
        private TextView tvFullName;
        private TextView tvEmail;
        private TextView tvRole;
        private TextView tvCreatedDate;
        private AppCompatButton btnEdit;
        private AppCompatButton btnDelete;
        private AppCompatButton btnToggleRole;

        public AdminUserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tv_username);
            tvFullName = itemView.findViewById(R.id.tv_full_name);
            tvEmail = itemView.findViewById(R.id.tv_email);
            tvRole = itemView.findViewById(R.id.tv_role);
            tvCreatedDate = itemView.findViewById(R.id.tv_created_date);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnDelete = itemView.findViewById(R.id.btn_delete);
            btnToggleRole = itemView.findViewById(R.id.btn_toggle_role);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null && position < users.size()) {
                    listener.onEditUser(users.get(position));
                }
            });

            btnEdit.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null && position < users.size()) {
                    listener.onEditUser(users.get(position));
                }
            });

            btnDelete.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null && position < users.size()) {
                    listener.onDeleteUser(users.get(position));
                }
            });

            btnToggleRole.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null && position < users.size()) {
                    UserAccount user = users.get(position);
                    Role newRole = user.role == Role.ADMIN ? Role.CUSTOMER : Role.ADMIN;
                    listener.onUpdateUserRole(user, newRole);
                }
            });
        }

        /**
         * Gắn dữ liệu người dùng vào view
         * Ẩn nút xóa cho người dùng hiện tại đã đăng nhập
         * @param user Người dùng cần hiển thị
         */
        public void bind(UserAccount user) {
            tvUsername.setText(user.username);
            tvFullName.setText(user.fullName != null ? user.fullName : "Chưa cập nhật");
            tvEmail.setText(user.email);
            tvRole.setText(getRoleText(user.role));
            tvCreatedDate.setText(DateUtils.formatDateOnly(user.createdAt));

            // Thiết lập màu vai trò
            int roleColor = getRoleColor(user.role);
            tvRole.setTextColor(roleColor);

            // Nút chuyển đổi vai trò
            Role newRole = user.role == Role.ADMIN ? Role.CUSTOMER : Role.ADMIN;
            btnToggleRole.setText(getToggleRoleText(user.role));

            // Ẩn nút xóa cho người dùng hiện tại đã đăng nhập
            boolean isCurrentUser = false;
            String currentUserDocId = AdminUserAdapter.this.currentUserFirebaseDocId;
            if (currentUserDocId != null && !currentUserDocId.isEmpty()) {
                isCurrentUser = currentUserDocId.equals(user.firebaseDocumentId);
            }
            btnDelete.setVisibility(isCurrentUser ? View.GONE : View.VISIBLE);
        }

        private String getRoleText(Role role) {
            return role == Role.ADMIN ? "Quản trị" : "Khách hàng";
        }

        private int getRoleColor(Role role) {
            return role == Role.ADMIN ?
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_red_dark) :
                ContextCompat.getColor(itemView.getContext(), android.R.color.holo_blue_dark);
        }

        private String getToggleRoleText(Role currentRole) {
            return currentRole == Role.ADMIN ? "Hạ quyền" : "Nâng quyền";
        }
    }
}
