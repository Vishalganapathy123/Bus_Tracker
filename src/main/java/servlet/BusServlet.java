package servlet;

import model.Bus;
import model.RouteStop;
import model.Schedule;
import repository.BusRepository;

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

    // --- Action Constants ---
    private static final String ACTION_SAVE_BUS = "saveBus";
    private static final String ACTION_DELETE_BUS = "deleteBus";
    private static final String ACTION_SAVE_SCHEDULE = "saveSchedule";
    private static final String ACTION_DELETE_SCHEDULE = "deleteSchedule";

    // --- Request Parameter Names ---
    private static final String PARAM_ACTION = "action";
    private static final String PARAM_BUS_ID = "busId";
    private static final String PARAM_BUS_NUMBER = "busNumber";
    private static final String PARAM_BUS_TYPE = "busType";
    private static final String PARAM_SCHEDULE_ID = "scheduleId";
    private static final String PARAM_START_LOCATION = "startLocation";
    private static final String PARAM_END_LOCATION = "endLocation";
    private static final String PARAM_DEPARTURE_TIME = "departureTime";
    private static final String PARAM_ARRIVAL_TIME = "arrivalTime";
    private static final String PARAM_TOTAL_DISTANCE = "totalDistance";
    private static final String PARAM_ROUTE_STOPS = "routeStops";

    // --- Redirect Paths ---
    private static final String REDIRECT_MANAGE_BUSES = "manageBus.jsp?tab=buses";
    private static final String REDIRECT_MANAGE_SCHEDULES = "manageBus.jsp?tab=schedules";
    private static final String REDIRECT_MANAGE_DEFAULT = "manageBus.jsp";

    // --- Default Values & Delimiters ---
    private static final String DEFAULT_TIME = "00:00";
    private static final String STOP_DELIMITER = ",";
    private static final String STOP_PARTS_DELIMITER = ":";

    private BusRepository repository;

    @Override
    public void init() throws ServletException {
        repository = new BusRepository();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter(PARAM_ACTION);

        if (ACTION_SAVE_BUS.equals(action)) {
            handleSaveBus(request, response);
        } else if (ACTION_DELETE_BUS.equals(action)) {
            handleDeleteBus(request, response);
        } else if (ACTION_SAVE_SCHEDULE.equals(action)) {
            handleSaveSchedule(request, response);
        } else if (ACTION_DELETE_SCHEDULE.equals(action)) {
            handleDeleteSchedule(request, response);
        } else {
            response.sendRedirect(REDIRECT_MANAGE_DEFAULT);
        }
    }

    // --- Private Helper Handlers ---

    private void handleSaveBus(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String busId = request.getParameter(PARAM_BUS_ID);
        String busNumber = request.getParameter(PARAM_BUS_NUMBER);
        String busType = request.getParameter(PARAM_BUS_TYPE);

        Bus bus = new Bus(busId, busNumber, busType);
        repository.saveBus(bus);
        response.sendRedirect(REDIRECT_MANAGE_BUSES);
    }

    private void handleDeleteBus(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String busId = request.getParameter(PARAM_BUS_ID);
        repository.deleteBus(busId);
        response.sendRedirect(REDIRECT_MANAGE_BUSES);
    }

    private void handleSaveSchedule(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String scheduleId = request.getParameter(PARAM_SCHEDULE_ID);
        String busId = request.getParameter(PARAM_BUS_ID);
        String startLocation = request.getParameter(PARAM_START_LOCATION);
        String endLocation = request.getParameter(PARAM_END_LOCATION);
        
        String departureTimeStr = getSafeString(request.getParameter(PARAM_DEPARTURE_TIME), DEFAULT_TIME);
        String arrivalTimeStr = getSafeString(request.getParameter(PARAM_ARRIVAL_TIME), DEFAULT_TIME);

        double totalDistance = parseDoubleOrDefault(request.getParameter(PARAM_TOTAL_DISTANCE), 0.0);
        List<RouteStop> stopsList = parseRouteStops(request.getParameter(PARAM_ROUTE_STOPS));

        Schedule schedule = new Schedule();
        schedule.setScheduleId(scheduleId);
        schedule.setBusId(busId);
        schedule.setStartLocation(startLocation);
        schedule.setEndLocation(endLocation);
        schedule.setDepartureTime(departureTimeStr);
        schedule.setArrivalTime(arrivalTimeStr);
        schedule.setTotalDistance(totalDistance);
        schedule.setRouteStops(stopsList);

        repository.saveOrUpdateSchedule(schedule);
        response.sendRedirect(REDIRECT_MANAGE_SCHEDULES);
    }

    private void handleDeleteSchedule(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String scheduleId = request.getParameter(PARAM_SCHEDULE_ID);
        repository.deleteSchedule(scheduleId);
        response.sendRedirect(REDIRECT_MANAGE_SCHEDULES);
    }

    // --- Utility Methods ---

    private double parseDoubleOrDefault(String value, double defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private String getSafeString(String input, String defaultValue) {
        return (input != null && !input.trim().isEmpty()) ? input.trim() : defaultValue;
    }

    private List<RouteStop> parseRouteStops(String routeStopsStr) {
        List<RouteStop> stopsList = new ArrayList<>();
        if (routeStopsStr != null && !routeStopsStr.trim().isEmpty()) {
            String[] stopsArr = routeStopsStr.split(STOP_DELIMITER);
            for (String stop : stopsArr) {
                String[] parts = stop.trim().split(STOP_PARTS_DELIMITER);
                if (parts.length == 2) {
                    try {
                        String stopName = parts[0].trim();
                        double distance = Double.parseDouble(parts[1].trim());
                        stopsList.add(new RouteStop(stopName, distance));
                    } catch (NumberFormatException e) {
                        // Ignore malformed numeric values gracefully
                    }
                }
            }
        }
        return stopsList;
    }
}