// File: app/src/main/java/com/example/musicapp/PlaylistFragment.java
package com.example.musicapp;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.RelativeLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import android.content.Intent;

public class PlaylistFragment extends Fragment {

    private RecyclerView recyclerViewSongs;
    private SongAdapter adapter;
    private MainActivity main;
    private SearchView searchView;
    private LinearLayout tabAll, tabFav; // <<--- THÊM MỚI
    private TextView btnAll, btnFav;
    private ImageButton btnAuth;
    private FirebaseAuth auth;

    private View miniPlayerLayout;
    private ImageView miniPlayerCover;
    private TextView miniPlayerTitle;
    private TextView miniPlayerArtist;
    private ImageButton miniPlayerPrev, miniPlayerPlayPause, miniPlayerNext;
    private MusicService musicService;

    private final ArrayList<Song> fullSongList = new ArrayList<>();
    private final ArrayList<Song> displaySongList = new ArrayList<>();

    private final FirebaseRepository repo = new FirebaseRepository();
    private static final String PREF_FAV = "favorites_urls";
    private static final String KEY_FAV_SET = "fav_set";

    private boolean isShowingFavorites = false;

    private boolean isDataLoaded = false;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        auth = FirebaseAuth.getInstance();
        if (context instanceof MainActivity) {
            main = (MainActivity) context;
            main.registerPlaylistFragment(this);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_playlist, container, false);
        recyclerViewSongs = view.findViewById(R.id.recyclerViewSongs);
        searchView = view.findViewById(R.id.searchView);

        tabAll = view.findViewById(R.id.tabAll); // <<--- THÊM MỚI
        tabFav = view.findViewById(R.id.tabFav); // <<--- THÊM MỚI
        btnAll = view.findViewById(R.id.btnAll); // <<--- THÊM MỚI
        btnFav = view.findViewById(R.id.btnFav);
        btnAuth = view.findViewById(R.id.btnAuth);
//        if (btnAuth != null) {
//            updateAuthIcon();
//            btnAuth.setOnClickListener(v -> {
//                FirebaseUser user = auth.getCurrentUser();
//                if (user == null) {
//                    // Chưa đăng nhập -> mở LoginActivity
//                    startActivity(new android.content.Intent(requireContext(), LoginActivity.class));
//                } else {
//                    // Đã đăng nhập -> popup menu
//                    showAccountMenu(v);
//                }
//            });
//        }

        setupRecyclerView();
        setupSearchView();
        setupTabs();
//        setupAuthButton();

        miniPlayerLayout = view.findViewById(R.id.miniPlayerLayout);
        miniPlayerCover = view.findViewById(R.id.miniPlayerCover);
        miniPlayerTitle = view.findViewById(R.id.miniPlayerTitle);
        miniPlayerArtist = view.findViewById(R.id.miniPlayerArtist);
        miniPlayerPrev = view.findViewById(R.id.miniPlayerPrev);
        miniPlayerPlayPause = view.findViewById(R.id.miniPlayerPlayPause);
        miniPlayerNext = view.findViewById(R.id.miniPlayerNext);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 1. Gọi hàm updateAuthIcon() để làm mới icon
        updateAuthIcon();
        // 2.
        if (btnAuth != null) {
            btnAuth.setOnClickListener(v -> {
                FirebaseUser user = auth.getCurrentUser(); // Lấy trạng thái mới nhất ngay khi bấm
                if (user == null) {
                    // Chưa đăng nhập -> mở LoginActivity
                    if (isAdded()) { // Kiểm tra an toàn
                        startActivity(new android.content.Intent(requireContext(), LoginActivity.class));
                    }
                } else {
                    // Đã đăng nhập -> popup menu
                    showAccountMenu(v);
                }
            });
        }
        updateMiniPlayerVisibilityAndState();
    }

    private void updateAuthIcon() {
        if (btnAuth == null) return;
        // 2. Hỏi lại Firebase xem có ai đăng nhập chưa. Lần này, nó trả về một đối tượng user.
        boolean loggedIn = (auth.getCurrentUser() != null);
        // 3. Vì loggedIn là 'true', icon được đổi thành hình người có nền (ic_person_filled)
        btnAuth.setImageResource(loggedIn ? R.drawable.ic_person_filled : R.drawable.ic_person_outline);
        btnAuth.setColorFilter(0xFFFFFFFF);
    }
    /// /////////////////
    private void showAccountMenu(View anchor) {
        // 1. Tạo một PopupMenu mới
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        // 2. Thêm các mục vào menu
        menu.getMenu().add(0, 1, 0, "Hồ sơ");
        menu.getMenu().add(0, 2, 1, "Đăng xuất");
        // 3. Gắn bộ lắng nghe sự kiện cho các mục trong menu
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) { // Nếu chọn "Hồ sơ"
                Toast.makeText(requireContext(), "Hồ sơ (đang phát triển)", Toast.LENGTH_SHORT).show();
                return true;
            } else if (item.getItemId() == 2) { // Nếu chọn "Đăng xuất"
                auth.signOut();         // <-- Gọi lệnh đăng xuất của Firebase
                updateAuthIcon();       // <-- Cập nhật lại icon thành hình outline
                Toast.makeText(requireContext(), "Đã đăng xuất", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
        // 4. Hiển thị menu
        menu.show();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Ngay khi view được tạo, thử kiểm tra xem MainActivity đã quét xong chưa
        if (main != null && main.isLocalScanCompleted()) {
            onDataReady();
        }
        setupMiniPlayerListeners();
    }

    private void setupRecyclerView() {
        adapter = new SongAdapter(requireContext(), displaySongList, song -> {
            if (main != null) {
                main.playSong(song);
            }
        });
        recyclerViewSongs.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerViewSongs.setAdapter(adapter);
    }

    private void setupSearchView() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) { return false; }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterSongs(newText);
                return true;
            }
        });
    }

    /**
     * MainActivity sẽ gọi hàm này khi dữ liệu đã sẵn sàng.
     */
    public void onDataReady() {
        // Chỉ chạy 1 lần và khi fragment đã được gắn vào activity
        if (isDataLoaded || !isAdded() || main == null) return;

        isDataLoaded = true;
        fullSongList.clear();

        // 1. Lấy nhạc local đã được quét
        List<Song> localSongs = main.getScannedLocalSongs();
        if (localSongs != null && !localSongs.isEmpty()) {
            fullSongList.addAll(localSongs);
        }

        // 2. Tải nhạc từ Firebase
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("songs").orderBy("order", Query.Direction.ASCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    // <<--- SỬA LỖI CHÍNH: KIỂM TRA isAdded() NGAY ĐÂY ---<<
                    // Đây là bước quan trọng nhất để chống crash.
                    // Nếu fragment không còn được gắn vào activity, không làm gì cả.
                    if (!isAdded() || getContext() == null) {
                        return;
                    }

                    if (task.isSuccessful()) {
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Song song = document.toObject(Song.class);
                            song.setId(document.getId());
                            // Tránh thêm trùng lặp nếu có bài hát vừa ở local vừa ở online
                            if (!isSongInList(fullSongList, song)) {
                                fullSongList.add(song);
                            }
                        }
                    } else {
                        Toast.makeText(getContext(), "Lỗi tải nhạc online.", Toast.LENGTH_SHORT).show();
                    }

                    // Sau khi cả hai nguồn dữ liệu đã được tổng hợp (hoặc có lỗi), cập nhật UI
                    updateAndDisplayList();
                });
    }

    private void updateAndDisplayList() {
        // Sắp xếp lại danh sách (nếu cần)
        // Collections.sort(fullSongList, (s1, s2) -> s1.getTitle().compareToIgnoreCase(s2.getTitle()));

        // Cập nhật lại danh sách hiển thị
        filterSongs(searchView.getQuery().toString());
    }

    private boolean isSongInList(ArrayList<Song> list, Song songToFind) {
        for (Song song : list) {
            // Giả sử audioUrl là duy nhất để xác định một bài hát
            if (song.getAudioUrl() != null && song.getAudioUrl().equals(songToFind.getAudioUrl())) {
                return true;
            }
        }
        return false;
    }

    private void filterSongs(String text) {

        ArrayList<Song> sourceList = new ArrayList<>();

        // Bước 1: Chuẩn bị danh sách nguồn (sourceList) một cách chính xác
        if (isShowingFavorites) {
            // === SỬA LỖI TẠI ĐÂY ===
            // 1. Lấy danh sách ID yêu thích (đã là Set<String>)
            Set<String> favoriteIds = FavoritesManager.getAllFavoriteIds(requireContext());

            // 2. Lặp qua danh sách bài hát đầy đủ và so sánh trực tiếp
            for (Song song : fullSongList) {
                if (favoriteIds.contains(song.getId())) {
                    sourceList.add(song);
                }
            }
        } else {
            // Nếu ở tab "Tất cả", lấy toàn bộ danh sách
            sourceList.addAll(fullSongList);
        }

        // Bước 2: Luôn lọc và hiển thị từ sourceList đã được chuẩn bị
        displaySongList.clear();
        if (text.isEmpty()) {
            // <<--- SỬA LỖI: Sử dụng sourceList thay vì fullSongList ---<<
            displaySongList.addAll(sourceList);
        } else {
            String normalizedQuery = rm(text).toLowerCase();
            // <<--- SỬA LỖI: Lặp qua sourceList thay vì fullSongList ---<<
            for (Song song : sourceList) {
                String title = rm(song.getTitle()).toLowerCase();
                String artist = rm(song.getArtist()).toLowerCase();
                if (title.contains(normalizedQuery) || artist.contains(normalizedQuery)) {
                    displaySongList.add(song);
                }
            }
        }

        // Cập nhật lại RecyclerView
        if(getActivity() != null) {
            getActivity().runOnUiThread(() -> adapter.notifyDataSetChanged());
        }
    }


    public Song getNextSong(Song current) {
        if (displaySongList.isEmpty()) return null;
        int idx = displaySongList.indexOf(current);
        if (idx == -1 || idx >= displaySongList.size() - 1) return displaySongList.get(0);
        return displaySongList.get(idx + 1);
    }

    public Song getPrevSong(Song current) {
        if (displaySongList.isEmpty()) return null;
        int idx = displaySongList.indexOf(current);
        if (idx <= 0) return displaySongList.get(displaySongList.size() - 1);
        return displaySongList.get(idx - 1);
    }

    private String rm(String s) {
        if (s == null) return "";
        String temp = Normalizer.normalize(s, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(temp).replaceAll("");
    }

    private void setupTabs() {
        updateTabUI(); // Cập nhật UI ban đầu
        tabAll.setOnClickListener(v -> {
            isShowingFavorites = false; // Chuyển sang chế độ không yêu thích
            updateTabUI();
            filterSongs(searchView.getQuery().toString());
        });

        tabFav.setOnClickListener(v -> {
            isShowingFavorites = true; // Chuyển sang chế độ yêu thích
            updateTabUI();
            filterSongs(searchView.getQuery().toString());
        });
    }

    //thêm mới
//    private void setupAuthButton() {
//        btnAuth.setOnClickListener(v -> {
//            // Tạo một Intent để mở LoginActivity
//            // Giả sử Activity đăng nhập của bạn có tên là LoginActivity.java
//            // Nếu tên khác, hãy thay đổi nó ở đây.
//            if (getActivity() != null) {
//                Intent intent = new Intent(getActivity(), LoginActivity.class);
//                startActivity(intent);
//            }
//        });
//    }

    // <<--- THÊM MỚI: Cập nhật màu sắc cho các tab ---<<
    private void updateTabUI() {
        if (!isAdded()) return;
        if (isShowingFavorites) {
            btnAll.setTextColor(getResources().getColor(android.R.color.darker_gray));
            btnFav.setTextColor(getResources().getColor(android.R.color.white));
        } else {
            btnAll.setTextColor(getResources().getColor(android.R.color.white));
            btnFav.setTextColor(getResources().getColor(android.R.color.darker_gray));
        }
    }

    private void setupMiniPlayerListeners() {
        // Nhấn vào cả layout miniplayer sẽ chuyển đến PlayerFragment
        miniPlayerLayout.setOnClickListener(v -> {
            if (main != null) {
                main.switchToPlayer();
            }
        });

        // Các nút điều khiển sẽ gọi đến MainActivity/MusicService
        miniPlayerPlayPause.setOnClickListener(v -> {
            if (main != null) {
                main.togglePlayPauseFromMiniPlayer();
            }
        });

        miniPlayerNext.setOnClickListener(v -> {
            if (main != null) {
                main.playNext();
            }
        });

        miniPlayerPrev.setOnClickListener(v -> {
            if (main != null) {
                main.playPrev();
            }
        });
    }

    public void updateMiniPlayerVisibilityAndState() {
        if (main == null || !main.isServiceBound()) {
            if(miniPlayerLayout != null) miniPlayerLayout.setVisibility(View.GONE);
            return;
        }

        musicService = main.getMusicService();
        Song currentSong = main.getCurrentSong();

        // Nếu có bài hát và service đang chạy -> hiện MiniPlayer
        if (musicService != null && currentSong != null) {
            miniPlayerLayout.setVisibility(View.VISIBLE);

            // Cập nhật thông tin
            miniPlayerTitle.setText(currentSong.getTitle());
            miniPlayerArtist.setText(currentSong.getArtist());
            Glide.with(requireContext())
                    .load(currentSong.getCoverUrl())
                    .transform(new RoundedCorners(8))
                    .placeholder(R.drawable.ic_launcher_background)
                    .into(miniPlayerCover);

            // Cập nhật nút Play/Pause
            if (musicService.getPlayer().isPlaying()) {
                miniPlayerPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            } else {
                miniPlayerPlayPause.setImageResource(android.R.drawable.ic_media_play);
            }

        } else {
            // Ngược lại, ẩn đi
            miniPlayerLayout.setVisibility(View.GONE);
        }
    }

    // <<--- SỬA LỖI: Làm cho hàm này thực sự hoạt động ---<<
// Hàm này được gọi từ MainActivity khi nút favorite trong PlayerFragment được nhấn
    public void onFavoritesChanged() {
        if (isAdded()) {
            // Chỉ cần lọc lại danh sách hiện tại để cập nhật (nếu đang ở tab yêu thích)
            filterSongs(searchView.getQuery().toString());
        }
    }
    public ArrayList<Song> getCurrentDisplayedList() {
        if (adapter != null) {
            // Giả sử adapter của bạn có một phương thức để lấy danh sách các bài hát nó đang giữ.
            // Thông thường, phương thức này có tên là getSongs(), getItems(), hoặc getList().
            return adapter.getSongs();
        }
        // Trả về một danh sách rỗng nếu adapter chưa sẵn sàng để tránh lỗi NullPointerException
        return new ArrayList<>();
    }
}
