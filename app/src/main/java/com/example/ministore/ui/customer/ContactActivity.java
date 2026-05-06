package com.example.ministore.ui.customer;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import androidx.appcompat.widget.Toolbar;
import com.example.ministore.R;
import com.example.ministore.ui.common.BaseActivity;

public class ContactActivity extends BaseActivity {

    private static final String STORE_ADDRESS = "06 Trần Văn Ơn, Phú Hoà, Thủ Dầu Một, Bình Dương, Việt Nam";
    private static final String ZALO_NUMBER = "0123456789";
    private static final String FACEBOOK_PAGE = "Ministore";

    private ImageView mapImage;
    private View layoutZalo;
    private View layoutFacebook;
    private View layoutMessage;

    @Override
    protected void setupUI() {
        setContentView(R.layout.customer_activity_contact);

        initViews();
        setupClickListeners();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Liên hệ hỗ trợ");
        }

        mapImage = findViewById(R.id.map_image);
        layoutZalo = findViewById(R.id.layout_zalo);
        layoutFacebook = findViewById(R.id.layout_facebook);
        layoutMessage = findViewById(R.id.layout_message);


        mapImage.setImageResource(R.drawable.map_tdmu);
    }

    private void setupClickListeners() {
        mapImage.setOnClickListener(v -> openMap());
        layoutZalo.setOnClickListener(v -> openZalo());
        layoutFacebook.setOnClickListener(v -> openFacebook());
        layoutMessage.setOnClickListener(v -> openEmail());
    }

    private void openMap() {
        try {
            Uri mapUri = Uri.parse("geo:0,0?q=" + Uri.encode(STORE_ADDRESS));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
            mapIntent.setPackage("com.google.android.apps.maps");
            
            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(STORE_ADDRESS));
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
            }
        } catch (Exception e) {
            showToast("Không thể mở bản đồ");
        }
    }

    private void openZalo() {
        try {
            Intent zaloIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/" + ZALO_NUMBER));
            zaloIntent.setPackage("com.zing.zalo");
            
            if (zaloIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(zaloIntent);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://zalo.me/" + ZALO_NUMBER)));
            }
        } catch (Exception e) {
            showToast("Không thể mở Zalo");
        }
    }

    private void openFacebook() {
        try {
            String facebookUrl = "https://www.facebook.com/" + FACEBOOK_PAGE;
            Intent facebookIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("fb://page/" + FACEBOOK_PAGE));
            
            if (facebookIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(facebookIntent);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(facebookUrl)));
            }
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com/" + FACEBOOK_PAGE)));
            } catch (Exception ex) {
                showToast("Không thể mở Facebook");
            }
        }
    }

    private void openEmail() {
        try {
            Intent emailIntent = new Intent(Intent.ACTION_SEND);
            emailIntent.setType("message/rfc822");
            emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{"2224802010237@student.tdmu.edu.vn"});
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Liên hệ hỗ trợ");
            emailIntent.putExtra(Intent.EXTRA_TEXT, "Xin chào,\n\nTôi muốn liên hệ về...");
            
            if (emailIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(Intent.createChooser(emailIntent, "Chọn ứng dụng email"));
            } else {
                showToast("Không có ứng dụng email");
            }
        } catch (Exception e) {
            showToast("Không thể mở email");
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

