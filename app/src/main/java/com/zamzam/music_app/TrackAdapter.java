package com.zamzam.music_app;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.zamzam.music_app.R;
import com.zamzam.music_app.Track;

import java.util.ArrayList;
import java.util.List;

public class TrackAdapter extends RecyclerView.Adapter<TrackAdapter.VH> {

    public interface Listener {
        void onTrackClick(int position);
        void onMenuClick(Track track, View anchor);
    }

    private List<Track> tracks = new ArrayList<>();
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setTracks(List<Track> tracks) {
        this.tracks = tracks;
        notifyDataSetChanged();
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
        Track t = tracks.get(position);
        holder.title.setText(t.title);
        holder.artist.setText(t.artist);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTrackClick(holder.getBindingAdapterPosition());
        });
        holder.menuButton.setOnClickListener(v -> {
            if (listener != null) listener.onMenuClick(tracks.get(holder.getBindingAdapterPosition()), v);
        });
    }

    @Override
    public int getItemCount() {
        return tracks.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, artist;
        final ImageButton menuButton;

        VH(View v) {
            super(v);
            title = v.findViewById(R.id.title);
            artist = v.findViewById(R.id.artist);
            menuButton = v.findViewById(R.id.menuButton);
        }
    }
}