package com.example.musicapp;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

public final class FavoritesManager {
    private static final String PREF = "favorites_prefs";
    private static final String KEY_SET = "fav_audio_ids";

    private FavoritesManager() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static Set<String> getSet(Context ctx) {
        return new HashSet<>(sp(ctx).getStringSet(KEY_SET, new HashSet<>()));
    }

    private static void saveSet(Context ctx, Set<String> s) {
        sp(ctx).edit().putStringSet(KEY_SET, s).apply();
    }

    public static boolean isFavorite(Context ctx, String songId) {
        if (songId == null || songId.isEmpty()) return false;
        return getSet(ctx).contains(songId);
    }

    public static void addFavorite(Context ctx, String songId) {
        if (songId == null || songId.isEmpty()) return;
        Set<String> s = getSet(ctx);
        s.add(songId);
        saveSet(ctx, s);
    }

    public static void removeFavorite(Context ctx, String songId) {
        if (songId == null || songId.isEmpty()) return;
        Set<String> s = getSet(ctx);
        s.remove(songId);
        saveSet(ctx, s);
    }

    public static Set<String> getAllFavoriteIds(Context ctx) {
        return getSet(ctx);
    }
}
