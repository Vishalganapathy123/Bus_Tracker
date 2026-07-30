package servlet;

import com.google.gson.Gson;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import model.Bus;
import model.BusSearchRequest;
import model.BusSearchResponse;
import model.LiveData;
import model.RouteStop;
import model.Schedule;
import repository.BusRepository;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@WebServlet("/bus/search")
public class BusSearchServlet extends HttpServlet {

    private BusRepository repository;
    private Gson gson;

    @Override
    public void init() throws ServletException {
        repository = new BusRepository();
        gson = new Gson();
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        BusSearchRequest searchRequest =
                gson.fromJson(request.getReader(), BusSearchRequest.class);

        List<Schedule> schedules = repository.getAllSchedules();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("H:mm");

        LocalTime requestedTime =
                LocalTime.parse(searchRequest.getTravelTime(), formatter);

        List<BusSearchResponse> results = new ArrayList<>();

        for (Schedule schedule : schedules) {

            // Filter by departure time
            LocalTime departureTime =
                    LocalTime.parse(schedule.getDepartureTime(), formatter);

            if (departureTime.isBefore(requestedTime)) {
                continue;
            }

            List<RouteStop> stops = schedule.getRouteStops();

            if (stops == null || stops.isEmpty()) {
                continue;
            }

            int boardingIndex = -1;
            int destinationIndex = -1;

            double boardingStopDistance = 0;

            for (int i = 0; i < stops.size(); i++) {

                String stopName = stops.get(i).getStopName();

                if (stopName.equalsIgnoreCase(searchRequest.getBoardingStop())) {
                    boardingIndex = i;
                    boardingStopDistance = stops.get(i).getDistanceFromSource();
                }

                if (stopName.equalsIgnoreCase(searchRequest.getDestinationStop())) {
                    destinationIndex = i;
                }
            }

            if (boardingIndex == -1 ||
                    destinationIndex == -1 ||
                    boardingIndex >= destinationIndex) {
                continue;
            }

            Bus bus = repository.getBusById(schedule.getBusId());
            LiveData liveData = repository.getLiveDataByBusId(schedule.getBusId());

            if (bus == null || liveData == null) {
                continue;
            }

            // ===============================
            // Calculate Speed from Schedule
            // ===============================

            double speed = calculateSpeed(schedule);

            // ===============================
            // Remaining Distance
            // ===============================

            double calculatedRemainingDistance =
                    boardingStopDistance - liveData.getJourneyProgress();

            if (calculatedRemainingDistance < 0) {
                calculatedRemainingDistance = 0;
            }

            // ===============================
            // ETA Calculation
            // ===============================

            long etaToBoardingStop = 0;

            if (speed > 0) {
                etaToBoardingStop = Math.round(
                        (calculatedRemainingDistance / speed) * 60
                );
            }

            // ===============================
            // Response
            // ===============================

            BusSearchResponse responseData = new BusSearchResponse();

            responseData.setBusId(bus.getBusId());
            responseData.setBusNumber(bus.getBusNumber());
            responseData.setDepartureTime(schedule.getDepartureTime());

            responseData.setStatus(liveData.getBusStatus());

            // Calculated Speed
            responseData.setSpeed(speed);

            responseData.setCurrentStop(liveData.getCurrentStop());
            responseData.setNextStop(liveData.getNextStop());

            responseData.setDistanceToNextStop(
                    liveData.getDistanceToNextStop());

            responseData.setRemainingDistance(
                    calculatedRemainingDistance);

            responseData.setEtaToBoardingStop(
                    etaToBoardingStop);

            responseData.setRemainingTime(
                    liveData.getRemainingTime());

            responseData.setTimestamp(
                    liveData.getTimestamp());

            results.add(responseData);
        }

        results.sort(Comparator.comparing(
                bus -> LocalTime.parse(bus.getDepartureTime(), formatter)
        ));

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        gson.toJson(results, response.getWriter());
    }

    /**
     * Calculate average speed using:
     * Speed = Total Distance / Total Travel Time
     */
    private double calculateSpeed(Schedule schedule) {

        LocalTime departure = schedule.getDepartureTimeAsLocalTime();
        LocalTime arrival = schedule.getArrivalTimeAsLocalTime();

        if (departure == null || arrival == null) {
            return 0;
        }

        long minutes = Duration.between(departure, arrival).toMinutes();

        if (minutes <= 0) {
            return 0;
        }

        double hours = minutes / 60.0;

        return schedule.getTotalDistance() / hours;
    }
}