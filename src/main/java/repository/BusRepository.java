package repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import config.DBConnection;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BusRepository {
    private final MongoDatabase database;

    public BusRepository() {
        this.database = DBConnection.getDatabase();
    }

    public void resetLiveData() {
        MongoCollection<Document> liveCollection = database.getCollection("bus_live_data");
        liveCollection.drop(); 
        System.out.println("[DB RESET] Live data collection reset successfully!");
    }

    // ==================== 1. MASTER BUS MANAGEMENT (`buses` Collection) ====================

    public List<Document> getAllBuses() {
        List<Document> buses = new ArrayList<>();
        MongoCollection<Document> collection = database.getCollection("buses");
        collection.find().into(buses);
        return buses;
    }

    public Document getBusById(String busId) {
        MongoCollection<Document> collection = database.getCollection("buses");
        return collection.find(Filters.eq("busId", busId)).first();
    }

    public void saveBus(Document busDoc) {
        MongoCollection<Document> collection = database.getCollection("buses");
        collection.replaceOne(Filters.eq("busId", busDoc.getString("busId")), busDoc, new ReplaceOptions().upsert(true));
        System.out.println("[DB] Bus saved/updated in 'buses': " + busDoc.getString("busId"));
    }

    public void deleteBus(String busId) {
        MongoCollection<Document> collection = database.getCollection("buses");
        collection.deleteOne(Filters.eq("busId", busId));
        System.out.println("[DB] Bus deleted from 'buses': " + busId);
    }

    // ==================== 2. SCHEDULE MANAGEMENT (`bus_schedule` Collection) ====================

    public List<Document> getAllSchedules() {
        List<Document> schedules = new ArrayList<>();
        MongoCollection<Document> collection = database.getCollection("bus_schedule");
        collection.find().into(schedules);
        return schedules;
    }

    public Document getScheduleById(String scheduleId) {
        MongoCollection<Document> collection = database.getCollection("bus_schedule");
        return collection.find(Filters.eq("scheduleId", scheduleId)).first();
    }

    public void saveOrUpdateSchedule(Document scheduleDoc) {
        // 1. Save or update in bus_schedule collection
        MongoCollection<Document> collection = database.getCollection("bus_schedule");
        Document filter = new Document("scheduleId", scheduleDoc.getString("scheduleId"));
        collection.replaceOne(filter, scheduleDoc, new ReplaceOptions().upsert(true));
        System.out.println("[DB] Schedule saved/updated: " + scheduleDoc.getString("scheduleId"));

        // 2. Automatically populate initial entry in bus_live_data
        List<Document> routeStops = scheduleDoc.getList("routeStops", Document.class);
        String initialStop = (routeStops != null && !routeStops.isEmpty()) ? routeStops.get(0).getString("stopName") : "Source";
        String nextStop = (routeStops != null && routeStops.size() > 1) ? routeStops.get(1).getString("stopName") : "Destination";

        Object distObj = scheduleDoc.get("totalDistance");
        double totalDist = (distObj instanceof Number) ? ((Number) distObj).doubleValue() : 0.0;

        Document initialLiveData = new Document("scheduleId", scheduleDoc.getString("scheduleId"))
                .append("busId", scheduleDoc.getString("busId"))
                .append("busStatus", "SCHEDULED")
                .append("speed", 0)
                .append("journeyProgress", 0.0)
                .append("currentStop", initialStop)
                .append("nextStop", nextStop)
                .append("distanceToNextStop", 0.0)
                .append("remainingDistance", totalDist)
                .append("remainingTime", 0)
                .append("timestamp", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

        updateLiveData(initialLiveData);
    }

    public void deleteSchedule(String scheduleId) {
        // 1. Remove from bus_schedule
        MongoCollection<Document> collection = database.getCollection("bus_schedule");
        collection.deleteOne(Filters.eq("scheduleId", scheduleId));
        
        // 2. Remove matching tracking record from bus_live_data
        MongoCollection<Document> liveCollection = database.getCollection("bus_live_data");
        liveCollection.deleteOne(Filters.eq("scheduleId", scheduleId));
        
        System.out.println("[DB] Schedule and corresponding live data deleted: " + scheduleId);
    }

    // ==================== 3. LIVE DATA MANAGEMENT (`bus_live_data` Collection) ====================

    public void updateLiveData(Document liveDataDoc) {
        MongoCollection<Document> liveCollection = database.getCollection("bus_live_data");
        Document filter = new Document("scheduleId", liveDataDoc.getString("scheduleId"));
        liveCollection.replaceOne(filter, liveDataDoc, new ReplaceOptions().upsert(true));
    }
}