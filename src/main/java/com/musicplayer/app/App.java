package com.musicplayer.app;

import com.musicplayer.app.controller.PlayerController;
import com.musicplayer.app.manager.LibraryManager;
import com.musicplayer.app.model.Track;
import java.io.File;
import java.util.List;
import java.util.stream.Collectors;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.MediaPlayer;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class App extends Application {

    private final PlayerController player = new PlayerController();
    private final LibraryManager libraryManager = new LibraryManager();

    private Label trackLabel;
    private Label timeLabel;
    private Button playButton;
    private Slider progressSlider;
    private ListView<Track> playlistView;
    private boolean isSeeking = false;

    @Override
    public void start(Stage stage) {
        trackLabel = new Label("Оберіть файл або папку");
        trackLabel.setStyle("-fx-font-size: 14px;");

        // --- Список треків ---
        playlistView = new ListView<>(player.getPlaylist());
        playlistView.setPrefHeight(200);

        playlistView.setCellFactory(list ->
            new ListCell<Track>() {
                {
                    player
                        .currentIndexProperty()
                        .addListener((obs, old, newVal) -> {
                            if (!isEmpty()) updateItem(getItem(), false);
                        });
                }

                @Override
                protected void updateItem(Track track, boolean empty) {
                    super.updateItem(track, empty);
                    if (empty || track == null) {
                        setText(null);
                        setStyle("");
                        return;
                    }
                    if (getIndex() == player.getCurrentIndex()) {
                        setText("▶  " + track.toString());
                        setStyle("-fx-font-weight: bold;");
                    } else {
                        setText(track.toString());
                        setStyle("");
                    }
                }
            }
        );

        playlistView.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                int index = playlistView.getSelectionModel().getSelectedIndex();
                if (index >= 0) player.playTrack(index);
            }
        });

        // --- Прогрес ---
        progressSlider = new Slider(0, 1, 0);
        HBox.setHgrow(progressSlider, Priority.ALWAYS);
        progressSlider.setOnMousePressed(e -> isSeeking = true);
        progressSlider.setOnMouseReleased(e -> {
            player.seek(progressSlider.getValue());
            isSeeking = false;
        });

        timeLabel = new Label("0:00 / 0:00");
        timeLabel.setMinWidth(90);

        // --- Кнопки ---
        Button openFileButton = new Button("📄 Файл");
        Button openFolderButton = new Button("📁 Папка");
        Button prevButton = new Button("⏮");
        playButton = new Button("▶");
        Button nextButton = new Button("⏭");
        Button stopButton = new Button("⏹");
        Slider volumeSlider = new Slider(0, 1, 0.7);
        volumeSlider.setPrefWidth(80);

        // --- Рядок відкриття ---
        HBox openBar = new HBox(8, openFileButton, openFolderButton);
        openBar.setPadding(new Insets(0, 16, 0, 16));

        // --- Рядок керування ---
        HBox controls = new HBox(
            8,
            prevButton,
            playButton,
            nextButton,
            stopButton,
            progressSlider,
            timeLabel,
            new Label("🔊"),
            volumeSlider
        );
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(8, 16, 8, 16));

        // --- Логіка ---
        openFileButton.setOnAction(e -> openFiles(stage));
        openFolderButton.setOnAction(e -> openFolder(stage));

        prevButton.setOnAction(e -> player.playPrevious());
        playButton.setOnAction(e -> togglePlayPause());
        nextButton.setOnAction(e -> player.playNext());
        stopButton.setOnAction(e -> {
            player.stop();
            playButton.setText("▶");
            progressSlider.setValue(0);
            timeLabel.setText("0:00 / " + timeLabel.getText().split(" / ")[1]);
        });

        volumeSlider
            .valueProperty()
            .addListener((obs, old, val) ->
                player.setVolume(val.doubleValue())
            );

        // --- Callbacks ---
        player.setOnTrackChanged(() ->
            Platform.runLater(() -> {
                Track current = player.getCurrentTrack();
                if (current == null) return;
                trackLabel.setText(current.toString());
                playButton.setText("⏸");
                playlistView
                    .getSelectionModel()
                    .select(player.getCurrentIndex());
                bindProgress();
            })
        );

        player.setOnPlaybackStopped(() ->
            Platform.runLater(() -> playButton.setText("▶"))
        );

        // --- Layout ---
        VBox root = new VBox(12, trackLabel, playlistView, openBar, controls);
        root.setPadding(new Insets(16));

        Scene scene = new Scene(root, 660, 420);
        stage.setTitle("Music Player");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> player.shutdown());
        stage.show();
    }

    // Відкриття окремих файлів
    private void openFiles(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Обрати музичні файли");
        fc.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(
                "Audio",
                "*.mp3",
                "*.wav",
                "*.m4a",
                "*.aac"
            )
        );

        List<File> files = fc.showOpenMultipleDialog(stage);
        if (files == null || files.isEmpty()) return;

        List<Track> tracks = files
            .stream()
            .map(libraryManager::fileToTrack)
            .collect(Collectors.toList());

        addTracksAndPlay(tracks);
    }

    // Відкриття цілої папки
    private void openFolder(Stage stage) {
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle("Обрати папку з музикою");

        File folder = dc.showDialog(stage);
        if (folder == null) return;

        // Сканування у фоновому потоці — папка може бути великою
        javafx.concurrent.Task<List<Track>> scanTask =
            new javafx.concurrent.Task<List<Track>>() {
                @Override
                protected List<Track> call() {
                    return libraryManager.scanFolder(folder, true);
                }
            };

        scanTask.setOnSucceeded(e -> {
            List<Track> tracks = scanTask.getValue();
            if (tracks.isEmpty()) {
                showInfo(
                    "Папка порожня",
                    "У вибраній папці не знайдено аудіофайлів."
                );
                return;
            }
            addTracksAndPlay(tracks);
        });

        scanTask.setOnFailed(e ->
            showInfo("Помилка", "Не вдалось прочитати папку.")
        );

        new Thread(scanTask).start();
    }

    private void addTracksAndPlay(List<Track> tracks) {
        if (tracks == null || tracks.isEmpty()) return;
        int startIndex = player.getPlaylist().size();
        player.addTracks(tracks);
        // Якщо нічого не грало — починаємо з першого доданого
        if (player.getCurrentIndex() < 0) {
            player.playTrack(startIndex);
        }
    }

    private void togglePlayPause() {
        if (player.getCurrentTrack() == null) return;
        player.togglePlayPause();
        playButton.setText(player.isPlaying() ? "⏸" : "▶");
    }

    private void bindProgress() {
        MediaPlayer mediaPlayer = player.getAudioEngine().getMediaPlayer();
        if (mediaPlayer == null) return;

        mediaPlayer.currentTimeProperty().addListener((obs, old, now) -> {
            if (isSeeking) return;
            Duration total = mediaPlayer.getTotalDuration();
            if (total == null || total.isUnknown()) return;
            progressSlider.setValue(now.toSeconds() / total.toSeconds());
            timeLabel.setText(formatTime(now) + " / " + formatTime(total));
        });
    }

    private String formatTime(Duration d) {
        int s = (int) d.toSeconds();
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private void showInfo(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
