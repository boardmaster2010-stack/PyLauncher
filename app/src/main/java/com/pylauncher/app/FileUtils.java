package com.pylauncher.app;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Konvertiert Android content:// URIs in echte Dateipfade.
 * Kompatibel mit Android 5.0 bis 15.
 */
public class FileUtils {

    /**
     * Gibt den absoluten Dateipfad für eine URI zurück.
     * Kopiert die Datei in den Cache falls nötig (Android 10+).
     */
    public static String getPath(Context ctx, Uri uri) {
        // Direct file URI
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            return uri.getPath();
        }

        // Android 4.4+ Document URI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT
                && DocumentsContract.isDocumentUri(ctx, uri)) {

            String authority = uri.getAuthority();

            // External storage
            if ("com.android.externalstorage.documents".equals(authority)) {
                String docId = DocumentsContract.getDocumentId(uri);
                String[] split = docId.split(":");
                String type = split[0];
                if ("primary".equalsIgnoreCase(type)) {
                    return Environment.getExternalStorageDirectory() + "/" + split[1];
                }
                // SD card
                return "/storage/" + type + "/" + split[1];
            }

            // Downloads
            if ("com.android.providers.downloads.documents".equals(authority)) {
                try {
                    String docId = DocumentsContract.getDocumentId(uri);
                    if (docId.startsWith("raw:")) {
                        return docId.substring(4);
                    }
                    Uri contentUri = ContentUris.withAppendedId(
                        Uri.parse("content://downloads/public_downloads"),
                        Long.parseLong(docId)
                    );
                    return queryContentResolver(ctx, contentUri, null, null);
                } catch (Exception e) {
                    return copyToCache(ctx, uri);
                }
            }

            // Media
            if ("com.android.providers.media.documents".equals(authority)) {
                String docId = DocumentsContract.getDocumentId(uri);
                String[] split = docId.split(":");
                Uri contentUri = null;
                switch (split[0]) {
                    case "image": contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI; break;
                    case "video": contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI; break;
                    case "audio": contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI; break;
                }
                if (contentUri != null) {
                    return queryContentResolver(ctx, contentUri,
                            MediaStore.MediaColumns._ID + "=?", new String[]{split[1]});
                }
            }
        }

        // Content URI
        if ("content".equalsIgnoreCase(uri.getScheme())) {
            String path = queryContentResolver(ctx, uri, null, null);
            if (path != null) return path;
            // Android 10+ Scoped Storage — copy to cache
            return copyToCache(ctx, uri);
        }

        return null;
    }

    private static String queryContentResolver(Context ctx, Uri uri,
                                                String selection, String[] selectionArgs) {
        try (Cursor cursor = ctx.getContentResolver().query(
                uri, new String[]{MediaStore.MediaColumns.DATA},
                selection, selectionArgs, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int col = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA);
                return cursor.getString(col);
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Kopiert eine Datei aus dem Content-Provider in den App-Cache.
     * Wird für Android 10+ Scoped Storage benötigt.
     */
    public static String copyToCache(Context ctx, Uri uri) {
        try {
            String name = getFileName(ctx, uri);
            if (name == null) name = "script_" + System.currentTimeMillis() + ".py";

            File cacheFile = new File(ctx.getCacheDir(), name);
            try (InputStream in = ctx.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(cacheFile)) {
                if (in == null) return null;
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            return cacheFile.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    public static String getFileName(Context ctx, Uri uri) {
        if ("file".equals(uri.getScheme())) {
            return new File(uri.getPath()).getName();
        }
        try (Cursor c = ctx.getContentResolver().query(
                uri, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static boolean isPythonFile(String name) {
        return name != null && name.toLowerCase().endsWith(".py");
    }
}
