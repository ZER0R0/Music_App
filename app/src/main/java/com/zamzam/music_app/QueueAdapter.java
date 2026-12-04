package com.zamzam.music_app;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.media3.common.MediaItem;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.VH> {

    public interface OnItemClick {
        void onClick(int position);
    }

    private final List<MediaItem> items = new ArrayList<>();
    private int current = -1;
    private OnItemClick listener;

    public void setOnItemClick(OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<MediaItem> newItems, int currentIndex) {
        items.clear();
        items.addAll(newItems);
        current = currentIndex;
        notifyDataSetChanged();
    }

    public void setCurrent(int index) {
        int old = current;
        current = index;
        if (old >= 0 && old < items.size()) notifyItemChanged(old);
        if (index >= 0 && index < items.size()) notifyItemChanged(index);
    }

    // трек перетащили с позиции from на позицию to
    public void move(int from, int to) {
        MediaItem item = items.remove(from);
        items.add(to, item);
        if (current == from) current = to;
        else if (from < current && to >= current) current--;
        else if (from > current && to <= current) current++;
        notifyItemMoved(from, to);
    }

    public void remove(int position) {
        items.remove(position);
        if (position < current) current--;
        notifyItemRemoved(position);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MediaItem item = items.get(position);
        boolean isCurrent = position == current;

        CharSequence t = item.mediaMetadata.title;
        String title = t == null ? "Без названия" : t.toString();
        CharSequence a = item.mediaMetadata.artist;

        holder.title.setText(isCurrent ? "▶ " + title : title);
        holder.title.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
        holder.artist.setText(a == null ? "" : a.toString());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(holder.getBindingAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title, artist;

        VH(View v) {
            super(v);
            title = v.findViewById(android.R.id.text1);
            artist = v.findViewById(android.R.id.text2);
        }
    }
}