
package com.smartalarm.dao;

import com.smartalarm.database.MongoDBConnection;
import com.smartalarm.model.Alarm;
import com.smartalarm.model.RepeatType;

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

        // Alarm IDs remain globally unique.
        collection.createIndex(
                new Document("id", 1),
                new com.mongodb.client.model.IndexOptions()
                        .unique(true));
    }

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

    private Alarm fromDocument(Document document) {
        return new Alarm(
                document.getInteger("id"),
                document.getInteger("userId"),
                document.getString("title"),
                LocalDate.parse(document.getString("alarmDate")),
                LocalTime.parse(document.getString("alarmTime")),
                RepeatType.valueOf(document.getString("repeatType")),
                document.getBoolean("enabled", true),
                document.getString("soundPath"),
                document.getInteger("snoozeMinutes", 1));
    }

    // CREATE
    public void saveAlarm(Alarm alarm) {
        collection.replaceOne(
                Filters.and(
                        Filters.eq("id", alarm.getId()),
                        Filters.eq("userId", alarm.getUserId())),
                toDocument(alarm),
                new ReplaceOptions().upsert(true));

        System.out.println("Alarm saved: " + alarm.getTitle());
    }

    // READ: All alarms (administrative use only)
    public List<Alarm> getAllAlarms() {
        List<Alarm> alarms = new ArrayList<>();

        for (Document document : collection.find()
                .sort(Sorts.ascending("alarmDate", "alarmTime"))) {
            alarms.add(fromDocument(document));
        }

        return alarms;
    }

    // READ: Only alarms belonging to the logged-in user
    public List<Alarm> getAlarmsByUserId(int userId) {
        List<Alarm> alarms = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("userId", userId))
                .sort(Sorts.ascending("alarmDate", "alarmTime"))) {
            alarms.add(fromDocument(document));
        }

        return alarms;
    }

    // READ: Find an alarm owned by a particular user
    public Optional<Alarm> getAlarmById(int id, int userId) {
        Document document = collection.find(
                Filters.and(
                        Filters.eq("id", id),
                        Filters.eq("userId", userId)))
                .first();

        if (document == null) {
            return Optional.empty();
        }

        return Optional.of(fromDocument(document));
    }

    // UPDATE: Only the owner can update the alarm
    public boolean updateAlarm(Alarm alarm) {
        return collection.replaceOne(
                Filters.and(
                        Filters.eq("id", alarm.getId()),
                        Filters.eq("userId", alarm.getUserId())),
                toDocument(alarm)).getModifiedCount() > 0;
    }

    // DELETE: Only the owner can delete the alarm
    public boolean deleteAlarm(int id, int userId) {
        return collection.deleteOne(
                Filters.and(
                        Filters.eq("id", id),
                        Filters.eq("userId", userId)))
                .getDeletedCount() > 0;
    }

    // Generate the next globally unique integer alarm ID
    public int getNextAlarmId() {
        Document highest = collection.find()
                .sort(Sorts.descending("id"))
                .first();

        if (highest == null) {
            return 1;
        }

        return highest.getInteger("id") + 1;
    }
}
