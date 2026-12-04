package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

/** Up to five real records followed by a user-activated See all card. */
final class HomeSectionAdapter<T> extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    interface Bind<T> { void bind(View view, T item); }
    private final List<T> items;
    private final int layout, seeAllLabel;
    private final Bind<T> bind;
    private final Runnable seeAll;

    HomeSectionAdapter(List<T> items, int layout, int seeAllLabel, Bind<T> bind, Runnable seeAll) {
        this.items = new ArrayList<>(items.subList(0, Math.min(5, items.size())));
        this.layout = layout;
        this.seeAllLabel = seeAllLabel;
        this.bind = bind;
        this.seeAll = seeAll;
    }
    @Override public int getItemCount() { return items.size() + 1; }
    @Override public int getItemViewType(int position) {
        return position == items.size() ? R.layout.item_home_view_all : layout;
    }
    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new RecyclerView.ViewHolder(LayoutInflater.from(parent.getContext()).inflate(type, parent, false)) {};
    }
    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (position < items.size()) { bind.bind(holder.itemView, items.get(position)); return; }
        ((TextView) holder.itemView.findViewById(R.id.tv_home_see_all)).setText(seeAllLabel);
        holder.itemView.setContentDescription(holder.itemView.getContext().getString(seeAllLabel));
        holder.itemView.setOnClickListener(v -> seeAll.run());
    }
}
