// File: LyricsFragment.java (ĐÃ SỬA DỰA TRÊN CODE GỐC)
package com.example.musicapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.annotation.NonNull; // Đảm bảo đã import
import android.content.Context;

public class LyricsFragment extends Fragment {

    private TextView tvLyrics;
    // Sử dụng lại FirebaseRepository từ code gốc của bạn
    private final FirebaseRepository repo = new FirebaseRepository();
    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        // "Đăng ký" với MainActivity
        if (context instanceof MainActivity) {
            ((MainActivity) context).registerLyricsFragment(this);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_lyrics, container, false);
        tvLyrics = view.findViewById(R.id.tvLyrics);

        // Nút quay về màn hình Player
        ImageButton btnBack = view.findViewById(R.id.btnve); // Giả sử ID là btnve như code gốc
        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToPlayer();
            }
        });

        // Cập nhật lời bài hát ngay khi view được tạo, nếu đã có bài hát đang phát
        if (getActivity() instanceof MainActivity) {
            Song currentSong = ((MainActivity) getActivity()).getCurrentSong();
            showLyrics(currentSong);
        }

        return view;
    }

    /**
     * MainActivity sẽ gọi hàm này mỗi khi có bài hát mới để cập nhật lời.
     * Đây là phương thức cốt lõi từ code gốc của bạn.
     */
    public void showLyrics(Song song) {
        if (tvLyrics == null || !isAdded()) return;

        if (song == null) {
            tvLyrics.setText("Chưa có bài hát nào được chọn.");
            return;
        }

        // Ưu tiên 1: Lời bài hát lưu trực tiếp trong trường "lyrics"
        if (song.getLyrics() != null && !song.getLyrics().trim().isEmpty()) {
            tvLyrics.setText(song.getLyrics());
            return;
        }

        // Ưu tiên 2: Tải lời bài hát từ URL nếu có
        if (song.getLyricsUrl() != null && !song.getLyricsUrl().trim().isEmpty()) {
            tvLyrics.setText("Đang tải lời bài hát...");
            repo.loadLyricsFromUrl(song.getLyricsUrl(), new FirebaseRepository.OnLyricsCallback() {
                @Override
                public void onLoaded(String loadedLyrics) {
                    if (isAdded()) { // Kiểm tra lại trước khi cập nhật UI
                        tvLyrics.setText(loadedLyrics.isEmpty() ? "Không có lời bài hát." : loadedLyrics);
                    }
                }
                @Override
                public void onError(Exception e) {
                    if (isAdded()) {
                        tvLyrics.setText("Lỗi khi tải lời bài hát.");
                    }
                }
            });
            return;
        }

        // Trường hợp cuối: Không có thông tin lời bài hát
        tvLyrics.setText("Không có lời bài hát cho bài này.");
    }
}
