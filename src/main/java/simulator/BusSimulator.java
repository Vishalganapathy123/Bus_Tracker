package simulator;

import model.LiveData;
import model.RouteStop;
import model.Schedule;
import repository.BusRepository;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BusSimulator implements Runnable {
    private final BusRepository repository;
    private final Schedule schedule;

    public BusSimulator(BusRepository repository, Schedule schedule) {
        this.repository = repository;
        this.schedule = schedule;
    }

    @Override
    public void run() {
        String scheduleId = schedule.getScheduleId();
        String busId = schedule.getBusId();

        LocalTime depTime = schedule.getDepartureTimeAsLocalTime();
        LocalTime arrTime = schedule.getArrivalTimeAsLocalTime();
        double totalDistance = schedule.getTotalDistance();
        List<RouteStop> routeStops = schedule.getRouteStops();

        if (routeStops == null || routeStops.isEmpty()) {
            System.err.println("[SIMULATOR ERROR] No route stops configured for schedule: " + scheduleId);
            return;
        }

        if (depTime == null || arrTime == null) {
            System.err.println("[SIMULATOR ERROR] Invalid departure or arrival time for schedule: " + scheduleId);
            return;
        }

        long totalJourneyTime = (arrTime.toSecondOfDay() - depTime.toSecondOfDay()) / 60;
        if (totalJourneyTime <= 0) totalJourneyTime = 1;

        double speed = (totalDistance / totalJourneyTime) * 60;

        System.out.println("[SIMULATOR] Started thread for Schedule: " + scheduleId + " (Bus: " + busId + ")");

        Set<String> visitedStops = new HashSet<>();
        boolean isRunning = true;
        long totalWaitTimeMillis = 0;

        while (isRunning) {
            LocalTime now = LocalTime.now();
            long elapsedTimeMillis = (now.toSecondOfDay() - depTime.toSecondOfDay()) * 1000L;
            if (elapsedTimeMillis < 0) elapsedTimeMillis = 0;

            long actualDrivingMillis = elapsedTimeMillis - totalWaitTimeMillis;
            if (actualDrivingMillis < 0) actualDrivingMillis = 0;

            double actualDrivingMinutes = actualDrivingMillis / (60.0 * 1000.0);

            double currentDistance = (actualDrivingMinutes / totalJourneyTime) * totalDistance;
            if (currentDistance > totalDistance) currentDistance = totalDistance;

            double journeyProgress = (totalDistance > 0) ? (currentDistance / totalDistance) * 100.0 : 0.0;
            double remainingDistance = totalDistance - currentDistance;
            
            long remainingDrivingMinutes = (long) Math.ceil((remainingDistance / totalDistance) * totalJourneyTime);
            if (remainingDrivingMinutes < 0) remainingDrivingMinutes = 0;

            String busStatus = (journeyProgress >= 100.0) ? "COMPLETED" : "RUNNING";

            String currentStop = routeStops.get(0).getStopName();
            String nextStop = "Destination Reached";
            double distanceToNextStop = 0.0;
            boolean arrivedAtIntermediateStop = false;

            for (int i = 0; i < routeStops.size(); i++) {
                RouteStop stop = routeStops.get(i);
                double distFromSource = stop.getDistanceFromSource();

                if (distFromSource <= currentDistance) {
                    currentStop = stop.getStopName();
                    
                    if (i + 1 < routeStops.size()) {
                        RouteStop nextStopObj = routeStops.get(i + 1);
                        nextStop = nextStopObj.getStopName();
                        distanceToNextStop = nextStopObj.getDistanceFromSource() - currentDistance;

                        if (i > 0 && !visitedStops.contains(currentStop)) {
                            visitedStops.add(currentStop);
                            arrivedAtIntermediateStop = true;
                        }
                    } else {
                        nextStop = "Destination Reached";
                        distanceToNextStop = 0.0;
                    }
                }
            }

            // 🛑 HANDLE STOP PAUSE
            if (arrivedAtIntermediateStop && !"COMPLETED".equals(busStatus)) {
                busStatus = "WAITING AT STOP (" + currentStop + ")";

                LiveData waitData = new LiveData();
                waitData.setScheduleId(scheduleId);
                waitData.setBusId(busId);
                waitData.setBusStatus(busStatus);
                waitData.setSpeed(0);
                waitData.setJourneyProgress(journeyProgress);
                waitData.setCurrentStop(currentStop);
                waitData.setNextStop(nextStop);
                waitData.setDistanceToNextStop(distanceToNextStop);
                waitData.setRemainingDistance(remainingDistance);
                waitData.setRemainingTime(remainingDrivingMinutes);
                
                
                waitData.assignTimestampFromLocalTime(LocalTime.now());

                repository.updateLiveData(waitData);

                System.out.printf("[BUS %s] 🛑 Arrived at %s. Waiting for 3 minutes...%n", busId, currentStop);

                long waitStartTime = System.currentTimeMillis();
                try {
                    Thread.sleep(3 * 60 * 1000);
                } catch (InterruptedException e) {
                    System.out.println("[SIMULATOR] Thread stopped for Schedule during stop wait: " + scheduleId);
                    Thread.currentThread().interrupt();
                    isRunning = false;
                    continue;
                } finally {
                    totalWaitTimeMillis += (System.currentTimeMillis() - waitStartTime);
                }
                
                busStatus = "RUNNING";
            }

            LiveData liveData = new LiveData();
            liveData.setScheduleId(scheduleId);
            liveData.setBusId(busId);
            liveData.setBusStatus(busStatus);
            liveData.setSpeed("COMPLETED".equals(busStatus) ? 0 : speed);
            liveData.setJourneyProgress(journeyProgress);
            liveData.setCurrentStop(currentStop);
            liveData.setNextStop(nextStop);
            liveData.setDistanceToNextStop(distanceToNextStop);
            liveData.setRemainingDistance(remainingDistance);
            liveData.setRemainingTime(remainingDrivingMinutes);
            
            // Updated helper method call (safe for MongoDB POJO Codec)
            liveData.assignTimestampFromLocalTime(LocalTime.now());

            repository.updateLiveData(liveData);

            System.out.printf("[BUS %s] Current: %s | Next: %s (%.1f km) | Progress: %.1f%% | Status: %s%n",
                    busId, currentStop, nextStop, distanceToNextStop, journeyProgress, busStatus);

            if ("COMPLETED".equals(busStatus)) {
                isRunning = false;
                System.out.println("[SIMULATOR] Journey COMPLETED for Schedule: " + scheduleId);
                ScheduleManager.removeFromActiveSchedules(schedule.getScheduleId());
            } else {
                try {
                    Thread.sleep(5000); 
                } catch (InterruptedException e) {
                    System.out.println("[SIMULATOR] Thread stopped for Schedule: " + scheduleId);
                    Thread.currentThread().interrupt();
                    isRunning = false;
                }
            }
        }
    }
}