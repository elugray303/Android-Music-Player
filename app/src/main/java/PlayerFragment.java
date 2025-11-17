// File: app/src/main/java/com/example/musicapp/PlayerFragment.java (ĐÃ SỬA LỖI)
package com.example.musicapp;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;

public class PlayerFragment extends Fragment {

    private TextView tvSongTitle, tvCurrentTime, tvTotalTime, tvArtist;
    private ImageView ivCover, ivCoverBg;
    private ImageButton btnPlayPause, btnNext, btnPrev, btnShuffle, btnRepeat;
    private ImageView ivFavorite;
    private SeekBar seekBar;

    private ExoPlayer exoPlayer;
    private MainActivity main;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isSeeking = false;
    private Player.Listener playerListener;
    private View fragmentView;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof MainActivity) {
            main = (MainActivity) context;
            main.registerPlayerFragment(this);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_player, container, false);
        tvSongTitle = view.findViewById(R.id.tvSongTitle);
        tvArtist = view.findViewById(R.id.tvArtist);
        tvCurrentTime = view.findViewById(R.id.tvCurrentTime);
        tvTotalTime = view.findViewById(R.id.tvTotalTime);
        ivCover = view.findViewById(R.id.ivCover);
        btnPlayPause = view.findViewById(R.id.btnPlayPause);
        seekBar = view.findViewById(R.id.seekBar);

        btnNext = view.findViewById(R.id.btnNext);
        btnPrev = view.findViewById(R.id.btnPrev);
        btnShuffle = view.findViewById(R.id.btnShuffle);
        btnRepeat = view.findViewById(R.id.btnRepeat);
        ivFavorite = view.findViewById(R.id.ivFavorite);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupListeners();

        if (main != null && main.isServiceBound()) {
            MusicService service = main.getMusicService();
            if (service != null) {
                this.exoPlayer = service.getPlayer();
                attachPlayerListener();
                updateRepeatShuffleButtons();
            }
        }
    }



    public void updateSongInfo(Song song, MusicService service) {
        if (!isAdded()) return;
        this.exoPlayer = service.getPlayer();
        tvSongTitle.setText(song.getTitle());
        tvArtist.setText(song.getArtist());

        Glide.with(this)
                .load(song.getCoverUrl())
//                .transform(new CircleCrop()) //album art hinh tron
                .placeholder(android.R.drawable.ic_menu_rotate)
                .error(android.R.drawable.stat_notify_error)
                .into(ivCover);

        updateFavoriteButton();
        attachPlayerListener();
        updateRepeatShuffleButtons();

    }

    private void attachPlayerListener() {
        if (exoPlayer == null || getContext() == null) return;

        playerListener = new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                if (!isAdded()) return;
                btnPlayPause.setImageResource(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
                if (isPlaying) {
                    updateSeekBar();
                } else {
                    handler.removeCallbacksAndMessages(null);
                }
            }

            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_ENDED && main != null) {
                    main.playNext();
                }
            }

            @Override
            public void onShuffleModeEnabledChanged(boolean shuffleModeEnabled) {
                if (!isAdded()) return;
                btnShuffle.setAlpha(shuffleModeEnabled ? 1.0f : 0.5f);
            }

            @Override
            public void onRepeatModeChanged(int repeatMode) {
                if (!isAdded()) return;
                updateRepeatButton();
            }
        };

        if(main != null && main.isServiceBound()) {
            main.getMusicService().setPlayerListener(playerListener);
        }

        btnPlayPause.setImageResource(exoPlayer.isPlaying() ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
        updateSeekBar();
    }

    private void setupListeners() {
        btnPlayPause.setOnClickListener(v -> {
            if (exoPlayer != null) {
                if (exoPlayer.isPlaying()) exoPlayer.pause(); else exoPlayer.play();
            }
        });

        btnNext.setOnClickListener(v -> {
            if (main != null) main.playNext();
        });

        btnPrev.setOnClickListener(v -> {
            if (main != null) main.playPrev();
        });

        btnShuffle.setOnClickListener(v -> {
            if (main != null && main.isServiceBound()) {
                MusicService service = main.getMusicService();
                if (service != null) {
                    // 2. Gọi phương thức để bật/tắt chế độ shuffle trong service
                    service.toggleShuffleMode();

                    // 3. Hiển thị thông báo Toast cho người dùng biết trạng thái mới
                    boolean isShuffleOn = service.getPlayer().getShuffleModeEnabled();
                    String message = isShuffleOn ? "Đã bật phát ngẫu nhiên" : "Đã tắt phát ngẫu nhiên";
                    Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();

                    // 4. Cập nhật giao diện của nút (độ mờ) để phản ánh trạng thái
                    // (onShuffleModeEnabledChanged sẽ tự động được gọi, nhưng gọi ở đây
                    // để có phản hồi ngay lập tức)
                    btnShuffle.setAlpha(isShuffleOn ? 1.0f : 0.5f);
                }
            }
        });

        btnRepeat.setOnClickListener(v -> {
            // 1. Kiểm tra xem MainActivity và MusicService đã sẵn sàng chưa
            if (main != null && main.isServiceBound()) {
                MusicService service = main.getMusicService();
                if (service != null) {
                    ExoPlayer player = service.getPlayer();
                    int currentMode = player.getRepeatMode();
                    String message;

                    // 2. Chuyển đổi giữa hai chế độ: OFF và ONE
                    if (currentMode == Player.REPEAT_MODE_OFF) {
                        // Nếu đang tắt -> Bật lặp lại một bài
                        player.setRepeatMode(Player.REPEAT_MODE_ONE);
                        message = "Lặp lại bài này";
                    } else {
                        // Nếu đang ở bất kỳ chế độ nào khác (ONE hoặc ALL) -> Tắt lặp lại
                        player.setRepeatMode(Player.REPEAT_MODE_OFF);
                        message = "Tắt lặp lại";
                    }

                    // 3. Hiển thị thông báo cho người dùng
                    Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();

                    // 4. Cập nhật giao diện nút ngay lập tức
                    // (onRepeatModeChanged sẽ được gọi sau, nhưng gọi ở đây để có phản hồi tức thì)
                    updateRepeatButton();
                }
            }
        });

        ivFavorite.setOnClickListener(v -> {
            if (main != null) {
                Song currentSong = main.getCurrentSong();
                if (currentSong != null) {
                    // Lấy ID dạng String, không ép kiểu nữa
                    String songId = currentSong.getId();

                    if (FavoritesManager.isFavorite(requireContext(), songId)) {
                        FavoritesManager.removeFavorite(requireContext(), songId);
                    } else {
                        FavoritesManager.addFavorite(requireContext(), songId);
                    }
                    // Cập nhật lại giao diện nút
                    updateFavoriteButton();
                    // Thông báo cho MainActivity biết có sự thay đổi
                    main.notifyFavoritesChanged();
                }
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && exoPlayer != null) exoPlayer.seekTo(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { isSeeking = true; }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { isSeeking = false; }
        });
    }

    private void updateRepeatShuffleButtons() {
        if (!isAdded() || exoPlayer == null) return;
        btnShuffle.setAlpha(exoPlayer.getShuffleModeEnabled() ? 1.0f : 0.5f);
        updateRepeatButton();
    }

    private void updateRepeatButton() {
        if (!isAdded() || exoPlayer == null) return;
        switch (exoPlayer.getRepeatMode()) {
            case Player.REPEAT_MODE_ONE:
            case Player.REPEAT_MODE_ALL:
                btnRepeat.setAlpha(1.0f);
                break;
            default: // REPEAT_MODE_OFF
                btnRepeat.setAlpha(0.5f);
                break;
        }
    }

    private void updateSeekBar() {
        if (exoPlayer != null && exoPlayer.isPlaying() && isAdded() && !isSeeking) {
            long duration = exoPlayer.getDuration();
            long position = exoPlayer.getCurrentPosition();
            if (duration > 0) seekBar.setMax((int) duration);
            seekBar.setProgress((int) position);
            tvTotalTime.setText(formatTime(duration));
            tvCurrentTime.setText(formatTime(position));
            handler.postDelayed(this::updateSeekBar, 1000);
        }
    }

    private void updateFavoriteButton() {
        if (!isAdded() || main == null) return;
        Song currentSong = main.getCurrentSong();
        if (currentSong != null) {
            // Lấy ID dạng String, không ép kiểu
            String songId = currentSong.getId();
            if (FavoritesManager.isFavorite(requireContext(), songId)) {
                ivFavorite.setImageResource(android.R.drawable.star_on); // Icon sao vàng
            } else {
                ivFavorite.setImageResource(android.R.drawable.star_off); // Icon sao trắng
            }
        } else {
            // Nếu không có bài hát, hiển thị trạng thái mặc định
            ivFavorite.setImageResource(android.R.drawable.star_off);
        }
    }

    public void togglePlayPause() {
        if (btnPlayPause != null) {
            btnPlayPause.performClick();
        }
    }

    private String formatTime(long millis) {
        if (millis < 0) return "00:00";
        long seconds = (millis / 1000) % 60;
        long minutes = (millis / (1000 * 60)) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    public void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
    }
}
