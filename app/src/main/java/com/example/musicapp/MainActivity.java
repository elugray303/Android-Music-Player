// File: app/src/main/java/com/example/musicapp/MainActivity.java
package com.example.musicapp;

import android.Manifest;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private ViewPagerAdapter viewPagerAdapter;

    private MusicService musicService;
    private boolean isServiceBound = false;
    private Song currentSong;

    // Giữ tham chiếu đến các Fragment để giao tiếp
    private PlaylistFragment playlistFragment;
    private PlayerFragment playerFragment;
    private LyricsFragment lyricsFragment;

    // --- SỬA LỖI LOGIC QUÉT NHẠC ---
    private List<Song> scannedLocalSongs = new ArrayList<>();
    private boolean isLocalScanCompleted = false;
    private static final int PERMISSION_REQUEST_CODE = 101;
    // Sử dụng Executor để chạy tác vụ quét nhạc trên luồng nền
    private final ExecutorService executor = Executors.newSingleThreadExecutor();


    public void registerLyricsFragment(LyricsFragment fragment) {
        this.lyricsFragment = fragment;
    }

    public void togglePlayPauseFromMiniPlayer() {
        if (playerFragment != null && playerFragment.isAdded()) {
            playerFragment.togglePlayPause();
        }
    }

    public void registerPlayerFragment(PlayerFragment fragment) {
        this.playerFragment = fragment;
    }

    public void notifyPlaybackStateChanged() {
        if (playlistFragment != null && playlistFragment.isAdded()) {
            runOnUiThread(() -> playlistFragment.updateMiniPlayerVisibilityAndState());
        }
    }


    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.LocalBinder binder = (MusicService.LocalBinder) service;
            musicService = binder.getService();
            isServiceBound = true;
            binder.setMainActivity(MainActivity.this);
            if (currentSong != null) {
                playSong(currentSong);
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            isServiceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bắt đầu xử lý quyền và quét nhạc
        handlePermissions();
        setupViewPager();

        Intent intent = new Intent(this, MusicService.class);
        startService(intent);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    private void setupViewPager() {
        viewPager = findViewById(R.id.viewPager);
        viewPagerAdapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(viewPagerAdapter);
        viewPager.setOffscreenPageLimit(3);
    }

    public void registerPlaylistFragment(PlaylistFragment fragment) {
        this.playlistFragment = fragment;
        if (isLocalScanCompleted) {
            notifyPlaylistFragmentIfReady();
        }
    }

    // --- TOÀN BỘ LOGIC QUÉT NHẠC ĐÃ ĐƯỢC CẢI TIẾN ---
    private void handlePermissions() {
        String permission;
        // Từ Android 13 (API 33) trở lên, dùng quyền mới
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_AUDIO;
        } else {
            // Các phiên bản cũ hơn dùng quyền cũ
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            // Nếu đã có quyền, bắt đầu quá trình quét
            startLoadingProcess();
        } else {
            // Nếu chưa có quyền, yêu cầu người dùng cấp quyền
            ActivityCompat.requestPermissions(this, new String[]{permission}, PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Người dùng đã cấp quyền, bắt đầu quá trình quét
                startLoadingProcess();
            } else {
                // Người dùng từ chối quyền
                Toast.makeText(this, "Quyền bị từ chối. Không thể tải nhạc từ máy.", Toast.LENGTH_LONG).show();
                // Vẫn phải đặt cờ này để PlaylistFragment có thể tiếp tục tải nhạc online
                isLocalScanCompleted = true;
                notifyPlaylistFragmentIfReady();
            }
        }
    }

    /**
     * Bắt đầu quá trình quét nhạc trên luồng nền.
     */
    private void startLoadingProcess() {
        executor.execute(this::scanAllAudioFiles);
    }

    /**
     * Quét toàn bộ MediaStore để tìm file audio.
     * Tác vụ này chạy trên luồng nền (background thread).
     */
    private void scanAllAudioFiles() {
        Log.d("MusicScan", "Bắt đầu quét nhạc trên thiết bị...");
        List<Song> localSongs = new ArrayList<>();
        // URI để truy vấn tất cả file audio trong bộ nhớ ngoài
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        // Các cột thông tin cần lấy
        String[] projection = {
                MediaStore.Audio.Media._ID,          // ID duy nhất của file
                MediaStore.Audio.Media.TITLE,        // Tên bài hát
                MediaStore.Audio.Media.ARTIST,       // Tên nghệ sĩ
                MediaStore.Audio.Media.ALBUM_ID,     // ID của album để lấy ảnh bìa
                MediaStore.Audio.Media.DURATION      // Thời lượng bài hát (tính bằng mili giây)
        };

        // Điều kiện lọc: chỉ lấy các file được đánh dấu là nhạc (loại bỏ ghi âm, ringtone...)
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";

        // Sử dụng try-with-resources để đảm bảo Cursor được đóng tự động
        try (Cursor cursor = getContentResolver().query(collection, projection, selection, null, MediaStore.Audio.Media.TITLE + " ASC")) {
            if (cursor != null) {
                // Lấy chỉ số cột một lần để tối ưu hiệu suất vòng lặp
                int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);
                int durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);

                // Vòng lặp while sẽ chạy cho đến khi duyệt hết tất cả các bài hát
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idColumn);
                    String title = cursor.getString(titleColumn);
                    String artist = cursor.getString(artistColumn);
                    long albumId = cursor.getLong(albumIdColumn);
                    // Bỏ qua các bài hát không có tiêu đề hoặc nghệ sĩ
                    if (title == null || title.isEmpty() || artist == null || artist.equals("<unknown>")) {
                        continue;
                    }
                    // Tạo URI cho file audio và ảnh bìa
                    Uri audioUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                    Uri coverUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId);
                    // Thêm bài hát hợp lệ vào danh sách
                    localSongs.add(new Song(String.valueOf(id), title, artist, audioUri.toString(), coverUri.toString()));
                }
                Log.d("MusicScan", "Quét xong. Tìm thấy " + localSongs.size() + " bài hát.");
            } else {
                Log.e("MusicScan", "Cursor rỗng khi truy vấn MediaStore.");
            }
        } catch (Exception e) {
            Log.e("MusicScan", "Lỗi trong quá trình quét nhạc", e);
        }

        // Lưu kết quả và đặt cờ hoàn thành
        scannedLocalSongs = localSongs;
        isLocalScanCompleted = true;

        // Chuyển về luồng UI chính để thông báo cho fragment
        runOnUiThread(this::notifyPlaylistFragmentIfReady);
    }

    /**
     * Thông báo cho PlaylistFragment rằng dữ liệu đã sẵn sàng để nó có thể tự cập nhật.
     */
    private void notifyPlaylistFragmentIfReady() {
        if (playlistFragment != null && playlistFragment.isAdded()) {
            playlistFragment.onDataReady();
        }
    }

    // --- Các phương thức điều khiển và giao tiếp công khai ---
    public List<Song> getScannedLocalSongs() {
        return scannedLocalSongs;
    }

    public boolean isLocalScanCompleted() {
        return isLocalScanCompleted;
    }

    public void playSong(Song song) {
        if (song == null || !isServiceBound) {
            this.currentSong = song; // Lưu lại để phát sau khi service kết nối
            return;
        }

        if (playlistFragment != null) {
            musicService.setPlaylist(playlistFragment.getCurrentDisplayedList());
        }

        musicService.playSong(song);
        this.currentSong = song;

        if (playerFragment != null && playerFragment.isAdded()) {
            playerFragment.updateSongInfo(song, musicService);
        }
        if (lyricsFragment != null && lyricsFragment.isAdded()) {
            lyricsFragment.showLyrics(song);
        }
        switchToPlayer();
    }

    public void onSongChanged(Song newSong) {
        this.currentSong = newSong;
        if (playerFragment != null && playerFragment.isAdded()) {
            playerFragment.updateSongInfo(newSong, musicService);
        }
        if (lyricsFragment != null && lyricsFragment.isAdded()) {
            lyricsFragment.showLyrics(newSong);
        }
        if (playlistFragment != null && playlistFragment.isAdded()) {
            playlistFragment.updateMiniPlayerVisibilityAndState();
        }
    }

    public void playNext() {
        if (musicService != null && isServiceBound) {
            musicService.playNext();
        }
    }

    public void playPrev() {
        if (musicService != null && isServiceBound) {
            musicService.playPrevious();
        }
    }

    public void notifyFavoritesChanged() {
        if (playlistFragment != null && playlistFragment.isAdded()) {
            playlistFragment.onFavoritesChanged();
        }
    }

    public MusicService getMusicService() {
        return musicService;
    }

    public boolean isServiceBound() {
        return isServiceBound;
    }

    public void switchToPlayer() {
        viewPager.setCurrentItem(1, true);
    }

    public void switchToPlaylist() {
        viewPager.setCurrentItem(0, true);
    }

    public Song getCurrentSong() {
        return this.currentSong;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
        // Dừng executor để tránh rò rỉ
        executor.shutdown();
    }
}
