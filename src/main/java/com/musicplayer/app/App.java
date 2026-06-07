package com.musicplayer.app;

import com.musicplayer.app.controller.PlayerController;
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
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class App extends Application {

    private final PlayerController player = new PlayerController();

    private Label trackLabel;
    private Label timeLabel;
    private Button playButton;
    private Slider progressSlider;
    private ListView<Track> playlistView;
    private boolean isSeeking = false;

    @Override
    public void start(Stage stage) {
        // --- Назва поточного треку ---
        trackLabel = new Label("Оберіть файл для відтворення");
        trackLabel.setStyle("-fx-font-size: 14px;");

        // --- Список треків ---
        playlistView = new ListView<>(player.getPlaylist());
        playlistView.setCellFactory(list ->
            new ListCell<Track>() {
                {
                    // Підписуємось на зміну currentIndex — блок виконується
                    // при створенні клітинки і живе разом з нею
                    player
                        .currentIndexProperty()
                        .addListener((obs, old, newVal) -> updateSelected());
                }

                private void updateSelected() {
                    // Перемальовуємо тільки якщо клітинка видима
                    if (!isEmpty()) updateItem(getItem(), false);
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
        playlistView.setPrefHeight(200);

        // Подвійний клік на треку — відтворити
        playlistView.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                int index = playlistView.getSelectionModel().getSelectedIndex();
                if (index >= 0) playTrackAt(index);
            }
        });

        // --- Прогрес-бар ---
        progressSlider = new Slider(0, 1, 0);
        HBox.setHgrow(progressSlider, Priority.ALWAYS);

        progressSlider.setOnMousePressed(e -> isSeeking = true);
        progressSlider.setOnMouseReleased(e -> {
            player.seek(progressSlider.getValue());
            isSeeking = false;
        });

        // --- Час ---
        timeLabel = new Label("0:00 / 0:00");
        timeLabel.setMinWidth(90);

        // --- Кнопки ---
        Button openButton = new Button("📂");
        Button prevButton = new Button("⏮");
        playButton = new Button("▶");
        Button nextButton = new Button("⏭");
        Button stopButton = new Button("⏹");

        // --- Гучність ---
        Slider volumeSlider = new Slider(0, 1, 0.7);
        volumeSlider.setPrefWidth(80);

        // --- Рядок керування ---
        HBox controls = new HBox(
            8,
            openButton,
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

        // --- Логіка кнопок ---
        openButton.setOnAction(e -> openFiles(stage));
        prevButton.setOnAction(e -> {
            player.playPrevious();
            playButton.setText("⏸");
        });
        playButton.setOnAction(e -> togglePlayPause());
        nextButton.setOnAction(e -> {
            player.playNext();
            playButton.setText("⏸");
        });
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

        // --- Callbacks від PlayerController ---
        player.setOnTrackChanged(() ->
            Platform.runLater(() -> {
                Track current = player.getCurrentTrack();
                if (current == null) return;
                trackLabel.setText(current.toString());
                playButton.setText("⏸");
                // Підсвічуємо поточний трек у списку
                playlistView
                    .getSelectionModel()
                    .select(player.getCurrentIndex());
                // playlistView.refresh();
                bindProgress();
            })
        );

        player.setOnPlaybackStopped(() ->
            Platform.runLater(() -> playButton.setText("▶"))
        );

        // --- Layout ---
        VBox root = new VBox(12, trackLabel, playlistView, controls);
        root.setPadding(new Insets(16));

        Scene scene = new Scene(root, 660, 400);
        stage.setTitle("Music Player");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> player.shutdown());
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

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

        // showOpenMultipleDialog — дозволяє вибрати кілька файлів
        List<File> files = fc.showOpenMultipleDialog(stage);
        if (files == null || files.isEmpty()) return;

        List<Track> tracks = files
            .stream()
            .map(f -> new Track(f.getAbsolutePath()))
            .collect(Collectors.toList());

        player.addTracks(tracks);

        // Якщо нічого не грало — починаємо з першого доданого
        if (player.getCurrentIndex() < 0) {
            playTrackAt(player.getPlaylist().size() - tracks.size());
        }
    }

    private void playTrackAt(int index) {
        player.playTrack(index);
        // onTrackChanged callback оновить UI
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

            double progress = now.toSeconds() / total.toSeconds();
            progressSlider.setValue(progress);
            timeLabel.setText(formatTime(now) + " / " + formatTime(total));
        });
    }

    private String formatTime(Duration d) {
        int s = (int) d.toSeconds();
        return String.format("%d:%02d", s / 60, s % 60);
    }
}
