package com.zamzam.music_app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlaylistsActivity extends AppCompatActivity {
    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private PlaylistAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlists);
        db = AppDatabase.get(this);

        adapter = new PlaylistAdapter();
        RecyclerView list = findViewById(R.id.playlistList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.createPlaylistButton).setOnClickListener(v ->
                Dialogs.askName(this, "Новый плейлист", "", name -> executor.execute(() -> {
                    Playlist p = new Playlist();
                    p.name = name;
                    db.playlistDao().insert(p);
                    refresh();
                })));

        adapter.setListener(new PlaylistAdapter.Listener() {
            @Override
            public void onOpen(PlaylistInfo playlist) {
                Intent intent = new Intent(PlaylistsActivity.this, PlaylistActivity.class);
                intent.putExtra("id", playlist.id);
                intent.putExtra("name", playlist.name);
                startActivity(intent);
            }

            @Override
            public void onMenu(PlaylistInfo playlist, View anchor) {
                showMenu(playlist, anchor);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        executor.execute(() -> {
            List<PlaylistInfo> items = db.playlistDao().getAllWithCounts();
            runOnUiThread(() -> adapter.setItems(items));
        });
    }

    private void showMenu(PlaylistInfo playlist, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "Переименовать");
        menu.getMenu().add(0, 2, 1, "Удалить");
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                Dialogs.askName(this, "Переименовать", playlist.name, name ->
                        executor.execute(() -> {
                            db.playlistDao().rename(playlist.id, name);
                            refresh();
                        }));
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Удалить плейлист «" + playlist.name + "»?")
                        .setMessage("Сами треки на телефоне не удалятся.")
                        .setPositiveButton("Удалить", (d, w) -> executor.execute(() -> {
                            db.playlistDao().delete(playlist.id);
                            refresh();
                        }))
                        .setNegativeButton("Отмена", null)
                        .show();
            }
            return true;
        });
        menu.show();
    }
}
