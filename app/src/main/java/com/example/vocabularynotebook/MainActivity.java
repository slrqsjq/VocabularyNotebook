package com.example.vocabularynotebook;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.vocabularynotebook.database.WordDao;
import com.example.vocabularynotebook.database.WordDatabase;
import com.example.vocabularynotebook.fragment.AddWordFragment;
import com.example.vocabularynotebook.fragment.HistoryFragment;
import com.example.vocabularynotebook.fragment.TodayFragment;
import com.example.vocabularynotebook.model.Word;
import com.example.vocabularynotebook.utils.ExportImportHelper;
import com.example.vocabularynotebook.utils.TimeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNav;
    private FloatingActionButton fab;
    private WordDatabase database;
    private WordDao wordDao;
    private ExecutorService executorService;

    private ActivityResultLauncher<Intent> exportLauncher;
    private ActivityResultLauncher<Intent> importLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setSupportActionBar(findViewById(R.id.toolbar));

        database = WordDatabase.getInstance(this);
        wordDao = database.wordDao();
        executorService = Executors.newSingleThreadExecutor();

        setupActivityResultLaunchers();
        checkAndMoveExpiredWords();

        bottomNav = findViewById(R.id.bottomNav);
        fab = findViewById(R.id.fab);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_today) {
                selectedFragment = new TodayFragment();
                fab.show(); // 显示FAB
            } else if (itemId == R.id.nav_history) {
                selectedFragment = new HistoryFragment();
                fab.hide(); // 隐藏FAB
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragmentContainer, selectedFragment)
                        .commit();
            }

            return true;
        });

        fab.setOnClickListener(v -> showAddWordDialog());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, new TodayFragment())
                    .commit();
            fab.show(); // 初始显示FAB
        }
    }

    private void setupActivityResultLaunchers() {
        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            exportWords(uri);
                        }
                    }
                }
        );

        importLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            importWords(uri);
                        }
                    }
                }
        );
    }

    private void checkAndMoveExpiredWords() {
        executorService.execute(() -> {
            long currentTime = System.currentTimeMillis();
            long startOfToday = TimeUtils.getStartOfDay(currentTime);

            List<Word> expiredWords = wordDao.getExpiredTodayWords(startOfToday);

            for (Word word : expiredWords) {
                word.setStatus("mastered");
                word.setMovedToHistoryDate(currentTime);
                wordDao.update(word);
            }
        });
    }

    private void showAddWordDialog() {
        AddWordFragment dialog = new AddWordFragment();
        dialog.show(getSupportFragmentManager(), "AddWordDialog");
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();

        if (itemId == R.id.action_export) {
            createExportFile();
            return true;
        } else if (itemId == R.id.action_import) {
            selectImportFile();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void createExportFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "vocabulary_backup_" +
                System.currentTimeMillis() + ".json");
        exportLauncher.launch(intent);
    }

    private void selectImportFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        importLauncher.launch(intent);
    }

    private void exportWords(Uri uri) {
        executorService.execute(() -> {
            List<Word> words = wordDao.getAllWordsSync();
            boolean success = ExportImportHelper.exportWords(this, uri, words);

            runOnUiThread(() -> {
                if (success) {
                    Toast.makeText(this, "导出成功！", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "导出失败", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void importWords(Uri uri) {
        new AlertDialog.Builder(this)
                .setTitle("导入确认")
                .setMessage("导入将会覆盖现有数据，是否继续？")
                .setPositiveButton("导入", (dialog, which) -> {
                    executorService.execute(() -> {
                        List<Word> words = ExportImportHelper.importWords(this, uri);

                        if (words != null && !words.isEmpty()) {
                            wordDao.deleteAll();
                            for (Word word : words) {
                                wordDao.insert(word);
                            }

                            runOnUiThread(() -> {
                                Toast.makeText(this, "导入成功！共" + words.size() + "个单词",
                                        Toast.LENGTH_SHORT).show();
                                recreate();
                            });
                        } else {
                            runOnUiThread(() ->
                                    Toast.makeText(this, "导入失败", Toast.LENGTH_SHORT).show()
                            );
                        }
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}