package com.example.ministore.utils;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CurrencyFormat {
    
    private static final Locale VIETNAM_LOCALE = new Locale("vi", "VN");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(VIETNAM_LOCALE);
    
    public static String format(double amount) {
        return CURRENCY_FORMAT.format(amount);
    }
    
    public static String format(double amount, String currencySymbol) {
        NumberFormat format = NumberFormat.getInstance(VIETNAM_LOCALE);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(0);
        return format.format(amount) + " " + currencySymbol;
    }
    
    public static String formatNumber(double number) {
        NumberFormat format = NumberFormat.getInstance(VIETNAM_LOCALE);
        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(0);
        return format.format(number);
    }
    
    public static double parse(String currencyString) {
        try {
            String cleanString = currencyString.replaceAll("[^0-9.,]", "");
            cleanString = cleanString.replace(",", ".");
            return Double.parseDouble(cleanString);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
    
    public static String formatDate(long timestamp) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", VIETNAM_LOCALE);
            return sdf.format(new Date(timestamp));
        } catch (Exception e) {
            return "N/A";
        }
    }
}
