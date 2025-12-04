package com.example.vocabularynotebook.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryFragment extends Fragment {
    private RecyclerView recyclerView;
    private WordAdapter adapter;
    private TextInputEditText etSearch;
    private MaterialButtonToggleGroup toggleGroup;
    private TextView tvEmptyState;
    private WordDao wordDao;
    private ExecutorService executorService;
    private ScrollPositionManager scrollPositionManager;
    private LinearLayoutManager layoutManager;
    private String currentFilter = "all";
    private boolean isSearching = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerView);
        etSearch = view.findViewById(R.id.etSearch);
        toggleGroup = view.findViewById(R.id.toggleGroup);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);

        wordDao = WordDatabase.getInstance(requireContext()).wordDao();
        executorService = Executors.newSingleThreadExecutor();
        scrollPositionManager = new ScrollPositionManager(requireContext());

        adapter = new WordAdapter(new WordAdapter.OnWordClickListener() {
            @Override
            public void onMarkMastered(Word word) {
                showStatusChangeDialog(word, "mastered", "已掌握");
            }

            @Override
            public void onMarkNotMastered(Word word) {
                showStatusChangeDialog(word, "not_mastered", "未掌握");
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
                showEditDialog(word);
            }
        }, true, true);

        layoutManager = new LinearLayoutManager(requireContext());
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);

        // 添加滚动监听器
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (!isSearching) {
                    int position = layoutManager.findFirstVisibleItemPosition();
                    scrollPositionManager.saveHistoryPosition(currentFilter, position);
                }
            }
        });

        toggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnAll) {
                    currentFilter = "all";
                } else if (checkedId == R.id.btnMastered) {
                    currentFilter = "mastered";
                } else if (checkedId == R.id.btnNotMastered) {
                    currentFilter = "not_mastered";
                }
                isSearching = false;
                loadWords();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                isSearching = !s.toString().trim().isEmpty();
                searchWords(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadWords();
    }

    private void loadWords() {
        switch (currentFilter) {
            case "mastered":
                wordDao.getMasteredWords().observe(getViewLifecycleOwner(), this::updateWordList);
                break;
            case "not_mastered":
                wordDao.getNotMasteredWords().observe(getViewLifecycleOwner(), this::updateWordList);
                break;
            default:
                wordDao.getAllHistoryWords().observe(getViewLifecycleOwner(), this::updateWordList);
                break;
        }
    }

    private void searchWords(String query) {
        if (query.trim().isEmpty()) {
            isSearching = false;
            loadWords();
        } else {
            isSearching = true;
            wordDao.searchHistoryWords("%" + query + "%")
                    .observe(getViewLifecycleOwner(), this::updateWordList);
        }
    }

    private void updateWordList(java.util.List<Word> words) {
        adapter.setWords(words);
        if (words.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);

            // 恢复滚动位置（仅在非搜索模式下）
            if (!isSearching) {
                recyclerView.post(() -> {
                    int savedPosition = scrollPositionManager.getHistoryPosition(currentFilter);
                    if (savedPosition < words.size()) {
                        layoutManager.scrollToPositionWithOffset(savedPosition, 0);
                    }
                });
            }
        }
    }

    private void showStatusChangeDialog(Word word, String newStatus, String statusName) {
        String currentStatusName = word.getStatus().equals("mastered") ? "已掌握" : "未掌握";

        new AlertDialog.Builder(requireContext())
                .setTitle("更改状态")
                .setMessage("确定将\"" + word.getWord() + "\"从" + currentStatusName + "改为" + statusName + "吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    changeWordStatus(word, newStatus, statusName);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void changeWordStatus(Word word, String newStatus, String statusName) {
        executorService.execute(() -> {
            word.setStatus(newStatus);
            word.setMovedToHistoryDate(System.currentTimeMillis());
            wordDao.update(word);

            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), "已更改为" + statusName, Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void showEditDialog(Word word) {
        EditWordFragment dialog = EditWordFragment.newInstance(word);
        dialog.show(getParentFragmentManager(), "EditWordDialog");
    }

    private void showWordDetails(Word word) {
        String status = word.getStatus().equals("mastered") ? "已掌握" : "未掌握";
        String tags = word.getTagsAsString().isEmpty() ? "无标签" : word.getTagsAsString();

        new AlertDialog.Builder(requireContext())
                .setTitle(word.getWord())
                .setMessage("含义: " + word.getMeaning() + "\n\n" +
                        "标签: " + tags + "\n" +
                        "状态: " + status)
                .setPositiveButton("编辑", (dialog, which) -> showEditDialog(word))
                .setNegativeButton("关闭", null)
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