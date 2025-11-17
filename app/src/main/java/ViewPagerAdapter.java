// File: app/src/main/java/com/example/musicapp/ViewPagerAdapter.java
package com.example.musicapp;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ViewPagerAdapter extends FragmentStateAdapter {

    public ViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 1:
                return new PlayerFragment(); // Luôn tạo mới
            case 2:
                return new LyricsFragment(); // Luôn tạo mới
            default: // case 0
                return new PlaylistFragment(); // Luôn tạo mới
        }
    }

    @Override
    public int getItemCount() {
        return 3; // Chỉ có Playlist và Player
    }
}
