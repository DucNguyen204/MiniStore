package com.example.ministore.data.repository;

import android.util.Log;
import com.example.ministore.data.model.UserAccount;
import com.example.ministore.data.model.Product;
import com.example.ministore.data.model.Category;
import com.example.ministore.data.model.Order;
import com.example.ministore.data.model.OrderItem;
import com.example.ministore.data.model.Notification;
import com.example.ministore.data.model.Role;
import com.example.ministore.data.model.Address;
import com.example.ministore.data.model.Review;
import com.example.ministore.data.model.PasswordResetToken;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.Date;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository chính để tương tác với Firebase Firestore
 */
public class FirebaseRepository {
    
    private static final String TAG = "FirebaseRepository";
    private static FirebaseRepository instance;
    private FirebaseFirestore db;
    
    // Tên các collection
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_PRODUCTS = "products";
    private static final String COLLECTION_CATEGORIES = "categories";
    private static final String COLLECTION_ORDERS = "orders";
    private static final String COLLECTION_ORDER_ITEMS = "order_items";
    private static final String COLLECTION_NOTIFICATIONS = "notifications";
    private static final String COLLECTION_ADDRESSES = "addresses";
    private static final String COLLECTION_REVIEWS = "reviews";
    private static final String COLLECTION_PASSWORD_RESET_TOKENS = "password_reset_tokens";
    
    private FirebaseRepository() {
        db = FirebaseFirestore.getInstance();
        db.setFirestoreSettings(
            new com.google.firebase.firestore.FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build()
        );
        Log.d(TAG, "FirebaseRepository initialized");
    }
    
    public static synchronized FirebaseRepository getInstance() {
        if (instance == null) {
            instance = new FirebaseRepository();
        }
        return instance;
    }
    

    // ==================== USER OPERATIONS ====================
    
    public void getUserByUsername(String username, UserCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    QuerySnapshot snapshot = task.getResult();
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        UserAccount user = documentToUser(doc);
                        callback.onSuccess(user);
                    } else {
                        callback.onSuccess(null);
                    }
                } else {
                    Log.e(TAG, "Error getting user by username", task.getException());
                    callback.onError(task.getException());
                }
            });
    }

    public void getUserByEmail(String email, UserCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    QuerySnapshot snapshot = task.getResult();
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        UserAccount user = documentToUser(doc);
                        callback.onSuccess(user);
                    } else {
                        callback.onSuccess(null);
                    }
                } else {
                    Log.e(TAG, "Error getting user by email", task.getException());
                    callback.onError(task.getException());
                }
            });
    }

    public void getUserById(String userId, UserCallback callback) {
        db.collection(COLLECTION_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    UserAccount user = documentToUser(documentSnapshot);
                    callback.onSuccess(user);
                } else {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error getting user by ID", e);
                callback.onError(e);
            });
    }

    public void getAllUsers(UsersCallback callback) {
        db.collection(COLLECTION_USERS)
            .orderBy("created_at", Query.Direction.DESCENDING)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<UserAccount> users = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        users.add(documentToUser(doc));
                    }
                    callback.onSuccess(users);
                } else {
                    Log.e(TAG, "Error getting all users", task.getException());
                    callback.onError(task.getException());
                }
            });
    }


    public void getMaxUserId(UserCallback callback) {
        db.collection(COLLECTION_USERS)
            .orderBy("id", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    QuerySnapshot snapshot = task.getResult();
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        UserAccount user = documentToUser(doc);
                        callback.onSuccess(user);
                    } else {
                        callback.onSuccess(null);
                    }
                } else {
                    Log.e(TAG, "Error getting max user ID", task.getException());
                    callback.onError(task.getException());
                }
            });
    }


    public void insertUser(UserAccount user, StringCallback callback) {
        Map<String, Object> userMap = userToMap(user);
        db.collection(COLLECTION_USERS)
            .add(userMap)
            .addOnSuccessListener(documentReference -> {
                Log.d(TAG, "User added with ID: " + documentReference.getId());
                callback.onSuccess(documentReference.getId());
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error adding user", e);
                callback.onError(e);
            });
    }

    public void updateUser(String userId, UserAccount user, VoidCallback callback) {
        Map<String, Object> userMap = userToMap(user);
        userMap.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_USERS)
            .document(userId)
            .update(userMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "User updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating user", e);
                callback.onError(e);
            });
    }

    public void updateUserPassword(String userId, String newPassword, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("password", newPassword);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_USERS)
            .document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "User password updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating user password", e);
                callback.onError(e);
            });
    }
    
    public void updateUserRole(String userId, Role newRole, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("role", newRole != null ? newRole.name() : "CUSTOMER");
        updates.put("updated_at", getCurrentTimestamp());
        db.collection(COLLECTION_USERS)
            .document(userId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "User role updated successfully: " + userId + " -> " + newRole);
                if (callback != null) {
                    callback.onSuccess();
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating user role", e);
                if (callback != null) {
                    callback.onError(e);
                }
            });
    }
    
    public void updateUserRole(String userId, Role newRole) {
        updateUserRole(userId, newRole, null);
    }
    
    public void deleteUser(String userId, VoidCallback callback) {
        db.collection(COLLECTION_USERS)
            .document(userId)
            .delete()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "User deleted successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error deleting user", e);
                callback.onError(e);
            });
    }
    
    // ==================== HOẠT ĐỘNG SẢN PHẨM ====================
    
    public void getAllProducts(ProductsCallback callback) {
        Log.d(TAG, "Fetching all products from Firebase...");
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    int totalDocs = task.getResult().size();
                    Log.d(TAG, "Total documents fetched: " + totalDocs);
                    List<Product> products = new ArrayList<>();
                    int skippedInactive = 0;
                    int skippedError = 0;
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Product product = documentToProduct(doc);
                            if (product != null) {
                                if (product.isActive) {
                                    products.add(product);
                                } else {
                                    skippedInactive++;
                                    Log.d(TAG, "Skipped inactive product: " + doc.getId());
                                }
                            } else {
                                skippedError++;
                            }
                        } catch (Exception e) {
                            skippedError++;
                            Log.e(TAG, "Error parsing product document: " + doc.getId(), e);
                        }
                    }
                    // Sắp xếp theo created_at giảm dần trong code
                    products.sort((p1, p2) -> Long.compare(p2.createdAt, p1.createdAt));
                    Log.d(TAG, "Loaded " + products.size() + " active products from Firebase (skipped " + skippedInactive + " inactive, " + skippedError + " errors)");
                    callback.onSuccess(products);
                } else {
                    Log.e(TAG, "Error getting all products", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getAllProductsForAdmin(ProductsCallback callback) {
        Log.d(TAG, "Fetching all products for admin from Firebase...");
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    int totalDocs = task.getResult().size();
                    Log.d(TAG, "Total documents fetched: " + totalDocs);
                    List<Product> products = new ArrayList<>();
                    int skippedError = 0;
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Product product = documentToProduct(doc);
                            if (product != null) {
                                products.add(product);
                            } else {
                                skippedError++;
                            }
                        } catch (Exception e) {
                            skippedError++;
                            Log.e(TAG, "Error parsing product document: " + doc.getId(), e);
                        }
                    }
                    products.sort((p1, p2) -> Long.compare(p2.createdAt, p1.createdAt));
                    Log.d(TAG, "Loaded " + products.size() + " products for admin from Firebase (skipped " + skippedError + " errors)");
                    callback.onSuccess(products);
                } else {
                    Log.e(TAG, "Error getting products for admin", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getProductById(String productId, ProductCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    Product product = documentToProduct(documentSnapshot);
                    callback.onSuccess(product);
                } else {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error getting product by ID", e);
                callback.onError(e);
            });
    }
    
    public void searchProducts(String query, ProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Product> products = new ArrayList<>();
                    String queryLower = query != null ? query.toLowerCase() : "";
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Product product = documentToProduct(doc);
                            if (product != null && product.isActive && 
                                product.name != null && product.name.toLowerCase().contains(queryLower)) {
                                products.add(product);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing product document: " + doc.getId(), e);
                        }
                    }
                    products.sort((p1, p2) -> Long.compare(p2.createdAt, p1.createdAt));
                    Log.d(TAG, "Found " + products.size() + " products matching: " + query);
                    callback.onSuccess(products);
                } else {
                    Log.e(TAG, "Error searching products", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void searchProductsForAdmin(String query, ProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Product> products = new ArrayList<>();
                    String queryLower = query != null ? query.toLowerCase() : "";
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Product product = documentToProduct(doc);
                            if (product != null && 
                                product.name != null && product.name.toLowerCase().contains(queryLower)) {
                                products.add(product);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing product document: " + doc.getId(), e);
                        }
                    }
                    products.sort((p1, p2) -> Long.compare(p2.createdAt, p1.createdAt));
                    Log.d(TAG, "Found " + products.size() + " products (admin) matching: " + query);
                    callback.onSuccess(products);
                } else {
                    Log.e(TAG, "Error searching products for admin", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void insertProduct(Product product, StringCallback callback) {
        Map<String, Object> productMap = productToMap(product);
        db.collection(COLLECTION_PRODUCTS)
            .add(productMap)
            .addOnSuccessListener(documentReference -> {
                String documentId = documentReference.getId();
                Log.d(TAG, "Product added with ID: " + documentId);
                
                int parsedId = parseDocumentIdToInt(documentId);
                if (parsedId > 0) {
                    Map<String, Object> updateMap = new HashMap<>();
                    updateMap.put("id", parsedId);
                    documentReference.update(updateMap)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Product id updated: " + parsedId);
                            callback.onSuccess(documentId);
                        })
                        .addOnFailureListener(e -> {
                            Log.w(TAG, "Failed to update product id, but product was created", e);
                            callback.onSuccess(documentId);
                        });
                } else {
                    Log.d(TAG, "Document ID is not numeric, skipping id update");
                    callback.onSuccess(documentId);
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error adding product", e);
                callback.onError(e);
            });
    }
    
    private int parseDocumentIdToInt(String documentId) {
        if (documentId == null || documentId.isEmpty()) {
            return 0;
        }
        
        try {
            String cleaned = documentId.replaceFirst("^0+", "");
            if (cleaned.isEmpty()) {
                return 0;
            }
            return Integer.parseInt(cleaned);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
    
    public void updateProduct(String productId, Product product, VoidCallback callback) {
        if (product.id <= 0) {
            int parsedId = parseDocumentIdToInt(productId);
            if (parsedId > 0) {
                product.id = parsedId;
            }
        }
        
        Map<String, Object> productMap = productToMap(product);
        productMap.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .update(productMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Product updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating product", e);
                callback.onError(e);
            });
    }
    
    public void deleteProduct(String productId, VoidCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .delete()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Product deleted successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error deleting product", e);
                callback.onError(e);
            });
    }
    
    public void updateProductStatus(String productId, boolean isActive, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("is_active", isActive);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Product status updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating product status", e);
                callback.onError(e);
            });
    }
    
    // ==================== CATEGORY OPERATIONS ====================
    
    public void getAllCategories(CategoriesCallback callback) {
        Log.d(TAG, "Fetching all categories from Firebase...");
        db.collection(COLLECTION_CATEGORIES)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    int totalDocs = task.getResult().size();
                    Log.d(TAG, "Total category documents fetched: " + totalDocs);
                    List<Category> categories = new ArrayList<>();
                    int skippedInactive = 0;
                    int skippedError = 0;
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Category category = documentToCategory(doc);
                            if (category != null) {
                                if (category.isActive) {
                                    categories.add(category);
                                } else {
                                    skippedInactive++;
                                    Log.d(TAG, "Skipped inactive category: " + doc.getId());
                                }
                            } else {
                                skippedError++;
                            }
                        } catch (Exception e) {
                            skippedError++;
                            Log.e(TAG, "Error parsing category document: " + doc.getId(), e);
                        }
                    }
                    // Sort by name ascending in code (with null check)
                    categories.sort((c1, c2) -> {
                        String name1 = c1.name != null ? c1.name : "";
                        String name2 = c2.name != null ? c2.name : "";
                        return name1.compareToIgnoreCase(name2);
                    });
                    Log.d(TAG, "Loaded " + categories.size() + " active categories from Firebase (skipped " + skippedInactive + " inactive, " + skippedError + " errors)");
                    callback.onSuccess(categories);
                } else {
                    Log.e(TAG, "Error getting all categories", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getAllCategoriesForAdmin(CategoriesCallback callback) {
        Log.d(TAG, "Fetching all categories for admin from Firebase...");
        db.collection(COLLECTION_CATEGORIES)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    int totalDocs = task.getResult().size();
                    Log.d(TAG, "Total category documents fetched: " + totalDocs);
                    List<Category> categories = new ArrayList<>();
                    int skippedError = 0;
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Category category = documentToCategory(doc);
                            if (category != null) {
                                categories.add(category);
                            } else {
                                skippedError++;
                            }
                        } catch (Exception e) {
                            skippedError++;
                            Log.e(TAG, "Error parsing category document: " + doc.getId(), e);
                        }
                    }
                    categories.sort((c1, c2) -> {
                        String name1 = c1.name != null ? c1.name : "";
                        String name2 = c2.name != null ? c2.name : "";
                        return name1.compareToIgnoreCase(name2);
                    });
                    Log.d(TAG, "Loaded " + categories.size() + " categories for admin from Firebase (skipped " + skippedError + " errors)");
                    callback.onSuccess(categories);
                } else {
                    Log.e(TAG, "Error getting categories for admin", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void insertCategory(Category category, StringCallback callback) {
        Map<String, Object> categoryMap = categoryToMap(category);
        db.collection(COLLECTION_CATEGORIES)
            .add(categoryMap)
            .addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Category added with ID: " + documentReference.getId());
                callback.onSuccess(documentReference.getId());
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error adding category", e);
                callback.onError(e);
            });
    }
    
    public void updateCategory(String categoryId, Category category, VoidCallback callback) {
        Map<String, Object> categoryMap = categoryToMap(category);
        categoryMap.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_CATEGORIES)
            .document(categoryId)
            .update(categoryMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Category updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating category", e);
                callback.onError(e);
            });
    }
    
    public void deleteCategory(String categoryId, VoidCallback callback) {
        db.collection(COLLECTION_CATEGORIES)
            .document(categoryId)
            .delete()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Category deleted successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error deleting category", e);
                callback.onError(e);
            });
    }
    
    public void updateCategoryStatus(String categoryId, boolean isActive, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("is_active", isActive);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_CATEGORIES)
            .document(categoryId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Category status updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating category status", e);
                callback.onError(e);
            });
    }
    
    public void getCategoryById(String categoryId, CategoryCallback callback) {
        db.collection(COLLECTION_CATEGORIES)
            .document(categoryId)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    DocumentSnapshot doc = task.getResult();
                    if (doc.exists()) {
                        Category category = documentToCategory(doc);
                        callback.onSuccess(category);
                    } else {
                        callback.onError(new Exception("Category not found"));
                    }
                } else {
                    Log.e(TAG, "Error getting category by ID", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    // ==================== ORDER OPERATIONS ====================
    
    public void createOrder(Order order, List<OrderItem> orderItems, StringCallback callback) {
        WriteBatch batch = db.batch();
        DocumentReference orderRef = db.collection(COLLECTION_ORDERS).document();
        Map<String, Object> orderMap = orderToMap(order);
        orderMap.put("created_at", getCurrentTimestamp());
        batch.set(orderRef, orderMap);
        String orderFirebaseDocumentId = orderRef.getId();
        for (OrderItem item : orderItems) {
            DocumentReference itemRef = db.collection(COLLECTION_ORDER_ITEMS).document();
            Map<String, Object> itemMap = orderItemToMap(item);
            itemMap.put("order_firebase_document_id", orderFirebaseDocumentId);
            itemMap.put("order_id", orderFirebaseDocumentId);
            itemMap.put("created_at", getCurrentTimestamp());
            batch.set(itemRef, itemMap);
        }
        
        batch.commit()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Order created successfully with ID: " + orderRef.getId());
                callback.onSuccess(orderRef.getId());
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error creating order", e);
                callback.onError(e);
            });
    }
    
    public void getOrdersByUser(String userFirebaseDocumentId, OrdersCallback callback) {
        Log.d(TAG, "Fetching orders for user: " + userFirebaseDocumentId);
        db.collection(COLLECTION_ORDERS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Order> orders = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Order order = documentToOrder(doc);
                            boolean isUserOrder = false;
                            if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty() &&
                                userFirebaseDocumentId != null && !userFirebaseDocumentId.isEmpty()) {
                                isUserOrder = order.userFirebaseDocumentId.equals(userFirebaseDocumentId);
                            } else {
                                try {
                                    int userIdInt = Integer.parseInt(userFirebaseDocumentId);
                                    isUserOrder = order.userId == userIdInt;
                                } catch (NumberFormatException e) {
                                }
                            }
                            
                            if (isUserOrder) {
                                orders.add(order);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing order document: " + doc.getId(), e);
                        }
                    }
                    orders.sort((o1, o2) -> Long.compare(o2.orderDate, o1.orderDate));
                    
                    Log.d(TAG, "Loaded " + orders.size() + " orders for user: " + userFirebaseDocumentId);
                    callback.onSuccess(orders);
                } else {
                    Log.e(TAG, "Error getting orders by user", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getAllOrders(OrdersCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .orderBy("order_date", Query.Direction.DESCENDING)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Order> orders = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Order order = documentToOrder(doc);
                            orders.add(order);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing order document: " + doc.getId(), e);
                        }
                    }
                    callback.onSuccess(orders);
                } else {
                    Log.e(TAG, "Error getting all orders", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getOrderById(String orderId, OrderCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    DocumentSnapshot doc = task.getResult();
                    if (doc.exists()) {
                        Order order = documentToOrder(doc);
                        callback.onSuccess(order);
                    } else {
                        callback.onError(new Exception("Order not found"));
                    }
                } else {
                    Log.e(TAG, "Error getting order by ID", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public interface OrderCallback {
        void onSuccess(Order order);
        void onError(Exception e);
    }
    
    public interface IntegerCallback {
        void onSuccess(int value);
        void onError(Exception e);
    }
    
    public void getOrdersCountByDate(Date startDate, Date endDate, IntegerCallback callback) {
        long startSeconds = startDate.getTime() / 1000;
        int startNanoseconds = (int) ((startDate.getTime() % 1000) * 1000000);
        com.google.firebase.Timestamp startTimestamp = new com.google.firebase.Timestamp(startSeconds, startNanoseconds);
        
        long endSeconds = endDate.getTime() / 1000;
        int endNanoseconds = (int) ((endDate.getTime() % 1000) * 1000000);
        com.google.firebase.Timestamp endTimestamp = new com.google.firebase.Timestamp(endSeconds, endNanoseconds);
        
        db.collection(COLLECTION_ORDERS)
            .whereGreaterThanOrEqualTo("order_date", startTimestamp)
            .whereLessThan("order_date", endTimestamp)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    int count = task.getResult() != null ? task.getResult().size() : 0;
                    callback.onSuccess(count);
                } else {
                    Log.e(TAG, "Error getting orders count by date", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getTotalRevenue(long startDate, long endDate, RevenueCallback callback) {
        long startSeconds = startDate / 1000;
        int startNanoseconds = (int) ((startDate % 1000) * 1000000);
        com.google.firebase.Timestamp startTimestamp = new com.google.firebase.Timestamp(startSeconds, startNanoseconds);
        
        long endSeconds = endDate / 1000;
        int endNanoseconds = (int) ((endDate % 1000) * 1000000);
        com.google.firebase.Timestamp endTimestamp = new com.google.firebase.Timestamp(endSeconds, endNanoseconds);
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("status", "DELIVERED")
            .whereGreaterThanOrEqualTo("order_date", startTimestamp)
            .whereLessThanOrEqualTo("order_date", endTimestamp)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Order> deliveredOrders = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Order order = documentToOrder(doc);
                            deliveredOrders.add(order);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing order document: " + doc.getId(), e);
                        }
                    }
                    if (deliveredOrders.isEmpty()) {
                        callback.onSuccess(0.0, 0);
                        return;
                    }
                    final double[] totalRevenue = {0.0};
                    final int[] totalProducts = {0};
                    final int[] processedOrders = {0};
                    final int totalOrders = deliveredOrders.size();
                    
                    for (Order order : deliveredOrders) {
                        totalRevenue[0] += order.totalAmount;
                        String orderId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                            ? order.firebaseDocumentId 
                            : String.valueOf(order.id);
                        
                        getOrderItemsByOrderId(orderId, new OrderItemsCallback() {
                            @Override
                            public void onSuccess(List<OrderItem> items) {
                                for (OrderItem item : items) {
                                    totalProducts[0] += item.quantity;
                                }
                                processedOrders[0]++;
                                if (processedOrders[0] == totalOrders) {
                                    callback.onSuccess(totalRevenue[0], totalProducts[0]);
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Error getting order items for order: " + orderId, e);
                                processedOrders[0]++;
                                if (processedOrders[0] == totalOrders) {
                                    callback.onSuccess(totalRevenue[0], totalProducts[0]);
                                }
                            }
                        });
                    }
                } else {
                    // If query fails (e.g., missing composite index), fallback to client-side filtering
                    Log.w(TAG, "Direct query failed, falling back to client-side filtering: " + task.getException().getMessage());
                    getAllOrders(new OrdersCallback() {
                        @Override
                        public void onSuccess(List<Order> allOrders) {
                            // Filter by status and date range
                            List<Order> deliveredOrders = new ArrayList<>();
                            for (Order order : allOrders) {
                                if ("DELIVERED".equalsIgnoreCase(order.status) 
                                    && order.orderDate >= startDate 
                                    && order.orderDate <= endDate) {
                                    deliveredOrders.add(order);
                                }
                            }
                            
                            if (deliveredOrders.isEmpty()) {
                                callback.onSuccess(0.0, 0);
                                return;
                            }
                            
                            final double[] totalRevenue = {0.0};
                            final int[] totalProducts = {0};
                            final int[] processedOrders = {0};
                            final int totalOrders = deliveredOrders.size();
                            
                            for (Order order : deliveredOrders) {
                                totalRevenue[0] += order.totalAmount;
                                
                                String orderId = (order.firebaseDocumentId != null && !order.firebaseDocumentId.isEmpty()) 
                                    ? order.firebaseDocumentId 
                                    : String.valueOf(order.id);
                                
                                getOrderItemsByOrderId(orderId, new OrderItemsCallback() {
                                    @Override
                                    public void onSuccess(List<OrderItem> items) {
                                        for (OrderItem item : items) {
                                            totalProducts[0] += item.quantity;
                                        }
                                        processedOrders[0]++;
                                        if (processedOrders[0] == totalOrders) {
                                            callback.onSuccess(totalRevenue[0], totalProducts[0]);
                                        }
                                    }
                                    
                                    @Override
                                    public void onError(Exception e) {
                                        Log.e(TAG, "Error getting order items for order: " + orderId, e);
                                        processedOrders[0]++;
                                        if (processedOrders[0] == totalOrders) {
                                            callback.onSuccess(totalRevenue[0], totalProducts[0]);
                                        }
                                    }
                                });
                            }
                        }
                        
                        @Override
                        public void onError(Exception e) {
                            callback.onError(e);
                        }
                    });
                }
            });
    }
    
    public void getOrderItemsByOrderId(String orderFirebaseDocumentId, OrderItemsCallback callback) {
        db.collection(COLLECTION_ORDER_ITEMS)
            .whereEqualTo("order_firebase_document_id", orderFirebaseDocumentId)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && !task.getResult().isEmpty()) {
                    List<OrderItem> items = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        OrderItem item = documentToOrderItem(doc);
                        items.add(item);
                    }
                    callback.onSuccess(items);
                } else {
                    db.collection(COLLECTION_ORDER_ITEMS)
                        .whereEqualTo("order_id", orderFirebaseDocumentId)
                        .get()
                        .addOnCompleteListener(task2 -> {
                            if (task2.isSuccessful()) {
                                List<OrderItem> items = new ArrayList<>();
                                for (QueryDocumentSnapshot doc : task2.getResult()) {
                                    OrderItem item = documentToOrderItem(doc);
                                    items.add(item);
                                }
                                callback.onSuccess(items);
                            } else {
                                Log.e(TAG, "Error getting order items", task2.getException());
                                callback.onError(task2.getException());
                            }
                        });
                }
            });
    }
    
    public void getProductByIdForOrder(String productId, ProductCallback callback) {
        getProductById(productId, callback);
    }
    
    
    // ==================== HELPER METHODS - Convert Document to Model ====================
    
    private UserAccount documentToUser(DocumentSnapshot doc) {
        UserAccount user = new UserAccount();
        user.firebaseDocumentId = doc.getId();
        try {
            Long idLong = doc.getLong("id");
            if (idLong != null) {
                user.id = idLong.intValue();
            } else {
                try {
                    String docId = doc.getId();
                    user.id = Integer.parseInt(docId);
                } catch (NumberFormatException e) {
                    user.id = 0;
                    Log.w(TAG, "Cannot parse user ID from document ID: " + doc.getId());
                }
            }
        } catch (Exception e) {
            try {
                String docId = doc.getId();
                user.id = Integer.parseInt(docId);
            } catch (NumberFormatException ex) {
                user.id = 0;
                Log.w(TAG, "Cannot parse user ID from document ID: " + doc.getId());
            }
        }
        user.username = doc.getString("username");
        user.email = doc.getString("email");
        user.password = doc.getString("password");
        String roleStr = doc.getString("role");
        try {
            user.role = Role.valueOf(roleStr != null ? roleStr.toUpperCase() : "CUSTOMER");
        } catch (Exception e) {
            user.role = Role.CUSTOMER;
        }
        user.fullName = doc.getString("full_name");
        user.phone = doc.getString("phone");
        user.avatar = doc.getString("avatar");
        Boolean isActiveObj = doc.getBoolean("is_active");
        user.isActive = isActiveObj != null ? isActiveObj : true;
        user.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        user.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        return user;
    }
    
    private long parseTimestamp(DocumentSnapshot doc, String fieldName, long defaultValue) {
        try {
            Object value = doc.get(fieldName);
            if (value == null) {
                return defaultValue;
            }
            if (value.getClass().getName().contains("Timestamp")) {
                try {
                    java.lang.reflect.Method toDateMethod = value.getClass().getMethod("toDate");
                    Date date = (Date) toDateMethod.invoke(value);
                    return date != null ? date.getTime() : defaultValue;
                } catch (Exception e) {
                    Log.d(TAG, "Error converting Timestamp to Date for field: " + fieldName);
                }
            }
            if (value instanceof Date) {
                return ((Date) value).getTime();
            }
            if (value instanceof Long) {
                return (Long) value;
            }
            if (value instanceof Integer) {
                return ((Integer) value).longValue();
            }
            if (value instanceof Number) {
                return ((Number) value).longValue();
            }
            Long longValue = doc.getLong(fieldName);
            if (longValue != null) {
                return longValue;
            }
        } catch (Exception e) {
            Log.d(TAG, "Error parsing timestamp from field: " + fieldName, e);
        }
        return defaultValue;
    }
    
    private Date toTimestamp(long milliseconds) {
        return new Date(milliseconds);
    }
    
    private Date getCurrentTimestamp() {
        return new Date();
    }
    
    private Product documentToProduct(DocumentSnapshot doc) {
        Product product = new Product();
        product.firebaseDocumentId = doc.getId();
        try {
            Long idLong = doc.getLong("id");
            product.id = idLong != null ? idLong.intValue() : 0;
        } catch (Exception e) {
            product.id = 0;
        }
        try {
            product.name = doc.getString("name");
            product.description = doc.getString("description");
            Double price = doc.getDouble("price");
            product.price = price != null ? price : 0.0;
            product.imageUrl = doc.getString("image_url");
            Long stock = doc.getLong("stock");
            product.stock = stock != null ? stock.intValue() : 0;
            Long categoryId = doc.getLong("category_id");
            product.categoryId = categoryId != null ? categoryId.intValue() : 0;
            // Get categoryFirebaseId if available (check both new and old field names for backward compatibility)
            product.categoryFirebaseId = doc.getString("category_firebase_id");
            if (product.categoryFirebaseId == null || product.categoryFirebaseId.isEmpty()) {
                product.categoryFirebaseId = doc.getString("category_firebase_document_id"); // Old field name
            }
            Boolean isActive = doc.getBoolean("is_active");
            product.isActive = isActive != null ? isActive : true;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing product basic fields from document: " + doc.getId(), e);
            // Set default values to prevent null pointer
            if (product.name == null) product.name = "";
            if (product.description == null) product.description = "";
            if (product.imageUrl == null) product.imageUrl = "";
        }
        // Parse timestamp separately (handles both Timestamp and Long) - don't throw exception
        try {
            product.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
            product.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        } catch (Exception e) {
            Log.e(TAG, "Error parsing product timestamp from document: " + doc.getId(), e);
            product.createdAt = System.currentTimeMillis();
            product.updatedAt = System.currentTimeMillis();
        }
        return product;
    }
    
    private Category documentToCategory(DocumentSnapshot doc) {
        Category category = new Category();
        category.firebaseDocumentId = doc.getId();
        try {
            Long idLong = doc.getLong("id");
            if (idLong != null) {
                category.id = idLong.intValue();
            } else {
                try {
                    String docId = doc.getId();
                    category.id = Integer.parseInt(docId);
                } catch (NumberFormatException e) {
                    category.id = 0;
                    Log.w(TAG, "Cannot parse category ID from document ID: " + doc.getId());
                }
            }
        } catch (Exception e) {
            try {
                String docId = doc.getId();
                category.id = Integer.parseInt(docId);
            } catch (NumberFormatException ex) {
                category.id = 0;
                Log.w(TAG, "Cannot parse category ID from document ID: " + doc.getId());
            }
        }
        try {
            category.name = doc.getString("name");
            category.description = doc.getString("description");
            category.imageUrl = doc.getString("image_url");
            Boolean isActive = doc.getBoolean("is_active");
            category.isActive = isActive != null ? isActive : true;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing category basic fields from document: " + doc.getId(), e);
            if (category.name == null) category.name = "";
            if (category.description == null) category.description = "";
            if (category.imageUrl == null)             category.imageUrl = "";
        }
        try {
            category.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
            category.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        } catch (Exception e) {
            Log.e(TAG, "Error parsing category timestamp from document: " + doc.getId(), e);
            category.createdAt = System.currentTimeMillis();
            category.updatedAt = System.currentTimeMillis();
        }
        return category;
    }
    
    private Order documentToOrder(DocumentSnapshot doc) {
        Order order = new Order();
        order.firebaseDocumentId = doc.getId();
        try {
            String docId = doc.getId();
            order.id = Integer.parseInt(docId);
        } catch (NumberFormatException e) {
            // If document ID is not a number, try to get from "id" field
            try {
                Long idLong = doc.getLong("id");
                order.id = idLong != null ? idLong.intValue() : 0;
            } catch (Exception e2) {
                order.id = 0;
            }
        }
        order.userFirebaseDocumentId = doc.getString("user_firebase_document_id");
        Long userId = doc.getLong("user_id");
        order.userId = userId != null ? userId.intValue() : 0;
        order.orderNumber = doc.getString("order_number");
        Double totalAmount = doc.getDouble("total_amount");
        order.totalAmount = totalAmount != null ? totalAmount : 0.0;
        order.status = doc.getString("status");
        order.paymentStatus = doc.getString("payment_status"); // UNPAID, PAID
        if (order.paymentStatus == null || order.paymentStatus.isEmpty()) {
            order.paymentStatus = "UNPAID"; // Default nếu không có trong database
        }
        Long shippingAddressId = doc.getLong("shipping_address_id");
        order.shippingAddressId = shippingAddressId != null ? shippingAddressId.intValue() : 0;
        order.paymentMethod = doc.getString("payment_method");
        order.notes = doc.getString("notes");
        // Parse timestamp (handles both Timestamp and Long)
        order.orderDate = parseTimestamp(doc, "order_date", System.currentTimeMillis());
        order.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        order.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        return order;
    }
    
    // ==================== HELPER METHODS - Convert Model to Map ====================
    
    private Map<String, Object> userToMap(UserAccount user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.id);
        map.put("username", user.username);
        map.put("email", user.email);
        map.put("password", user.password);
        map.put("role", user.role != null ? user.role.name() : "CUSTOMER");
        map.put("full_name", user.fullName);
        map.put("phone", user.phone);
        map.put("avatar", user.avatar != null ? user.avatar : "");
        map.put("created_at", toTimestamp(user.createdAt));
        map.put("updated_at", toTimestamp(user.updatedAt));
        return map;
    }
    
    private Map<String, Object> productToMap(Product product) {
        Map<String, Object> map = new HashMap<>();
        if (product.id > 0) {
            map.put("id", product.id);
        }
        map.put("name", product.name);
        map.put("description", product.description);
        map.put("price", product.price);
        map.put("image_url", product.imageUrl != null ? product.imageUrl : "");
        map.put("stock", product.stock);
        map.put("category_id", product.categoryId);
        if (product.categoryFirebaseId != null && !product.categoryFirebaseId.isEmpty()) {
            map.put("category_firebase_id", product.categoryFirebaseId);
        }
        map.put("is_active", product.isActive);
        map.put("created_at", toTimestamp(product.createdAt));
        map.put("updated_at", toTimestamp(product.updatedAt));
        return map;
    }
    
    private Map<String, Object> categoryToMap(Category category) {
        Map<String, Object> map = new HashMap<>();
        if (category.id > 0) {
            map.put("id", category.id);
        }
        map.put("name", category.name != null ? category.name : "");
        map.put("description", category.description != null ? category.description : "");
        map.put("image_url", category.imageUrl != null ? category.imageUrl : "");
        map.put("is_active", category.isActive);
        map.put("created_at", toTimestamp(category.createdAt));
        map.put("updated_at", toTimestamp(category.updatedAt));
        return map;
    }
    
    private Map<String, Object> orderToMap(Order order) {
        Map<String, Object> map = new HashMap<>();
        if (order.userFirebaseDocumentId != null && !order.userFirebaseDocumentId.isEmpty()) {
            map.put("user_firebase_document_id", order.userFirebaseDocumentId);
        }
        map.put("user_id", order.userId);
        map.put("order_number", order.orderNumber);
        map.put("total_amount", order.totalAmount);
        map.put("status", order.status);
        map.put("payment_status", order.paymentStatus != null ? order.paymentStatus : "UNPAID");
        map.put("shipping_address_id", order.shippingAddressId);
        map.put("payment_method", order.paymentMethod);
        map.put("notes", order.notes);
        map.put("order_date", toTimestamp(order.orderDate));
        map.put("updated_at", toTimestamp(order.updatedAt));
        return map;
    }
    
    private Map<String, Object> orderItemToMap(OrderItem item) {
        Map<String, Object> map = new HashMap<>();
        if (item.orderFirebaseDocumentId != null && !item.orderFirebaseDocumentId.isEmpty()) {
            map.put("order_firebase_document_id", item.orderFirebaseDocumentId);
        }
        map.put("order_id", item.orderId);
        if (item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty()) {
            map.put("product_firebase_doc_id", item.productFirebaseDocumentId);
        }
        map.put("product_id", item.productId);
        map.put("quantity", item.quantity);
        map.put("unit_price", item.unitPrice);
        map.put("total_price", item.totalPrice);
        if (item.size != null && !item.size.trim().isEmpty()) {
            map.put("size", item.size);
        }
        if (item.color != null && !item.color.trim().isEmpty()) {
            map.put("color", item.color);
        }
        map.put("created_at", toTimestamp(item.createdAt));
        return map;
    }
    
    // ==================== CALLBACK INTERFACES ====================
    
    public interface UserCallback {
        void onSuccess(UserAccount user);
        void onError(Exception e);
    }
    
    public interface UsersCallback {
        void onSuccess(List<UserAccount> users);
        void onError(Exception e);
    }
    
    public interface ProductCallback {
        void onSuccess(Product product);
        void onError(Exception e);
    }
    
    public interface ProductsCallback {
        void onSuccess(List<Product> products);
        void onError(Exception e);
    }
    
    public interface CategoriesCallback {
        void onSuccess(List<Category> categories);
        void onError(Exception e);
    }
    
    public interface CategoryCallback {
        void onSuccess(Category category);
        void onError(Exception e);
    }
    
    public interface OrdersCallback {
        void onSuccess(List<Order> orders);
        void onError(Exception e);
    }
    
    public interface StringCallback {
        void onSuccess(String result);
        void onError(Exception e);
    }
    
    public interface VoidCallback {
        void onSuccess();
        void onError(Exception e);
    }
    
    public interface RevenueCallback {
        void onSuccess(double revenue, int totalProducts);
        void onError(Exception e);
    }
    
    public interface OrderItemsCallback {
        void onSuccess(List<OrderItem> orderItems);
        void onError(Exception e);
    }
    
    private OrderItem documentToOrderItem(DocumentSnapshot doc) {
        OrderItem orderItem = new OrderItem();
        orderItem.firebaseDocumentId = doc.getId();
        orderItem.orderFirebaseDocumentId = doc.getString("order_firebase_document_id");
        String orderIdStr = doc.getString("order_id");
        try {
            orderItem.orderId = Integer.parseInt(orderIdStr);
        } catch (Exception e) {
            orderItem.orderId = 0;
        }
        Long productId = doc.getLong("product_id");
        orderItem.productId = productId != null ? productId.intValue() : 0;
        orderItem.productFirebaseDocumentId = doc.getString("product_firebase_doc_id");
        Long quantity = doc.getLong("quantity");
        orderItem.quantity = quantity != null ? quantity.intValue() : 0;
        Double unitPrice = doc.getDouble("unit_price");
        orderItem.unitPrice = unitPrice != null ? unitPrice : 0.0;
        Double totalPrice = doc.getDouble("total_price");
        orderItem.totalPrice = totalPrice != null ? totalPrice : 0.0;
        orderItem.size = doc.getString("size");
        orderItem.color = doc.getString("color");
        orderItem.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        return orderItem;
    }
    
    public void getBestSellingProducts(int limit, ProductsCallback callback) {
        db.collection(COLLECTION_ORDER_ITEMS)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Map<String, Integer> productQuantityMap = new HashMap<>();
                    Map<String, OrderItem> productOrderItemMap = new HashMap<>();
                    
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            OrderItem item = documentToOrderItem(doc);
                            String productId = item.productFirebaseDocumentId != null && !item.productFirebaseDocumentId.isEmpty()
                                ? item.productFirebaseDocumentId
                                : String.valueOf(item.productId);
                            int currentQuantity = productQuantityMap.getOrDefault(productId, 0);
                            productQuantityMap.put(productId, currentQuantity + item.quantity);
                            if (!productOrderItemMap.containsKey(productId)) {
                                productOrderItemMap.put(productId, item);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing order item: " + doc.getId(), e);
                        }
                    }
                    
                    // Sắp xếp theo quantity giảm dần
                    List<Map.Entry<String, Integer>> sortedProducts = new ArrayList<>(productQuantityMap.entrySet());
                    sortedProducts.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));
                    
                    // Lấy top N sản phẩm
                    List<String> topProductIds = new ArrayList<>();
                    int count = Math.min(limit, sortedProducts.size());
                    for (int i = 0; i < count; i++) {
                        topProductIds.add(sortedProducts.get(i).getKey());
                    }
                    
                    // Load thông tin sản phẩm
                    if (topProductIds.isEmpty()) {
                        callback.onSuccess(new ArrayList<>());
                        return;
                    }
                    
                    // Load products
                    List<Product> bestSellingProducts = new ArrayList<>();
                    final int[] loadedCount = {0};
                    
                    for (String productId : topProductIds) {
                        getProductById(productId, new ProductCallback() {
                            @Override
                            public void onSuccess(Product product) {
                                if (product != null) {
                                    bestSellingProducts.add(product);
                                }
                                loadedCount[0]++;
                                
                                // Khi đã load xong tất cả, trả về kết quả
                                if (loadedCount[0] == topProductIds.size()) {
                                    // Sắp xếp lại theo thứ tự quantity (giữ nguyên thứ tự từ sortedProducts)
                                    List<Product> sortedBestSelling = new ArrayList<>();
                                    for (String id : topProductIds) {
                                        for (Product p : bestSellingProducts) {
                                            String pId = p.firebaseDocumentId != null && !p.firebaseDocumentId.isEmpty()
                                                ? p.firebaseDocumentId
                                                : String.valueOf(p.id);
                                            if (pId.equals(id)) {
                                                sortedBestSelling.add(p);
                                                break;
                                            }
                                        }
                                    }
                                    callback.onSuccess(sortedBestSelling);
                                }
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                loadedCount[0]++;
                                if (loadedCount[0] == topProductIds.size()) {
                                    callback.onSuccess(bestSellingProducts);
                                }
                            }
                        });
                    }
                } else {
                    Log.e(TAG, "Error getting best selling products", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    // ==================== ADDRESS OPERATIONS ====================
    
    public void getAddressesByUser(String userFirebaseDocumentId, AddressesCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            Log.w(TAG, "Cannot get addresses: userFirebaseDocumentId is null or empty");
            if (callback != null) callback.onSuccess(new ArrayList<>());
            return;
        }
        Log.d(TAG, "Fetching addresses for user: " + userFirebaseDocumentId);
        db.collection(COLLECTION_ADDRESSES)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    List<Address> addresses = new ArrayList<>();
                    int userIdInt = -1;
                    try {
                        userIdInt = Integer.parseInt(userFirebaseDocumentId);
                    } catch (NumberFormatException e) {
                        Log.w(TAG, "userFirebaseDocumentId is not numeric, will try to match by userId field");
                    }
                    for (QueryDocumentSnapshot doc : task.getResult()) {
                        try {
                            Address address = documentToAddress(doc);
                            if (userIdInt > 0 && address.userId == userIdInt) {
                                addresses.add(address);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing address document: " + doc.getId(), e);
                        }
                    }
                    addresses.sort((a1, a2) -> {
                        if (a1.isDefault && !a2.isDefault) return -1;
                        if (!a1.isDefault && a2.isDefault) return 1;
                        return Long.compare(a2.createdAt, a1.createdAt);
                    });
                    
                    Log.d(TAG, "Loaded " + addresses.size() + " addresses for user: " + userFirebaseDocumentId);
                    callback.onSuccess(addresses);
                } else {
                    Log.e(TAG, "Error getting addresses by user", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getDefaultAddressByUser(String userFirebaseDocumentId, AddressCallback callback) {
        getAddressesByUser(userFirebaseDocumentId, new AddressesCallback() {
            @Override
            public void onSuccess(List<Address> addresses) {
                if (addresses != null && !addresses.isEmpty()) {
                    callback.onSuccess(addresses.get(0));
                } else {
                    callback.onSuccess(null);
                }
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    public void getAddressById(String addressId, AddressCallback callback) {
        db.collection(COLLECTION_ADDRESSES)
            .document(addressId)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                    DocumentSnapshot doc = task.getResult();
                    Address address = documentToAddress(doc);
                    callback.onSuccess(address);
                } else {
                    try {
                        int addressIdInt = Integer.parseInt(addressId);
                        db.collection(COLLECTION_ADDRESSES)
                            .whereEqualTo("id", addressIdInt)
                            .get()
                            .addOnCompleteListener(task2 -> {
                                if (task2.isSuccessful() && !task2.getResult().isEmpty()) {
                                    DocumentSnapshot doc = task2.getResult().getDocuments().get(0);
                                    Address address = documentToAddress(doc);
                                    callback.onSuccess(address);
                                } else {
                                    callback.onSuccess(null);
                                }
                            });
                    } catch (NumberFormatException e) {
                        callback.onSuccess(null);
                    }
                }
            });
    }
    
    public void updateAddress(String addressId, Address address, VoidCallback callback) {
        Map<String, Object> addressMap = addressToMap(address);
        addressMap.put("updated_at", getCurrentTimestamp());
        db.collection(COLLECTION_ADDRESSES)
            .document(addressId)
            .update(addressMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Address updated successfully");
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                try {
                    int addressIdInt = Integer.parseInt(addressId);
                    db.collection(COLLECTION_ADDRESSES)
                        .whereEqualTo("id", addressIdInt)
                        .get()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful() && !task.getResult().isEmpty()) {
                                DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                                String docId = doc.getId();
                                Log.d(TAG, "Found address by id field, using document ID: " + docId);
                                db.collection(COLLECTION_ADDRESSES)
                                    .document(docId)
                                    .update(addressMap)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "Address updated successfully with document ID: " + docId);
                                        callback.onSuccess();
                                    })
                                    .addOnFailureListener(e2 -> {
                                        Log.e(TAG, "Error updating address with document ID: " + docId, e2);
                                        callback.onError(e2);
                                    });
                            } else {
                                Log.e(TAG, "Address not found with id: " + addressId);
                                callback.onError(new Exception("Không tìm thấy địa chỉ"));
                            }
                        });
                } catch (NumberFormatException ex) {
                    Log.e(TAG, "Error updating address", e);
                    callback.onError(e);
                }
            });
    }
    
    public void insertAddress(int userId, Address address, StringCallback callback) {
        address.userId = userId;
        address.isDefault = false;
        long currentTime = System.currentTimeMillis();
        address.createdAt = currentTime;
        address.updatedAt = currentTime;
        address.id = (int) (currentTime / 1000);
        
        Map<String, Object> addressMap = addressToMap(address);
        
        db.collection(COLLECTION_ADDRESSES)
            .add(addressMap)
            .addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Address created successfully with ID: " + documentReference.getId());
                callback.onSuccess(documentReference.getId());
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error creating address", e);
                callback.onError(e);
            });
    }
    
    public void createOrUpdateDefaultAddress(int userId, Address address, VoidCallback callback) {
        getAddressesByUser(String.valueOf(userId), new AddressesCallback() {
            @Override
            public void onSuccess(List<Address> addresses) {
                Address defaultAddress = null;
                for (Address addr : addresses) {
                    if (addr.isDefault) {
                        defaultAddress = addr;
                        break;
                    }
                }
                if (defaultAddress != null) {
                    address.id = defaultAddress.id;
                    address.firebaseDocumentId = defaultAddress.firebaseDocumentId;
                    address.userId = userId;
                    address.isDefault = true;
                    String addressId = (defaultAddress.firebaseDocumentId != null && !defaultAddress.firebaseDocumentId.isEmpty())
                        ? defaultAddress.firebaseDocumentId
                        : String.valueOf(defaultAddress.id);
                    updateAddress(addressId, address, callback);
                } else {
                    WriteBatch batch = db.batch();
                    for (Address addr : addresses) {
                        if (addr.isDefault && addr.firebaseDocumentId != null) {
                            DocumentReference addrRef = db.collection(COLLECTION_ADDRESSES).document(addr.firebaseDocumentId);
                            batch.update(addrRef, "is_default", 0);
                        }
                    }
                    
                    address.userId = userId;
                    address.isDefault = true;
                    long currentTime = System.currentTimeMillis();
                    address.createdAt = currentTime;
                    address.updatedAt = currentTime;
                    // Generate ID từ timestamp (lấy timestamp theo giây để vừa với int)
                    address.id = (int) (currentTime / 1000);
                    
                    Map<String, Object> addressMap = addressToMap(address);
                    
                    DocumentReference newAddressRef = db.collection(COLLECTION_ADDRESSES).document();
                    batch.set(newAddressRef, addressMap);
                    
                    batch.commit()
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Address created successfully with ID: " + newAddressRef.getId());
                            callback.onSuccess();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error creating address", e);
                            callback.onError(e);
                        });
                }
            }
            
            @Override
            public void onError(Exception e) {
                // If error getting addresses, create new one
                // Note: We can't check for existing default addresses, so we'll create new one
                // In production, you might want to handle this differently
                address.userId = userId;
                address.isDefault = true;
                long currentTime = System.currentTimeMillis();
                address.createdAt = currentTime;
                address.updatedAt = currentTime;
                // Generate ID từ timestamp (lấy timestamp theo giây để vừa với int)
                address.id = (int) (currentTime / 1000);
                
                Map<String, Object> addressMap = addressToMap(address);
                
                db.collection(COLLECTION_ADDRESSES)
                    .add(addressMap)
                    .addOnSuccessListener(documentReference -> {
                        Log.d(TAG, "Address created successfully with ID: " + documentReference.getId());
                        callback.onSuccess();
                    })
                    .addOnFailureListener(e2 -> {
                        Log.e(TAG, "Error creating address", e2);
                        callback.onError(e2);
                    });
            }
        });
    }
    
    public interface AddressCallback {
        void onSuccess(Address address);
        void onError(Exception e);
    }
    
    public interface AddressesCallback {
        void onSuccess(List<Address> addresses);
        void onError(Exception e);
    }
    
    private Address documentToAddress(DocumentSnapshot doc) {
        Address address = new Address();
        address.firebaseDocumentId = doc.getId();
        try {
            String docId = doc.getId();
            address.id = Integer.parseInt(docId);
        } catch (NumberFormatException e) {
            try {
                Long idLong = doc.getLong("id");
                address.id = idLong != null ? idLong.intValue() : 0;
            } catch (Exception e2) {
                address.id = 0;
            }
        }
        
        Long userId = doc.getLong("user_id");
        address.userId = userId != null ? userId.intValue() : 0;
        address.fullName = doc.getString("full_name");
        address.phone = doc.getString("phone");
        address.address = doc.getString("address");
        address.city = doc.getString("city");
        address.district = doc.getString("district");
        address.ward = doc.getString("ward");
        address.postalCode = doc.getString("postal_code");
        
        Long isDefault = doc.getLong("is_default");
        address.isDefault = (isDefault != null && isDefault == 1);
        address.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        address.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        
        return address;
    }
    
    private Map<String, Object> addressToMap(Address address) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", address.id);
        map.put("user_id", address.userId);
        map.put("full_name", address.fullName != null ? address.fullName : "");
        map.put("phone", address.phone != null ? address.phone : "");
        map.put("address", address.address != null ? address.address : "");
        map.put("city", address.city != null ? address.city : "");
        map.put("district", address.district != null ? address.district : "");
        map.put("ward", address.ward != null ? address.ward : "");
        map.put("postal_code", address.postalCode != null ? address.postalCode : "");
        map.put("is_default", address.isDefault ? 1 : 0);
        map.put("created_at", toTimestamp(address.createdAt));
        map.put("updated_at", toTimestamp(address.updatedAt));
        return map;
    }
    
    // ==================== REVIEW OPERATIONS ====================
    
    public void createReview(Review review, VoidCallback callback) {
        long currentTime = System.currentTimeMillis();
        review.createdAt = currentTime;
        review.updatedAt = currentTime;
        
        Map<String, Object> reviewMap = reviewToMap(review);
        
        db.collection(COLLECTION_REVIEWS)
            .add(reviewMap)
            .addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Review created successfully with ID: " + documentReference.getId());
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error creating review", e);
                callback.onError(e);
            });
    }
    
    private Map<String, Object> reviewToMap(Review review) {
        Map<String, Object> map = new HashMap<>();
        if (review.userFirebaseDocumentId != null && !review.userFirebaseDocumentId.isEmpty()) {
            map.put("user_firebase_document_id", review.userFirebaseDocumentId);
        }
        if (review.productFirebaseDocumentId != null && !review.productFirebaseDocumentId.isEmpty()) {
            map.put("product_firebase_doc_id", review.productFirebaseDocumentId);
        }
        if (review.orderFirebaseDocumentId != null && !review.orderFirebaseDocumentId.isEmpty()) {
            map.put("order_firebase_document_id", review.orderFirebaseDocumentId);
        }
        map.put("rating", review.rating);
        map.put("comment", review.comment != null ? review.comment : "");
        map.put("image_url", review.imageUrl != null ? review.imageUrl : "");
        map.put("is_verified", review.isVerified);
        map.put("created_at", toTimestamp(review.createdAt));
        map.put("updated_at", toTimestamp(review.updatedAt));
        return map;
    }
    
    public void getReviewByUserAndProductAndOrder(String userFirebaseDocumentId, String productFirebaseDocumentId, String orderFirebaseDocumentId, ReviewCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("user_firebase_document_id", userFirebaseDocumentId)
            .whereEqualTo("product_firebase_doc_id", productFirebaseDocumentId)
            .whereEqualTo("order_firebase_document_id", orderFirebaseDocumentId)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    QuerySnapshot snapshot = task.getResult();
                    if (!snapshot.isEmpty()) {
                        DocumentSnapshot doc = snapshot.getDocuments().get(0);
                        Review review = documentToReview(doc);
                        review.firebaseDocumentId = doc.getId();
                        callback.onSuccess(review);
                    } else {
                        callback.onSuccess(null);
                    }
                } else {
                    Log.e(TAG, "Error getting review", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void updateReview(String reviewId, Review review, VoidCallback callback) {
        review.updatedAt = System.currentTimeMillis();
        Map<String, Object> reviewMap = reviewToMap(review);
        reviewMap.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .update(reviewMap)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Review updated successfully: " + reviewId);
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating review", e);
                callback.onError(e);
            });
    }
    
    public void deleteReview(String reviewId, VoidCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .delete()
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Review deleted successfully: " + reviewId);
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error deleting review", e);
                callback.onError(e);
            });
    }
    
    private Review documentToReview(DocumentSnapshot doc) {
        Review review = new Review();
        review.firebaseDocumentId = doc.getId();
        review.userFirebaseDocumentId = doc.getString("user_firebase_document_id");
        review.productFirebaseDocumentId = doc.getString("product_firebase_doc_id");
        review.orderFirebaseDocumentId = doc.getString("order_firebase_document_id");
        Long rating = doc.getLong("rating");
        review.rating = rating != null ? rating.intValue() : 0;
        
        review.comment = doc.getString("comment");
        review.imageUrl = doc.getString("image_url");
        Boolean isVerifiedBool = doc.getBoolean("is_verified");
        if (isVerifiedBool != null) {
            review.isVerified = isVerifiedBool;
        } else {
            Long isVerifiedLong = doc.getLong("is_verified");
            review.isVerified = isVerifiedLong != null && isVerifiedLong == 1;
        }
        
        review.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        review.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        
        return review;
    }
    
    public interface ReviewCallback {
        void onSuccess(Review review);
        void onError(Exception e);
    }
    
    public interface ReviewsCallback {
        void onSuccess(List<Review> reviews);
        void onError(Exception e);
    }
    
    public void getReviewsByProduct(String productFirebaseDocumentId, ReviewsCallback callback) {
        if (productFirebaseDocumentId == null || productFirebaseDocumentId.isEmpty()) {
            callback.onError(new IllegalArgumentException("Product Firebase document ID cannot be null or empty"));
            return;
        }
        
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("product_firebase_doc_id", productFirebaseDocumentId)
            .orderBy("created_at", Query.Direction.DESCENDING)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    List<Review> reviews = new ArrayList<>();
                    QuerySnapshot snapshot = task.getResult();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        try {
                            Review review = documentToReview(doc);
                            review.firebaseDocumentId = doc.getId();
                            reviews.add(review);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing review document: " + doc.getId(), e);
                        }
                    }
                    callback.onSuccess(reviews);
                } else {
                    Log.e(TAG, "Error getting reviews by product", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    
    public void getSoldQuantityByProduct(String productFirebaseDocumentId, IntegerCallback callback) {
        if (productFirebaseDocumentId == null || productFirebaseDocumentId.isEmpty()) {
            callback.onSuccess(0);
            return;
        }
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("status", "DELIVERED")
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    QuerySnapshot ordersSnapshot = task.getResult();
                    final int[] totalSold = {0};
                    final int[] processedOrders = {0};
                    final int totalOrders = ordersSnapshot.size();
                    
                    if (totalOrders == 0) {
                        callback.onSuccess(0);
                        return;
                    }
                    
                    for (DocumentSnapshot orderDoc : ordersSnapshot.getDocuments()) {
                        String orderId = orderDoc.getId();
                        
                        // Lấy order items của đơn hàng này
                        db.collection(COLLECTION_ORDER_ITEMS)
                            .whereEqualTo("order_id", orderId)
                            .get()
                            .addOnCompleteListener(itemsTask -> {
                                if (itemsTask.isSuccessful() && itemsTask.getResult() != null) {
                                    QuerySnapshot itemsSnapshot = itemsTask.getResult();
                                    for (DocumentSnapshot itemDoc : itemsSnapshot.getDocuments()) {
                                        String itemProductFirebaseDocId = itemDoc.getString("product_firebase_doc_id");
                                        if (productFirebaseDocumentId.equals(itemProductFirebaseDocId)) {
                                            Long quantity = itemDoc.getLong("quantity");
                                            if (quantity != null) {
                                                totalSold[0] += quantity.intValue();
                                            }
                                        }
                                    }
                                }
                                
                                processedOrders[0]++;
                                if (processedOrders[0] == totalOrders) {
                                    callback.onSuccess(totalSold[0]);
                                }
                            });
                    }
                } else {
                    Log.e(TAG, "Error getting delivered orders", task.getException());
                    callback.onSuccess(0); // Return 0 on error
                }
            });
    }
    
    // ==================== ORDER STATUS UPDATE ====================
    

    public void updateOrderStatus(String orderId, String newStatus, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Order status updated successfully: " + orderId + " -> " + newStatus);
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating order status", e);
                callback.onError(e);
            });
    }
    

    public void updatePaymentStatus(String orderId, String paymentStatus, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("payment_status", paymentStatus);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Payment status updated successfully: " + orderId + " -> " + paymentStatus);
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error updating payment status", e);
                callback.onError(e);
            });
    }

    public void deleteOrderIfPending(String orderId, VoidCallback callback) {
        // Kiểm tra trạng thái đơn hàng trước khi xóa
        getOrderById(orderId, new OrderCallback() {
            @Override
            public void onSuccess(Order order) {
                // Chỉ xóa nếu đơn hàng chưa thanh toán và chưa được xử lý
                if (order != null && 
                    "UNPAID".equals(order.paymentStatus) && 
                    "PENDING".equals(order.status)) {
                    
                    // Xóa order items trước
                    db.collection(COLLECTION_ORDER_ITEMS)
                        .whereEqualTo("order_firebase_document_id", orderId)
                        .get()
                        .addOnCompleteListener(itemsTask -> {
                            WriteBatch batch = db.batch();
                            
                            // Xóa tất cả order items
                            if (itemsTask.isSuccessful() && itemsTask.getResult() != null) {
                                for (QueryDocumentSnapshot itemDoc : itemsTask.getResult()) {
                                    batch.delete(itemDoc.getReference());
                                }
                            }
                            
                            // Xóa order
                            DocumentReference orderRef = db.collection(COLLECTION_ORDERS).document(orderId);
                            batch.delete(orderRef);
                            
                            // Commit batch
                            batch.commit()
                                .addOnSuccessListener(aVoid -> {
                                    Log.d(TAG, "Order and order items deleted successfully: " + orderId);
                                    callback.onSuccess();
                                })
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Error deleting order", e);
                                    callback.onError(e);
                                });
                        });
                } else {
                    // Đơn hàng đã được thanh toán hoặc đã xử lý, không xóa
                    Log.d(TAG, "Order cannot be deleted - already paid or processed: " + orderId);
                    callback.onSuccess(); // Vẫn trả về success vì không cần xóa
                }
            }
            
            @Override
            public void onError(Exception e) {
                // Nếu đơn hàng không tồn tại, coi như đã xóa thành công
                if (e != null && e.getMessage() != null && e.getMessage().contains("Order not found")) {
                    Log.d(TAG, "Order not found, considering it as already deleted: " + orderId);
                    callback.onSuccess(); // Trả về success vì mục đích là đảm bảo đơn hàng không tồn tại
                } else {
                    // Lỗi khác, log và trả về error
                    Log.e(TAG, "Error checking order status before delete", e);
                    callback.onError(e);
                }
            }
        });
    }
    

    public com.google.firebase.firestore.ListenerRegistration listenToOrderStatus(
            String orderId, 
            OrderStatusListener callback) {
        
        return db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .addSnapshotListener((snapshot, error) -> {
                if (error != null) {
                    Log.e(TAG, "Error listening to order status", error);
                    callback.onError(error);
                    return;
                }
                
                if (snapshot != null && snapshot.exists()) {
                    try {
                        Order order = documentToOrder(snapshot);
                        if (order != null) {
                            order.firebaseDocumentId = snapshot.getId();
                            try {
                                order.id = Integer.parseInt(snapshot.getId());
                            } catch (NumberFormatException e) {
                                order.id = 0;
                            }
                            callback.onStatusChanged(order);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing order from snapshot", e);
                        callback.onError(e);
                    }
                } else {
                    callback.onError(new Exception("Order not found"));
                }
            });
    }
    
    /**
     * Interface để lắng nghe thay đổi trạng thái đơn hàng
     */
    public interface OrderStatusListener {
        /**
         * Được gọi khi trạng thái đơn hàng thay đổi
         */
        void onStatusChanged(Order order);
        
        /**
         * Được gọi khi có lỗi
         */
        void onError(Exception e);
    }
    
    // ==================== NOTIFICATION OPERATIONS ====================
    
    /**
     * Interface callback cho danh sách notifications
     */
    public interface NotificationsCallback {
        /**
         * Được gọi khi lấy danh sách notifications thành công
         */
        void onSuccess(List<Notification> notifications);
        
        /**
         * Được gọi khi có lỗi
         */
        void onError(Exception e);
    }
    

    public void createNotification(Notification notification, VoidCallback callback) {
        if (notification == null) {
            callback.onError(new IllegalArgumentException("Notification cannot be null"));
            return;
        }
        
        // Set timestamps
        long currentTime = System.currentTimeMillis();
        notification.createdAt = currentTime;
        notification.updatedAt = currentTime;
        
        Map<String, Object> notificationMap = notificationToMap(notification);
        
        db.collection(COLLECTION_NOTIFICATIONS)
            .add(notificationMap)
            .addOnSuccessListener(documentReference -> {
                Log.d(TAG, "Notification created successfully with ID: " + documentReference.getId());
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error creating notification", e);
                callback.onError(e);
            });
    }
    

    public void getNotificationsByUser(String userFirebaseDocumentId, NotificationsCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            // Fallback: try with user_id (legacy)
            callback.onError(new IllegalArgumentException("User Firebase document ID cannot be null or empty"));
            return;
        }
        
        // Query by user_firebase_document_id (primary)
        db.collection(COLLECTION_NOTIFICATIONS)
            .whereEqualTo("user_firebase_document_id", userFirebaseDocumentId)
            .orderBy("created_at", Query.Direction.DESCENDING)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    List<Notification> notifications = new ArrayList<>();
                    QuerySnapshot snapshot = task.getResult();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        try {
                            Notification notification = documentToNotification(doc);
                            notification.firebaseDocumentId = doc.getId();
                            notifications.add(notification);
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing notification document: " + doc.getId(), e);
                        }
                    }
                    callback.onSuccess(notifications);
                } else {
                    Log.e(TAG, "Error getting notifications by user", task.getException());
                    callback.onError(task.getException());
                }
            });
    }
    

    public void markNotificationAsRead(String notificationId, VoidCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("is_read", true);
        updates.put("updated_at", getCurrentTimestamp());
        
        db.collection(COLLECTION_NOTIFICATIONS)
            .document(notificationId)
            .update(updates)
            .addOnSuccessListener(aVoid -> {
                Log.d(TAG, "Notification marked as read: " + notificationId);
                callback.onSuccess();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error marking notification as read", e);
                callback.onError(e);
            });
    }
    

    public void markAllNotificationsAsRead(String userFirebaseDocumentId, VoidCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            callback.onError(new IllegalArgumentException("User Firebase document ID cannot be null or empty"));
            return;
        }
        
        db.collection(COLLECTION_NOTIFICATIONS)
            .whereEqualTo("user_firebase_document_id", userFirebaseDocumentId)
            .whereEqualTo("is_read", false)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    WriteBatch batch = db.batch();
                    QuerySnapshot snapshot = task.getResult();
                    int count = snapshot.size();
                    
                    if (count == 0) {
                        callback.onSuccess();
                        return;
                    }
                    
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("is_read", true);
                        updates.put("updated_at", getCurrentTimestamp());
                        batch.update(doc.getReference(), updates);
                    }
                    
                    batch.commit()
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Marked " + count + " notifications as read");
                            callback.onSuccess();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error marking all notifications as read", e);
                            callback.onError(e);
                        });
                } else {
                    Log.e(TAG, "Error getting unread notifications", task.getException());
                    callback.onError(task.getException());
                }
            });
    }

    public void getUnreadNotificationCount(String userFirebaseDocumentId, IntegerCallback callback) {
        if (userFirebaseDocumentId == null || userFirebaseDocumentId.isEmpty()) {
            callback.onSuccess(0);
            return;
        }
        
        db.collection(COLLECTION_NOTIFICATIONS)
            .whereEqualTo("user_firebase_document_id", userFirebaseDocumentId)
            .whereEqualTo("is_read", false)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    int count = task.getResult().size();
                    callback.onSuccess(count);
                } else {
                    Log.e(TAG, "Error getting unread notification count", task.getException());
                    callback.onSuccess(0); // Return 0 on error
                }
            });
    }
    
    /**
     * Convert Notification object to Map for Firebase
     */
    private Map<String, Object> notificationToMap(Notification notification) {
        Map<String, Object> map = new HashMap<>();
        
        // Use Firebase document IDs (primary)
        if (notification.userFirebaseDocumentId != null && !notification.userFirebaseDocumentId.isEmpty()) {
            map.put("user_firebase_document_id", notification.userFirebaseDocumentId);
        }
        // Legacy field
        if (notification.userId > 0) {
            map.put("user_id", notification.userId);
        }
        
        map.put("title", notification.title != null ? notification.title : "");
        map.put("message", notification.message != null ? notification.message : "");
        map.put("type", notification.type != null ? notification.type : "");
        map.put("is_read", notification.isRead);
        map.put("created_at", toTimestamp(notification.createdAt));
        map.put("updated_at", toTimestamp(notification.updatedAt));
        
        return map;
    }
    
    /**
     * Convert Firestore document to Notification object
     */
    private Notification documentToNotification(DocumentSnapshot doc) {
        Notification notification = new Notification();
        notification.firebaseDocumentId = doc.getId();
        
        // Get Firebase document ID (primary)
        notification.userFirebaseDocumentId = doc.getString("user_firebase_document_id");
        
        // Legacy field
        Long userId = doc.getLong("user_id");
        notification.userId = userId != null ? userId.intValue() : 0;
        
        notification.title = doc.getString("title");
        notification.message = doc.getString("message");
        notification.type = doc.getString("type");
        
        // is_read can be boolean or number in Firebase
        Boolean isReadBool = doc.getBoolean("is_read");
        if (isReadBool != null) {
            notification.isRead = isReadBool;
        } else {
            // Fallback: try as number (for legacy data)
            Long isReadLong = doc.getLong("is_read");
            notification.isRead = isReadLong != null && isReadLong == 1;
        }
        
        notification.createdAt = parseTimestamp(doc, "created_at", System.currentTimeMillis());
        notification.updatedAt = parseTimestamp(doc, "updated_at", System.currentTimeMillis());
        
        return notification;
    }
    
    // ==================== PASSWORD RESET TOKEN METHODS ====================
    

    public void createPasswordResetToken(String userFirebaseDocumentId, String email, int expiryHours, TokenCallback callback) {
        try {
            // Tạo token ngẫu nhiên
            String token = java.util.UUID.randomUUID().toString().replace("-", "");
            
            // Tính thời gian hết hạn
            Date expiresAt = new Date(System.currentTimeMillis() + (expiryHours * 60 * 60 * 1000L));
            
            // Tạo object token
            PasswordResetToken resetToken = new PasswordResetToken(token, userFirebaseDocumentId, email, expiresAt);
            
            // Lưu vào Firestore
            Map<String, Object> tokenMap = passwordResetTokenToMap(resetToken);
            
            db.collection(COLLECTION_PASSWORD_RESET_TOKENS)
                .add(tokenMap)
                .addOnSuccessListener(documentReference -> {
                    resetToken.firebaseDocumentId = documentReference.getId();
                    Log.d(TAG, "Password reset token created: " + token);
                    callback.onSuccess(resetToken);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error creating password reset token", e);
                    callback.onError(e);
                });
        } catch (Exception e) {
            Log.e(TAG, "Error creating password reset token", e);
            callback.onError(e);
        }
    }
    

    public void verifyPasswordResetToken(String token, TokenCallback callback) {
        db.collection(COLLECTION_PASSWORD_RESET_TOKENS)
            .whereEqualTo("token", token)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && !task.getResult().isEmpty()) {
                    DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                    PasswordResetToken resetToken = documentToPasswordResetToken(doc);
                    
                    if (resetToken.isValid()) {
                        callback.onSuccess(resetToken);
                    } else {
                        Log.w(TAG, "Token is expired or already used: " + token);
                        callback.onSuccess(null); // Token không hợp lệ
                    }
                } else {
                    Log.w(TAG, "Token not found: " + token);
                    callback.onSuccess(null); // Token không tồn tại
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error verifying password reset token", e);
                callback.onError(e);
            });
    }
    

    public void markPasswordResetTokenAsUsed(String token, VoidCallback callback) {
        db.collection(COLLECTION_PASSWORD_RESET_TOKENS)
            .whereEqualTo("token", token)
            .limit(1)
            .get()
            .addOnCompleteListener(task -> {
                if (task.isSuccessful() && !task.getResult().isEmpty()) {
                    String docId = task.getResult().getDocuments().get(0).getId();
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("used", true);
                    updates.put("updated_at", getCurrentTimestamp());
                    
                    db.collection(COLLECTION_PASSWORD_RESET_TOKENS)
                        .document(docId)
                        .update(updates)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Token marked as used: " + token);
                            callback.onSuccess();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error marking token as used", e);
                            callback.onError(e);
                        });
                } else {
                    Log.w(TAG, "Token not found for marking as used: " + token);
                    callback.onSuccess(); // Không tìm thấy nhưng vẫn coi là thành công
                }
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Error finding token to mark as used", e);
                callback.onError(e);
            });
    }
    

    public void updatePasswordByToken(String token, String newPassword, VoidCallback callback) {
        // Bước 1: Verify token
        verifyPasswordResetToken(token, new TokenCallback() {
            @Override
            public void onSuccess(PasswordResetToken resetToken) {
                if (resetToken == null || !resetToken.isValid()) {
                    callback.onError(new Exception("Token không hợp lệ hoặc đã hết hạn"));
                    return;
                }
                
                // Bước 2: Cập nhật mật khẩu trong collection users
                Map<String, Object> updates = new HashMap<>();
                updates.put("password", newPassword);
                updates.put("updated_at", getCurrentTimestamp());
                
                db.collection(COLLECTION_USERS)
                    .document(resetToken.userFirebaseDocumentId)
                    .update(updates)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "Password updated for user: " + resetToken.userFirebaseDocumentId);
                        
                        // Bước 3: Đánh dấu token đã sử dụng
                        markPasswordResetTokenAsUsed(token, new VoidCallback() {
                            @Override
                            public void onSuccess() {
                                callback.onSuccess();
                            }
                            
                            @Override
                            public void onError(Exception e) {
                                // Mật khẩu đã được cập nhật, chỉ log lỗi đánh dấu token
                                Log.e(TAG, "Password updated but failed to mark token as used", e);
                                callback.onSuccess(); // Vẫn coi là thành công
                            }
                        });
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error updating password", e);
                        callback.onError(e);
                    });
            }
            
            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
    
    /**
     * Convert PasswordResetToken object to Map for Firebase
     */
    private Map<String, Object> passwordResetTokenToMap(PasswordResetToken token) {
        Map<String, Object> map = new HashMap<>();
        map.put("token", token.token);
        map.put("user_firebase_document_id", token.userFirebaseDocumentId);
        map.put("email", token.email);
        map.put("created_at", token.createdAt); // Firestore tự động convert Date thành Timestamp
        map.put("expires_at", token.expiresAt); // Firestore tự động convert Date thành Timestamp
        map.put("used", token.used);
        return map;
    }
    
    /**
     * Convert Firestore document to PasswordResetToken object
     */
    private PasswordResetToken documentToPasswordResetToken(DocumentSnapshot doc) {
        PasswordResetToken token = new PasswordResetToken();
        token.firebaseDocumentId = doc.getId();
        token.token = doc.getString("token");
        token.userFirebaseDocumentId = doc.getString("user_firebase_document_id");
        token.email = doc.getString("email");
        token.createdAt = new Date(parseTimestamp(doc, "created_at", System.currentTimeMillis()));
        token.expiresAt = new Date(parseTimestamp(doc, "expires_at", System.currentTimeMillis()));
        
        Boolean usedBool = doc.getBoolean("used");
        token.used = usedBool != null ? usedBool : false;
        
        return token;
    }
    

    public interface TokenCallback {

        void onSuccess(PasswordResetToken token);
        void onError(Exception e);
    }
}

