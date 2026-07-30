package model;

import org.bson.codecs.pojo.annotations.BsonProperty;
import java.util.Objects;

public class RouteStop {

    @BsonProperty("stopName")
    private String stopName;

    @BsonProperty("distanceFromSource")
    private double distanceFromSource;

    // Required default constructor for MongoDB PojoCodecProvider
    public RouteStop() {}

    public RouteStop(String stopName, double distanceFromSource) {
        this.stopName = stopName;
        this.distanceFromSource = distanceFromSource;
    }

    // Getters and Setters
    public String getStopName() { 
        return stopName; 
    }

    public void setStopName(String stopName) { 
        this.stopName = stopName; 
    }

    public double getDistanceFromSource() { 
        return distanceFromSource; 
    }

    public void setDistanceFromSource(double distanceFromSource) { 
        this.distanceFromSource = distanceFromSource; 
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RouteStop routeStop = (RouteStop) o;
        return Double.compare(routeStop.distanceFromSource, distanceFromSource) == 0 &&
               Objects.equals(stopName, routeStop.stopName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stopName, distanceFromSource);
    }

    @Override
    public String toString() {
        return "RouteStop{" +
                "stopName='" + stopName + '\'' +
                ", distanceFromSource=" + distanceFromSource +
                '}';
    }
}