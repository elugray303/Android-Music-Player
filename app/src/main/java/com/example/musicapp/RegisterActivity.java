package com.example.musicapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etName, etEmail, etPassword;
    private Button btnRegister;
    private TextView tvToLogin;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        db   = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvToLogin = findViewById(R.id.tvToLogin);

        btnRegister.setOnClickListener(v -> doRegister());
        tvToLogin.setOnClickListener(v ->
                startActivity(new Intent(RegisterActivity.this, LoginActivity.class)));

        // Nút quay về playlist
        ImageButton btnrut = findViewById(R.id.btnrut);
        if (btnrut != null) {
            btnrut.setOnClickListener(v -> {
                Intent intent = new Intent(RegisterActivity.this, MainActivity.class); // <-- dùng RegisterActivity.this
                startActivity(intent);
                finish();
            });
        } // <-- đóng if

    } // <-- đóng onCreate()

    private void doRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass  = etPassword.getText().toString();

        if (TextUtils.isEmpty(name))  { etName.setError("Nhập tên"); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { etEmail.setError("Email không hợp lệ"); return; }
        if (pass.length() < 6) { etPassword.setError("Mật khẩu ≥ 6 ký tự"); return; }

        btnRegister.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(r -> {
                    String uid = r.getUser() != null ? r.getUser().getUid() : null;

                    if (uid != null) {
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("name", name);
                        profile.put("email", email);
                        profile.put("createdAt", System.currentTimeMillis());

                        db.collection("users").document(uid).set(profile)
                                .addOnSuccessListener(x -> afterRegisterGoToLogin(email))
                                .addOnFailureListener(e -> {
                                    btnRegister.setEnabled(true);
                                    Toast.makeText(this, "Lỗi lưu profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                });
                    } else {
                        afterRegisterGoToLogin(email);
                    }
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    Toast.makeText(this, "Lỗi đăng ký: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void afterRegisterGoToLogin(String email) {
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(this, "Đăng ký thành công! Vui lòng đăng nhập.", Toast.LENGTH_SHORT).show();

        Intent i = new Intent(RegisterActivity.this, LoginActivity.class);
        i.putExtra("prefill_email", email);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
