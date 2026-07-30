package model;

import java.time.LocalTime;

public class LiveData {
    private String scheduleId;
    private String busId;
    private String busStatus;
    private double speed;
    private double journeyProgress;
    private String currentStop;
    private String nextStop;
    private double distanceToNextStop;
    private double remainingDistance;
    private long remainingTime;
    private String timestamp; 

    
    public LiveData() {}

    
    public String getScheduleId() { return scheduleId; }
    public void setScheduleId(String scheduleId) { this.scheduleId = scheduleId; }

    public String getBusId() { return busId; }
    public void setBusId(String busId) { this.busId = busId; }

    public String getBusStatus() { return busStatus; }
    public void setBusStatus(String busStatus) { this.busStatus = busStatus; }

    public double getSpeed() { return speed; }
    public void setSpeed(double speed) { this.speed = speed; }

    public double getJourneyProgress() { return journeyProgress; }
    public void setJourneyProgress(double journeyProgress) { this.journeyProgress = journeyProgress; }

    public String getCurrentStop() { return currentStop; }
    public void setCurrentStop(String currentStop) { this.currentStop = currentStop; }

    public String getNextStop() { return nextStop; }
    public void setNextStop(String nextStop) { this.nextStop = nextStop; }

    public double getDistanceToNextStop() { return distanceToNextStop; }
    public void setDistanceToNextStop(double distanceToNextStop) { this.distanceToNextStop = distanceToNextStop; }

    public double getRemainingDistance() { return remainingDistance; }
    public void setRemainingDistance(double remainingDistance) { this.remainingDistance = remainingDistance; }

    public long getRemainingTime() { return remainingTime; }
    public void setRemainingTime(long remainingTime) { this.remainingTime = remainingTime; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    
    public void assignTimestampFromLocalTime(LocalTime time) {
        if (time != null) {
            this.timestamp = time.toString();
        }
    }
}