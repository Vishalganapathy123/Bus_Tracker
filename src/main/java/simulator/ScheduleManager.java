package simulator;

import org.bson.Document;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import repository.BusRepository;

public class ScheduleManager implements Runnable {
    private final BusRepository repository;
    private final Set<String> activeSchedules = new HashSet<>();

    public ScheduleManager(BusRepository repository) {
        this.repository = repository;
    }

    private void initializeAllLiveData(List<Document> schedules) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        String nowStr = LocalTime.now().format(formatter);

        for (Document schedule : schedules) {
            String scheduleId = schedule.getString("scheduleId");
            String busId = schedule.getString("busId");
            double totalDistance = schedule.getInteger("totalDistance").doubleValue();
            List<Document> routeStops = schedule.getList("routeStops", Document.class);

            String startStop = routeStops.get(0).getString("stopName");
            String nextStop = (routeStops.size() > 1) ? routeStops.get(1).getString("stopName") : "Destination";
            
            double distanceToNextStop = (routeStops.size() > 1) 
                    ? routeStops.get(1).getInteger("distanceFromSource").doubleValue() 
                    : 0.0;

            Document initialLiveData = new Document("scheduleId", scheduleId)
                    .append("busId", busId)
                    .append("busStatus", "SCHEDULED")
                    .append("speed", 0)
                    .append("journeyProgress", 0.0)
                    .append("currentStop", startStop)
                    .append("nextStop", nextStop)
                    .append("distanceToNextStop", distanceToNextStop)
                    .append("remainingDistance", totalDistance)
                    .append("remainingTime", 0)
                    .append("timestamp", nowStr);

            repository.updateLiveData(initialLiveData);
        }
        System.out.println("[MANAGER] Initial Live Data generated for all schedules!");
    }

    @Override
    public void run() {
        System.out.println("[MANAGER] Schedule Manager running. Monitoring schedules...");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        List<Document> schedules = repository.getAllSchedules();
        
       
        initializeAllLiveData(schedules);

        while (true) {
            String currentTimeStr = LocalTime.now().format(timeFormatter);

            for (Document schedule : schedules) {
                String scheduleId = schedule.getString("scheduleId");
                String departureTime = schedule.getString("departureTime");

                if (currentTimeStr.equals(departureTime) && !activeSchedules.contains(scheduleId)) {
                    activeSchedules.add(scheduleId);

                    BusSimulator simulator = new BusSimulator(schedule, repository);
                    new Thread(simulator, "BusThread-" + scheduleId).start();
                }
            }

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                System.out.println("[MANAGER] Stopped schedule monitoring.");
                break;
            }
        }
    }
}