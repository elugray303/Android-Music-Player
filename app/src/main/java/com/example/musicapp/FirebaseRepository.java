package com.example.musicapp;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FirebaseRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // ======================= SONGS =======================
    public interface SongsCallback {
        void onLoaded(java.util.List<Song> songs);
        void onError(Exception e);
    }

    public void loadSongs(@NonNull SongsCallback callback) {
        db.collection("songs")
                .orderBy("order", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    ArrayList<Song> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Song s = d.toObject(Song.class);
                        if (s != null) {
                            s.setId(d.getId());
                            list.add(s);
                        }
                    }
                    callback.onLoaded(list);
                })
                .addOnFailureListener(callback::onError);
    }

    // ======================= LYRICS (URL) =======================
    public interface OnLyricsCallback {
        void onLoaded(String lyrics);
        void onError(Exception e);
    }

    public void loadLyricsFromUrl(String url, @NonNull OnLyricsCallback cb) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setInstanceFollowRedirects(true);

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line).append("\n");
                }
                String text = sb.toString().trim();
                runOnUi(() -> cb.onLoaded(text));
            } catch (Exception e) {
                runOnUi(() -> cb.onError(e));
            }
        }).start();
    }

    private void runOnUi(Runnable r) {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
    }

    // ======================= USERS (ĐĂNG KÝ/ĐĂNG NHẬP) =======================
    // POJO đơn giản cho hồ sơ user (nếu bạn cần dùng kiểu mạnh)
    public static class UserProfile {
        public String name;
        public String email;
        public String photoUrl;   // optional
        public long createdAt;

        public UserProfile() {} // Firestore cần ctor rỗng
    }

    public interface ResultCallback {
        void onSuccess();
        void onError(Exception e);
    }

    public interface UserCallback {
        void onLoaded(UserProfile profile);
        void onNotFound();               // khi chưa có doc trong Firestore
        void onError(Exception e);
    }

    /**
     * Lưu/ghi đè hồ sơ user vào Firestore: users/{uid}
     * Gọi hàm này sau khi createUserWithEmailAndPassword thành công.
     */
    public void saveUserProfile(@NonNull String uid,
                                @NonNull String name,
                                @NonNull String email,
                                @NonNull ResultCallback cb) {

        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("email", email);
        data.put("createdAt", System.currentTimeMillis());

        db.collection("users").document(uid)
                .set(data, SetOptions.merge()) // merge để lần sau update không mất trường cũ
                .addOnSuccessListener(v -> cb.onSuccess())
                .addOnFailureListener(cb::onError);
    }

    /**
     * Đọc hồ sơ user từ Firestore: users/{uid}
     * Gọi ở màn Login sau khi signIn thành công nếu muốn lấy tên/email/ảnh.
     */
    public void getUserProfile(@NonNull String uid, @NonNull UserCallback cb) {
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) { cb.onNotFound(); return; }
                    UserProfile p = doc.toObject(UserProfile.class);
                    cb.onLoaded(p);
                })
                .addOnFailureListener(cb::onError);
    }

    /**
     * Cập nhật một vài trường hồ sơ (ví dụ đổi tên, đổi avatar).
     */
    public void updateUserProfile(@NonNull String uid,
                                  String newName,
                                  String newPhotoUrl,
                                  @NonNull ResultCallback cb) {

        Map<String, Object> upd = new HashMap<>();
        if (newName != null) upd.put("name", newName);
        if (newPhotoUrl != null) upd.put("photoUrl", newPhotoUrl);

        if (upd.isEmpty()) { cb.onSuccess(); return; }

        db.collection("users").document(uid)
                .update(upd)
                .addOnSuccessListener(v -> cb.onSuccess())
                .addOnFailureListener(cb::onError);
    }
}
