package com.zamzam.music_app;

import android.content.ComponentName;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PlaylistActivity extends AppCompatActivity {
    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private PlaylistTrackAdapter adapter;
    private ItemTouchHelper touchHelper;
    private TextView emptyText;
    private long playlistId;

    private ListenableFuture<MediaController> controllerFuture;
    private MediaController controller;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist);
        db = AppDatabase.get(this);

        playlistId = getIntent().getLongExtra("id", -1);
        ((TextView) findViewById(R.id.playlistTitle)).setText(getIntent().getStringExtra("name"));
        emptyText = findViewById(R.id.emptyText);

        adapter = new PlaylistTrackAdapter();
        RecyclerView list = findViewById(R.id.trackList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        adapter.setListener(new PlaylistTrackAdapter.Listener() {
            @Override
            public void onTrackClick(int position) {
                play(position, false);
            }

            @Override
            public void onMenuClick(PlaylistTrackAdapter.Entry entry, View anchor) {
                showMenu(entry, anchor);
            }

            @Override
            public void onStartDrag(RecyclerView.ViewHolder holder) {
                touchHelper.startDrag(holder);
            }
        });

        touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {

            @Override
            public boolean isLongPressDragEnabled() {
                return false;   // тянем только за значок слева
            }

            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from,
                                  @NonNull RecyclerView.ViewHolder to) {
                adapter.move(from.getBindingAdapterPosition(), to.getBindingAdapterPosition());
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }

            @Override
            public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                super.clearView(rv, vh);
                saveOrder();    // отпустили палец: запоминаем новый порядок
            }
        });
        touchHelper.attachToRecyclerView(list);

        findViewById(R.id.playAllButton).setOnClickListener(v -> play(0, false));
        findViewById(R.id.shuffleButton).setOnClickListener(v -> play(0, true));
    }

    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
        load();
    }

    @Override
    protected void onStop() {
        MediaController.releaseFuture(controllerFuture);
        controller = null;
        super.onStop();
    }

    private void load() {
        executor.execute(() -> {
            List<PlaylistTrack> links = db.playlistDao().getTracks(playlistId);
            List<Long> ids = new ArrayList<>();
            for (PlaylistTrack l : links) ids.add(l.trackId);
            Map<Long, Track> byId = TrackScanner.byIds(this, ids);

            List<PlaylistTrackAdapter.Entry> entries = new ArrayList<>();
            for (PlaylistTrack l : links) {
                Track t = byId.get(l.trackId);
                if (t != null) entries.add(new PlaylistTrackAdapter.Entry(l, t));
            }
            runOnUiThread(() -> {
                adapter.setItems(entries);
                updateEmptyText();
            });
        });
    }

    private void updateEmptyText() {
        emptyText.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void saveOrder() {
        List<PlaylistTrack> links = new ArrayList<>();
        List<PlaylistTrackAdapter.Entry> items = adapter.getItems();
        for (int i = 0; i < items.size(); i++) {
            PlaylistTrack l = items.get(i).link;
            l.position = i;
            links.add(l);
        }
        executor.execute(() -> db.playlistDao().updateTracks(links));
    }

    private void play(int startIndex, boolean shuffle) {
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show();
            return;
        }
        List<PlaylistTrackAdapter.Entry> entries = new ArrayList<>(adapter.getItems());
        if (entries.isEmpty()) return;
        if (shuffle) {
            Collections.shuffle(entries);
            startIndex = 0;
        }
        List<MediaItem> items = new ArrayList<>();
        for (PlaylistTrackAdapter.Entry e : entries) items.add(e.track.toMediaItem());
        controller.setMediaItems(items, startIndex, 0);
        controller.prepare();
        controller.play();
    }

    private void showMenu(PlaylistTrackAdapter.Entry entry, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "Слушать следующим");
        menu.getMenu().add(0, 2, 1, "Добавить в очередь");
        menu.getMenu().add(0, 3, 2, "Убрать из плейлиста");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    playNext(entry.track);
                    break;
                case 2:
                    addToQueue(entry.track);
                    break;
                case 3:
                    removeFromPlaylist(entry);
                    break;
            }
            return true;
        });
        menu.show();
    }

    private void playNext(Track track) {
        if (controller == null) return;
        if (controller.getMediaItemCount() == 0) {
            startWith(track);
            return;
        }
        controller.addMediaItem(controller.getCurrentMediaItemIndex() + 1, track.toMediaItem());
        Toast.makeText(this, "Сыграет следующим", Toast.LENGTH_SHORT).show();
    }

    private void addToQueue(Track track) {
        if (controller == null) return;
        if (controller.getMediaItemCount() == 0) {
            startWith(track);
            return;
        }
        controller.addMediaItem(track.toMediaItem());
        Toast.makeText(this, "Добавлено в очередь", Toast.LENGTH_SHORT).show();
    }

    private void startWith(Track track) {
        controller.setMediaItem(track.toMediaItem());
        controller.prepare();
        controller.play();
    }

    private void removeFromPlaylist(PlaylistTrackAdapter.Entry entry) {
        int pos = adapter.getItems().indexOf(entry);
        if (pos >= 0) adapter.remove(pos);
        updateEmptyText();
        executor.execute(() -> db.playlistDao().deleteTrack(entry.link.id));
    }

}
