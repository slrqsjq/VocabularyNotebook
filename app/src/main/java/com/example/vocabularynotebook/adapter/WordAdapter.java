package com.example.vocabularynotebook.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vocabularynotebook.R;
import com.example.vocabularynotebook.model.Word;

import java.util.ArrayList;
import java.util.List;

public class WordAdapter extends RecyclerView.Adapter<WordAdapter.WordViewHolder> {
    private List<Word> words = new ArrayList<>();
    private OnWordClickListener listener;
    private boolean showActions = false;
    private boolean isHistoryMode = false;

    public interface OnWordClickListener {
        void onMarkMastered(Word word);
        void onMarkNotMastered(Word word);
        void onDelete(Word word);
        void onWordClick(Word word);
        void onEdit(Word word);
    }

    public WordAdapter(OnWordClickListener listener, boolean showActions) {
        this.listener = listener;
        this.showActions = showActions;
        this.isHistoryMode = false;
    }

    public WordAdapter(OnWordClickListener listener, boolean showActions, boolean isHistoryMode) {
        this.listener = listener;
        this.showActions = showActions;
        this.isHistoryMode = isHistoryMode;
    }

    @NonNull
    @Override
    public WordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_word, parent, false);
        return new WordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WordViewHolder holder, int position) {
        Word word = words.get(position);

        holder.tvWord.setText(word.getWord());
        holder.tvMeaning.setText(word.getMeaning());

        String tagsStr = word.getTagsAsString();
        if (tagsStr.isEmpty()) {
            holder.tvTags.setVisibility(View.GONE);
        } else {
            holder.tvTags.setVisibility(View.VISIBLE);
            holder.tvTags.setText(tagsStr);
        }

        // 根据不同模式显示不同的按钮
        if (isHistoryMode) {
            // 历史模式：显示编辑和状态切换按钮
            holder.btnEdit.setVisibility(View.VISIBLE);
            holder.btnMastered.setVisibility(View.VISIBLE);
            holder.btnNotMastered.setVisibility(View.VISIBLE);

            // 根据当前状态显示不同的图标
            if (word.getStatus().equals("mastered")) {
                // 已掌握状态，显示"移至未掌握"按钮
                holder.btnMastered.setVisibility(View.GONE);
                holder.btnNotMastered.setVisibility(View.VISIBLE);
            } else {
                // 未掌握状态，显示"移至已掌握"按钮
                holder.btnMastered.setVisibility(View.VISIBLE);
                holder.btnNotMastered.setVisibility(View.GONE);
            }
        } else if (showActions) {
            // 今日模式：显示掌握和未掌握按钮
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnMastered.setVisibility(View.VISIBLE);
            holder.btnNotMastered.setVisibility(View.VISIBLE);
        } else {
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnMastered.setVisibility(View.GONE);
            holder.btnNotMastered.setVisibility(View.GONE);
        }

        holder.btnMastered.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMarkMastered(word);
            }
        });

        holder.btnNotMastered.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMarkNotMastered(word);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(word);
            }
        });

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(word);
            }
        });

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onWordClick(word);
            }
        });
    }

    @Override
    public int getItemCount() {
        return words.size();
    }

    public void setWords(List<Word> words) {
        this.words = words;
        notifyDataSetChanged();
    }

    static class WordViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvWord;
        TextView tvMeaning;
        TextView tvTags;
        ImageButton btnMastered;
        ImageButton btnNotMastered;
        ImageButton btnDelete;
        ImageButton btnEdit;

        WordViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardView);
            tvWord = itemView.findViewById(R.id.tvWord);
            tvMeaning = itemView.findViewById(R.id.tvMeaning);
            tvTags = itemView.findViewById(R.id.tvTags);
            btnMastered = itemView.findViewById(R.id.btnMastered);
            btnNotMastered = itemView.findViewById(R.id.btnNotMastered);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnEdit = itemView.findViewById(R.id.btnEdit);
        }
    }
}