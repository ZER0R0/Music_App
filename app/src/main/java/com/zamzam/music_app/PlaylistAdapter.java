package com.zamzam.music_app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.VH> {

    public interface Listener {
        void onOpen(PlaylistInfo playlist);
        void onMenu(PlaylistInfo playlist, View anchor);
    }

    private List<PlaylistInfo> items = new ArrayList<>();
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<PlaylistInfo> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    private static String tracksText(int n) {
        String word;
        if (n % 10 == 1 && n % 100 != 11) word = "трек";
        else if (n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 10 || n % 100 >= 20)) word = "трека";
        else word = "треков";
        return n + " " + word;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_track, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        PlaylistInfo p = items.get(position);
        holder.title.setText(p.name);
        holder.count.setText(tracksText(p.trackCount));
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onOpen(items.get(holder.getBindingAdapterPosition()));
        });
        holder.menuButton.setOnClickListener(v -> {
            if (listener != null) listener.onMenu(items.get(holder.getBindingAdapterPosition()), v);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, count;
        final ImageButton menuButton;

        VH(View v) {
            super(v);
            title = v.findViewById(R.id.title);
            count = v.findViewById(R.id.artist);
            menuButton = v.findViewById(R.id.menuButton);
        }
    }
}
