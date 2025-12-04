package com.example.vocabularynotebook.fragment;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.vocabularynotebook.R;
import com.example.vocabularynotebook.database.WordDao;
import com.example.vocabularynotebook.database.WordDatabase;
import com.example.vocabularynotebook.model.Word;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditWordFragment extends DialogFragment {
    private TextInputEditText etWord;
    private TextInputEditText etMeaning;
    private ChipGroup chipGroup;
    private WordDao wordDao;
    private ExecutorService executorService;
    private Word currentWord;

    private final String[] tagOptions = {"⭐", "🔥", "💎", "⚡", "🎯", "📌"};
    private Map<String, Integer> tagCounts = new HashMap<>();

    public static EditWordFragment newInstance(Word word) {
        EditWordFragment fragment = new EditWordFragment();
        Bundle args = new Bundle();
        args.putLong("word_id", word.getId());
        args.putString("word", word.getWord());
        args.putString("meaning", word.getMeaning());
        args.putStringArrayList("tags", new ArrayList<>(word.getTags()));
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.dialog_add_word, null);

        etWord = view.findViewById(R.id.etWord);
        etMeaning = view.findViewById(R.id.etMeaning);
        chipGroup = view.findViewById(R.id.chipGroup);

        wordDao = WordDatabase.getInstance(requireContext()).wordDao();
        executorService = Executors.newSingleThreadExecutor();

        // 初始化标签计数
        for (String tag : tagOptions) {
            tagCounts.put(tag, 0);
        }

        // 加载当前单词数据
        if (getArguments() != null) {
            long wordId = getArguments().getLong("word_id");
            String word = getArguments().getString("word");
            String meaning = getArguments().getString("meaning");
            ArrayList<String> tags = getArguments().getStringArrayList("tags");

            etWord.setText(word);
            etMeaning.setText(meaning);

            // 统计已有标签数量
            if (tags != null) {
                for (String tag : tags) {
                    if (tagCounts.containsKey(tag)) {
                        tagCounts.put(tag, tagCounts.get(tag) + 1);
                    }
                }
            }

            // 异步加载完整的Word对象
            executorService.execute(() -> {
                currentWord = wordDao.getWordById(wordId);
                requireActivity().runOnUiThread(() -> setupChips());
            });
        }

        builder.setView(view)
                .setTitle("编辑单词")
                .setPositiveButton("保存", (dialog, which) -> updateWord())
                .setNegativeButton("取消", null);

        return builder.create();
    }

    private void setupChips() {
        for (String tag : tagOptions) {
            Chip chip = new Chip(requireContext());
            chip.setText(tag);
            chip.setCheckable(false);
            chip.setClickable(true);

            chip.setOnClickListener(v -> {
                int currentCount = tagCounts.get(tag);
                currentCount++;
                tagCounts.put(tag, currentCount);
                updateChipText(chip, tag, currentCount);
            });

            chip.setOnLongClickListener(v -> {
                int currentCount = tagCounts.get(tag);
                if (currentCount > 0) {
                    currentCount--;
                    tagCounts.put(tag, currentCount);
                    updateChipText(chip, tag, currentCount);
                }
                return true;
            });

            int count = tagCounts.get(tag);
            updateChipText(chip, tag, count);
            chipGroup.addView(chip);
        }
    }

    private void updateChipText(Chip chip, String tag, int count) {
        if (count == 0) {
            chip.setText(tag);
        } else {
            chip.setText(tag + " x" + count);
        }
    }

    private void updateWord() {
        String wordText = etWord.getText().toString().trim();
        String meaning = etMeaning.getText().toString().trim();

        if (wordText.isEmpty() || meaning.isEmpty()) {
            Toast.makeText(requireContext(), "请填写完整信息", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentWord == null) {
            Toast.makeText(requireContext(), "数据加载失败", Toast.LENGTH_SHORT).show();
            return;
        }

        currentWord.setWord(wordText);
        currentWord.setMeaning(meaning);

        List<String> selectedTags = new ArrayList<>();
        for (String tag : tagOptions) {
            int count = tagCounts.get(tag);
            for (int i = 0; i < count; i++) {
                selectedTags.add(tag);
            }
        }
        currentWord.setTags(selectedTags);

        executorService.execute(() -> {
            wordDao.update(currentWord);
            requireActivity().runOnUiThread(() ->
                    Toast.makeText(requireContext(), "更新成功！", Toast.LENGTH_SHORT).show()
            );
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}