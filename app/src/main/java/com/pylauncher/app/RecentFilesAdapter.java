package com.pylauncher.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class RecentFilesAdapter extends RecyclerView.Adapter<RecentFilesAdapter.VH> {

    public interface Listener {
        void onRun(RecentFilesManager.RecentFile file);
        void onSelect(RecentFilesManager.RecentFile file);
        void onRemove(RecentFilesManager.RecentFile file);
    }

    private final List<RecentFilesManager.RecentFile> items = new ArrayList<>();
    private final Listener listener;

    public RecentFilesAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<RecentFilesManager.RecentFile> files) {
        items.clear();
        items.addAll(files);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recent_file, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        RecentFilesManager.RecentFile f = items.get(pos);
        h.tvName.setText(f.name);
        h.tvPath.setText(f.path);
        h.tvTime.setText("Zuletzt: " + f.lastRun);

        h.itemView.setOnClickListener(v -> listener.onSelect(f));
        h.btnRun.setOnClickListener(v -> listener.onRun(f));
        h.btnRemove.setOnClickListener(v -> {
            listener.onRemove(f);
            int p = h.getAdapterPosition();
            if (p != RecyclerView.NO_ID) {
                items.remove(p);
                notifyItemRemoved(p);
            }
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView      tvName, tvPath, tvTime;
        MaterialButton btnRun;
        ImageButton   btnRemove;

        VH(View v) {
            super(v);
            tvName    = v.findViewById(R.id.tv_recent_name);
            tvPath    = v.findViewById(R.id.tv_recent_path);
            tvTime    = v.findViewById(R.id.tv_recent_time);
            btnRun    = v.findViewById(R.id.btn_recent_run);
            btnRemove = v.findViewById(R.id.btn_recent_remove);
        }
    }
}
