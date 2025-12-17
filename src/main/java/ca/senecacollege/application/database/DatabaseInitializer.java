
package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

public class DatabaseInitializer {

    private static final Logger LOG = LoggerUtil.getLogger(DatabaseInitializer.class);

    public static void initialize() {
        try (Connection connection = Database.getConnection()) {

            LOG.info("Starting database schema creation/migration");

            try (Statement s = connection.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
                s.execute("PRAGMA busy_timeout = 5000");
            }


            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Guest (
                    guestID     INTEGER PRIMARY KEY AUTOINCREMENT,
                    name        TEXT NOT NULL,
                    firstName   TEXT,
                    lastName    TEXT,
                    phoneNumber TEXT NOT NULL,
                    email       TEXT,
                    address     TEXT,
                    city        TEXT,
                    province    TEXT,
                    country     TEXT,
                    postalCode  TEXT
                )
            """).execute();

            connection.prepareStatement("""
                CREATE UNIQUE INDEX IF NOT EXISTS uq_guest_phone
                ON Guest(phoneNumber)
            """).execute();

            connection.prepareStatement("""
                CREATE UNIQUE INDEX IF NOT EXISTS uq_guest_email_nocase
                ON Guest(email COLLATE NOCASE)
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Admin (
                    adminID   INTEGER PRIMARY KEY AUTOINCREMENT,
                    username  TEXT NOT NULL UNIQUE,
                    password  TEXT NOT NULL
                )
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Room (
                    roomID        INTEGER PRIMARY KEY AUTOINCREMENT,
                    roomNumber    TEXT NOT NULL UNIQUE,
                    floor         INTEGER NOT NULL,
                    roomType      TEXT NOT NULL,
                    numberOfBeds  INTEGER NOT NULL,
                    price         REAL NOT NULL,
                    status        TEXT
                )
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Reservation (
                    reservationID   INTEGER PRIMARY KEY AUTOINCREMENT,
                    guestID         INTEGER NOT NULL,
                    checkInDate     TEXT NOT NULL,
                    checkOutDate    TEXT NOT NULL,
                    numberOfGuests  INTEGER NOT NULL,
                    status          TEXT,
                    singleRooms     INTEGER NOT NULL DEFAULT 0,
                    doubleRooms     INTEGER NOT NULL DEFAULT 0,
                    deluxeRooms     INTEGER NOT NULL DEFAULT 0,
                    penthouseRooms  INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(guestID) REFERENCES Guest(guestID) ON DELETE CASCADE
         
                )
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS ReservationRoom (
                    reservationID INTEGER NOT NULL,
                    roomID        INTEGER NOT NULL,
                    PRIMARY KEY (reservationID, roomID),
                    FOREIGN KEY(reservationID) REFERENCES Reservation(reservationID) ON DELETE CASCADE,
                    FOREIGN KEY(roomID)        REFERENCES Room(roomID)        ON DELETE CASCADE
                )
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Feedback (
                    feedbackID     INTEGER PRIMARY KEY AUTOINCREMENT,
                    guestID        INTEGER NOT NULL,
                    reservationID  INTEGER NOT NULL,
                    comments       TEXT,
                    rating         INTEGER,
                    FOREIGN KEY(guestID)       REFERENCES Guest(guestID)        ON DELETE CASCADE,
                    FOREIGN KEY(reservationID) REFERENCES Reservation(reservationID) ON DELETE CASCADE
                )
            """).execute();

            connection.prepareStatement("""
                CREATE TABLE IF NOT EXISTS Billing (
                    billID        INTEGER PRIMARY KEY AUTOINCREMENT,
                    reservationID INTEGER NOT NULL,
                    amount        REAL NOT NULL,
                    tax           REAL,
                    totalAmount   REAL,
                    discount      REAL,
                    FOREIGN KEY(reservationID) REFERENCES Reservation(reservationID) ON DELETE CASCADE
                )
            """).execute();

            connection.prepareStatement("CREATE INDEX IF NOT EXISTS idx_reservation_guest ON Reservation(guestID)").execute();
            connection.prepareStatement("CREATE INDEX IF NOT EXISTS idx_feedback_res     ON Feedback(reservationID)").execute();
            connection.prepareStatement("CREATE INDEX IF NOT EXISTS idx_billing_res      ON Billing(reservationID)").execute();

            LOG.info("✅ DB schema created/migrated successfully.");

        } catch (SQLException e) {
            LoggerUtil.logException("DatabaseInitializer.initialize()", e);
        }
    }
}
