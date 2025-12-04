package com.example.vocabularynotebook.utils;

import android.content.Context;
import android.net.Uri;

import com.example.vocabularynotebook.model.Word;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.util.List;

public class ExportImportHelper {
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public static boolean exportWords(Context context, Uri uri, List<Word> words) {
        try {
            OutputStream outputStream = context.getContentResolver().openOutputStream(uri);
            if (outputStream != null) {
                String json = gson.toJson(words);
                outputStream.write(json.getBytes());
                outputStream.close();
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    public static List<Word> importWords(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                StringBuilder jsonBuilder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    jsonBuilder.append(line);
                }
                reader.close();
                inputStream.close();

                String json = jsonBuilder.toString();
                Type listType = new TypeToken<List<Word>>() {}.getType();
                return gson.fromJson(json, listType);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}