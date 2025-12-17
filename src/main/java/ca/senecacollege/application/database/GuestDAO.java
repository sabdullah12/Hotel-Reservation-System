package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GuestDAO {

    private static final Logger LOG = LoggerUtil.getLogger(GuestDAO.class);

    public static class UpsertResult {
        public int guestId = -1;
        public boolean phoneExists = false;
        public boolean emailExists = false;
        public boolean phoneNameMismatch = false;
        public boolean emailNameMismatch = false;
        public boolean conflict = false;
        public String existingPhoneName = null;
        public String existingEmailName = null;

        @Override
        public String toString() {
            return "UpsertResult{" +
                    "guestId=" + guestId +
                    ", phoneExists=" + phoneExists +
                    ", emailExists=" + emailExists +
                    ", phoneNameMismatch=" + phoneNameMismatch +
                    ", emailNameMismatch=" + emailNameMismatch +
                    ", conflict=" + conflict +
                    '}';
        }
    }

    public static UpsertResult upsertByPhoneOrEmailStrict(
            String firstName,
            String middleName,
            String lastName,
            String phone,
            String email,
            String address,
            String city,
            String province,
            String country,
            String postalCode
    ) throws SQLException {
        return upsertByPhoneOrEmailStrict(
                firstName, middleName, lastName,
                phone, email,
                address, city, province, country, postalCode,
                null
        );
    }

    public static UpsertResult upsertByPhoneOrEmailStrict(
            String firstName,
            String middleName,
            String lastName,
            String phone,
            String email,
            String address,
            String city,
            String province,
            String country,
            String postalCode,
            Integer currentGuestId
    ) throws SQLException {

        final String requestedFull = buildFullName(firstName, middleName, lastName);
        LOG.info("Guest upsert (strict) start: name=" + (requestedFull == null ? "(null)" : requestedFull)
                + ", phonePresent=" + (phone != null && !phone.isBlank())
                + ", emailPresent=" + (email != null && !email.isBlank())
                + ", currentGuestId=" + currentGuestId);

        GuestRow phoneOwner = (phone == null || phone.isBlank()) ? null : findBy("phoneNumber", phone);
        GuestRow emailOwner = (email == null || email.isBlank()) ? null : findByEmailCaseInsensitive(email);

        UpsertResult r = new UpsertResult();
        r.phoneExists = (phoneOwner != null);
        r.emailExists = (emailOwner != null);

        LOG.fine("Lookup results: phoneOwner=" + (phoneOwner == null ? "null" : phoneOwner.guestId)
                + ", emailOwner=" + (emailOwner == null ? "null" : emailOwner.guestId));

        boolean phoneTakenByOther = phoneOwner != null && (currentGuestId == null || phoneOwner.guestId != currentGuestId);
        boolean emailTakenByOther = emailOwner != null && (currentGuestId == null || emailOwner.guestId != currentGuestId);

        if (phoneTakenByOther && emailTakenByOther && phoneOwner.guestId != emailOwner.guestId) {
            r.conflict = true;
            r.existingPhoneName = phoneOwner.fullForDisplay();
            r.existingEmailName = emailOwner.fullForDisplay();
            LOG.warning("Guest upsert conflict: phone and email belong to different guests. "
                    + "phoneGuestId=" + phoneOwner.guestId + ", emailGuestId=" + emailOwner.guestId);
            return r;
        }

        GuestRow target =
                (currentGuestId != null) ? new GuestRow(currentGuestId, null, null, null) :
                        (phoneOwner != null) ? phoneOwner : emailOwner;

        if (phoneOwner != null && phoneTakenByOther) {
            if (!equalsIgnoreCaseNullSafe(phoneOwner.fullForCompare(), requestedFull)) {
                r.phoneNameMismatch = true;
                r.existingPhoneName = phoneOwner.fullForDisplay();
                LOG.info("Phone/name mismatch for existing guestId=" + phoneOwner.guestId);
            }
        }

        if (emailOwner != null && emailTakenByOther) {
            if (!equalsIgnoreCaseNullSafe(emailOwner.fullForCompare(), requestedFull)) {
                r.emailNameMismatch = true;
                r.existingEmailName = emailOwner.fullForDisplay();
                LOG.info("Email/name mismatch for existing guestId=" + emailOwner.guestId);
            }
        }

        if (r.conflict || r.phoneNameMismatch || r.emailNameMismatch) {
            r.guestId = (target != null) ? (target.guestId) : -1;
            LOG.info("Guest upsert halted due to conflict/mismatch: " + r);
            return r;
        }

        if (target != null && target.guestId > 0) {
            final String upd = """
                UPDATE Guest
                   SET name       = ?,
                       firstName  = ?,
                       lastName   = ?,
                       phoneNumber= ?,
                       email      = ?,
                       address    = ?,
                       city       = ?,
                       province   = ?,
                       country    = ?,
                       postalCode = ?
                 WHERE guestID    = ?
            """;
            try (Connection c = Database.getConnection();
                 PreparedStatement ps = c.prepareStatement(upd)) {
                ps.setString(1, buildFullName(firstName, middleName, lastName));
                ps.setString(2, firstName);
                ps.setString(3, lastName);
                ps.setString(4, phone);
                ps.setString(5, email);
                ps.setString(6, address);
                ps.setString(7, city);
                ps.setString(8, province);
                ps.setString(9, country);
                ps.setString(10, postalCode);
                ps.setInt(11, target.guestId);
                int rows = ps.executeUpdate();
                LOG.info("Guest update OK for guestId=" + target.guestId + " rows=" + rows);
            } catch (SQLException e) {
                LoggerUtil.logException("GuestDAO.upsertByPhoneOrEmailStrict.UPDATE(guestId=" + target.guestId + ")", e);
                LOG.log(Level.SEVERE, "Failed updating existing guestId=" + target.guestId, e);
                throw e;
            }
            r.guestId = target.guestId;
            return r;
        }

        final String ins = """
            INSERT INTO Guest(name, firstName, lastName, phoneNumber, email,
                              address, city, province, country, postalCode)
            VALUES(?,?,?,?,?,?,?,?,?,?)
        """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, buildFullName(firstName, middleName, lastName));
            ps.setString(2, firstName);
            ps.setString(3, lastName);
            ps.setString(4, phone);
            ps.setString(5, email);
            ps.setString(6, address);
            ps.setString(7, city);
            ps.setString(8, province);
            ps.setString(9, country);
            ps.setString(10, postalCode);
            int rows = ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                r.guestId = keys.next() ? keys.getInt(1) : -1;
            }
            LOG.info("Guest insert OK: new guestId=" + r.guestId + " rows=" + rows);
        } catch (SQLException e) {
            LoggerUtil.logException("GuestDAO.upsertByPhoneOrEmailStrict.INSERT", e);
            LOG.log(Level.SEVERE, "Failed inserting new guest.", e);
            throw e;
        }
        return r;
    }

    private static class GuestRow {
        int guestId;
        String name;
        String firstName;
        String lastName;

        GuestRow(int id, String n, String f, String l) { this.guestId = id; this.name = n; this.firstName = f; this.lastName = l; }

        String fullForCompare() {
            String n = buildFullName(firstName, null, lastName);
            if (n == null || n.isBlank()) return name;
            return n;
        }
        String fullForDisplay() {
            String n = fullForCompare();
            return (n == null || n.isBlank()) ? "(Unnamed Guest)" : n;
        }
    }

    private static GuestRow findBy(String column, String value) throws SQLException {
        final String sql = "SELECT guestID, name, firstName, lastName FROM Guest WHERE " + column + " = ? LIMIT 1";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                GuestRow g = new GuestRow(rs.getInt("guestID"), rs.getString("name"), rs.getString("firstName"), rs.getString("lastName"));
                return g;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("GuestDAO.findBy(" + column + "=" + value + ")", e);
            throw e;
        }
    }

    private static GuestRow findByEmailCaseInsensitive(String email) throws SQLException {
        if (email == null || email.isBlank()) return null;
        final String sql = "SELECT guestID, name, firstName, lastName FROM Guest WHERE lower(email) = lower(?) LIMIT 1";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                GuestRow g = new GuestRow(rs.getInt("guestID"), rs.getString("name"), rs.getString("firstName"), rs.getString("lastName"));
                return g;
            }
        } catch (SQLException e) {
            LoggerUtil.logException("GuestDAO.findByEmailCaseInsensitive(email=" + email + ")", e);
            throw e;
        }
    }

    private static String buildFullName(String first, String middle, String last) {
        String f = first  == null ? "" : first.trim();
        String m = middle == null ? "" : middle.trim();
        String l = last   == null ? "" : last.trim();
        String full = (f + " " + (m.isEmpty() ? "" : m + " ") + l).trim();
        return full.isEmpty() ? null : full;
    }

    private static boolean equalsIgnoreCaseNullSafe(String a, String b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equalsIgnoreCase(b);
    }
}
