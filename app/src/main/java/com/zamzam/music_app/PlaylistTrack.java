package com.zamzam.music_app;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        foreignKeys = @ForeignKey(
                entity = Playlist.class,
                parentColumns = "id",
                childColumns = "playlistId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("playlistId")})
public class PlaylistTrack {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long playlistId;
    public long trackId;    // id трека из MediaStore
    public int position;    // порядок внутри плейлиста
}
