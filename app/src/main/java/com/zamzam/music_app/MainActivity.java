package com.zamzam.music_app;

import android.Manifest;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Size;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private ImageView coverView;
    private String coverShownFor = "";
    private final ExecutorService coverExecutor = Executors.newSingleThreadExecutor();
    private View playerBar;
    private TextView nowTitle, nowArtist;
    private ImageButton playPauseButton;
    private SeekBar seekBar;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable progressUpdater = new Runnable() {
        @Override
        public void run() {
            if (controller != null && controller.getDuration() > 0) {
                seekBar.setMax((int) controller.getDuration());
                seekBar.setProgress((int) controller.getCurrentPosition());
            }
            handler.postDelayed(this, 500);
        }
    };

    private final Player.Listener playerListener = new Player.Listener() {
        @Override
        public void onMediaItemTransition(MediaItem mediaItem, int reason) {
            updatePlayerBar();
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            updatePlayerBar();
        }

        @Override
        public void onPlaybackStateChanged(int state) {
            updatePlayerBar();
        }
    };
    private ListenableFuture<MediaController> controllerFuture;
    private MediaController controller;
    private List<Track> currentTracks = new ArrayList<>();

    private final ActivityResultLauncher<String> notificationLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });
    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TrackAdapter adapter;
    private TextView foldersText;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    refresh();
                } else {
                    Toast.makeText(this, "Без доступа плеер не найдёт музыку", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<android.net.Uri> folderLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(), uri -> {
                if (uri == null) return;
                String path = relativePathFrom(uri);

                Folder folder = new Folder();
                folder.relativePath = path;
                folder.displayName = path.isEmpty() ? "Вся память" : path;

                executor.execute(() -> {
                    for (Folder f : db.folderDao().getAll()) {
                        if (f.relativePath.equals(folder.relativePath)) return;   // уже добавлена
                    }
                    db.folderDao().insert(folder);

                    boolean empty = TrackScanner.scan(this, java.util.Collections.singletonList(folder)).isEmpty();
                    if (empty) {
                        runOnUiThread(() -> Toast.makeText(this,
                                "В папке «" + folder.displayName + "» музыка не найдена",
                                Toast.LENGTH_LONG).show());
                    }
                    refresh();
                });
            });

    private String audioPermission() {
        return Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.get(this);
        foldersText = findViewById(R.id.foldersText);
        foldersText.setOnClickListener(v -> showFoldersDialog());

        adapter = new TrackAdapter();
        RecyclerView list = findViewById(R.id.trackList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        adapter.setListener(new TrackAdapter.Listener() {
            @Override
            public void onTrackClick(int position) {
                playFrom(position);
            }

            @Override
            public void onMenuClick(Track track, View anchor) {
                showTrackMenu(track, anchor);
            }
        });
        playerBar = findViewById(R.id.playerBar);
        nowTitle = findViewById(R.id.nowTitle);
        nowArtist = findViewById(R.id.nowArtist);
        playPauseButton = findViewById(R.id.playPauseButton);
        seekBar = findViewById(R.id.seekBar);

        coverView = findViewById(R.id.coverView);
        findViewById(R.id.queueButton).setOnClickListener(v ->
                startActivity(new Intent(this, QueueActivity.class)));
        findViewById(R.id.prevButton).setOnClickListener(v -> {
            if (controller != null) controller.seekToPrevious();
        });
        findViewById(R.id.nextButton).setOnClickListener(v -> {
            if (controller != null) controller.seekToNext();
        });
        playPauseButton.setOnClickListener(v -> {
            if (controller == null) return;
            if (controller.isPlaying()) controller.pause();
            else controller.play();
        });
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && controller != null) controller.seekTo(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) { }

            @Override
            public void onStopTrackingTouch(SeekBar bar) { }
        });

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }

        Button addFolder = findViewById(R.id.addFolderButton);
        addFolder.setOnClickListener(v -> folderLauncher.launch(null));

        findViewById(R.id.playlistsButton).setOnClickListener(v ->
                startActivity(new Intent(this, PlaylistsActivity.class)));

        if (ContextCompat.checkSelfPermission(this, audioPermission())
                != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(audioPermission());
        } else {
            refresh();
        }
    }

    // читает папки из базы, ищет в них музыку и обновляет экран
    private void refresh() {
        executor.execute(() -> {
            List<Folder> folders = db.folderDao().getAll();
            List<Track> tracks = TrackScanner.scan(this, folders);

            StringBuilder sb = new StringBuilder();
            for (Folder f : folders) sb.append(f.displayName).append("  ");
            String text = folders.isEmpty()
                    ? "Папки не выбраны"
                    : "Папки: " + sb + "(треков: " + tracks.size() + ")\nНажми сюда, чтобы удалить папки";

            runOnUiThread(() -> {
                adapter.setTracks(tracks);
                foldersText.setText(text);
                currentTracks = tracks;
            });
        });
    }
    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
                controller.addListener(playerListener);
                updatePlayerBar();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
        handler.post(progressUpdater);
    }

    @Override
    protected void onStop() {
        handler.removeCallbacks(progressUpdater);
        if (controller != null) controller.removeListener(playerListener);
        MediaController.releaseFuture(controllerFuture);
        controller = null;
        super.onStop();
    }

    private MediaItem toMediaItem(Track t) {
        return new MediaItem.Builder()
                .setMediaId(String.valueOf(t.id))
                .setUri(t.uri)
                .setMediaMetadata(new MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .build())
                .build();
    }

    private void playFrom(int position) {
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show();
            return;
        }
        List<MediaItem> items = new ArrayList<>();
        for (Track t : currentTracks) items.add(toMediaItem(t));
        controller.setMediaItems(items, position, 0);
        controller.prepare();
        controller.play();
    }

    private void showTrackMenu(Track track, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "Добавить в плейлист");
        menu.getMenu().add(0, 2, 1, "Слушать следующим");
        menu.getMenu().add(0, 3, 2, "Добавить в очередь");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    addToPlaylist(track);
                    break;
                case 2:
                    break;
                case 3:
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
        controller.addMediaItem(controller.getCurrentMediaItemIndex() + 1, toMediaItem(track));
        Toast.makeText(this, "Сыграет следующим", Toast.LENGTH_SHORT).show();
    }

    private void addToQueue(Track track) {
        if (controller == null) return;
        if (controller.getMediaItemCount() == 0) {
            startWith(track);
            return;
        }
        controller.addMediaItem(toMediaItem(track));
        Toast.makeText(this, "Добавлено в очередь", Toast.LENGTH_SHORT).show();
    }

    // если очередь пуста, трек сразу начинает играть
    private void startWith(Track track) {
        controller.setMediaItem(toMediaItem(track));
        controller.prepare();
        controller.play();
    }
    private void updatePlayerBar() {
        if (controller == null || controller.getMediaItemCount() == 0) {
            playerBar.setVisibility(View.GONE);
            return;
        }
        playerBar.setVisibility(View.VISIBLE);
        MediaMetadata md = controller.getMediaMetadata();
        nowTitle.setText(md.title);
        nowArtist.setText(md.artist);
        playPauseButton.setImageResource(controller.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        MediaItem current = controller.getCurrentMediaItem();
        if (current != null) loadCover(current.mediaId);
    }
    private void loadCover(String mediaId) {
        if (mediaId.equals(coverShownFor)) return;   // эта обложка уже показана
        coverShownFor = mediaId;
        coverView.setImageResource(R.drawable.ic_music_note);

        coverExecutor.execute(() -> {
            Bitmap bitmap = null;
            try {
                Uri uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, Long.parseLong(mediaId));
                bitmap = getContentResolver().loadThumbnail(uri, new Size(256, 256), null);
            } catch (Exception ignored) {
                // у трека нет обложки, останется значок ноты
            }
            Bitmap result = bitmap;
            runOnUiThread(() -> {
                // проверка нужна, чтобы медленная загрузка не перекрыла обложку уже другого трека
                if (mediaId.equals(coverShownFor) && result != null) {
                    coverView.setImageBitmap(result);
                }
            });
        });
    }
    private void addToPlaylist(Track track) {
        executor.execute(() -> {
            List<Playlist> playlists = db.playlistDao().getAll();
            runOnUiThread(() -> {
                String[] names = new String[playlists.size() + 1];
                names[0] = "＋ Новый плейлист";
                for (int i = 0; i < playlists.size(); i++) names[i + 1] = playlists.get(i).name;

                new AlertDialog.Builder(this)
                        .setTitle("Добавить в плейлист")
                        .setItems(names, (d, which) -> {
                            if (which == 0) {
                                Dialogs.askName(this, "Новый плейлист", "", name ->
                                        executor.execute(() -> {
                                            Playlist p = new Playlist();
                                            p.name = name;
                                            long id = db.playlistDao().insert(p);
                                            insertIntoPlaylist(id, track);
                                        }));
                            } else {
                                long id = playlists.get(which - 1).id;
                                executor.execute(() -> insertIntoPlaylist(id, track));
                            }
                        })
                        .show();
            });
        });
    }

    // вызывать только из фонового потока
    private void insertIntoPlaylist(long playlistId, Track track) {
        PlaylistTrack pt = new PlaylistTrack();
        pt.playlistId = playlistId;
        pt.trackId = track.id;
        pt.position = db.playlistDao().nextPosition(playlistId);
        db.playlistDao().insertTrack(pt);
        runOnUiThread(() -> Toast.makeText(this, "Добавлено в плейлист", Toast.LENGTH_SHORT).show());
    }
    private void showFoldersDialog() {
        executor.execute(() -> {
            List<Folder> folders = db.folderDao().getAll();
            runOnUiThread(() -> {
                if (folders.isEmpty()) {
                    Toast.makeText(this, "Папки не выбраны", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] names = new String[folders.size()];
                boolean[] checked = new boolean[folders.size()];
                for (int i = 0; i < folders.size(); i++) names[i] = folders.get(i).displayName;

                new AlertDialog.Builder(this)
                        .setTitle("Отметь папки для удаления")
                        .setMultiChoiceItems(names, checked,
                                (d, which, isChecked) -> checked[which] = isChecked)
                        .setPositiveButton("Удалить выбранные", (d, w) -> executor.execute(() -> {
                            for (int i = 0; i < folders.size(); i++) {
                                if (checked[i]) db.folderDao().delete(folders.get(i));
                            }
                            refresh();
                        }))
                        .setNegativeButton("Отмена", null)
                        .show();
            });
        });
    }
    private String relativePathFrom(Uri treeUri) {
        String docId = DocumentsContract.getTreeDocumentId(treeUri);
        String path;

        if (docId.startsWith("raw:")) {
            path = docId.substring(4);   // например "/storage/emulated/0/Download/Rock"
            String root = Environment.getExternalStorageDirectory().getAbsolutePath() + "/";
            path = path.startsWith(root) ? path.substring(root.length()) : "";

        } else if (docId.equals("downloads")) {
            path = "Download";

        } else {
            int colon = docId.indexOf(':');
            String idPart = colon >= 0 ? docId.substring(colon + 1) : docId;

            if (idPart.matches("\\d+")) {
                // это не путь, а номер записи в MediaStore: спрашиваем у системы, где эта папка
                path = pathFromMediaStoreId(Long.parseLong(idPart), treeUri, docId);
            } else {
                path = idPart;           // обычный случай: "Music/Rock"
            }
        }

        if (!path.isEmpty() && !path.endsWith("/")) path += "/";
        return path;
    }

    private String pathFromMediaStoreId(long id, Uri treeUri, String docId) {
        Uri uri = MediaStore.Files.getContentUri("external", id);
        String[] projection = {MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.DISPLAY_NAME};
        try (Cursor c = getContentResolver().query(uri, projection, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String rel = c.getString(0) == null ? "" : c.getString(0);
                return rel + c.getString(1);          // например "Download/Rock"
            }
        } catch (Exception ignored) { }

        // запасной вариант: берём только имя папки и считаем, что она лежит в Download
        Uri docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
        try (Cursor c = getContentResolver().query(docUri,
                new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return "Download/" + c.getString(0);
        } catch (Exception ignored) { }
        return "";
    }
}