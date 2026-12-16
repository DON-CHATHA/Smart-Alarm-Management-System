
package com.smartalarm.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Alarm {

    private int id;
    private int userId;
    private String title;
    private LocalDate alarmDate;
    private LocalTime alarmTime;
    private RepeatType repeatType;
    private boolean enabled;
    private String soundPath;
    private int snoozeMinutes;

    public Alarm(int id, int userId, String title,
                 LocalDate alarmDate, LocalTime alarmTime,
                 RepeatType repeatType, boolean enabled,
                 String soundPath, int snoozeMinutes) {

        this.id = id;
        this.userId = userId;
        this.title = title;
        this.alarmDate = alarmDate;
        this.alarmTime = alarmTime;
        this.repeatType = repeatType;
        this.enabled = enabled;
        this.soundPath = soundPath;
        this.snoozeMinutes = snoozeMinutes;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getAlarmDate() {
        return alarmDate;
    }

    public LocalTime getAlarmTime() {
        return alarmTime;
    }

    public RepeatType getRepeatType() {
        return repeatType;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getSoundPath() {
        return soundPath;
    }

    public int getSnoozeMinutes() {
        return snoozeMinutes;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setAlarmDate(LocalDate alarmDate) {
        this.alarmDate = alarmDate;
    }

    public void setAlarmTime(LocalTime alarmTime) {
        this.alarmTime = alarmTime;
    }

    public void setSoundPath(String soundPath) {
        this.soundPath = soundPath;
    }
}
