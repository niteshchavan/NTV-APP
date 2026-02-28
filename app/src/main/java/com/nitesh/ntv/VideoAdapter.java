package com.nitesh.ntv;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.util.List;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private final List<File> videoFiles;
    private final Context context;
    private int currentPlayingIndex = -1;
    private OnItemClickListener itemClickListener;

    public VideoAdapter(List<File> videoFiles, Context context) {
        this.videoFiles = videoFiles;
        this.context = context;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the item layout
        View view = LayoutInflater.from(context).inflate(R.layout.item_video, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {

        File videoFile = videoFiles.get(position);
        holder.videoNameTextView.setText(videoFile.getName());

        // 🔥 Highlight currently playing item
        if (position == currentPlayingIndex) {
            holder.itemView.setBackgroundColor(0xFFE3F2FD);  // Light Blue
            holder.videoNameTextView.setTextColor(0xFF1565C0); // Dark Blue text
        } else {
            holder.itemView.setBackgroundColor(0xFFFFFFFF);  // White
            holder.videoNameTextView.setTextColor(0xFF000000); // Black
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && itemClickListener != null) {
                itemClickListener.onItemClick(pos);
            }
        });

        holder.deleteButton.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onDeleteClick(pos);
            }
        });
    }



    public interface OnDeleteClickListener {
        void onDeleteClick(int position);
    }
    public interface OnItemClickListener {
        void onItemClick(int position);
    }

    private OnDeleteClickListener listener;

    public void setOnDeleteClickListener(OnDeleteClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getItemCount() {
        return videoFiles.size();
    }

    public static class VideoViewHolder extends RecyclerView.ViewHolder {
        TextView videoNameTextView;
        ImageButton deleteButton;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            videoNameTextView = itemView.findViewById(R.id.video_name);
            deleteButton = itemView.findViewById(R.id.delete_button);
        }
    }

    public void setCurrentPlayingIndex(int index) {
        int previousIndex = currentPlayingIndex;
        currentPlayingIndex = index;

        if (previousIndex != -1) {
            notifyItemChanged(previousIndex);
        }

        if (currentPlayingIndex != -1) {
            notifyItemChanged(currentPlayingIndex);
        }
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }
}
