package com.musicplayer.app.model;

public class Track {

    private String title;
    private String artist;
    private String filePath;

    public Track(String filePath) {
        this.filePath = filePath;
        // Поки що беремо назву з імені файлу
        // На кроці 7 замінимо на читання ID3-тегів
        String fileName = filePath.replace("\\", "/");
        String nameWithExt = fileName.substring(fileName.lastIndexOf("/") + 1);
        this.title = nameWithExt.replaceAll("\\.[^.]+$", "");
        this.artist = "Unknown Artist";
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    @Override
    public String toString() {
        return artist + " — " + title;
    }
}
