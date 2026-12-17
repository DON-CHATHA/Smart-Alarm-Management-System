
package com.smartalarm;

import com.smartalarm.engine.AlarmScheduler;
import com.smartalarm.engine.AlarmSoundManager;
import com.smartalarm.engine.AlarmTrigger;
import com.smartalarm.model.Alarm;
import com.smartalarm.model.RepeatType;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

public class App extends Application {

    private AlarmScheduler scheduler;
    private AlarmTrigger trigger;
    private AlarmSoundManager soundManager;

    private final AtomicInteger alarmIdGenerator = new AtomicInteger(1);

    private ListView<Alarm> alarmList;

    private Label statusLabel;

    private TextField titleField;
    private TextField timeField;
    private DatePicker datePicker;
    private ComboBox<RepeatType> repeatComboBox;

    @Override
    public void start(Stage stage) {

        soundManager = new AlarmSoundManager();

        // Alarm list
        alarmList = new ListView<>(
                FXCollections.observableArrayList());

        alarmList.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(Alarm alarm, boolean empty) {

                super.updateItem(alarm, empty);

                if (empty || alarm == null) {
                    setText(null);
                } else {
                    setText(
                            alarm.getTitle()
                                    + " | "
                                    + alarm.getAlarmDate()
                                    + " "
                                    + alarm.getAlarmTime()
                                    + " | "
                                    + alarm.getRepeatType());
                }
            }
        });

        // Status display
        statusLabel = new Label("Alarm system ready.");

        // Create the trigger
        trigger = new AlarmTrigger(

                // When an alarm starts ringing
                alarm -> {

                    soundManager.play(alarm);

                    Platform.runLater(() -> {

                        statusLabel.setText(
                                "RINGING: " + alarm.getTitle());

                        alarmList.refresh();
                    });
                },

                // When an alarm stops or is snoozed
                alarm -> {

                    soundManager.stop(alarm.getId());

                    Platform.runLater(() -> {

                        statusLabel.setText(
                                "Alarm "
                                        + alarm.getTitle()
                                        + ": "
                                        + trigger.getAlarmStatus(alarm.getId()));

                        alarmList.refresh();
                    });
                });

        // Create scheduler
        scheduler = new AlarmScheduler(trigger::trigger);

        // Start scheduler
        scheduler.start();

        // Input fields
        titleField = new TextField();
        titleField.setPromptText("Enter alarm title");

        datePicker = new DatePicker(LocalDate.now());

        timeField = new TextField();
        timeField.setPromptText("HH:mm");

        repeatComboBox = new ComboBox<>(
                FXCollections.observableArrayList(
                        RepeatType.values()));

        repeatComboBox.setValue(RepeatType.ONCE);

        // Add alarm button
        Button addAlarmButton = new Button("Add Alarm");

        addAlarmButton.setOnAction(event -> addAlarm());

        // Snooze button
        Button snoozeButton = new Button("Snooze");
        Button dismissButton = new Button("Dismiss");

        snoozeButton.setOnAction(event -> {
            var ringingAlarms = trigger.getRingingAlarms();

            if (ringingAlarms.isEmpty()) {
                statusLabel.setText("No alarm is currently ringing.");
                return;
            }

            // Snooze the currently ringing alarm
            Alarm currentAlarm = ringingAlarms.values().iterator().next();

            trigger.snooze(currentAlarm.getId());
        });

        dismissButton.setOnAction(event -> {
            var ringingAlarms = trigger.getRingingAlarms();

            if (ringingAlarms.isEmpty()) {
                statusLabel.setText("No alarm is currently ringing.");
                return;
            }

            // Dismiss the currently ringing alarm
            Alarm currentAlarm = ringingAlarms.values().iterator().next();

            trigger.dismiss(currentAlarm.getId());
        });

        // Input layout
        GridPane inputGrid = new GridPane();

        inputGrid.setHgap(10);
        inputGrid.setVgap(12);

        inputGrid.add(new Label("Alarm title:"), 0, 0);
        inputGrid.add(titleField, 1, 0);

        inputGrid.add(new Label("Alarm date:"), 0, 1);
        inputGrid.add(datePicker, 1, 1);

        inputGrid.add(new Label("Alarm time:"), 0, 2);
        inputGrid.add(timeField, 1, 2);

        inputGrid.add(new Label("Repeat:"), 0, 3);
        inputGrid.add(repeatComboBox, 1, 3);

        // Buttons layout
        HBox buttonLayout = new HBox(
                10,
                addAlarmButton,
                snoozeButton,
                dismissButton);

        // Main layout
        VBox root = new VBox(
                15,
                new Label("SMART ALARM MANAGEMENT SYSTEM"),
                inputGrid,
                buttonLayout,
                new Label("Scheduled Alarms"),
                alarmList,
                statusLabel);

        root.setPadding(new Insets(25));

        Scene scene = new Scene(root, 750, 550);

        stage.setTitle("Smart Alarm Management System");
        stage.setScene(scene);

        // Clean shutdown
        stage.setOnCloseRequest(event -> {

            scheduler.stop();

            trigger.shutdown();

            soundManager.stopAll();
        });

        stage.show();
    }

    // Create and schedule a new alarm
    private void addAlarm() {

        try {

            String title = titleField.getText().trim();

            if (title.isEmpty()) {
                statusLabel.setText("Enter an alarm title.");
                return;
            }

            LocalDate alarmDate = datePicker.getValue();

            if (alarmDate == null) {
                statusLabel.setText("Select an alarm date.");
                return;
            }

            LocalTime alarmTime = LocalTime.parse(
                    timeField.getText().trim());

            RepeatType repeatType = repeatComboBox.getValue();

            int alarmId = alarmIdGenerator.getAndIncrement();

            Alarm alarm = new Alarm(
                    alarmId,
                    101,
                    title,
                    alarmDate,
                    alarmTime,
                    repeatType,
                    true,
                    "/sounds/alarm1.mp3",
                    1);

            scheduler.addAlarm(alarm);

            alarmList.getItems().add(alarm);

            statusLabel.setText(
                    "Alarm successfully scheduled: " + title);

            titleField.clear();
            timeField.clear();

        } catch (Exception exception) {

            statusLabel.setText(
                    "Invalid alarm time. Use HH:mm, e.g. 09:30.");
        }
    }

    @Override
    public void stop() {

        if (scheduler != null) {
            scheduler.stop();
        }

        if (trigger != null) {
            trigger.shutdown();
        }

        if (soundManager != null) {
            soundManager.stopAll();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}