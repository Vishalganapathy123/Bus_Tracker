package model;

import org.bson.codecs.pojo.annotations.BsonId;
import org.bson.codecs.pojo.annotations.BsonProperty;
import org.bson.types.ObjectId;
import java.util.Objects;

public class Bus {

    @BsonId
    private ObjectId id;

    @BsonProperty("busId")
    private String busId;

    @BsonProperty("busNumber")
    private String busNumber;

    @BsonProperty("busType")
    private String busType;

    // Required default constructor for MongoDB PojoCodecProvider
    public Bus() {}

    public Bus(String busId, String busNumber, String busType) {
        this.busId = busId;
        this.busNumber = busNumber;
        this.busType = busType;
    }

    // Getters and Setters
    public ObjectId getId() {
        return id;
    }

    public void setId(ObjectId id) {
        this.id = id;
    }

    public String getBusId() {
        return busId;
    }

    public void setBusId(String busId) {
        this.busId = busId;
    }

    public String getBusNumber() {
        return busNumber;
    }

    public void setBusNumber(String busNumber) {
        this.busNumber = busNumber;
    }

    public String getBusType() {
        return busType;
    }

    public void setBusType(String busType) {
        this.busType = busType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Bus bus = (Bus) o;
        return Objects.equals(busId, bus.busId) &&
               Objects.equals(busNumber, bus.busNumber) &&
               Objects.equals(busType, bus.busType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(busId, busNumber, busType);
    }

    @Override
    public String toString() {
        return "Bus{" +
                "busId='" + busId + '\'' +
                ", busNumber='" + busNumber + '\'' +
                ", busType='" + busType + '\'' +
                '}';
    }
}