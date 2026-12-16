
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

    private final Map<Integer, MediaPlayer> players =
            new ConcurrentHashMap<>();

    // Play an alarm sound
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

                // Stop an existing player for this alarm
                stopOnFxThread(alarm.getId());

                String mediaUri = resolveSoundPath(soundPath);

                Media media = new Media(mediaUri);

                MediaPlayer player = new MediaPlayer(media);

                // Repeat sound continuously
                player.setCycleCount(MediaPlayer.INDEFINITE);

                // Handle playback errors
                player.setOnError(() -> {

                    System.err.println(
                            "Media error: " + player.getError()
                    );

                    players.remove(alarm.getId(), player);
                    player.dispose();
                });

                player.setOnReady(() -> {
                    player.play();

                    System.out.println(
                            "Playing alarm sound: " + alarm.getTitle()
                    );
                });

                players.put(alarm.getId(), player);

            } catch (Exception exception) {

                System.err.println(
                        "Could not play alarm sound: " +
                        exception.getMessage()
                );
            }
        });
    }

    // Resolve sound file from resources or computer storage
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
                "Sound file not found: " + soundPath
        );
    }

    // Pause an alarm sound
    public void pause(int alarmId) {

        Platform.runLater(() -> {

            MediaPlayer player = players.get(alarmId);

            if (player != null) {
                player.pause();

                System.out.println("Alarm sound paused.");
            }
        });
    }

    // Resume a paused alarm sound
    public void resume(int alarmId) {

        Platform.runLater(() -> {

            MediaPlayer player = players.get(alarmId);

            if (player != null) {
                player.play();

                System.out.println("Alarm sound resumed.");
            }
        });
    }

    // Stop an alarm sound completely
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

    // Stop all alarm sounds
    public void stopAll() {

        Platform.runLater(() -> {

            for (Integer alarmId : players.keySet()) {
                stopOnFxThread(alarmId);
            }

            System.out.println("All alarm sounds stopped.");
        });
    }

    // Check whether an alarm has a player
    public boolean hasPlayer(int alarmId) {
        return players.containsKey(alarmId);
    }
}
