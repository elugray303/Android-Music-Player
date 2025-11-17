// File: app/src/main/java/com/example/musicapp/Song.java
package com.example.musicapp;

import com.google.firebase.firestore.Exclude;

public class Song {
    // Các thuộc tính của một bài hát
    private String id;
    private String title;
    private String artist;
    private String audioUrl;
    private String coverUrl;
    private String lyricsUrl; // Giữ lại cho các tính năng tương lai
    private String lyrics;
    private long order;

    // <<--- SỬA LỖI CHÍNH: Cần 2 hàm khởi tạo ---<<

    /**
     * 1. Constructor rỗng - BẮT BUỘC cho Firebase để ánh xạ dữ liệu.
     */
    public Song() {}

    /**
     * 2. Constructor đầy đủ - Dùng để tạo đối tượng Song từ nhạc local.
     * @param id ID của bài hát từ MediaStore.
     * @param title Tiêu đề bài hát.
     * @param artist Tên nghệ sĩ.
     * @param audioUrl Đường dẫn URI của file âm thanh.
     * @param coverUrl Đường dẫn URI của ảnh bìa album.
     */
    public Song(String id, String title, String artist, String audioUrl, String coverUrl) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.audioUrl = audioUrl;
        this.coverUrl = coverUrl;
        // Gán giá trị mặc định cho các trường khác để tránh null
        this.lyricsUrl = "";
        this.order = 0;
    }

    // --- Getters và Setters (Không đổi) ---
    // Giữ nguyên toàn bộ các phương thức get/set của bạn

    @Exclude // Firebase sẽ không lưu trường này, vì chúng ta tự gán ID từ document
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getLyricsUrl() {
        return lyricsUrl;
    }

    public void setLyricsUrl(String lyricsUrl) {
        this.lyricsUrl = lyricsUrl;
    }
    public String getLyrics() { return lyrics; }
    public void setLyrics(String lyrics) { this.lyrics = lyrics; }

    public long getOrder() {
        return order;
    }

    public void setOrder(long order) {
        this.order = order;
    }
}
