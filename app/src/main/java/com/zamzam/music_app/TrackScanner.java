package com.zamzam.music_app;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TrackScanner {
    public static List<Track> scan(Context context, List<Folder> folders) {
        List<Track> result = new ArrayList<>();
        if (folders.isEmpty()) return result;

        StringBuilder selection = new StringBuilder(
                MediaStore.Audio.Media.IS_MUSIC + " != 0 AND "
                        + MediaStore.Audio.Media.DURATION + " >= 30000 AND (");
        String[] args = new String[folders.size()];
        for (int i = 0; i < folders.size(); i++) {
            if (i > 0) selection.append(" OR ");
            selection.append(MediaStore.Audio.Media.RELATIVE_PATH).append(" LIKE ?");
            args[i] = folders.get(i).relativePath + "%";
        }
        selection.append(")");

        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION
        };

        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        try (Cursor c = context.getContentResolver().query(
                collection, projection, selection.toString(), args,
                MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            if (c == null) return result;
            while (c.moveToNext()) {
                long id = c.getLong(0);
                result.add(new Track(id, c.getString(1), c.getString(2), c.getLong(3),
                        ContentUris.withAppendedId(collection, id)));
            }
        }
        return result;
    }
    public static Map<Long, Track> byIds(Context context, List<Long> ids) {
        Map<Long, Track> result = new HashMap<>();
        if (ids.isEmpty()) return result;

        StringBuilder in = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) in.append(",");
            in.append(ids.get(i));
        }
        String selection = MediaStore.Audio.Media._ID + " IN (" + in + ")";

        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION
        };
        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        try (Cursor c = context.getContentResolver().query(collection, projection, selection, null, null)) {
            if (c == null) return result;
            while (c.moveToNext()) {
                long id = c.getLong(0);
                result.put(id, new Track(id, c.getString(1), c.getString(2), c.getLong(3),
                        ContentUris.withAppendedId(collection, id)));
            }
        }
        return result;
    }
}
