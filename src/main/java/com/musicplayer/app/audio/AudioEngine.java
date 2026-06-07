package com.musicplayer.app.audio;

import com.musicplayer.app.model.Track;
import java.io.File;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

public class AudioEngine {

    private MediaPlayer mediaPlayer;
    private Runnable onTrackEnd;

    public void load(Track track) {
        dispose(); // знищуємо попередній

        String uri = new File(track.getFilePath()).toURI().toString();
        mediaPlayer = new MediaPlayer(new Media(uri));

        mediaPlayer.setOnEndOfMedia(() -> {
            if (onTrackEnd != null) onTrackEnd.run();
        });
    }

    public void play() {
        if (mediaPlayer != null) mediaPlayer.play();
    }

    public void pause() {
        if (mediaPlayer != null) mediaPlayer.pause();
    }

    // Стоп — перемотує на початок, але НЕ знищує
    public void stop() {
        if (mediaPlayer != null) mediaPlayer.stop();
    }

    // Знищення — тільки при завантаженні нового треку або закритті
    private void dispose() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
            mediaPlayer = null;
        }
    }

    // Перемотка: percent від 0.0 до 1.0
    public void seek(double percent) {
        if (mediaPlayer == null) return;
        Duration total = mediaPlayer.getTotalDuration();
        if (total != null && !total.isUnknown()) {
            mediaPlayer.seek(total.multiply(percent));
        }
    }

    public void setVolume(double volume) {
        if (mediaPlayer != null) mediaPlayer.setVolume(volume);
    }

    public MediaPlayer.Status getStatus() {
        if (mediaPlayer == null) return MediaPlayer.Status.UNKNOWN;
        return mediaPlayer.getStatus();
    }

    // Повертає MediaPlayer для binding прогрес-бару в UI
    public MediaPlayer getMediaPlayer() {
        return mediaPlayer;
    }

    public void setOnTrackEnd(Runnable handler) {
        this.onTrackEnd = handler;
    }

    // Викликати при закритті вікна
    public void shutdown() {
        dispose();
    }
}
