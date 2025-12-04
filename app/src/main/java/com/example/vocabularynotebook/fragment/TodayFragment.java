package com.example.vocabularynotebook.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vocabularynotebook.R;
import com.example.vocabularynotebook.adapter.WordAdapter;
import com.example.vocabularynotebook.database.WordDao;
import com.example.vocabularynotebook.database.WordDatabase;
import com.example.vocabularynotebook.model.Word;
import com.example.vocabularynotebook.utils.ScrollPositionManager;
import com.example.vocabularynotebook.utils.TimeUtils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TodayFragment extends Fragment {
    private RecyclerView recyclerView;
    private WordAdapter adapter;
    private TextView tvTimeHint;
    private TextView tvEmptyState;
    private WordDao wordDao;
    private ExecutorService executorService;
    private ScrollPositionManager scrollPositionManager;
    private LinearLayoutManager layoutManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_today, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerView);
        tvTimeHint = view.findViewById(R.id.tvTimeHint);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);

        wordDao = WordDatabase.getInstance(requireContext()).wordDao();
        executorService = Executors.newSingleThreadExecutor();
        scrollPositionManager = new ScrollPositionManager(requireContext());

        updateTimeHint();

        adapter = new WordAdapter(new WordAdapter.OnWordClickListener() {
            @Override
            public void onMarkMastered(Word word) {
                showConfirmDialog(word, "mastered", "已掌握");
            }

            @Override
            public void onMarkNotMastered(Word word) {
                showConfirmDialog(word, "not_mastered", "未掌握");
            }

            @Override
            public void onDelete(Word word) {
                deleteWord(word);
            }

            @Override
            public void onWordClick(Word word) {
                showWordDetails(word);
            }

            @Override
            public void onEdit(Word word) {
                // Not used in today fragment
            }
        }, TimeUtils.isAfter6PM());

        layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        // 添加滚动监听器
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                int position = layoutManager.findFirstVisibleItemPosition();
                scrollPositionManager.saveTodayPosition(position);
            }
        });

        wordDao.getTodayWords().observe(getViewLifecycleOwner(), words -> {
            adapter.setWords(words);
            if (words.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);

                // 恢复滚动位置
                recyclerView.post(() -> {
                    int savedPosition = scrollPositionManager.getTodayPosition();
                    if (savedPosition < words.size()) {
                        layoutManager.scrollToPositionWithOffset(savedPosition, 0);
                    }
                });
            }
        });
    }

    private void updateTimeHint() {
        if (TimeUtils.isAfter6PM()) {
            tvTimeHint.setText("✓ 现在可以将单词加入历史库");
            tvTimeHint.setTextColor(getResources().getColor(R.color.success_green, null));
        } else {
            tvTimeHint.setText("⏰ 18:00后可将单词加入历史库");
            tvTimeHint.setTextColor(getResources().getColor(R.color.warning_orange, null));
        }
    }

    private void showConfirmDialog(Word word, String status, String statusName) {
        if (!TimeUtils.isAfter6PM()) {
            Toast.makeText(requireContext(), "18:00后才能操作", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("确认操作")
                .setMessage("确定将\"" + word.getWord() + "\"标记为" + statusName + "吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    moveToHistory(word, status, statusName);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void moveToHistory(Word word, String status, String statusName) {
        executorService.execute(() -> {
            word.setStatus(status);
            word.setMovedToHistoryDate(System.currentTimeMillis());
            wordDao.update(word);

            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "已标记为" + statusName, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void showWordDetails(Word word) {
        String tags = word.getTagsAsString().isEmpty() ? "无标签" : word.getTagsAsString();

        new AlertDialog.Builder(requireContext())
                .setTitle(word.getWord())
                .setMessage("含义: " + word.getMeaning() + "\n\n" +
                        "标签: " + tags)
                .setPositiveButton("确定", null)
                .show();
    }

    private void deleteWord(Word word) {
        new AlertDialog.Builder(requireContext())
                .setTitle("删除单词")
                .setMessage("确定要删除\"" + word.getWord() + "\"吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    executorService.execute(() -> {
                        wordDao.delete(word);
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), "已删除", Toast.LENGTH_SHORT).show()
                        );
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}