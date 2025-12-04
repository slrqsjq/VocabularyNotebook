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

public class AddWordFragment extends DialogFragment {
    private TextInputEditText etWord;
    private TextInputEditText etMeaning;
    private ChipGroup chipGroup;
    private WordDao wordDao;
    private ExecutorService executorService;

    private final String[] tagOptions = {"⭐", "🔥", "💎", "⚡", "🎯", "📌"};
    private Map<String, Integer> tagCounts = new HashMap<>();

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

        setupChips();

        builder.setView(view)
                .setTitle("添加单词")
                .setPositiveButton("保存", (dialog, which) -> saveWord())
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

            updateChipText(chip, tag, 0);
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

    private void saveWord() {
        String wordText = etWord.getText().toString().trim();
        String meaning = etMeaning.getText().toString().trim();

        if (wordText.isEmpty() || meaning.isEmpty()) {
            Toast.makeText(requireContext(), "请填写完整信息", Toast.LENGTH_SHORT).show();
            return;
        }

        Word word = new Word(wordText, meaning);

        List<String> selectedTags = new ArrayList<>();
        for (String tag : tagOptions) {
            int count = tagCounts.get(tag);
            for (int i = 0; i < count; i++) {
                selectedTags.add(tag);
            }
        }
        word.setTags(selectedTags);

        executorService.execute(() -> {
            wordDao.insert(word);
            requireActivity().runOnUiThread(() ->
                    Toast.makeText(requireContext(), "添加成功！", Toast.LENGTH_SHORT).show()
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