package com.zamzam.music_app;

import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class PlaylistTrackAdapter extends RecyclerView.Adapter<PlaylistTrackAdapter.VH> {

    // одна строка плейлиста: запись из базы + сам трек
    public static class Entry {
        public final PlaylistTrack link;
        public final Track track;

        public Entry(PlaylistTrack link, Track track) {
            this.link = link;
            this.track = track;
        }
    }

    public interface Listener {
        void onTrackClick(int position);
        void onMenuClick(Entry entry, View anchor);
        void onStartDrag(RecyclerView.ViewHolder holder);
    }

    private final List<Entry> items = new ArrayList<>();
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public List<Entry> getItems() {
        return items;
    }

    public void setItems(List<Entry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public void move(int from, int to) {
        Entry e = items.remove(from);
        items.add(to, e);
        notifyItemMoved(from, to);
    }

    public void remove(int position) {
        items.remove(position);
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_playlist_track, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Entry e = items.get(position);
        holder.title.setText(e.track.title);
        holder.artist.setText(e.track.artist);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTrackClick(holder.getBindingAdapterPosition());
        });
        holder.menuButton.setOnClickListener(v -> {
            if (listener != null) listener.onMenuClick(items.get(holder.getBindingAdapterPosition()), v);
        });
        holder.dragHandle.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && listener != null) {
                listener.onStartDrag(holder);
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, artist;
        final ImageButton menuButton;
        final ImageView dragHandle;

        VH(View v) {
            super(v);
            title = v.findViewById(R.id.title);
            artist = v.findViewById(R.id.artist);
            menuButton = v.findViewById(R.id.menuButton);
            dragHandle = v.findViewById(R.id.dragHandle);
        }
    }
}