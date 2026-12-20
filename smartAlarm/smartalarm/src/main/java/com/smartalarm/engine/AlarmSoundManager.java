
package com.smartalarm.engine;

import javafx.application.Platform;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import com.smartalarm.model.Alarm;

import java.io.File;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AlarmSoundManager {

    private final Map<Integer, MediaPlayer> players = new ConcurrentHashMap<>();

    private MediaPlayer previewPlayer;

    // Play an alarm continuously
    public void play(Alarm alarm) {

        if (alarm == null) {
            return;
        }

        String soundPath = alarm.getSoundPath();

        if (soundPath == null || soundPath.isBlank()) {
            System.err.println("No sound file specified for alarm.");
            return;
        }

        Platform.runLater(() -> {

            try {

                // An actual alarm takes priority over preview music
                stopPreviewOnFxThread();

                stopOnFxThread(alarm.getId());

                Media media = new Media(resolveSoundPath(soundPath));

                MediaPlayer player = new MediaPlayer(media);

                player.setCycleCount(MediaPlayer.INDEFINITE);

                player.setOnError(() -> {

                    System.err.println(
                            "Media error: " + player.getError());

                    players.remove(alarm.getId(), player);
                    player.dispose();
                });

                player.setOnReady(() -> {

                    player.play();

                    System.out.println(
                            "Playing alarm sound: " + alarm.getTitle());
                });

                players.put(alarm.getId(), player);

            } catch (Exception exception) {

                System.err.println(
                        "Could not play alarm sound: "
                                + exception.getMessage());
            }
        });
    }

    // Preview a sound once before selecting it
    public void previewSound(String soundPath) {

        if (soundPath == null || soundPath.isBlank()) {
            System.err.println("No preview sound selected.");
            return;
        }

        Platform.runLater(() -> {

            try {

                // Do not preview over a currently ringing alarm
                if (!players.isEmpty()) {
                    System.out.println(
                            "Stop the ringing alarm before previewing music.");
                    return;
                }

                stopPreviewOnFxThread();

                Media media = new Media(resolveSoundPath(soundPath));

                previewPlayer = new MediaPlayer(media);

                previewPlayer.setCycleCount(1);

                MediaPlayer currentPlayer = previewPlayer;

                currentPlayer.setOnReady(currentPlayer::play);

                currentPlayer.setOnEndOfMedia(() -> {

                    currentPlayer.stop();
                    currentPlayer.dispose();

                    if (previewPlayer == currentPlayer) {
                        previewPlayer = null;
                    }
                });

                currentPlayer.setOnError(() -> {

                    System.err.println(
                            "Preview error: " + currentPlayer.getError());

                    currentPlayer.dispose();

                    if (previewPlayer == currentPlayer) {
                        previewPlayer = null;
                    }
                });

                System.out.println(
                        "Previewing sound: " + soundPath);

            } catch (Exception exception) {

                System.err.println(
                        "Could not preview sound: "
                                + exception.getMessage());
            }
        });
    }

    // Stop preview music
    public void stopPreview() {

        Platform.runLater(this::stopPreviewOnFxThread);
    }

    private void stopPreviewOnFxThread() {

        if (previewPlayer != null) {

            previewPlayer.stop();
            previewPlayer.dispose();

            previewPlayer = null;
        }
    }

    // Resolve a resource path or external computer file
    private String resolveSoundPath(String soundPath) {

        URL resource = getClass().getResource(soundPath);

        if (resource != null) {
            return resource.toExternalForm();
        }

        File file = new File(soundPath);

        if (file.exists() && file.isFile()) {
            return file.toURI().toString();
        }

        throw new IllegalArgumentException(
                "Sound file not found: " + soundPath);
    }

    public void pause(int alarmId) {

        Platform.runLater(() -> {

            MediaPlayer player = players.get(alarmId);

            if (player != null) {
                player.pause();
            }
        });
    }

    public void resume(int alarmId) {

        Platform.runLater(() -> {

            MediaPlayer player = players.get(alarmId);

            if (player != null) {
                player.play();
            }
        });
    }

    public void stop(int alarmId) {

        Platform.runLater(() -> stopOnFxThread(alarmId));
    }

    private void stopOnFxThread(int alarmId) {

        MediaPlayer player = players.remove(alarmId);

        if (player != null) {

            player.stop();
            player.dispose();

            System.out.println("Alarm sound stopped.");
        }
    }

    public void stopAll() {

        Platform.runLater(() -> {

            stopPreviewOnFxThread();

            for (Integer alarmId : players.keySet()) {
                stopOnFxThread(alarmId);
            }

            System.out.println("All alarm sounds stopped.");
        });
    }

    public boolean hasPlayer(int alarmId) {
        return players.containsKey(alarmId);
    }
}
