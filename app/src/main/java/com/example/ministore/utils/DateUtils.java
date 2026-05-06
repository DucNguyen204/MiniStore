package com.example.ministore.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DateUtils {
    
    private static final Locale VIETNAM_LOCALE = new Locale("vi", "VN");
    
    public static final String FORMAT_FULL_DATE = "dd/MM/yyyy HH:mm";
    public static final String FORMAT_DATE_ONLY = "dd/MM/yyyy";
    public static final String FORMAT_TIME_ONLY = "HH:mm";
    public static final String FORMAT_DISPLAY = "dd MMM yyyy, HH:mm";
    
    public static String formatDate(long timestamp, String pattern) {
        Date date = new Date(timestamp);
        SimpleDateFormat formatter = new SimpleDateFormat(pattern, VIETNAM_LOCALE);
        return formatter.format(date);
    }
    
    public static String formatDisplayDate(long timestamp) {
        return formatDate(timestamp, FORMAT_DISPLAY);
    }
    
    public static String formatFullDate(long timestamp) {
        return formatDate(timestamp, FORMAT_FULL_DATE);
    }
    
    public static String formatDateOnly(long timestamp) {
        return formatDate(timestamp, FORMAT_DATE_ONLY);
    }
    
    public static String formatTimeOnly(long timestamp) {
        return formatDate(timestamp, FORMAT_TIME_ONLY);
    }
    
    public static long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }
    
    public static String getTimeAgo(long timestamp) {
        long now = getCurrentTimestamp();
        long diff = now - timestamp;
        
        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        long weeks = days / 7;
        long months = days / 30;
        long years = days / 365;
        
        if (years > 0) {
            return years + " năm trước";
        } else if (months > 0) {
            return months + " tháng trước";
        } else if (weeks > 0) {
            return weeks + " tuần trước";
        } else if (days > 0) {
            return days + " ngày trước";
        } else if (hours > 0) {
            return hours + " giờ trước";
        } else if (minutes > 0) {
            return minutes + " phút trước";
        } else {
            return "Vừa xong";
        }
    }
    
    public static boolean isToday(long timestamp) {
        long now = getCurrentTimestamp();
        String today = formatDateOnly(now);
        String targetDate = formatDateOnly(timestamp);
        return today.equals(targetDate);
    }
    
    public static boolean isYesterday(long timestamp) {
        long yesterday = getCurrentTimestamp() - (24 * 60 * 60 * 1000);
        String yesterdayStr = formatDateOnly(yesterday);
        String targetDate = formatDateOnly(timestamp);
        return yesterdayStr.equals(targetDate);
    }
}
