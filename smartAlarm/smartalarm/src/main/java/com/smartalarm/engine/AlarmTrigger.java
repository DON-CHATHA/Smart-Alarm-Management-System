
package com.smartalarm.engine;

import com.smartalarm.model.Alarm;
import com.smartalarm.model.AlarmStatus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class AlarmTrigger {

    private final Map<Integer, Alarm> ringingAlarms =
            new ConcurrentHashMap<>();

    private final Map<Integer, AlarmStatus> alarmStatuses =
            new ConcurrentHashMap<>();

    private final Map<Integer, ScheduledFuture<?>> snoozedAlarms =
            new ConcurrentHashMap<>();

    private final ScheduledExecutorService snoozeScheduler =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "Alarm-Snooze");
                thread.setDaemon(true);
                return thread;
            });

    private final Consumer<Alarm> onAlarmStarted;
    private final Consumer<Alarm> onAlarmStopped;

    public AlarmTrigger(
            Consumer<Alarm> onAlarmStarted,
            Consumer<Alarm> onAlarmStopped) {

        this.onAlarmStarted = onAlarmStarted;
        this.onAlarmStopped = onAlarmStopped;
    }

    // Called when the scheduler detects a due alarm
    public synchronized void trigger(Alarm alarm) {

        if (alarm == null) {
            return;
        }

        int alarmId = alarm.getId();

        // Prevent the same alarm from ringing twice simultaneously
        if (ringingAlarms.containsKey(alarmId)) {
            return;
        }

        // Cancel an existing snooze task if this alarm is triggered again
        ScheduledFuture<?> previousTask = snoozedAlarms.remove(alarmId);

        if (previousTask != null) {
            previousTask.cancel(false);
        }

        ringingAlarms.put(alarmId, alarm);
        alarmStatuses.put(alarmId, AlarmStatus.RINGING);

        System.out.println("Alarm is now ringing: " + alarm.getTitle());

        try {
            onAlarmStarted.accept(alarm);
        } catch (RuntimeException exception) {
            ringingAlarms.remove(alarmId);
            alarmStatuses.put(alarmId, AlarmStatus.ACTIVE);
            throw exception;
        }
    }

    // Snooze a ringing alarm
    public synchronized void snooze(int alarmId) {

        Alarm alarm = ringingAlarms.get(alarmId);

        if (alarm == null) {
            System.out.println("Alarm is not currently ringing.");
            return;
        }

        int snoozeMinutes = alarm.getSnoozeMinutes();

        if (snoozeMinutes <= 0) {
            System.out.println("Invalid snooze duration.");
            return;
        }

        // Stop the current ringing state
        ringingAlarms.remove(alarmId);
        alarmStatuses.put(alarmId, AlarmStatus.SNOOZED);

        try {
            onAlarmStopped.accept(alarm);
        } catch (RuntimeException exception) {
            System.err.println("Could not stop alarm: " +
                    exception.getMessage());
        }

        // Schedule the alarm to ring again
        ScheduledFuture<?> task = snoozeScheduler.schedule(() -> {
            synchronized (AlarmTrigger.this) {

                snoozedAlarms.remove(alarmId);

                trigger(alarm);
            }
        }, snoozeMinutes, TimeUnit.MINUTES);

        snoozedAlarms.put(alarmId, task);

        System.out.println(
                "Alarm snoozed for " + snoozeMinutes + " minutes."
        );
    }

    // Dismiss a ringing alarm
    public synchronized void dismiss(int alarmId) {

        Alarm alarm = ringingAlarms.remove(alarmId);

        if (alarm == null) {
            System.out.println("No ringing alarm found.");
            return;
        }

        // Cancel any pending snooze
        ScheduledFuture<?> task = snoozedAlarms.remove(alarmId);

        if (task != null) {
            task.cancel(false);
        }

        alarmStatuses.put(alarmId, AlarmStatus.DISMISSED);

        try {
            onAlarmStopped.accept(alarm);
        } catch (RuntimeException exception) {
            System.err.println("Could not stop alarm: " +
                    exception.getMessage());
        }

        System.out.println("Alarm dismissed: " + alarm.getTitle());
    }

    // Get the status of an alarm
    public AlarmStatus getAlarmStatus(int alarmId) {

        return alarmStatuses.getOrDefault(
                alarmId,
                AlarmStatus.ACTIVE
        );
    }

    // Check whether an alarm is currently ringing
    public boolean isRinging(int alarmId) {

        return ringingAlarms.containsKey(alarmId);
    }

    // Get all currently ringing alarms
    public Map<Integer, Alarm> getRingingAlarms() {

        return Map.copyOf(ringingAlarms);
    }

    // Stop all running operations
    public synchronized void shutdown() {

        for (Alarm alarm : ringingAlarms.values()) {
            try {
                onAlarmStopped.accept(alarm);
            } catch (RuntimeException exception) {
                System.err.println(exception.getMessage());
            }
        }

        ringingAlarms.clear();

        for (ScheduledFuture<?> task : snoozedAlarms.values()) {
            task.cancel(false);
        }

        snoozedAlarms.clear();

        snoozeScheduler.shutdownNow();

        System.out.println("Alarm Trigger stopped.");
    }
}
