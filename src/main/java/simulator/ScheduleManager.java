package simulator;

import model.Schedule;
import repository.BusRepository;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ScheduleManager implements Runnable {
    private final BusRepository repository;
    
    private static final Set<String> activeSchedules = Collections.synchronizedSet(new HashSet<>());

    public ScheduleManager(BusRepository repository) {
        this.repository = repository;
    }

    
    public static void removeFromActiveSchedules(String scheduleId) {
        activeSchedules.remove(scheduleId);
        System.out.println("[MANAGER] Removed " + scheduleId + " from active schedules. Ready for next run!");
    }

    @Override
    public void run() {
        System.out.println("[MANAGER] Schedule Manager running. Monitoring schedules...");

        while (!Thread.currentThread().isInterrupted()) {
            try {
                List<Schedule> schedules = repository.getAllSchedules();
                LocalTime now = LocalTime.now().truncatedTo(ChronoUnit.MINUTES);

                for (Schedule schedule : schedules) {
                    String scheduleId = schedule.getScheduleId();

                    LocalTime departureTime = schedule.getDepartureTimeAsLocalTime();
                    if (departureTime == null) continue;

                    departureTime = departureTime.truncatedTo(ChronoUnit.MINUTES);

                    boolean isDepartureWindow = !now.isBefore(departureTime) 
                                             && now.isBefore(departureTime.plusMinutes(5));

                    if (isDepartureWindow && !activeSchedules.contains(scheduleId)) {
                        activeSchedules.add(scheduleId);
                        System.out.println("[MANAGER] Starting simulation for Schedule: " + scheduleId);

                        BusSimulator simulator = new BusSimulator(repository, schedule);
                        new Thread(simulator, "BusSimulator-" + scheduleId).start();
                    }
                }

                Thread.sleep(2000);
            } catch (InterruptedException e) {
                System.out.println("[MANAGER] Stopped schedule monitoring.");
                break;
            } catch (Exception e) {
                System.err.println("[MANAGER ERROR] " + e.getMessage());
            }
        }
    }
}