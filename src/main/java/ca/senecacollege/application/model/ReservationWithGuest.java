package ca.senecacollege.application.model;

import javafx.beans.property.*;
import java.time.LocalDate;

public class ReservationWithGuest {
    private final IntegerProperty reservationId;
    private final StringProperty guestName;
    private final StringProperty phoneNumber;
    private final StringProperty status;
    private final String guestId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String country;
    private final String province;
    private final String city;
    private final String address;
    private final String postalCode;
    private final int numberOfGuests;
    private final int singleRooms;
    private final int doubleRooms;
    private final int deluxeRooms;
    private final int penthouseRooms;
    private final LocalDate checkInDate;
    private final LocalDate checkOutDate;

    public ReservationWithGuest(
            int reservationId,
            String guestId,
            String guestName,
            String firstName,
            String lastName,
            String phoneNumber,
            String email,
            String country,
            String province,
            String city,
            String address,
            String postalCode,
            String status,
            int numberOfGuests,
            int singleRooms,
            int doubleRooms,
            int deluxeRooms,
            int penthouseRooms,
            LocalDate checkInDate,
            LocalDate checkOutDate
    ) {
        this.reservationId = new SimpleIntegerProperty(reservationId);
        this.guestName     = new SimpleStringProperty(guestName);
        this.phoneNumber   = new SimpleStringProperty(phoneNumber);
        this.status        = new SimpleStringProperty(status);
        this.guestId    = guestId;
        this.firstName  = firstName;
        this.lastName   = lastName;
        this.email      = email;
        this.country    = country;
        this.province   = province;
        this.city       = city;
        this.address    = address;
        this.postalCode = postalCode;
        this.numberOfGuests = numberOfGuests;
        this.singleRooms    = singleRooms;
        this.doubleRooms    = doubleRooms;
        this.deluxeRooms    = deluxeRooms;
        this.penthouseRooms = penthouseRooms;
        this.checkInDate  = checkInDate;
        this.checkOutDate = checkOutDate;
    }

    public ReservationWithGuest(int reservationId, String guestName, String phoneNumber, String status) {
        this(
                reservationId, "N/A", guestName, null, null, phoneNumber, null,
                null, null, null, null, null, status,
                0,
                0, 1, 0, 0,
                null, null
        );
    }

    public int getReservationId() { return reservationId.get(); }
    public String getGuestId() { return guestId; }
    public String getGuestName() { return guestName.get(); }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getPhoneNumber() { return phoneNumber.get(); }
    public String getEmail() { return email; }
    public String getCountry() { return country; }
    public String getProvince() { return province; }
    public String getCity() { return city; }
    public String getAddress() { return address; }
    public String getPostalCode() { return postalCode; }
    public String getStatus() { return status.get(); }
    public int getNumberOfGuests() { return numberOfGuests; }
    public int getSingleRooms()   { return singleRooms; }
    public int getDoubleRooms()   { return doubleRooms; }
    public int getDeluxeRooms()   { return deluxeRooms; }
    public int getPenthouseRooms(){ return penthouseRooms; }
    public LocalDate getCheckInDate()  { return checkInDate; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public IntegerProperty reservationIdProperty() { return reservationId; }
    public StringProperty guestNameProperty()      { return guestName; }
    public StringProperty phoneNumberProperty()    { return phoneNumber; }
    public StringProperty statusProperty()         { return status; }
}
