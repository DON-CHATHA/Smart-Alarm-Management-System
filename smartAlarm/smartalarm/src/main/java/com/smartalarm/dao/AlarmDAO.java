
package com.smartalarm.dao;

import com.smartalarm.database.MongoDBConnection;
import com.smartalarm.model.Alarm;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;

import org.bson.Document;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AlarmDAO {

    private final MongoCollection<Document> collection;

    public AlarmDAO() {
        collection = MongoDBConnection
                .getDatabase()
                .getCollection("alarms");

        // Ensure every alarm has a unique ID
        collection.createIndex(
                new Document("id", 1),
                new com.mongodb.client.model.IndexOptions().unique(true)
        );
    }

    // Convert Alarm object into MongoDB document
    private Document toDocument(Alarm alarm) {

        return new Document("id", alarm.getId())
                .append("userId", alarm.getUserId())
                .append("title", alarm.getTitle())
                .append("alarmDate", alarm.getAlarmDate().toString())
                .append("alarmTime", alarm.getAlarmTime().toString())
                .append("repeatType", alarm.getRepeatType().name())
                .append("enabled", alarm.isEnabled())
                .append("soundPath", alarm.getSoundPath())
                .append("snoozeMinutes", alarm.getSnoozeMinutes());
    }

    // Convert MongoDB document into Alarm object
    private Alarm fromDocument(Document document) {

        return new Alarm(
                document.getInteger("id"),
                document.getInteger("userId"),
                document.getString("title"),
                LocalDate.parse(document.getString("alarmDate")),
                LocalTime.parse(document.getString("alarmTime")),
                com.smartalarm.model.RepeatType.valueOf(
                        document.getString("repeatType")
                ),
                document.getBoolean("enabled", true),
                document.getString("soundPath"),
                document.getInteger("snoozeMinutes", 1)
        );
    }

    // CREATE: Save an alarm
    public void saveAlarm(Alarm alarm) {

        collection.replaceOne(
                Filters.eq("id", alarm.getId()),
                toDocument(alarm),
                new ReplaceOptions().upsert(true)
        );

        System.out.println("Alarm saved: " + alarm.getTitle());
    }

    // READ: Retrieve all alarms
    public List<Alarm> getAllAlarms() {

        List<Alarm> alarms = new ArrayList<>();

        for (Document document : collection.find()
                .sort(Sorts.ascending("alarmDate", "alarmTime"))) {

            alarms.add(fromDocument(document));
        }

        return alarms;
    }

    // READ: Retrieve alarms belonging to one user
    public List<Alarm> getAlarmsByUserId(int userId) {

        List<Alarm> alarms = new ArrayList<>();

        for (Document document :
                collection.find(Filters.eq("userId", userId))) {

            alarms.add(fromDocument(document));
        }

        return alarms;
    }

    // READ: Retrieve one alarm by ID
    public Optional<Alarm> getAlarmById(int id) {

        Document document =
                collection.find(Filters.eq("id", id)).first();

        if (document == null) {
            return Optional.empty();
        }

        return Optional.of(fromDocument(document));
    }

    // UPDATE: Update an existing alarm
    public void updateAlarm(Alarm alarm) {

        collection.replaceOne(
                Filters.eq("id", alarm.getId()),
                toDocument(alarm)
        );

        System.out.println("Alarm updated: " + alarm.getTitle());
    }

    // DELETE: Delete an alarm
    public boolean deleteAlarm(int id) {

        return collection.deleteOne(
                Filters.eq("id", id)
        ).getDeletedCount() > 0;
    }
}