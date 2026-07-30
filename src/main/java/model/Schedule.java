package model;

import org.bson.codecs.pojo.annotations.BsonIgnore;
import java.time.LocalTime;
import java.util.List;

public class Schedule {
    private String scheduleId;
    private String busId;
    private String startLocation;
    private String endLocation;
    private String departureTime; // e.g. "17:31"
    private String arrivalTime;   // e.g. "17:41"
    private double totalDistance;
    private List<RouteStop> routeStops;

    public Schedule() {}

    // --- Standard Getters and Setters for MongoDB POJO Codec ---
    public String getScheduleId() { return scheduleId; }
    public void setScheduleId(String scheduleId) { this.scheduleId = scheduleId; }

    public String getBusId() { return busId; }
    public void setBusId(String busId) { this.busId = busId; }

    public String getStartLocation() { return startLocation; }
    public void setStartLocation(String startLocation) { this.startLocation = startLocation; }

    public String getEndLocation() { return endLocation; }
    public void setEndLocation(String endLocation) { this.endLocation = endLocation; }

    public String getDepartureTime() { return departureTime; }
    public void setDepartureTime(String departureTime) { this.departureTime = departureTime; }

    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }

    public double getTotalDistance() { return totalDistance; }
    public void setTotalDistance(double totalDistance) { this.totalDistance = totalDistance; }

    public List<RouteStop> getRouteStops() { return routeStops; }
    public void setRouteStops(List<RouteStop> routeStops) { this.routeStops = routeStops; }

    // --- HELPER METHODS FOR SIMULATOR & LOGIC ---
    // @BsonIgnore tells MongoDB NOT to write/read these methods as BSON fields
    
    @BsonIgnore
    public LocalTime getDepartureTimeAsLocalTime() {
        try {
            return departureTime != null ? LocalTime.parse(departureTime) : null;
        } catch (Exception e) {
            return null;
        }
    }

    @BsonIgnore
    public LocalTime getArrivalTimeAsLocalTime() {
        try {
            return arrivalTime != null ? LocalTime.parse(arrivalTime) : null;
        } catch (Exception e) {
            return null;
        }
    }

    @BsonIgnore
    public void assignDepartureTimeFromLocalTime(LocalTime time) {
        if (time != null) {
            this.departureTime = time.toString();
        }
    }

    @BsonIgnore
    public void assignArrivalTimeFromLocalTime(LocalTime time) {
        if (time != null) {
            this.arrivalTime = time.toString();
        }
    }
}