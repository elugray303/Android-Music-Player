// File: app/src/main/java/com/example/musicapp/MusicService.java
package com.example.musicapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import java.lang.ref.WeakReference;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
// import androidx.media3.exoplayer.offline.DownloadService; // Đã xóa import sai
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
//import androidx.media3.ui.PlayerNotificationManager;
import androidx.media3.session.MediaStyleNotificationHelper;

import java.util.ArrayList;
//import androidx.media3.ui.MediaStyleNotificationHelper;

public class MusicService extends MediaSessionService {

    private MediaSession mediaSession;
    private final IBinder binder = new LocalBinder();
    private ArrayList<Song> currentPlaylist = new ArrayList<>();
    private Player.Listener playerListener;
    private static final int NOTIFICATION_ID = 123;
    private static final String NOTIFICATION_CHANNEL_ID = "music_channel";
    private static final String NOTIFICATION_CHANNEL_NAME = "Music Playback";
    private WeakReference<MainActivity> mainActivityRef;

    public void playNext() {
        ExoPlayer player = getPlayer();
        if (player != null && player.hasNextMediaItem()) {
            // 1. Chuyển sang bài hát tiếp theo
            player.seekToNextMediaItem();
            player.play(); // Đảm bảo nhạc sẽ phát

            // 2. CHỦ ĐỘNG GỌI CALLBACK ĐỂ CẬP NHẬT UI
            notifyMainActivitySongChanged();
        }
    }

    public void playPrevious() {
        ExoPlayer player = getPlayer();
        if (player != null && player.hasPreviousMediaItem()) {
            // 1. Quay lại bài hát trước đó
            player.seekToPreviousMediaItem();
            player.play(); // Đảm bảo nhạc sẽ phát

            // 2. CHỦ ĐỘNG GỌI CALLBACK ĐỂ CẬP NHẬT UI
            notifyMainActivitySongChanged();
        }
    }

    private void notifyMainActivitySongChanged() {
        // Lấy MainActivity từ WeakReference
        MainActivity mainActivity = (mainActivityRef != null) ? mainActivityRef.get() : null;
        if (mainActivity == null) return; // Nếu Activity không còn tồn tại, không làm gì cả

        ExoPlayer player = getPlayer();
        int currentWindowIndex = player.getCurrentMediaItemIndex();

        // Kiểm tra xem index có hợp lệ trong playlist không
        if (currentWindowIndex >= 0 && currentWindowIndex < currentPlaylist.size()) {
            Song newSong = currentPlaylist.get(currentWindowIndex);
            // Gọi phương thức onSongChanged trong MainActivity để cập nhật toàn bộ UI
            mainActivity.onSongChanged(newSong);
        }
    }

    public class LocalBinder extends Binder {
        MusicService getService() {
            return MusicService.this;
        }

        // <<==== THÊM PHƯƠNG THỨC NÀY ĐỂ MainActivity CÓ THỂ ĐĂNG KÝ ====>>
        public void setMainActivity(MainActivity mainActivity) {
            MusicService.this.mainActivityRef = new WeakReference<>(mainActivity);
        }
    }

    public void setPlaylist(ArrayList<Song> playlist) {
        this.currentPlaylist = new ArrayList<>(playlist);
    }


    @Override
    public void onCreate() {
        super.onCreate();
        ExoPlayer player = new ExoPlayer.Builder(this).build();

        Player.Commands commands = new Player.Commands.Builder()
                .add(Player.COMMAND_PLAY_PAUSE)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                .build();

        // 2. Tạo MediaSession và thiết lập Callback để cung cấp các lệnh
        mediaSession = new MediaSession.Builder(this, player)
                // Lắng nghe các lệnh từ bên ngoài (như thanh thông báo) và chuyển tiếp cho Player
                .setCallback(new MediaSession.Callback() {
                    @NonNull
                    @Override
                    public MediaSession.ConnectionResult onConnect(@NonNull MediaSession session, @NonNull MediaSession.ControllerInfo controllerInfo) {
                        // Chấp nhận mọi kết nối và cung cấp các lệnh đã định nghĩa ở trên
                        return new MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                                .setAvailablePlayerCommands(commands)
                                .build();
                    }
                })
                .build();

        createNotificationChannel();

        player.addListener(new Player.Listener() {
            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                // Cập nhật lại thông báo mỗi khi trạng thái Play/Pause thay đổi
                updateNotification();

                // Thông báo cho MainActivity để cập nhật MiniPlayer trong ứng dụng
                if (mainActivityRef != null && mainActivityRef.get() != null) {
                    mainActivityRef.get().notifyPlaybackStateChanged();
                }
            }

            @Override
            public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                // Cập nhật lại thông báo khi chuyển bài hát
                updateNotification();
                // Thông báo cho MainActivity để cập nhật toàn bộ giao diện PlayerFragment
                notifyMainActivitySongChanged();
            }
        });



    }

    private void createNotificationChannel() {
        // Chỉ tạo kênh trên Android 8.0 (API 26) trở lên
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    NOTIFICATION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW // Dùng IMPORTANCE_LOW để không có âm thanh khi thông báo xuất hiện
            );
            channel.setDescription("Channel for music playback notifications");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }


    // <<--- SỬA LỖI CHÍNH: Thay đổi chữ ký (signature) của phương thức onGetSession ---<<
    @Nullable
    @Override
    public MediaSession onGetSession(@NonNull MediaSession.ControllerInfo controllerInfo) {
        return mediaSession;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        super.onBind(intent);
        return binder;
    }

    public void playSong(Song song) {
        if (song != null && !currentPlaylist.isEmpty()) {
            ExoPlayer player = getPlayer();

            // 1. Tìm vị trí (index) của bài hát được chọn trong playlist hiện tại
            int songIndex = -1;
            for (int i = 0; i < currentPlaylist.size(); i++) {
                if (currentPlaylist.get(i).getId().equals(song.getId())) {
                    songIndex = i;
                    break;
                }
            }

            // Nếu tìm thấy bài hát trong playlist
            if (songIndex != -1) {
                // 2. Tạo một danh sách các MediaItem từ toàn bộ playlist
                ArrayList<MediaItem> mediaItems = new ArrayList<>();
                for (Song s : currentPlaylist) {
                    mediaItems.add(
                            new MediaItem.Builder()
                                    .setMediaId(s.getId())
                                    .setUri(Uri.parse(s.getAudioUrl()))
                                    .setMediaMetadata(new androidx.media3.common.MediaMetadata.Builder()
                                            .setTitle(s.getTitle())
                                            .setArtist(s.getArtist())
                                            .build())
                                    .build()
                    );
                }
                player.setMediaItems(mediaItems, songIndex, 0);

                // 4. Chuẩn bị và bắt đầu phát
                player.prepare();
                player.play();
            }
        }
    }



//    public void playSong(Song song) {
//        if (song != null) {
//            MediaItem mediaItem = new MediaItem.Builder()
//                    .setUri(Uri.parse(song.getAudioUrl()))
//                    .setMediaMetadata(new androidx.media3.common.MediaMetadata.Builder()
//                            .setTitle(song.getTitle())
//                            .setArtist(song.getArtist())
//                            .build())
//                    .build();
//
//            getPlayer().setMediaItem(mediaItem);
//            getPlayer().prepare();
//            getPlayer().play();
//            getPlayer().setMediaItem(mediaItem);
//            getPlayer().prepare();
//            getPlayer().play();
    ////            showNotification();
//        }
//    }

    public ExoPlayer getPlayer() {
        return (ExoPlayer) mediaSession.getPlayer();
    }

    public void setPlayerListener(Player.Listener listener) {
        if (this.playerListener != null) {
            getPlayer().removeListener(this.playerListener);
        }
        this.playerListener = listener;
        getPlayer().addListener(listener);
    }

    public void toggleShuffleMode() {
        if (getPlayer() != null) {
            getPlayer().setShuffleModeEnabled(!getPlayer().getShuffleModeEnabled());
        }
    }

    public void toggleRepeatMode() {
        if (getPlayer() != null) {
            int currentMode = getPlayer().getRepeatMode();
            if (currentMode == Player.REPEAT_MODE_OFF) {
                getPlayer().setRepeatMode(Player.REPEAT_MODE_ALL);
            } else if (currentMode == Player.REPEAT_MODE_ALL) {
                getPlayer().setRepeatMode(Player.REPEAT_MODE_ONE);
            } else { // REPEAT_MODE_ONE
                getPlayer().setRepeatMode(Player.REPEAT_MODE_OFF);
            }
        }
    }

    private void updateNotification() {
        // MediaStyleNotificationHelper sẽ đọc thông tin từ MediaSession (bài hát, trạng thái play/pause)
        // để tự động xây dựng thông báo với các nút điều khiển phù hợp.
        MediaStyleNotificationHelper.MediaStyle mediaStyle = new MediaStyleNotificationHelper.MediaStyle(mediaSession);

        Notification notification = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setStyle(mediaStyle) // Áp dụng style media, tự động thêm nút Play/Pause, Next...
                .setSmallIcon(R.drawable.ic_launcher_foreground) // Thay bằng icon phù hợp của bạn
                .setOnlyAlertOnce(true) // Chỉ thông báo (rung, kêu) một lần khi service khởi động
                .build();

        // Đưa Service vào chế độ Foreground để không bị hệ thống "giết"
        startForeground(NOTIFICATION_ID, notification);
    }

//    private void showNotification() {
//        Notification notification = new NotificationCompat.Builder(this, "music_channel")
//                .setContentTitle("Music App")
//                .setContentText("Playing music...")
//                .setSmallIcon(android.R.drawable.ic_media_play)
//                .build();
//        startForeground(1, notification);
//    }

    @Override
    public void onDestroy() {
        if (mediaSession != null) {
            if (mediaSession.getPlayer() != null) {
                mediaSession.getPlayer().release();            }
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }
}
