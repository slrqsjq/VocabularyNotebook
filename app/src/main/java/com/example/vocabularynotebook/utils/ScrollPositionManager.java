package com.example.vocabularynotebook.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class ScrollPositionManager {
    private static final String PREFS_NAME = "scroll_positions";
    private static final String KEY_TODAY = "today_position";
    private static final String KEY_HISTORY_ALL = "history_all_position";
    private static final String KEY_HISTORY_MASTERED = "history_mastered_position";
    private static final String KEY_HISTORY_NOT_MASTERED = "history_not_mastered_position";

    private final SharedPreferences prefs;

    public ScrollPositionManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveTodayPosition(int position) {
        prefs.edit().putInt(KEY_TODAY, position).apply();
    }

    public int getTodayPosition() {
        return prefs.getInt(KEY_TODAY, 0);
    }

    public void saveHistoryPosition(String filter, int position) {
        String key;
        switch (filter) {
            case "mastered":
                key = KEY_HISTORY_MASTERED;
                break;
            case "not_mastered":
                key = KEY_HISTORY_NOT_MASTERED;
                break;
            default:
                key = KEY_HISTORY_ALL;
                break;
        }
        prefs.edit().putInt(key, position).apply();
    }

    public int getHistoryPosition(String filter) {
        String key;
        switch (filter) {
            case "mastered":
                key = KEY_HISTORY_MASTERED;
                break;
            case "not_mastered":
                key = KEY_HISTORY_NOT_MASTERED;
                break;
            default:
                key = KEY_HISTORY_ALL;
                break;
        }
        return prefs.getInt(key, 0);
    }
}