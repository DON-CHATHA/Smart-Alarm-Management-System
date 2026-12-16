
package com.smartalarm.engine;

import com.smartalarm.model.Alarm;
import com.smartalarm.model.RepeatType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class AlarmScheduler {

    private final ScheduledExecutorService scheduler;

    private final CopyOnWriteArrayList<Alarm> alarms =
            new CopyOnWriteArrayList<>();

    private final Set<String> triggeredAlarms =
            ConcurrentHashMap.newKeySet();

    private final Consumer<Alarm> alarmTrigger;

    private volatile boolean running = false;

    public AlarmScheduler(Consumer<Alarm> alarmTrigger) {

        this.alarmTrigger = alarmTrigger;

        scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "Alarm-Scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    // Start monitoring alarms
    public void start() {

        if (running) {
            return;
        }

        running = true;

        scheduler.scheduleAtFixedRate(
                this::checkAlarms,
                0,
                1,
                TimeUnit.SECONDS
        );

        System.out.println("Alarm Scheduler started.");
    }

    // Add a new alarm
    public void addAlarm(Alarm alarm) {

        if (alarm != null) {
            alarms.add(alarm);
        }
    }

    // Load multiple alarms
    public void loadAlarms(Collection<Alarm> alarmList) {

        alarms.clear();
        triggeredAlarms.clear();

        if (alarmList != null) {
            alarms.addAll(alarmList);
        }
    }

    // Update an existing alarm
    public void updateAlarm(Alarm updatedAlarm) {

        if (updatedAlarm == null) {
            return;
        }

        alarms.removeIf(
                alarm -> alarm.getId() == updatedAlarm.getId()
        );

        alarms.add(updatedAlarm);

        // Allow the updated alarm to trigger again
        triggeredAlarms.removeIf(
                key -> key.startsWith(updatedAlarm.getId() + "-")
        );
    }

    // Remove an alarm
    public void removeAlarm(int alarmId) {

        alarms.removeIf(
                alarm -> alarm.getId() == alarmId
        );

        triggeredAlarms.removeIf(
                key -> key.startsWith(alarmId + "-")
        );
    }

    // Check all alarms
    private void checkAlarms() {

        LocalDateTime now = LocalDateTime.now();

        LocalDate currentDate = now.toLocalDate();

        LocalTime currentTime = now.toLocalTime()
                .withSecond(0)
                .withNano(0);

        for (Alarm alarm : alarms) {

            try {

                if (!alarm.isEnabled()) {
                    continue;
                }

                if (alarm.getAlarmDate() == null ||
                    alarm.getAlarmTime() == null ||
                    alarm.getRepeatType() == null) {
                    continue;
                }

                if (!isAlarmDue(alarm, currentDate, currentTime)) {
                    continue;
                }

                String occurrenceKey =
                        alarm.getId() + "-" + currentDate;

                // Prevent duplicate triggering
                if (triggeredAlarms.add(occurrenceKey)) {

                    System.out.println(
                            "Alarm triggered: " + alarm.getTitle()
                    );

                    alarmTrigger.accept(alarm);

                    // Disable one-time alarms
                    if (alarm.getRepeatType() == RepeatType.ONCE) {
                        alarm.setEnabled(false);
                    }
                }

            } catch (Exception exception) {

                System.err.println(
                        "Error checking alarm: " +
                        exception.getMessage()
                );
            }
        }
    }

    // Determine whether an alarm should ring
    private boolean isAlarmDue(
            Alarm alarm,
            LocalDate currentDate,
            LocalTime currentTime) {

        // Alarm cannot ring before its starting date
        if (currentDate.isBefore(alarm.getAlarmDate())) {
            return false;
        }

        // Check scheduled time
        if (!currentTime.equals(
                alarm.getAlarmTime()
                        .withSecond(0)
                        .withNano(0))) {
            return false;
        }

        RepeatType repeatType = alarm.getRepeatType();

        switch (repeatType) {

            case ONCE:
                return currentDate.equals(alarm.getAlarmDate());

            case DAILY:
                return true;

            case WEEKDAYS:
                DayOfWeek day = currentDate.getDayOfWeek();

                return day != DayOfWeek.SATURDAY &&
                       day != DayOfWeek.SUNDAY;

            case WEEKENDS:
                DayOfWeek weekendDay = currentDate.getDayOfWeek();

                return weekendDay == DayOfWeek.SATURDAY ||
                       weekendDay == DayOfWeek.SUNDAY;

            default:
                return false;
        }
    }

    // Get all loaded alarms
    public Collection<Alarm> getAlarms() {
        return alarms;
    }

    // Check engine status
    public boolean isRunning() {
        return running;
    }

    // Stop the scheduler
    public void stop() {

        running = false;
        scheduler.shutdownNow();

        System.out.println("Alarm Scheduler stopped.");
    }
}
