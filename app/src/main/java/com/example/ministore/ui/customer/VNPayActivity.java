package com.example.ministore.ui.customer;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.example.ministore.R;
import com.example.ministore.utils.VNPayHelper;

public class VNPayActivity extends AppCompatActivity {
    
    private static final String TAG = "VNPayActivity";
    
    private WebView webView;
    private ProgressBar progressBar;
    private Toolbar toolbar;
    
    private String paymentUrl;
    private String orderId;
    private String orderNumber;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vnpay);
        paymentUrl = getIntent().getStringExtra("payment_url");
        orderId = getIntent().getStringExtra("order_id");
        orderNumber = getIntent().getStringExtra("order_number");
        
        if (paymentUrl == null || paymentUrl.isEmpty()) {
            Log.e(TAG, "Payment URL is null or empty");
            Toast.makeText(this, "Lỗi: Không có URL thanh toán", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        initViews();
        setupWebView();
        setupBackPressHandler();
        loadPaymentUrl();
    }
    
    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        webView = findViewById(R.id.webview);
        progressBar = findViewById(R.id.progress_bar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Thanh toán VNPay");
        }
        toolbar.setNavigationOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }
    
    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                Log.d(TAG, "Loading URL: " + url);
                if (isPaymentCallback(url)) {
                    handlePaymentCallback(url);
                    return true;
                }
                if (url.contains("vnp_ResponseCode") || url.contains("vnp_TxnRef")) {
                    handlePaymentResult(url);
                    return true;
                }
                return false;
            }
            
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE);
            }
            
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
            }
        });
    }
    
    private void loadPaymentUrl() {
        Log.d(TAG, "Loading payment URL: " + paymentUrl);
        webView.loadUrl(paymentUrl);
    }
    
    private boolean isPaymentCallback(String url) {
        return url.startsWith(VNPayHelper.RETURN_URL_SCHEME) ||
               url.contains("vnp_ResponseCode") ||
               url.contains("vnp_TxnRef");
    }
    
    private void handlePaymentCallback(String callbackUrl) {
        Log.d(TAG, "Payment callback received: " + callbackUrl);
        VNPayHelper.PaymentResult result = VNPayHelper.parsePaymentResult(callbackUrl);
        
        if (result == null) {
            Log.e(TAG, "Failed to parse payment result");
            Toast.makeText(this, "Lỗi khi xử lý kết quả thanh toán", Toast.LENGTH_SHORT).show();
            setResult(RESULT_CANCELED);
            finish();
            return;
        }
        Intent resultIntent = new Intent();
        resultIntent.putExtra("order_id", orderId);
        resultIntent.putExtra("order_number", orderNumber);
        resultIntent.putExtra("transaction_id", result.transactionId);
        resultIntent.putExtra("txn_ref", result.orderId != null ? result.orderId : null);
        resultIntent.putExtra("response_code", result.responseCode);
        resultIntent.putExtra("amount", result.amount);
        resultIntent.putExtra("is_success", result.isSuccess);
        resultIntent.putExtra("message", result.getUserMessage());
        
        if (result.isSuccess) {
            setResult(RESULT_OK, resultIntent);
            Toast.makeText(this, result.getUserMessage(), Toast.LENGTH_SHORT).show();
        } else {
            setResult(RESULT_CANCELED, resultIntent);
            Toast.makeText(this, result.getUserMessage(), Toast.LENGTH_SHORT).show();
        }
        
        finish();
    }
    
    private void handlePaymentResult(String url) {
        Log.d(TAG, "Payment result URL: " + url);
        VNPayHelper.PaymentResult result = VNPayHelper.parsePaymentResult(url);
        
        if (result == null) {
            Log.e(TAG, "Failed to parse payment result from URL");
            return;
        }
        Intent resultIntent = new Intent();
        resultIntent.putExtra("order_id", orderId);
        resultIntent.putExtra("order_number", orderNumber);
        resultIntent.putExtra("transaction_id", result.transactionId);
        resultIntent.putExtra("txn_ref", result.orderId != null ? result.orderId : null);
        resultIntent.putExtra("response_code", result.responseCode);
        resultIntent.putExtra("amount", result.amount);
        resultIntent.putExtra("is_success", result.isSuccess);
        resultIntent.putExtra("message", result.getUserMessage());
        
        if (result.isSuccess) {
            setResult(RESULT_OK, resultIntent);
        } else {
            setResult(RESULT_CANCELED, resultIntent);
        }
        Toast.makeText(this, result.getUserMessage(), Toast.LENGTH_LONG).show();
        webView.postDelayed(() -> finish(), 2000);
    }
    
    private void setupBackPressHandler() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    setResult(RESULT_CANCELED);
                    finish();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webView != null) {
            webView.destroy();
        }
    }
}




