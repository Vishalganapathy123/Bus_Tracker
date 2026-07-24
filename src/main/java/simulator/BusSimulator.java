package simulator;

import org.bson.Document;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import repository.BusRepository;

public class BusSimulator implements Runnable {
    private final Document schedule;
    private final BusRepository repository;

    public BusSimulator(Document schedule, BusRepository repository) {
        this.schedule = schedule;
        this.repository = repository;
    }

    @Override
    public void run() {
        String scheduleId = schedule.getString("scheduleId");
        String busId = schedule.getString("busId");
        String departureStr = schedule.getString("departureTime");
        String arrivalStr = schedule.getString("arrivalTime");

        // Safe conversion for total distance
        Object distObj = schedule.get("totalDistance");
        double totalDistance = (distObj instanceof Number) ? ((Number) distObj).doubleValue() : 0.0;

        List<Document> routeStops = schedule.getList("routeStops", Document.class);

        if (routeStops == null || routeStops.isEmpty()) {
            System.err.println("[SIMULATOR ERROR] No route stops configured for schedule: " + scheduleId);
            return;
        }

        LocalTime depTime = LocalTime.parse(departureStr);
        LocalTime arrTime = LocalTime.parse(arrivalStr);

        long totalJourneyTime = (arrTime.toSecondOfDay() - depTime.toSecondOfDay()) / 60;
        if (totalJourneyTime <= 0) totalJourneyTime = 1; // Prevent division by zero

        double speed = (totalDistance / totalJourneyTime) * 60; // km/h

        System.out.println("[SIMULATOR] Started thread for Schedule: " + scheduleId + " (Bus: " + busId + ")");

        Set<String> visitedStops = new HashSet<>();
        boolean isRunning = true;

        while (isRunning && !Thread.currentThread().isInterrupted()) {
            LocalTime now = LocalTime.now();
            long elapsedTime = (now.toSecondOfDay() - depTime.toSecondOfDay()) / 60;

            if (elapsedTime < 0) elapsedTime = 0;

            double currentDistance = ((double) elapsedTime / totalJourneyTime) * totalDistance;
            if (currentDistance > totalDistance) currentDistance = totalDistance;

            double journeyProgress = (totalDistance > 0) ? (currentDistance / totalDistance) * 100.0 : 0.0;
            double remainingDistance = totalDistance - currentDistance;
            long remainingTime = totalJourneyTime - elapsedTime;
            if (remainingTime < 0) remainingTime = 0;

            String busStatus = (journeyProgress >= 100.0) ? "COMPLETED" : "RUNNING";

            String currentStop = routeStops.get(0).getString("stopName");
            String nextStop = "Destination Reached";
            double distanceToNextStop = 0.0;
            boolean arrivedAtIntermediateStop = false;

            // Determine current position relative to route stops
            for (int i = 0; i < routeStops.size(); i++) {
                Document stop = routeStops.get(i);
                Object stopDistObj = stop.get("distanceFromSource");
                double distFromSource = (stopDistObj instanceof Number) ? ((Number) stopDistObj).doubleValue() : 0.0;

                if (distFromSource <= currentDistance) {
                    currentStop = stop.getString("stopName");
                    
                    if (i + 1 < routeStops.size()) {
                        Document nextStopDoc = routeStops.get(i + 1);
                        nextStop = nextStopDoc.getString("stopName");
                        Object nextDistObj = nextStopDoc.get("distanceFromSource");
                        double nextStopDistFromSource = (nextDistObj instanceof Number) ? ((Number) nextDistObj).doubleValue() : 0.0;
                        
                        distanceToNextStop = nextStopDistFromSource - currentDistance;

                        // Check if bus just hit a new intermediate stop (excluding source stop 0)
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

            // 🛑 HANDLE 3-MINUTE STOP PAUSE
            if (arrivedAtIntermediateStop && !"COMPLETED".equals(busStatus)) {
                busStatus = "WAITING AT STOP (" + currentStop + ")";
                
                // Update live status in DB to show bus is currently halted at the stop
                Document waitData = new Document("scheduleId", scheduleId)
                        .append("busId", busId)
                        .append("busStatus", busStatus)
                        .append("speed", 0) // Speed becomes 0 while waiting
                        .append("journeyProgress", Math.round(journeyProgress * 10.0) / 10.0)
                        .append("currentStop", currentStop)
                        .append("nextStop", nextStop)
                        .append("distanceToNextStop", Math.round(distanceToNextStop * 10.0) / 10.0)
                        .append("remainingDistance", Math.round(remainingDistance * 10.0) / 10.0)
                        .append("remainingTime", remainingTime)
                        .append("timestamp", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

                repository.updateLiveData(waitData);

                System.out.printf("[BUS %s] 🛑 Arrived at %s. Waiting for 3 minutes...%n", busId, currentStop);

                try {
                    // Pause the simulator thread for 3 minutes (180,000 milliseconds)
                    Thread.sleep(3 * 60 * 1000);
                } catch (InterruptedException e) {
                    System.out.println("[SIMULATOR] Thread stopped for Schedule during stop wait: " + scheduleId);
                    Thread.currentThread().interrupt();
                    isRunning = false;
                    continue;
                }
                
                // Reset status back to RUNNING after wait completed
                busStatus = "RUNNING";
            }

            // Update MongoDB Live Tracking collection
            Document liveData = new Document("scheduleId", scheduleId)
                    .append("busId", busId)
                    .append("busStatus", busStatus)
                    .append("speed", Math.round(speed))
                    .append("journeyProgress", Math.round(journeyProgress * 10.0) / 10.0)
                    .append("currentStop", currentStop)
                    .append("nextStop", nextStop)
                    .append("distanceToNextStop", Math.round(distanceToNextStop * 10.0) / 10.0)
                    .append("remainingDistance", Math.round(remainingDistance * 10.0) / 10.0)
                    .append("remainingTime", remainingTime)
                    .append("timestamp", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));

            repository.updateLiveData(liveData);

            System.out.printf("[BUS %s] Current: %s | Next: %s (%.1f km) | Progress: %.1f%% | Status: %s%n",
                    busId, currentStop, nextStop, distanceToNextStop, journeyProgress, busStatus);

            // Handle completion or sleep interval
            if ("COMPLETED".equals(busStatus)) {
                isRunning = false;
                System.out.println("[SIMULATOR] Journey COMPLETED for Schedule: " + scheduleId);
            } else {
                try {
                    // Standard update cycle interval (5 seconds)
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