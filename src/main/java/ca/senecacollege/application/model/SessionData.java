package ca.senecacollege.application.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class SessionData {
    private static int numberOfPeople;
    private static LocalDate checkInDate;
    private static LocalDate checkOutDate;
    private static int singleRoomCount;
    private static int doubleRoomCount;
    private static int deluxeRoomCount;
    private static int penthouseCount;
    private static String guestFirstName;
    private static String guestMiddleName;
    private static String guestLastName;
    private static String phoneNumber;
    private static String email;
    private static String city;
    private static String province;
    private static String country;
    private static String address;
    private static String postalCode;
    private static String guestId = null;
    private static String bookingStatus = "Pending";
    private static boolean accessedFromAdmin = false;
    private static int guestCounter = 0;
    private static Integer lastDbReservationId;
    public static Integer getLastDbReservationId() { return lastDbReservationId; }
    public static void setLastDbReservationId(Integer id) { lastDbReservationId = id; }
    private static final ObservableList<ReservationWithGuest> confirmedReservations =
            FXCollections.observableArrayList();
    private static ReservationWithGuest selectedReservation;
    private static final AtomicInteger reservationIdCounter = new AtomicInteger(2000);
    private static boolean editingMode = false;
    private static boolean returnToModify = false;
    private static Integer editReservationId = null;
    public static boolean isEditing() { return editingMode; }
    public static boolean isReturnToModify() { return returnToModify; }
    public static void setReturnToModify(boolean v) { returnToModify = v; }
    public static Integer getEditReservationId() { return editReservationId; }
    public static void clearEditReservationId() { editReservationId = null; }
    public static void setGuestId(String id) { guestId = id; }
    public static void beginEdit(ReservationWithGuest r) {
        if (r == null) return;
        loadFromReservation(r);
        setSelectedReservation(r);
        editReservationId = r.getReservationId();
        editingMode = true;
        accessedFromAdmin = true;
    }
    private static final Map<Integer, Feedback> feedbackByReservationId = new HashMap<>();
    public static void saveFeedback(Feedback f) { if (f != null) feedbackByReservationId.put(f.getReservationId(), f); }
    public static Feedback getFeedbackFor(int reservationId) { return feedbackByReservationId.get(reservationId); }
    public static boolean hasFeedback(int reservationId) { return feedbackByReservationId.containsKey(reservationId); }
    public static ObservableList<ReservationWithGuest> getConfirmedReservations() { return confirmedReservations; }
    public static void addConfirmedReservation(ReservationWithGuest reservation) { confirmedReservations.add(reservation); }
    public static ReservationWithGuest getSelectedReservation() { return selectedReservation; }
    public static void setSelectedReservation(ReservationWithGuest r) { selectedReservation = r; }
    public static void clearSelectedReservation() { selectedReservation = null; }
    public static void updateSelectedStatus(String newStatus) {
        if (selectedReservation != null) selectedReservation.statusProperty().set(newStatus);
    }
    private static double checkoutDiscountPct = 0.0;
    public static double getCheckoutDiscountPct() { return checkoutDiscountPct; }
    public static void setCheckoutDiscountPct(double pct) {
        checkoutDiscountPct = Math.max(0.0, Math.min(100.0, pct));
    }
    public static void confirmCurrentReservation() {
        if (guestId == null) generateGuestIdNow();
        int reservationId = reservationIdCounter.incrementAndGet();
        String fn = guestFirstName == null ? "" : guestFirstName.trim();
        String mn = guestMiddleName == null ? "" : guestMiddleName.trim();
        String ln = guestLastName == null ? "" : guestLastName.trim();
        String fullName = (fn + " " + (mn.isBlank() ? "" : mn + " ") + ln).trim();
        if (fullName.isBlank()) fullName = "Guest";
        String phone = (phoneNumber == null || phoneNumber.isBlank()) ? "N/A" : phoneNumber;
        ReservationWithGuest row = new ReservationWithGuest(
                reservationId,
                guestId,
                fullName,
                fn,
                ln,
                phone,
                email,
                country,
                province,
                city,
                address,
                postalCode,
                "Booked",
                numberOfPeople,
                singleRoomCount,
                doubleRoomCount,
                deluxeRoomCount,
                penthouseCount,
                checkInDate,
                checkOutDate
        );
        confirmedReservations.add(row);
        bookingStatus = "Booked";
    }
    public static String getGuestId() { return guestId == null ? "Pending" : guestId; }
    public static void generateGuestIdNow() {
        if (guestId == null || guestId.isBlank()) {
            guestId = "G" + (++guestCounter);
        }
    }
    public static boolean isAccessedFromAdmin() { return accessedFromAdmin; }
    public static void setAccessedFromAdmin(boolean value) { accessedFromAdmin = value; }
    public static void loadFromReservation(ReservationWithGuest r) {
        if (r == null) return;
        numberOfPeople   = r.getNumberOfGuests();
        checkInDate      = r.getCheckInDate();
        checkOutDate     = r.getCheckOutDate();
        singleRoomCount  = r.getSingleRooms();
        doubleRoomCount  = r.getDoubleRooms();
        deluxeRoomCount  = r.getDeluxeRooms();
        penthouseCount   = r.getPenthouseRooms();
        guestFirstName   = r.getFirstName();
        guestMiddleName  = null;
        guestLastName    = r.getLastName();
        phoneNumber      = r.getPhoneNumber();
        email            = r.getEmail();
        country          = r.getCountry();
        province         = r.getProvince();
        city             = r.getCity();
        address          = r.getAddress();
        postalCode       = r.getPostalCode();
        guestId          = r.getGuestId();
        bookingStatus    = r.getStatus();
    }
    public static void applyWizardToSelected() {
        if (selectedReservation == null) return;
        ReservationWithGuest old = selectedReservation;
        String fn = guestFirstName == null ? "" : guestFirstName.trim();
        String mn = guestMiddleName == null ? "" : guestMiddleName.trim();
        String ln = guestLastName == null ? "" : guestLastName.trim();
        String fullName = (fn + " " + (mn.isBlank() ? "" : mn + " ") + ln).trim();
        if (fullName.isBlank()) fullName = "Guest";
        String phone = (phoneNumber == null || phoneNumber.isBlank()) ? "N/A" : phoneNumber;
        ReservationWithGuest updated = new ReservationWithGuest(
                old.getReservationId(),
                old.getGuestId(),
                fullName,
                fn,
                ln,
                phone,
                email,
                country,
                province,
                city,
                address,
                postalCode,
                old.getStatus(),
                numberOfPeople,
                singleRoomCount,
                doubleRoomCount,
                deluxeRoomCount,
                penthouseCount,
                checkInDate,
                checkOutDate
        );
        int idx = confirmedReservations.indexOf(old);
        if (idx >= 0) {
            confirmedReservations.set(idx, updated);
        }
        selectedReservation = updated;
        editingMode = false;
        editReservationId = null;
    }
    public static String getBookingStatus() { return bookingStatus; }
    public static void setBookingStatus(String status) { bookingStatus = status; }
    public static int getNumberOfPeople() { return numberOfPeople; }
    public static void setNumberOfPeople(int val) { numberOfPeople = val; }
    public static LocalDate getCheckInDate() { return checkInDate; }
    public static void setCheckInDate(LocalDate val) { checkInDate = val; }
    public static LocalDate getCheckOutDate() { return checkOutDate; }
    public static void setCheckOutDate(LocalDate val) { checkOutDate = val; }
    public static int getSingleRoomCount() { return singleRoomCount; }
    public static void setSingleRoomCount(int val) { singleRoomCount = val; }
    public static int getDoubleRoomCount() { return doubleRoomCount; }
    public static void setDoubleRoomCount(int val) { doubleRoomCount = val; }
    public static int getDeluxeRoomCount() { return deluxeRoomCount; }
    public static void setDeluxeRoomCount(int val) { deluxeRoomCount = val; }
    public static int getPenthouseCount() { return penthouseCount; }
    public static void setPenthouseCount(int val) { penthouseCount = val; }
    public static String getGuestFirstName() { return guestFirstName; }
    public static void setGuestFirstName(String val) { guestFirstName = val; }
    public static String getGuestMiddleName() { return guestMiddleName; }
    public static void setGuestMiddleName(String val) { guestMiddleName = val; }
    public static String getGuestLastName() { return guestLastName; }
    public static void setGuestLastName(String val) { guestLastName = val; }
    public static String getPhoneNumber() { return phoneNumber; }
    public static void setPhoneNumber(String val) { phoneNumber = val; }
    public static String getEmail() { return email; }
    public static void setEmail(String val) { email = val; }
    public static String getCity() { return city; }
    public static void setCity(String val) { city = val; }
    public static String getProvince() { return province; }
    public static void setProvince(String val) { province = val; }
    public static String getCountry() { return country; }
    public static void setCountry(String val) { country = val; }
    public static String getAddress() { return address; }
    public static void setAddress(String val) { address = val; }
    public static String getPostalCode() { return postalCode; }
    public static void setPostalCode(String val) { postalCode = val; }
    public static void clear() {
        numberOfPeople = 0;
        checkInDate = null;
        checkOutDate = null;
        singleRoomCount = 0;
        doubleRoomCount = 0;
        deluxeRoomCount = 0;
        penthouseCount = 0;
        guestFirstName = null;
        guestMiddleName = null;
        guestLastName = null;
        phoneNumber = null;
        email = null;
        city = null;
        province = null;
        country = null;
        address = null;
        postalCode = null;
        guestId = null;
        bookingStatus = "Pending";
        accessedFromAdmin = false;
        selectedReservation = null;
        editingMode = false;
        editReservationId = null;
        returnToModify = false;
        checkoutDiscountPct = 0.0;
    }
    public static void clearAllIncludingReservations() {
        clear();
        confirmedReservations.clear();
        reservationIdCounter.set(2000);
        guestCounter = 0;
        feedbackByReservationId.clear();
    }
    public static String getLeaveFlowConfirmMessage() {
        boolean leavingModifyFlow = isEditing() || isReturnToModify() || isAccessedFromAdmin();
        return leavingModifyFlow
                ? "Are you sure you want to leave? Any changes you've made will not be saved."
                : "Are you sure you want to leave? Any data you've entered will be cleared.";
    }
    public static boolean confirmLeave(String actionLabel) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm " + (actionLabel == null ? "Leave" : actionLabel));
        alert.setHeaderText(null);
        alert.setContentText(getLeaveFlowConfirmMessage());
        ButtonType leave = new ButtonType("Leave");
        ButtonType stay  = new ButtonType("Stay");
        alert.getButtonTypes().setAll(leave, stay);
        return alert.showAndWait().orElse(stay) == leave;
    }

    private static Admin loggedInAdmin;
    public static void setLoggedInAdmin(Admin admin) { loggedInAdmin = admin; }
    public static Admin getLoggedInAdmin() { return loggedInAdmin; }
    public static boolean isAdminLoggedIn() { return loggedInAdmin != null; }
}
