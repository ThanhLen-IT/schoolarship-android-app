package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Banner order comes exclusively from the admin-selected API feed. */
final class HomeFeaturedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final List<Scholarship> items;
    private final Consumer<Scholarship> open;
    HomeFeaturedAdapter(List<Scholarship> items, Consumer<Scholarship> open) {
        this.items = new ArrayList<>(items.subList(0, Math.min(5, items.size())));
        this.open = open;
    }
    @Override public int getItemCount() { return items.size(); }
    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new RecyclerView.ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_slider, parent, false)) {};
    }
    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Scholarship item = items.get(position);
        ((TextView) holder.itemView.findViewById(R.id.tv_slider_headline)).setText(item.getTitle());
        ((TextView) holder.itemView.findViewById(R.id.tv_slider_subtitle)).setText(
                item.getCountry() + " · " + item.getFundingType() + "\n" + item.getDeadlineLabel());
        ((TextView) holder.itemView.findViewById(R.id.btn_slider_cta)).setText(R.string.home_view_scholarship);
        ImageView image = holder.itemView.findViewById(R.id.iv_slider_illustration);
        image.setContentDescription(item.getTitle());
        RemoteImage.show(image, item.getImageUrl(), R.drawable.slide_1);
        View.OnClickListener action = v -> open.accept(item);
        holder.itemView.setOnClickListener(action);
        holder.itemView.findViewById(R.id.btn_slider_cta).setOnClickListener(action);
    }
}
