package com.zamzam.music_app;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class Folder {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String relativePath;   // например "Music/Rock/"
    public String displayName;
}
