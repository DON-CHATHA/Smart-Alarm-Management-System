
package com.smartalarm.dao;

import com.smartalarm.database.MongoDBConnection;
import com.smartalarm.model.Alarm;
import com.smartalarm.model.RepeatType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

public class AlarmDatabaseTest {

    public static void main(String[] args) {

        AlarmDAO alarmDAO = null;

        // Generate a temporary test ID
        int testId = (int) (System.currentTimeMillis()
                % Integer.MAX_VALUE);

        try {
            System.out.println("Connecting to MongoDB...");

            alarmDAO = new AlarmDAO();

            System.out.println("Connection successful!");

            // 1. Create a test alarm
            Alarm testAlarm = new Alarm(
                    testId,
                    999999,
                    "MongoDB Test Alarm",
                    LocalDate.now(),
                    LocalTime.now().plusMinutes(5),
                    RepeatType.ONCE,
                    true,
                    "/sounds/alarm1.mp3",
                    1
            );

            // 2. Save alarm
            System.out.println("\nSaving test alarm...");

            alarmDAO.saveAlarm(testAlarm);

            // 3. Retrieve alarm
            System.out.println("\nRetrieving test alarm...");

            Optional<Alarm> retrievedAlarm =
                    alarmDAO.getAlarmById(
                            testAlarm.getId(),
                            testAlarm.getUserId()
                    );

            if (retrievedAlarm.isPresent()) {

                Alarm alarm = retrievedAlarm.get();

                System.out.println("\nALARM RETRIEVED SUCCESSFULLY!");
                System.out.println("ID: " + alarm.getId());
                System.out.println("Title: " + alarm.getTitle());
                System.out.println("Date: " + alarm.getAlarmDate());
                System.out.println("Time: " + alarm.getAlarmTime());
                System.out.println("Repeat: " + alarm.getRepeatType());

            } else {
                System.out.println("Alarm was not found!");
            }

            // 4. Delete test record
            System.out.println("\nDeleting test alarm...");

            boolean deleted = alarmDAO.deleteAlarm(
                    testAlarm.getId(),
                    testAlarm.getUserId()
            );

            if (deleted) {
                System.out.println("Test alarm deleted successfully!");
            } else {
                System.out.println("Test alarm could not be deleted!");
            }

            System.out.println("\nDATABASE TEST COMPLETED!");

        } catch (Exception e) {

            System.err.println("\nDATABASE TEST FAILED!");
            e.printStackTrace();

        } finally {

            MongoDBConnection.closeConnection();

        }
    }
}
