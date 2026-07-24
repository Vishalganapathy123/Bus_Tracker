package listener;

import repository.BusRepository;
import simulator.ScheduleManager;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppContextListener implements ServletContextListener {

    private Thread managerThread;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        System.out.println("==================================================");
        System.out.println("   BUS TRACKING WEB APP & SIMULATOR STARTING      ");
        System.out.println("==================================================");
        
        BusRepository repository = new BusRepository();
        ScheduleManager scheduleManager = new ScheduleManager(repository);
        
        managerThread = new Thread(scheduleManager, "ScheduleManager-Thread");
        managerThread.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (managerThread != null && managerThread.isAlive()) {
            managerThread.interrupt();
        }
        System.out.println("[SERVER STOPPED] Simulator Thread Shut Down.");
    }
}