package com.example.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.*;

import java.util.*;

/** Binds live API data to the team's feature/ui-design-system XML; does not replace its screen or item designs. */
final class OriginalListScreen {
    interface Bind {
        void bind(View view);
    }

    static final class Row {
        final int layout;
        final Bind bind;

        Row(int layout, Bind bind) {
            this.layout = layout;
            this.bind = bind;
        }
    }

    final Activity owner;
    final RecyclerView list;
    private final TextView state;
    private final Button more;
    private final List<Row> data = new ArrayList<>();
    private final RecyclerView.Adapter<RecyclerView.ViewHolder> adapter =
            new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                @Override
                public int getItemCount() {
                    return data.size();
                }

                @Override
                public int getItemViewType(int position) {
                    return data.get(position).layout;
                }

                @Override
                public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                    return new RecyclerView.ViewHolder(
                            LayoutInflater.from(owner).inflate(type, parent, false)) {};
                }

                @Override
                public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                    data.get(position).bind.bind(holder.itemView);
                }
            };

    OriginalListScreen(Activity owner, int layout, int listId, int backId) {
        this.owner = owner;
        owner.setContentView(layout);
        if (layout == R.layout.activity_messages)
            RemoteImage.show(
                    owner.findViewById(R.id.iv_header_avatar),
                    ProfileStore.prefs(owner).getString("avatar", ""));
        View root = owner.findViewById(R.id.main);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (v, insets) -> {
                    androidx.core.graphics.Insets b =
                            insets.getInsets(
                                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                                            | androidx.core.view.WindowInsetsCompat.Type.ime());
                    v.setPadding(b.left, b.top, b.right, b.bottom);
                    return insets;
                });
        if (backId != 0) owner.findViewById(backId).setOnClickListener(v -> owner.finish());
        navigation(owner);
        list = owner.findViewById(listId);
        list.setLayoutManager(new LinearLayoutManager(owner));
        list.setItemAnimator(null);
        View footer =
                owner.getLayoutInflater()
                        .inflate(R.layout.view_scholarship_discovery_footer, list, false);
        state = footer.findViewById(R.id.tv_search_empty);
        more = footer.findViewById(R.id.btn_more_scholarships);
        list.setAdapter(new ConcatAdapter(adapter, new StaticSectionAdapter(footer)));
        state.setVisibility(View.GONE);
        more.setVisibility(View.GONE);
    }

    void rows(List<Row> next) {
        data.clear();
        data.addAll(next);
        adapter.notifyDataSetChanged();
    }

    void loading() {
        state.setText("Đang tải…");
        state.setVisibility(View.VISIBLE);
        state.setOnClickListener(null);
    }

    void ready(boolean empty) {
        state.setText(empty ? "Chưa có dữ liệu để hiển thị." : "");
        state.setVisibility(empty ? View.VISIBLE : View.GONE);
        state.setOnClickListener(null);
    }

    void failed(String message, Runnable retry) {
        state.setText(message + "\nChạm để thử lại.");
        state.setVisibility(View.VISIBLE);
        state.setOnClickListener(v -> retry.run());
    }

    void more(boolean visible, String label, Runnable run) {
        more.setVisibility(visible ? View.VISIBLE : View.GONE);
        more.setText(label);
        more.setOnClickListener(v -> run.run());
    }

    static void text(View row, int id, String value) {
        TextView field = row.findViewById(id);
        if (field != null) field.setText(value == null ? "" : value);
    }

    static void navigation(Activity a) {
        int[] ids = {
            R.id.nav_home,
            R.id.nav_mentor_ranking,
            R.id.nav_community,
            R.id.nav_messages,
            R.id.nav_profile
        };
        Class<?>[] targets = {
            HomeActivity.class,
            MentorRankingActivity.class,
            CommunityActivity.class,
            MessagesActivity.class,
            ProfileActivity.class
        };
        for (int i = 0; i < ids.length; i++) {
            View nav = a.findViewById(ids[i]);
            Class<?> target = targets[i];
            if (nav != null)
                nav.setOnClickListener(
                        v -> {
                            if (a.getClass() != target)
                                a.startActivity(
                                        new Intent(a, target)
                                                .addFlags(
                                                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                                                                | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                        });
        }
    }
}
