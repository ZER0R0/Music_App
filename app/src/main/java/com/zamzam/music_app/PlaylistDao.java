package com.zamzam.music_app;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PlaylistDao {
    @Query("DELETE FROM PlaylistTrack WHERE id = :id")
    void deleteTrack(long id);

    @Update
    void updateTracks(List<PlaylistTrack> tracks);
    @Insert
    long insert(Playlist playlist);

    @Query("UPDATE Playlist SET name = :name WHERE id = :id")
    void rename(long id, String name);

    @Query("DELETE FROM Playlist WHERE id = :id")
    void delete(long id);

    @Query("SELECT * FROM Playlist ORDER BY name COLLATE NOCASE")
    List<Playlist> getAll();

    @Query("SELECT p.id AS id, p.name AS name, COUNT(t.id) AS trackCount " +
            "FROM Playlist p LEFT JOIN PlaylistTrack t ON t.playlistId = p.id " +
            "GROUP BY p.id ORDER BY p.name COLLATE NOCASE")
    List<PlaylistInfo> getAllWithCounts();

    @Insert
    void insertTrack(PlaylistTrack track);

    @Query("SELECT * FROM PlaylistTrack WHERE playlistId = :playlistId ORDER BY position")
    List<PlaylistTrack> getTracks(long playlistId);

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM PlaylistTrack WHERE playlistId = :playlistId")
    int nextPosition(long playlistId);
}
