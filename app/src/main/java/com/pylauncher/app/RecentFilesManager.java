package com.pylauncher.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecentFilesManager {

    private static final String PREFS_NAME  = "pylauncher_prefs";
    private static final String KEY_RECENT  = "recent_files";
    private static final int    MAX_RECENT  = 15;

    public static class RecentFile {
        public final String path;
        public final String name;
        public final String lastRun; // formatted timestamp

        public RecentFile(String path, String name, String lastRun) {
            this.path    = path;
            this.name    = name;
            this.lastRun = lastRun;
        }
    }

    private final SharedPreferences prefs;

    public RecentFilesManager(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void addFile(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        String now  = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(new Date());

        List<RecentFile> list = getFiles();
        // Remove existing entry for same path
        list.removeIf(f -> f.path.equals(path));
        // Add to front
        list.add(0, new RecentFile(path, name, now));
        // Trim
        while (list.size() > MAX_RECENT) list.remove(list.size() - 1);

        saveFiles(list);
    }

    public void removeFile(String path) {
        List<RecentFile> list = getFiles();
        list.removeIf(f -> f.path.equals(path));
        saveFiles(list);
    }

    public List<RecentFile> getFiles() {
        List<RecentFile> result = new ArrayList<>();
        try {
            String json = prefs.getString(KEY_RECENT, "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                result.add(new RecentFile(
                    o.getString("path"),
                    o.getString("name"),
                    o.getString("lastRun")
                ));
            }
        } catch (Exception ignored) {}
        return result;
    }

    private void saveFiles(List<RecentFile> files) {
        try {
            JSONArray arr = new JSONArray();
            for (RecentFile f : files) {
                JSONObject o = new JSONObject();
                o.put("path",    f.path);
                o.put("name",    f.name);
                o.put("lastRun", f.lastRun);
                arr.put(o);
            }
            prefs.edit().putString(KEY_RECENT, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void clearAll() {
        prefs.edit().remove(KEY_RECENT).apply();
    }
}
