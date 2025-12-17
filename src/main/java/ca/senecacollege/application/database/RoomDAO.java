
package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RoomDAO {

    private static final Logger LOG = LoggerUtil.getLogger(RoomDAO.class);

    public enum Type { SINGLE, DOUBLE, DELUXE, PENTHOUSE }


    public static void seedIfEmpty() throws SQLException {
        final String countSql = "SELECT COUNT(*) FROM Room";
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(countSql)) {
            int count = (rs.next() ? rs.getInt(1) : 0);
            if (count > 0) {
                LOG.fine("Room seed skipped; existing rows=" + count);
                return;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.seedIfEmpty.count", e);
            throw e;
        }

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO Room(roomNumber,floor,roomType,numberOfBeds,price,status) VALUES(?,?,?,?,?,?)")) {

                int inserted = 0;
                for (int floor = 1; floor <= 20; floor++) {
                    int roomsOnFloor = 10;
                    for (int idx = 1; idx <= roomsOnFloor; idx++) {
                        String roomNumber = String.format("%d%02d", floor, idx);

                        Type type;
                        int beds;
                        double price;

                        if (floor <= 8) {
                            if (idx <= 8) { type = Type.SINGLE; beds = 1; price = 150; }
                            else          { type = Type.DOUBLE; beds = 2; price = 250; }
                        } else if (floor <= 16) {
                            if (idx <= 8) { type = Type.DELUXE; beds = 1; price = 350; }
                            else          { type = Type.DOUBLE; beds = 2; price = 250; }
                        } else if (floor <= 18) {
                            if (idx <= 5) { type = Type.DELUXE; beds = 1; price = 350; }
                            else          { type = Type.PENTHOUSE; beds = 1; price = 500; }
                        } else {
                            type = Type.PENTHOUSE; beds = 1; price = 500;
                        }

                        ps.setString(1, roomNumber);
                        ps.setInt(2, floor);
                        ps.setString(3, type.name());
                        ps.setInt(4, beds);
                        ps.setDouble(5, price);
                        ps.setString(6, "Available");
                        ps.addBatch();
                        inserted++;
                    }
                }
                ps.executeBatch();
                c.commit();
                c.setAutoCommit(true);
                LOG.info("Seeded Room table with " + inserted + " rooms.");
            } catch (SQLException e) {
                c.rollback();
                LoggerUtil.logException("RoomDAO.seedIfEmpty.batchInsert", e);
                LOG.log(Level.SEVERE, "Failed to seed rooms; rolled back.", e);
                throw e;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.seedIfEmpty.conn", e);
            throw e;
        }
    }

    public static List<Integer> findAvailableRooms(String roomType, LocalDate in, LocalDate out, int limit) throws SQLException {
        final String sql = """
            SELECT r.roomID
            FROM Room r
            WHERE r.roomType = ?
              AND NOT EXISTS (
                  SELECT 1
                  FROM ReservationRoom rr
                  JOIN Reservation res ON res.reservationID = rr.reservationID
                  WHERE rr.roomID = r.roomID
                    AND NOT (res.checkOutDate <= ? OR res.checkInDate >= ?)
              )
            LIMIT ?
        """;
        List<Integer> ids = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, roomType);
            ps.setString(2, in.toString());
            ps.setString(3, out.toString());
            ps.setInt(4, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
            LOG.fine("findAvailableRooms type=" + roomType + " in=" + in + " out=" + out
                    + " limit=" + limit + " → found=" + ids.size());
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.findAvailableRooms(" + roomType + "," + in + "," + out + ",limit=" + limit + ")", e);
            throw e;
        }
        return ids;
    }

    public static void linkRoomsToReservation(Connection c, int reservationId, List<Integer> roomIds) throws SQLException {
        if (roomIds == null || roomIds.isEmpty()) {
            LOG.fine("linkRoomsToReservation: no rooms to link for resId=" + reservationId);
            return;
        }
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ReservationRoom(reservationID,roomID) VALUES(?,?)")) {
            for (Integer id : roomIds) {
                ps.setInt(1, reservationId);
                ps.setInt(2, id);
                ps.addBatch();
            }
            int[] counts = ps.executeBatch();
            LOG.info("Linked " + counts.length + " rooms to reservation resId=" + reservationId + " rooms=" + roomIds);
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.linkRoomsToReservation(resId=" + reservationId + ", rooms=" + roomIds + ")", e);
            LOG.log(Level.SEVERE, "Failed linking rooms to reservationId=" + reservationId, e);
            throw e;
        }
    }


    public static List<String> getAssignedRoomNumbers(int reservationId) throws SQLException {
        final String sql = """
            SELECT r.roomNumber
            FROM ReservationRoom rr
            JOIN Room r ON r.roomID = rr.roomID
            WHERE rr.reservationID = ?
            ORDER BY r.roomNumber
        """;
        List<String> rooms = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) rooms.add(rs.getString(1));
            }
            LOG.fine("getAssignedRoomNumbers resId=" + reservationId + " → " + rooms);
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.getAssignedRoomNumbers(resId=" + reservationId + ")", e);
            throw e;
        }
        return rooms;
    }


    public static class RoomInfo {
        public final String roomNumber;
        public final String roomType;
        public RoomInfo(String roomNumber, String roomType) {
            this.roomNumber = roomNumber;
            this.roomType = roomType;
        }
        @Override public String toString() { return roomNumber + ":" + roomType; }
    }

    public static List<RoomInfo> getAssignedRoomsWithType(int reservationId) throws SQLException {
        final String sql = """
            SELECT r.roomNumber, r.roomType
            FROM ReservationRoom rr
            JOIN Room r ON r.roomID = rr.roomID
            WHERE rr.reservationID = ?
            ORDER BY r.roomNumber
        """;
        List<RoomInfo> out = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new RoomInfo(rs.getString(1), rs.getString(2)));
                }
            }
            LOG.fine("getAssignedRoomsWithType resId=" + reservationId + " → " + out.size() + " rooms");
        } catch (SQLException e) {
            LoggerUtil.logException("RoomDAO.getAssignedRoomsWithType(resId=" + reservationId + ")", e);
            throw e;
        }
        return out;
    }
}
