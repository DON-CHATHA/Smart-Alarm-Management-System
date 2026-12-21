package com.smartalarm;

import com.smartalarm.dao.AlarmDAO;
import com.smartalarm.database.MongoDBConnection;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public class App extends Application {

        private static final int USER_ID = 101;

        private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

        private AlarmScheduler scheduler;
        private AlarmTrigger trigger;
        private AlarmSoundManager soundManager;
        private AlarmDAO alarmDAO;

        private final AtomicInteger alarmIdGenerator = new AtomicInteger(1);

        private ListView<Alarm> alarmList;
        private Label statusLabel;

        private TextField titleField;
        private ComboBox<String> hourComboBox;
        private ComboBox<String> minuteComboBox;
        private ComboBox<String> amPmComboBox;
        private DatePicker datePicker;

        private ComboBox<RepeatType> repeatComboBox;
        private ComboBox<String> soundComboBox;

        private Button saveAlarmButton;

        private Alarm editingAlarm;

        @Override
        public void start(Stage stage) {

                // 1. Connect to local MongoDB
                try {

                        MongoDBConnection.testConnection();
                        alarmDAO = new AlarmDAO();

                } catch (Exception e) {

                        e.printStackTrace();

                        Label errorLabel = new Label(
                                        "Could not connect to MongoDB.\n" + e.getMessage());

                        VBox errorRoot = new VBox(15, errorLabel);
                        errorRoot.setPadding(new Insets(25));

                        stage.setTitle("Smart Alarm - Database Error");
                        stage.setScene(new Scene(errorRoot, 550, 200));
                        stage.show();

                        return;
                }

                // 2. Initialise sound manager
                soundManager = new AlarmSoundManager();

                // 3. Create alarm list
                alarmList = new ListView<>(
                                FXCollections.observableArrayList());

                alarmList.setCellFactory(list -> new ListCell<>() {

                        @Override
                        protected void updateItem(Alarm alarm, boolean empty) {

                                super.updateItem(alarm, empty);

                                if (empty || alarm == null) {

                                        setText(null);

                                } else {

                                        String soundName = getSoundLabel(alarm.getSoundPath());

                                        String enabledText = alarm.isEnabled()
                                                        ? "ENABLED"
                                                        : "DISABLED";

                                        setText(
                                                        alarm.getTitle()
                                                                        + " | "
                                                                        + alarm.getAlarmDate()
                                                                        + " "
                                                                        + alarm.getAlarmTime().format(TIME_FORMATTER)
                                                                        + " | "
                                                                        + alarm.getRepeatType()
                                                                        + " | "
                                                                        + soundName
                                                                        + " | "
                                                                        + enabledText);
                                }
                        }
                });

                // 4. Status label
                statusLabel = new Label("Alarm system ready.");

                // 5. Create alarm trigger
                trigger = new AlarmTrigger(

                                // Alarm starts ringing
                                alarm -> {

                                        soundManager.play(alarm);

                                        Platform.runLater(() -> {

                                                statusLabel.setText(
                                                                "RINGING: " + alarm.getTitle());

                                                alarmList.refresh();
                                        });
                                },

                                // Alarm stops ringing or is snoozed
                                alarm -> {

                                        soundManager.stop(alarm.getId());

                                        Platform.runLater(() -> {

                                                statusLabel.setText(
                                                                "Alarm "
                                                                                + alarm.getTitle()
                                                                                + ": "
                                                                                + trigger.getAlarmStatus(
                                                                                                alarm.getId()));

                                                alarmList.refresh();
                                        });
                                });

                // 6. Create scheduler
                scheduler = new AlarmScheduler(trigger::trigger);

                // Save automatic ONCE alarm disabling to MongoDB
                scheduler.setOnAlarmDisabled(alarm -> {

                        try {

                                alarmDAO.updateAlarm(alarm);

                                Platform.runLater(() -> {

                                        alarmList.refresh();

                                        statusLabel.setText(
                                                        "One-time alarm completed and disabled: "
                                                                        + alarm.getTitle());
                                });

                        } catch (Exception e) {

                                System.err.println(
                                                "Could not save automatic alarm disabling: "
                                                                + e.getMessage());
                        }
                });

                // 7. Load saved alarms
                loadSavedAlarms();

                // 8. Start scheduler
                scheduler.start();

                // 9. Create input fields
                titleField = new TextField();
                titleField.setPromptText("Enter alarm title");

                datePicker = new DatePicker(LocalDate.now());

                // Select time using 12-hour format (AM/PM)
                hourComboBox = new ComboBox<>(
                                FXCollections.observableArrayList(
                                                "01", "02", "03", "04", "05", "06",
                                                "07", "08", "09", "10", "11", "12"));

                minuteComboBox = new ComboBox<>();

                for (int minute = 0; minute < 60; minute++) {
                        minuteComboBox.getItems().add(String.format("%02d", minute));
                }

                amPmComboBox = new ComboBox<>(
                                FXCollections.observableArrayList("AM", "PM"));

                hourComboBox.setValue("08");
                minuteComboBox.setValue("00");
                amPmComboBox.setValue("AM");

                hourComboBox.setPrefWidth(75);
                minuteComboBox.setPrefWidth(75);
                amPmComboBox.setPrefWidth(75);

                repeatComboBox = new ComboBox<>(
                                FXCollections.observableArrayList(
                                                RepeatType.values()));

                repeatComboBox.setValue(RepeatType.ONCE);

                // 10. Music selection
                soundComboBox = new ComboBox<>(
                                FXCollections.observableArrayList(
                                                "Alarm 1",
                                                "Alarm 2",
                                                "Alarm 3",
                                                "Alarm 4",
                                                "Alarm 5",
                                                "Alarm 6",
                                                "Alarm 7",
                                                "Alarm 8",
                                                "Alarm 9",
                                                "Alarm 10"));

                soundComboBox.setValue("Alarm 1");

                Button previewButton = new Button("Preview Sound");

                previewButton.setOnAction(event -> {

                        String soundPath = getSelectedSoundPath();

                        soundManager.previewSound(soundPath);

                        statusLabel.setText(
                                        "Previewing " + soundComboBox.getValue());
                });

                Button stopPreviewButton = new Button("Stop Preview");

                stopPreviewButton.setOnAction(event -> {

                        soundManager.stopPreview();

                        statusLabel.setText("Sound preview stopped.");
                });

                // 11. Save / update button
                saveAlarmButton = new Button("Add Alarm");

                saveAlarmButton.setOnAction(event -> saveAlarm());

                Button cancelEditButton = new Button("Cancel Edit");

                cancelEditButton.setOnAction(event -> clearForm());

                // 12. Edit button
                Button editButton = new Button("Edit Selected");

                editButton.setOnAction(event -> editSelectedAlarm());

                // 13. Delete button
                Button deleteButton = new Button("Delete Selected");

                deleteButton.setOnAction(event -> deleteSelectedAlarm());

                // 14. Enable / disable button
                Button toggleButton = new Button("Enable / Disable");

                toggleButton.setOnAction(event -> toggleSelectedAlarm());

                // 15. Snooze and dismiss buttons
                Button snoozeButton = new Button("Snooze");

                snoozeButton.setOnAction(event -> {

                        var ringingAlarms = trigger.getRingingAlarms();

                        if (ringingAlarms.isEmpty()) {

                                statusLabel.setText(
                                                "No alarm is currently ringing.");

                                return;
                        }

                        Alarm currentAlarm = ringingAlarms.values().iterator().next();

                        trigger.snooze(currentAlarm.getId());
                });

                Button dismissButton = new Button("Dismiss");

                dismissButton.setOnAction(event -> {

                        var ringingAlarms = trigger.getRingingAlarms();

                        if (ringingAlarms.isEmpty()) {

                                statusLabel.setText(
                                                "No alarm is currently ringing.");

                                return;
                        }

                        Alarm currentAlarm = ringingAlarms.values().iterator().next();

                        trigger.dismiss(currentAlarm.getId());
                });

                // 16. Input layout
                GridPane inputGrid = new GridPane();

                inputGrid.setHgap(10);
                inputGrid.setVgap(12);

                inputGrid.add(new Label("Alarm title:"), 0, 0);
                inputGrid.add(titleField, 1, 0);

                inputGrid.add(new Label("Alarm date:"), 0, 1);
                inputGrid.add(datePicker, 1, 1);

                inputGrid.add(new Label("Alarm time:"), 0, 2);

                HBox timeLayout = new HBox(
                                10,
                                hourComboBox,
                                new Label(":"),
                                minuteComboBox,
                                amPmComboBox);

                inputGrid.add(timeLayout, 1, 2);

                inputGrid.add(new Label("Repeat:"), 0, 3);
                inputGrid.add(repeatComboBox, 1, 3);

                inputGrid.add(new Label("Alarm music:"), 0, 4);

                HBox soundLayout = new HBox(
                                10,
                                soundComboBox,
                                previewButton,
                                stopPreviewButton);

                inputGrid.add(soundLayout, 1, 4);

                // 17. Main control buttons
                HBox saveLayout = new HBox(
                                10,
                                saveAlarmButton,
                                cancelEditButton);

                HBox managementLayout = new HBox(
                                10,
                                editButton,
                                deleteButton,
                                toggleButton);

                HBox ringingLayout = new HBox(
                                10,
                                snoozeButton,
                                dismissButton);

                // 18. Main layout
                VBox root = new VBox(
                                15,
                                new Label("SMART ALARM MANAGEMENT SYSTEM"),
                                inputGrid,
                                saveLayout,
                                managementLayout,
                                new Label("Scheduled Alarms"),
                                alarmList,
                                ringingLayout,
                                statusLabel);

                root.setPadding(new Insets(25));

                Scene scene = new Scene(root, 950, 700);

                stage.setTitle("Smart Alarm Management System");
                stage.setScene(scene);
                stage.show();
        }

        // Load saved alarms from MongoDB
        private void loadSavedAlarms() {

                try {

                        List<Alarm> savedAlarms = alarmDAO.getAlarmsByUserId(USER_ID);

                        int highestId = 0;

                        for (Alarm alarm : savedAlarms) {

                                alarmList.getItems().add(alarm);

                                scheduler.addAlarm(alarm);

                                if (alarm.getId() > highestId) {
                                        highestId = alarm.getId();
                                }
                        }

                        alarmIdGenerator.set(highestId + 1);

                        statusLabel.setText(
                                        "Loaded "
                                                        + savedAlarms.size()
                                                        + " saved alarm(s).");

                        System.out.println(
                                        "Loaded " + savedAlarms.size()
                                                        + " alarms from MongoDB.");

                } catch (Exception e) {

                        e.printStackTrace();

                        statusLabel.setText(
                                        "Could not load saved alarms.");
                }
        }

        // Create a new alarm or update an existing alarm
        private void saveAlarm() {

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

                        if (hourComboBox.getValue() == null
                                        || minuteComboBox.getValue() == null
                                        || amPmComboBox.getValue() == null) {

                                statusLabel.setText("Select the hour, minutes and AM/PM.");
                                return;
                        }

                        int hour = Integer.parseInt(hourComboBox.getValue());
                        int minute = Integer.parseInt(minuteComboBox.getValue());
                        String period = amPmComboBox.getValue();

                        // Convert 12-hour time to Java's 24-hour LocalTime.
                        int hour24 = hour % 12;

                        if ("PM".equals(period)) {
                                hour24 += 12;
                        }

                        LocalTime alarmTime = LocalTime.of(hour24, minute);

                        // Validate that the alarm is scheduled in the future
                        LocalDateTime selectedDateTime = LocalDateTime.of(alarmDate, alarmTime);

                        LocalDateTime currentDateTime = LocalDateTime.now();

                        if (!selectedDateTime.isAfter(currentDateTime)) {

                                statusLabel.setText(
                                                "The selected alarm time has already passed. "
                                                                + "Please choose a future date and time.");

                                return;
                        }

                        RepeatType repeatType = repeatComboBox.getValue();

                        if (repeatType == null) {

                                statusLabel.setText("Select a repeat option.");
                                return;
                        }

                        String soundPath = getSelectedSoundPath();

                        if (soundPath == null) {

                                statusLabel.setText("Select an alarm sound.");
                                return;
                        }

                        if (editingAlarm == null) {

                                // CREATE
                                int alarmId = alarmIdGenerator.getAndIncrement();

                                Alarm alarm = new Alarm(
                                                alarmId,
                                                USER_ID,
                                                title,
                                                alarmDate,
                                                alarmTime,
                                                repeatType,
                                                true,
                                                soundPath,
                                                1);

                                alarmDAO.saveAlarm(alarm);

                                scheduler.addAlarm(alarm);

                                alarmList.getItems().add(alarm);

                                statusLabel.setText(
                                                "Alarm created successfully: " + title);

                        } else {

                                // UPDATE
                                Alarm updatedAlarm = new Alarm(
                                                editingAlarm.getId(),
                                                editingAlarm.getUserId(),
                                                title,
                                                alarmDate,
                                                alarmTime,
                                                repeatType,
                                                editingAlarm.isEnabled(),
                                                soundPath,
                                                editingAlarm.getSnoozeMinutes());

                                // Stop an active alarm before changing its settings
                                if (trigger.isRinging(updatedAlarm.getId())) {
                                        trigger.dismiss(updatedAlarm.getId());
                                }

                                alarmDAO.updateAlarm(updatedAlarm);

                                scheduler.updateAlarm(updatedAlarm);

                                replaceAlarmInList(updatedAlarm);

                                statusLabel.setText(
                                                "Alarm updated successfully: " + title);
                        }

                        soundManager.stopPreview();

                        clearForm();

                } catch (java.time.format.DateTimeParseException e) {

                        statusLabel.setText(
                                        "Invalid time. Use 09:30 AM or 04:45 PM.");

                } catch (Exception e) {

                        e.printStackTrace();

                        statusLabel.setText(
                                        "Could not save alarm: " + e.getMessage());
                }
        }

        // Load selected alarm into the form
        private void editSelectedAlarm() {

                Alarm selectedAlarm = alarmList.getSelectionModel().getSelectedItem();

                if (selectedAlarm == null) {

                        statusLabel.setText(
                                        "Select an alarm to edit.");

                        return;
                }

                editingAlarm = selectedAlarm;

                titleField.setText(selectedAlarm.getTitle());

                datePicker.setValue(selectedAlarm.getAlarmDate());

                LocalTime selectedTime = selectedAlarm.getAlarmTime();

                int hour12 = selectedTime.getHour() % 12;

                if (hour12 == 0) {
                        hour12 = 12;
                }

                hourComboBox.setValue(String.format("%02d", hour12));
                minuteComboBox.setValue(
                                String.format("%02d", selectedTime.getMinute()));

                amPmComboBox.setValue(
                                selectedTime.getHour() >= 12 ? "PM" : "AM");

                repeatComboBox.setValue(selectedAlarm.getRepeatType());

                soundComboBox.setValue(
                                getSoundLabel(selectedAlarm.getSoundPath()));

                saveAlarmButton.setText("Update Alarm");

                statusLabel.setText(
                                "Editing alarm: " + selectedAlarm.getTitle());
        }

        // Delete selected alarm
        private void deleteSelectedAlarm() {

                Alarm selectedAlarm = alarmList.getSelectionModel().getSelectedItem();

                if (selectedAlarm == null) {

                        statusLabel.setText(
                                        "Select an alarm to delete.");

                        return;
                }

                try {

                        int alarmId = selectedAlarm.getId();

                        if (trigger.isRinging(alarmId)) {
                                trigger.dismiss(alarmId);
                        }

                        boolean deleted = alarmDAO.deleteAlarm(
                                        selectedAlarm.getId(),
                                        selectedAlarm.getUserId());

                        if (deleted) {
                                System.out.println("Alarm deleted successfully!");
                        } else {
                                System.out.println("Alarm could not be deleted!");
                        }

                        if (deleted) {

                                scheduler.removeAlarm(alarmId);

                                alarmList.getItems().remove(selectedAlarm);

                                if (editingAlarm != null
                                                && editingAlarm.getId() == alarmId) {

                                        clearForm();
                                }

                                statusLabel.setText(
                                                "Alarm deleted: " + selectedAlarm.getTitle());

                        } else {

                                statusLabel.setText(
                                                "Alarm was not found in the database.");
                        }

                } catch (Exception e) {

                        e.printStackTrace();

                        statusLabel.setText(
                                        "Could not delete alarm: " + e.getMessage());
                }
        }

        // Enable or disable selected alarm
        private void toggleSelectedAlarm() {

                Alarm selectedAlarm = alarmList.getSelectionModel().getSelectedItem();

                if (selectedAlarm == null) {

                        statusLabel.setText(
                                        "Select an alarm first.");

                        return;
                }

                try {

                        boolean newEnabledState = !selectedAlarm.isEnabled();

                        Alarm updatedAlarm = new Alarm(
                                        selectedAlarm.getId(),
                                        selectedAlarm.getUserId(),
                                        selectedAlarm.getTitle(),
                                        selectedAlarm.getAlarmDate(),
                                        selectedAlarm.getAlarmTime(),
                                        selectedAlarm.getRepeatType(),
                                        newEnabledState,
                                        selectedAlarm.getSoundPath(),
                                        selectedAlarm.getSnoozeMinutes());

                        if (!newEnabledState
                                        && trigger.isRinging(selectedAlarm.getId())) {

                                trigger.dismiss(selectedAlarm.getId());
                        }

                        alarmDAO.updateAlarm(updatedAlarm);

                        scheduler.updateAlarm(updatedAlarm);

                        replaceAlarmInList(updatedAlarm);

                        statusLabel.setText(
                                        updatedAlarm.getTitle()
                                                        + (newEnabledState
                                                                        ? " enabled."
                                                                        : " disabled."));

                } catch (Exception e) {

                        e.printStackTrace();

                        statusLabel.setText(
                                        "Could not change alarm status: "
                                                        + e.getMessage());
                }
        }

        // Replace an alarm in the JavaFX list
        private void replaceAlarmInList(Alarm updatedAlarm) {

                for (int i = 0; i < alarmList.getItems().size(); i++) {

                        if (alarmList.getItems().get(i).getId() == updatedAlarm.getId()) {

                                alarmList.getItems().set(i, updatedAlarm);

                                break;
                        }
                }

                alarmList.refresh();
        }

        // Get selected music resource path
        private String getSelectedSoundPath() {

                String selectedSound = soundComboBox.getValue();

                if (selectedSound == null) {
                        return null;
                }

                try {

                        int soundNumber = Integer.parseInt(
                                        selectedSound.replace("Alarm", "").trim());

                        if (soundNumber < 1 || soundNumber > 10) {
                                return null;
                        }

                        return "/sounds/alarm" + soundNumber + ".mp3";

                } catch (NumberFormatException e) {

                        return null;
                }
        }

        // Convert stored path into display name
        private String getSoundLabel(String soundPath) {

                if (soundPath == null) {
                        return "Alarm 1";
                }

                for (int i = 1; i <= 10; i++) {

                        if (soundPath.endsWith("alarm" + i + ".mp3")) {
                                return "Alarm " + i;
                        }
                }

                return "Alarm 1";
        }

        // Clear input form
        private void clearForm() {

                editingAlarm = null;

                titleField.clear();

                datePicker.setValue(LocalDate.now());

                hourComboBox.setValue("08");
                minuteComboBox.setValue("00");
                amPmComboBox.setValue("AM");

                repeatComboBox.setValue(RepeatType.ONCE);

                soundComboBox.setValue("Alarm 1");

                saveAlarmButton.setText("Add Alarm");

                alarmList.getSelectionModel().clearSelection();
        }

        // Shut down application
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

                MongoDBConnection.closeConnection();

                System.out.println(
                                "Alarm system shut down successfully.");
        }

        public static void main(String[] args) {
                launch(args);
        }
}