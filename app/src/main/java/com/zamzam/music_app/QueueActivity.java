package com.zamzam.music_app;

import android.content.ComponentName;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.ArrayList;
import java.util.List;

public class QueueActivity extends AppCompatActivity {
    private ListenableFuture<MediaController> controllerFuture;
    private MediaController controller;
    private QueueAdapter adapter;
    private RecyclerView list;

    private final Player.Listener playerListener = new Player.Listener() {
        @Override
        public void onMediaItemTransition(MediaItem mediaItem, int reason) {
            if (controller != null) adapter.setCurrent(controller.getCurrentMediaItemIndex());
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_queue);

        adapter = new QueueAdapter();
        list = findViewById(R.id.queueList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        adapter.setOnItemClick(position -> {
            if (controller != null) {
                controller.seekTo(position, 0);
                controller.play();
            }
        });

        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                int from = viewHolder.getBindingAdapterPosition();
                int to = target.getBindingAdapterPosition();
                adapter.move(from, to);
                if (controller != null) controller.moveMediaItem(from, to);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                adapter.remove(pos);
                if (controller != null) controller.removeMediaItem(pos);
            }
        });
        helper.attachToRecyclerView(list);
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

                List<MediaItem> items = new ArrayList<>();
                for (int i = 0; i < controller.getMediaItemCount(); i++) {
                    items.add(controller.getMediaItemAt(i));
                }
                int current = controller.getCurrentMediaItemIndex();
                adapter.setItems(items, current);
                if (current >= 0) list.scrollToPosition(current);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @Override
    protected void onStop() {
        if (controller != null) controller.removeListener(playerListener);
        MediaController.releaseFuture(controllerFuture);
        controller = null;
        super.onStop();
    }
}
