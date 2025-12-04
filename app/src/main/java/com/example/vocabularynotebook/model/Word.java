package com.example.vocabularynotebook.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import com.example.vocabularynotebook.database.Converters;

import java.util.ArrayList;
import java.util.List;

@Entity(tableName = "words")
@TypeConverters(Converters.class)
public class Word {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private String word;
    private String meaning;
    private List<String> tags;
    private String status; // "today", "mastered", "not_mastered"
    private long addedDate;
    private long movedToHistoryDate;

    public Word(String word, String meaning) {
        this.word = word;
        this.meaning = meaning;
        this.tags = new ArrayList<>();
        this.status = "today";
        this.addedDate = System.currentTimeMillis();
        this.movedToHistoryDate = 0;
    }

    // Getters and Setters
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getWord() {
        return word;
    }

    public void setWord(String word) {
        this.word = word;
    }

    public String getMeaning() {
        return meaning;
    }

    public void setMeaning(String meaning) {
        this.meaning = meaning;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getAddedDate() {
        return addedDate;
    }

    public void setAddedDate(long addedDate) {
        this.addedDate = addedDate;
    }

    public long getMovedToHistoryDate() {
        return movedToHistoryDate;
    }

    public void setMovedToHistoryDate(long movedToHistoryDate) {
        this.movedToHistoryDate = movedToHistoryDate;
    }

    public String getTagsAsString() {
        if (tags == null || tags.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String tag : tags) {
            sb.append(tag);
        }
        return sb.toString();
    }
}