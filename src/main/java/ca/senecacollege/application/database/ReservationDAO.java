package ca.senecacollege.application.database;

import ca.senecacollege.application.model.ReservationWithGuest;
import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReservationDAO {

    private static final Logger LOG = LoggerUtil.getLogger(ReservationDAO.class);

    public static int insertReservation(
            int guestId,
            LocalDate in,
            LocalDate out,
            int numGuests,
            String status,
            int singleRooms,
            int doubleRooms,
            int deluxeRooms,
            int penthouseRooms
    ) throws SQLException {
        final String sql = """
            INSERT INTO Reservation
              (guestID, checkInDate, checkOutDate, numberOfGuests, status,
               singleRooms, doubleRooms, deluxeRooms, penthouseRooms)
            VALUES (?,?,?,?,?,?,?,?,?)
        """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, guestId);
            ps.setString(2, in.toString());
            ps.setString(3, out.toString());
            ps.setInt(4, numGuests);
            ps.setString(5, status);
            ps.setInt(6, singleRooms);
            ps.setInt(7, doubleRooms);
            ps.setInt(8, deluxeRooms);
            ps.setInt(9, penthouseRooms);

            int rows = ps.executeUpdate();
            int newId;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                newId = keys.next() ? keys.getInt(1) : -1;
            }
            LOG.info(String.format(
                    "Reservation INSERT ok: resId=%d guestId=%d status=%s rooms[s=%d d=%d dx=%d p=%d] rows=%d",
                    newId, guestId, status, singleRooms, doubleRooms, deluxeRooms, penthouseRooms, rows));
            return newId;
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.insertReservation(guestId=" + guestId + ")", e);
            LOG.log(Level.SEVERE, "Reservation insert failed.", e);
            throw e;
        }
    }

    public static void updateReservation(
            int reservationId,
            LocalDate in,
            LocalDate out,
            int numGuests,
            String status,
            int singleRooms,
            int doubleRooms,
            int deluxeRooms,
            int penthouseRooms,
            int guestId
    ) throws SQLException {
        final String sql = """
            UPDATE Reservation
               SET guestID        = ?,
                   checkInDate    = ?,
                   checkOutDate   = ?,
                   numberOfGuests = ?,
                   status         = ?,
                   singleRooms    = ?,
                   doubleRooms    = ?,
                   deluxeRooms    = ?,
                   penthouseRooms = ?
             WHERE reservationID  = ?
        """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, guestId);
            ps.setString(2, in.toString());
            ps.setString(3, out.toString());
            ps.setInt(4, numGuests);
            ps.setString(5, status);
            ps.setInt(6, singleRooms);
            ps.setInt(7, doubleRooms);
            ps.setInt(8, deluxeRooms);
            ps.setInt(9, penthouseRooms);
            ps.setInt(10, reservationId);

            int rows = ps.executeUpdate();
            LOG.info(String.format("Reservation UPDATE ok: resId=%d guestId=%d status=%s rows=%d",
                    reservationId, guestId, status, rows));
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.updateReservation(resId=" + reservationId + ")", e);
            LOG.log(Level.SEVERE, "Reservation update failed for resId=" + reservationId, e);
            throw e;
        }
    }

    public static Integer findGuestIdByReservation(int reservationId) throws SQLException {
        final String sql = "SELECT guestID FROM Reservation WHERE reservationID = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                Integer gid = rs.next() ? rs.getInt(1) : null;
                LOG.fine("findGuestIdByReservation resId=" + reservationId + " → guestId=" + gid);
                return gid;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.findGuestIdByReservation(resId=" + reservationId + ")", e);
            throw e;
        }
    }

    public static void updateStatus(int reservationId, String status) throws SQLException {
        final String sql = "UPDATE Reservation SET status=? WHERE reservationID=?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, reservationId);
            int rows = ps.executeUpdate();
            LOG.info("Reservation status update: resId=" + reservationId + " → " + status + " rows=" + rows);
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.updateStatus(resId=" + reservationId + ", status=" + status + ")", e);
            LOG.log(Level.SEVERE, "Status update failed for resId=" + reservationId, e);
            throw e;
        }
    }

    public static class AllocationResult {
        public int reservationId;
        public java.util.Map<String,Integer> shortageByType = new java.util.HashMap<>();
        public java.util.List<Integer> assignedRoomIds = new java.util.ArrayList<>();
    }

    public static AllocationResult createReservationWithRooms(
            int guestId,
            LocalDate in,
            LocalDate out,
            int numGuests,
            int singleCount,
            int doubleCount,
            int deluxeCount,
            int penthouseCount
    ) throws SQLException {
        AllocationResult result = new AllocationResult();

        try {
            var singles = RoomDAO.findAvailableRooms("SINGLE",    in, out, singleCount);
            var doubles = RoomDAO.findAvailableRooms("DOUBLE",    in, out, doubleCount);
            var deluxes = RoomDAO.findAvailableRooms("DELUXE",    in, out, deluxeCount);
            var penths  = RoomDAO.findAvailableRooms("PENTHOUSE", in, out, penthouseCount);

            LOG.info(String.format(
                    "Room availability: need[s=%d d=%d dx=%d p=%d], found[s=%d d=%d dx=%d p=%d]",
                    singleCount, doubleCount, deluxeCount, penthouseCount,
                    singles.size(), doubles.size(), deluxes.size(), penths.size()
            ));

            if (singles.size()  < singleCount)    result.shortageByType.put("SINGLE",    singleCount    - singles.size());
            if (doubles.size()  < doubleCount)    result.shortageByType.put("DOUBLE",    doubleCount    - doubles.size());
            if (deluxes.size()  < deluxeCount)    result.shortageByType.put("DELUXE",    deluxeCount    - deluxes.size());
            if (penths.size()   < penthouseCount) result.shortageByType.put("PENTHOUSE", penthouseCount - penths.size());

            if (!result.shortageByType.isEmpty()) {
                LOG.info("Allocation shortages detected: " + result.shortageByType);
                return result;
            }

            try (Connection c = Database.getConnection()) {
                c.setAutoCommit(false);
                try (PreparedStatement ps = c.prepareStatement("""
                    INSERT INTO Reservation
                      (guestID, checkInDate, checkOutDate, numberOfGuests, status,
                       singleRooms, doubleRooms, deluxeRooms, penthouseRooms)
                    VALUES (?,?,?,?,?,?,?,?,?)
                """, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, guestId);
                    ps.setString(2, in.toString());
                    ps.setString(3, out.toString());
                    ps.setInt(4, numGuests);
                    ps.setString(5, "Booked");
                    ps.setInt(6, singleCount);
                    ps.setInt(7, doubleCount);
                    ps.setInt(8, deluxeCount);
                    ps.setInt(9, penthouseCount);
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        result.reservationId = keys.next() ? keys.getInt(1) : -1;
                    }
                }

                var allRooms = new java.util.ArrayList<Integer>();
                allRooms.addAll(singles);
                allRooms.addAll(doubles);
                allRooms.addAll(deluxes);
                allRooms.addAll(penths);

                RoomDAO.linkRoomsToReservation(c, result.reservationId, allRooms);

                result.assignedRoomIds = allRooms;
                c.commit();
                c.setAutoCommit(true);

                LOG.info("Reservation created and rooms linked: resId=" + result.reservationId
                        + " rooms=" + allRooms);

            } catch (SQLException e) {
                LoggerUtil.logException("ReservationDAO.createReservationWithRooms(guestId=" + guestId + ") TX", e);
                LOG.log(Level.SEVERE, "Failed during reservation creation/room linking. Rolling back.", e);
                throw e;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.createReservationWithRooms(guestId=" + guestId + ")", e);
            throw e;
        }

        return result;
    }

    public static List<ReservationWithGuest> findAllWithGuest() throws SQLException {
        final String sql = """
            SELECT r.reservationID, r.status, r.numberOfGuests, r.checkInDate, r.checkOutDate,
                   r.singleRooms, r.doubleRooms, r.deluxeRooms, r.penthouseRooms,
                   g.guestID, g.name, g.firstName, g.lastName,
                   g.phoneNumber, g.email, g.address, g.city, g.province, g.country, g.postalCode
            FROM Reservation r
            JOIN Guest g ON r.guestID = g.guestID
            ORDER BY g.name COLLATE NOCASE
        """;

        List<ReservationWithGuest> list = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int rid       = rs.getInt("reservationID");
                String status = rs.getString("status");
                int numGuests = rs.getInt("numberOfGuests");

                String inStr  = rs.getString("checkInDate");
                String outStr = rs.getString("checkOutDate");
                LocalDate in  = (inStr  != null && !inStr.isBlank())  ? LocalDate.parse(inStr)  : null;
                LocalDate out = (outStr != null && !outStr.isBlank()) ? LocalDate.parse(outStr) : null;

                int singleRooms    = rs.getInt("singleRooms");
                int doubleRooms    = rs.getInt("doubleRooms");
                int deluxeRooms    = rs.getInt("deluxeRooms");
                int penthouseRooms = rs.getInt("penthouseRooms");

                String guestName = rs.getString("name");
                String firstName = rs.getString("firstName");
                String lastName  = rs.getString("lastName");
                String phone     = rs.getString("phoneNumber");
                String email     = rs.getString("email");
                String address   = rs.getString("address");
                String city      = rs.getString("city");
                String province  = rs.getString("province");
                String country   = rs.getString("country");
                String postal    = rs.getString("postalCode");

                list.add(new ReservationWithGuest(
                        rid,
                        "G-" + rs.getInt("guestID"),
                        guestName,
                        firstName,
                        lastName,
                        phone,
                        email,
                        country,
                        province,
                        city,
                        address,
                        postal,
                        status,
                        numGuests,
                        singleRooms, doubleRooms, deluxeRooms, penthouseRooms,
                        in, out
                ));
            }
            LOG.info("Loaded reservations with guests: count=" + list.size());
            return list;
        } catch (SQLException e) {
            LoggerUtil.logException("ReservationDAO.findAllWithGuest", e);
            LOG.log(Level.SEVERE, "Failed to load reservations with guest info.", e);
            throw e;
        }
    }
}
