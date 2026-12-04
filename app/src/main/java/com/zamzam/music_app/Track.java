package com.zamzam.music_app;

import android.net.Uri;

import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;

public class Track {
    public final long id;
    public final String title;
    public final String artist;
    public final long durationMs;
    public final Uri uri;

    public Track(long id, String title, String artist, long durationMs, Uri uri) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.durationMs = durationMs;
        this.uri = uri;
    }
    public MediaItem toMediaItem() {
        return new MediaItem.Builder()
                .setMediaId(String.valueOf(id))
                .setUri(uri)
                .setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist(artist)
                        .build())
                .build();
    }
}