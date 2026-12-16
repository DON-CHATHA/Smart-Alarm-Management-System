
package com.smartalarm.engine;

import com.smartalarm.model.Alarm;
import com.smartalarm.model.RepeatType;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalTime;

public class AlarmSoundTest extends Application {

    private AlarmSoundManager soundManager;
    private Alarm alarm;

    @Override
    public void start(Stage stage) {

        soundManager = new AlarmSoundManager();

        alarm = new Alarm(
                1,
                101,
                "Sound Test",
                LocalDate.now(),
                LocalTime.now(),
                RepeatType.ONCE,
                true,
                "/sounds/alarm1.mp3",
                5
        );

        Label status = new Label("Ready to test alarm sound");

        Button playButton = new Button("Play Sound");
        Button pauseButton = new Button("Pause Sound");
        Button resumeButton = new Button("Resume Sound");
        Button stopButton = new Button("Stop Sound");

        playButton.setOnAction(event -> {
            soundManager.play(alarm);
            status.setText("Playing alarm sound...");
        });

        pauseButton.setOnAction(event -> {
            soundManager.pause(1);
            status.setText("Sound paused.");
        });

        resumeButton.setOnAction(event -> {
            soundManager.resume(1);
            status.setText("Sound resumed.");
        });

        stopButton.setOnAction(event -> {
            soundManager.stop(1);
            status.setText("Sound stopped.");
        });

        VBox layout = new VBox(
                15,
                status,
                playButton,
                pauseButton,
                resumeButton,
                stopButton
        );

        layout.setStyle("-fx-padding: 25;");

        Scene scene = new Scene(layout, 350, 300);

        stage.setTitle("Smart Alarm - Sound Test");
        stage.setScene(scene);

        stage.setOnCloseRequest(event -> soundManager.stopAll());

        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
