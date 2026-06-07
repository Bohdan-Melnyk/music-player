package com.musicplayer.app.controller;

import com.musicplayer.app.audio.AudioEngine;
import com.musicplayer.app.model.Track;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaPlayer.Status;

public class PlayerController {

    private final AudioEngine audioEngine = new AudioEngine();

    // ObservableList — аналог звичайного List, але JavaFX UI
    // автоматично оновлюється коли список змінюється
    private final ObservableList<Track> playlist =
        FXCollections.observableArrayList();

    private final IntegerProperty currentIndex = new SimpleIntegerProperty(-1); // -1 = нічого не грає

    // Callbacks для UI — той самий патерн Runnable що й раніше
    private Runnable onTrackChanged;
    private Runnable onPlaybackStopped;

    public PlayerController() {
        audioEngine.setOnTrackEnd(this::playNext);
    }

    // --- Відтворення ---

    public void playTrack(int index) {
        if (index < 0 || index >= playlist.size()) return;

        currentIndex.set(index);
        Track track = playlist.get(index);
        audioEngine.load(track);
        audioEngine.play();

        if (onTrackChanged != null) onTrackChanged.run();
    }

    public void togglePlayPause() {
        Status status = audioEngine.getStatus();
        if (status == javafx.scene.media.MediaPlayer.Status.PLAYING) {
            audioEngine.pause();
        } else {
            audioEngine.play();
        }
    }

    public void playNext() {
        if (playlist.isEmpty()) return;

        int nextIndex = currentIndex.get() + 1;
        if (nextIndex >= playlist.size()) nextIndex = 0; // по колу

        playTrack(nextIndex);
    }

    public void playPrevious() {
        if (playlist.isEmpty()) return;

        // Якщо трек грає більше 3 секунд — перемотуємо на початок
        // Якщо менше — переходимо до попереднього
        // Саме так працює Spotify
        MediaPlayer player = audioEngine.getMediaPlayer();
        if (player != null && player.getCurrentTime().toSeconds() > 3) {
            audioEngine.seek(0);
            return;
        }

        int prevIndex = currentIndex.get() - 1;
        if (prevIndex < 0) prevIndex = playlist.size() - 1; // по колу

        playTrack(prevIndex);
    }

    public void stop() {
        audioEngine.stop();
        if (onPlaybackStopped != null) onPlaybackStopped.run();
    }

    public void seek(double percent) {
        audioEngine.seek(percent);
    }

    public void setVolume(double volume) {
        audioEngine.setVolume(volume);
    }

    public void shutdown() {
        audioEngine.shutdown();
    }

    // --- Плейлист ---

    public void addTrack(Track track) {
        playlist.add(track);
    }

    public void addTracks(java.util.List<Track> tracks) {
        playlist.addAll(tracks);
    }

    public void removeTrack(int index) {
        if (index < 0 || index >= playlist.size()) return;
        playlist.remove(index);
        // Якщо видалили поточний трек — зупиняємо
        if (index == currentIndex.get()) {
            audioEngine.stop();
            currentIndex.set(currentIndex.get() - 1);
        } else if (index < currentIndex.get()) {
            currentIndex.set(currentIndex.get() - 1); // зсув індексу
        }
    }

    // --- Гетери для UI ---

    public ObservableList<Track> getPlaylist() {
        return playlist;
    }

    public Track getCurrentTrack() {
        if (
            currentIndex.get() < 0 || currentIndex.get() >= playlist.size()
        ) return null;
        return playlist.get(currentIndex.get());
    }

    public int getCurrentIndex() {
        return currentIndex.get();
    }

    public AudioEngine getAudioEngine() {
        return audioEngine;
    }

    public IntegerProperty currentIndexProperty() {
        return currentIndex;
    }

    public boolean isPlaying() {
        return (
            audioEngine.getStatus() ==
            javafx.scene.media.MediaPlayer.Status.PLAYING
        );
    }

    // --- Callbacks ---

    public void setOnTrackChanged(Runnable handler) {
        this.onTrackChanged = handler;
    }

    public void setOnPlaybackStopped(Runnable handler) {
        this.onPlaybackStopped = handler;
    }
}
