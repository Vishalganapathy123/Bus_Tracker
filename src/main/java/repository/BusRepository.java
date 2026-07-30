package repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Filters;

import config.DBConnection;
import model.Bus;
import model.LiveData;
import model.RouteStop;
import model.Schedule;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class BusRepository {
    private final MongoDatabase database;

    public BusRepository() {
        this.database = DBConnection.getDatabase();
    }

    public void resetLiveData() {
        database.getCollection("bus_live_data").drop(); 
        System.out.println("[DB RESET] Live data collection reset successfully!");
    }

    // ==================== 1. BUS MANAGEMENT ====================

    private MongoCollection<Bus> getBusCollection() {
        return database.getCollection("buses", Bus.class);
    }

    public List<Bus> getAllBuses() {
        return getBusCollection().find().into(new ArrayList<>());
    }

    public Bus getBusById(String busId) {
        return getBusCollection().find(Filters.eq("busId", busId)).first();
    }

    public void saveBus(Bus bus) {
        getBusCollection().replaceOne(
            Filters.eq("busId", bus.getBusId()), 
            bus, 
            new ReplaceOptions().upsert(true)
        );
        System.out.println("[DB] Bus saved/updated: " + bus.getBusId());
    }

    public void deleteBus(String busId) {
        getBusCollection().deleteOne(Filters.eq("busId", busId));
        System.out.println("[DB] Bus deleted: " + busId);
    }

    // ==================== 2. SCHEDULE MANAGEMENT ====================

    private MongoCollection<Schedule> getScheduleCollection() {
        return database.getCollection("bus_schedule", Schedule.class);
    }

    public List<Schedule> getAllSchedules() {
        return getScheduleCollection().find().into(new ArrayList<>());
    }

    public Schedule getScheduleById(String scheduleId) {
        return getScheduleCollection().find(Filters.eq("scheduleId", scheduleId)).first();
    }

    public void saveOrUpdateSchedule(Schedule schedule) {
        // 1. Save or Update Schedule directly
        getScheduleCollection().replaceOne(
            Filters.eq("scheduleId", schedule.getScheduleId()), 
            schedule, 
            new ReplaceOptions().upsert(true)
        );
        System.out.println("[DB] Schedule saved/updated: " + schedule.getScheduleId());

        // 2. Extract Route Stops
        List<RouteStop> stops = schedule.getRouteStops();
        boolean hasStops = (stops != null && !stops.isEmpty());

        String initialStop = hasStops ? stops.get(0).getStopName() : "Source";
        String nextStop = (hasStops && stops.size() > 1) ? stops.get(1).getStopName() : "Destination";
        double distanceToNext = (hasStops && stops.size() > 1) ? stops.get(1).getDistanceFromSource() : 0.0;

        // 3. Construct Initial Live Data
        LiveData initialLiveData = new LiveData();
        initialLiveData.setScheduleId(schedule.getScheduleId());
        initialLiveData.setBusId(schedule.getBusId());
        initialLiveData.setBusStatus("SCHEDULED");
        initialLiveData.setSpeed(0);
        initialLiveData.setJourneyProgress(0.0);
        initialLiveData.setCurrentStop(initialStop);
        initialLiveData.setNextStop(nextStop);
        initialLiveData.setDistanceToNextStop(distanceToNext);
        initialLiveData.setRemainingDistance(schedule.getTotalDistance());
        initialLiveData.setRemainingTime(0);
        initialLiveData.assignTimestampFromLocalTime(LocalTime.now());
        // 4. Update Live Data
        updateLiveData(initialLiveData);
        System.out.println("[DB] Live Data automatically initialized for schedule: " + schedule.getScheduleId());
    }

    public void deleteSchedule(String scheduleId) {
        getScheduleCollection().deleteOne(Filters.eq("scheduleId", scheduleId));
        getLiveDataCollection().deleteOne(Filters.eq("scheduleId", scheduleId));
        System.out.println("[DB] Schedule and associated Live Data deleted: " + scheduleId);
    }

    // ==================== 3. LIVE DATA MANAGEMENT ====================

    private MongoCollection<LiveData> getLiveDataCollection() {
        return database.getCollection("bus_live_data", LiveData.class);
    }

    public void updateLiveData(LiveData liveData) {
        if (liveData != null && liveData.getScheduleId() != null) {
            getLiveDataCollection().replaceOne(
                Filters.eq("scheduleId", liveData.getScheduleId()), 
                liveData, 
                new ReplaceOptions().upsert(true)
            );
        }
    }
    public List<LiveData> getAllLiveData() {
        return getLiveDataCollection().find().into(new ArrayList<>());
    }

    public LiveData getLiveDataByBusId(String busId) {
        return getLiveDataCollection()
                .find(Filters.eq("busId", busId))
                .first();
    }
    public Schedule getScheduleByBusId(String busId) {
        return getScheduleCollection()
                .find(Filters.eq("busId", busId))
                .first();
    }
}