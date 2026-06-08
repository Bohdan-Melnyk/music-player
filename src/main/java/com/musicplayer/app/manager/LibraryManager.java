package com.musicplayer.app.manager;

import com.musicplayer.app.model.Track;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LibraryManager {

    // Підтримувані формати
    private static final List<String> SUPPORTED_EXTENSIONS = Arrays.asList(
        ".mp3",
        ".wav",
        ".m4a",
        ".aac",
        ".flac"
    );

    // Сканує папку і повертає всі аудіо файли
    // recursive = true — шукати також у підпапках
    public List<Track> scanFolder(File folder, boolean recursive) {
        if (folder == null || !folder.isDirectory()) {
            return Collections.emptyList();
        }

        List<Track> tracks = new ArrayList<>();
        scanFolderInternal(folder, recursive, tracks);

        // Сортуємо за назвою файлу
        tracks.sort((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));

        return tracks;
    }

    private void scanFolderInternal(
        File folder,
        boolean recursive,
        List<Track> result
    ) {
        File[] files = folder.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory() && recursive) {
                // Рекурсивно заходимо у підпапку
                scanFolderInternal(file, true, result);
            } else if (isAudioFile(file)) {
                result.add(new Track(file.getAbsolutePath()));
            }
        }
    }

    // Перевіряє чи є файл аудіо за розширенням
    private boolean isAudioFile(File file) {
        String name = file.getName().toLowerCase();
        return SUPPORTED_EXTENSIONS.stream().anyMatch(name::endsWith);
    }

    // Повертає одиночний файл як Track
    public Track fileToTrack(File file) {
        if (file == null || !file.isFile()) return null;
        if (!isAudioFile(file)) return null;
        return new Track(file.getAbsolutePath());
    }
}
