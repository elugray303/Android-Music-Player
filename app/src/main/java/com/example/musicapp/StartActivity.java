package com.example.musicapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class StartActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start);
        Button btn = findViewById(R.id.btnGetStart);
        btn.setOnClickListener(v -> {
            // Mở MainActivity (playlist ở tab 0)
            Intent i = new Intent(StartActivity.this, MainActivity.class);
            startActivity(i);
            // Không cho quay lại màn start khi bấm Back
            finish();
            // (tuỳ chọn) hiệu ứng
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }
}
