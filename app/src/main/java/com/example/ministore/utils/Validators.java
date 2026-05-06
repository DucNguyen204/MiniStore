package com.example.ministore.utils;

import android.util.Patterns;

public class Validators {
    
    public static boolean isValidEmail(String email) {
        return email != null && !email.trim().isEmpty() && 
               Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
    
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }
    
    public static boolean isValidUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        return username.matches("^[a-zA-Z0-9]{3,20}$");
    }
    
    public static boolean isValidPhoneNumber(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        String cleanPhone = phone.replaceAll("[\\s\\+\\-]", "");
        return cleanPhone.matches("^0[0-9]{9}$");
    }
    
    public static boolean isValidFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return false;
        }
        String[] words = fullName.trim().split("\\s+");
        return words.length >= 2;
    }
    
    public static boolean isValidPrice(double price) {
        return price > 0;
    }
    
    public static boolean isValidQuantity(int quantity) {
        return quantity > 0;
    }
    
    public static boolean isValidAddress(String address) {
        return address != null && address.trim().length() >= 10;
    }
    
    public static boolean isValidRating(int rating) {
        return rating >= 1 && rating <= 5;
    }
    
    public static String cleanString(String input) {
        if (input == null) {
            return "";
        }
        return input.trim();
    }
}
