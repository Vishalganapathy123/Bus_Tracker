package servlet;

import repository.BusRepository;
import org.bson.Document;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/BusServlet")
public class BusServlet extends HttpServlet {
    private BusRepository repository;

    @Override
    public void init() throws ServletException {
        repository = new BusRepository();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");

        if ("saveBus".equals(action)) {
            // 1. Add or Update Master Bus (`buses` Collection)
            String busId = request.getParameter("busId");
            String busNumber = request.getParameter("busNumber");
            String busType = request.getParameter("busType");

            Document busDoc = new Document("busId", busId)
                    .append("busNumber", busNumber)
                    .append("busType", busType);

            repository.saveBus(busDoc); // Calling saveBus from Repository
            response.sendRedirect("manageBus.jsp?tab=buses");

        } else if ("deleteBus".equals(action)) {
            // 2. Delete Bus from `buses` Collection
            String busId = request.getParameter("busId");
            repository.deleteBus(busId);
            response.sendRedirect("manageBus.jsp?tab=buses");

        } else if ("saveSchedule".equals(action)) {
            // 3. Save or Update Schedule (`bus_schedule` Collection)
            String scheduleId = request.getParameter("scheduleId");
            String busId = request.getParameter("busId");
            String startLocation = request.getParameter("startLocation");
            String endLocation = request.getParameter("endLocation");
            String departureTime = request.getParameter("departureTime");
            String arrivalTime = request.getParameter("arrivalTime");
            
            double totalDistance = 0.0;
            try {
                totalDistance = Double.parseDouble(request.getParameter("totalDistance"));
            } catch (Exception e) {
                totalDistance = 0.0;
            }

            // Route Stops Parsing
            String routeStopsStr = request.getParameter("routeStops");
            List<Document> stopsList = new ArrayList<>();
            if (routeStopsStr != null && !routeStopsStr.trim().isEmpty()) {
                String[] stopsArr = routeStopsStr.split(",");
                for (String stop : stopsArr) {
                    String[] parts = stop.trim().split(":");
                    if (parts.length == 2) {
                        try {
                            stopsList.add(new Document("stopName", parts[0].trim())
                                    .append("distanceFromSource", Double.parseDouble(parts[1].trim())));
                        } catch (NumberFormatException e) {
                            // Ignore invalid distance entries
                        }
                    }
                }
            }

            Document scheduleDoc = new Document("scheduleId", scheduleId)
                    .append("busId", busId)
                    .append("startLocation", startLocation)
                    .append("endLocation", endLocation)
                    .append("departureTime", departureTime)
                    .append("arrivalTime", arrivalTime)
                    .append("totalDistance", totalDistance)
                    .append("routeStops", stopsList);

            repository.saveOrUpdateSchedule(scheduleDoc);
            response.sendRedirect("manageBus.jsp?tab=schedules");

        } else if ("deleteSchedule".equals(action)) {
            // 4. Delete Schedule from `bus_schedule` Collection
            String scheduleId = request.getParameter("scheduleId");
            repository.deleteSchedule(scheduleId);
            response.sendRedirect("manageBus.jsp?tab=schedules");
        } else {
            response.sendRedirect("manageBus.jsp");
        }
    }
}