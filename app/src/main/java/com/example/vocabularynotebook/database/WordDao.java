package com.example.vocabularynotebook.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.vocabularynotebook.model.Word;

import java.util.List;

@Dao
public interface WordDao {
    @Insert
    long insert(Word word);

    @Update
    void update(Word word);

    @Delete
    void delete(Word word);

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    Word getWordById(long id);

    @Query("SELECT * FROM words WHERE status = 'today' ORDER BY addedDate DESC")
    LiveData<List<Word>> getTodayWords();

    @Query("SELECT * FROM words WHERE status = 'mastered' ORDER BY movedToHistoryDate DESC")
    LiveData<List<Word>> getMasteredWords();

    @Query("SELECT * FROM words WHERE status = 'not_mastered' ORDER BY movedToHistoryDate DESC")
    LiveData<List<Word>> getNotMasteredWords();

    @Query("SELECT * FROM words WHERE status IN ('mastered', 'not_mastered') ORDER BY movedToHistoryDate DESC")
    LiveData<List<Word>> getAllHistoryWords();

    @Query("SELECT * FROM words WHERE (word LIKE :query OR meaning LIKE :query) AND status IN ('mastered', 'not_mastered') ORDER BY movedToHistoryDate DESC")
    LiveData<List<Word>> searchHistoryWords(String query);

    @Query("SELECT * FROM words")
    List<Word> getAllWordsSync();

    @Query("DELETE FROM words")
    void deleteAll();

    @Query("SELECT * FROM words WHERE status = 'today' AND addedDate < :timestamp")
    List<Word> getExpiredTodayWords(long timestamp);
}