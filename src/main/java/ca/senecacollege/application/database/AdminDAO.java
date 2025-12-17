package ca.senecacollege.application.database;

import ca.senecacollege.application.model.Admin;
import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class AdminDAO {

    private static final Logger LOG = LoggerUtil.getLogger(AdminDAO.class);

    public static boolean validate(String username, String password) {
        return findByCredentials(username, password) != null;
    }

    public static Admin findByCredentials(String username, String password) {
        final String sql = "SELECT * FROM Admin WHERE username=? AND password=? LIMIT 1";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Admin admin = new Admin();
                    admin.setAdminID(rs.getInt("adminID"));
                    admin.setUsername(rs.getString("username"));
                    admin.setPassword(rs.getString("password"));
                    LOG.info("Admin login SUCCESS for username='" + username + "'");
                    return admin;
                } else {
                    LOG.warning("Admin login FAILED for username='" + username + "'");
                }
            }
        } catch (SQLException e) {
            LoggerUtil.logException("AdminDAO.findByCredentials(username=" + username + ")", e);
            LOG.log(Level.SEVERE, "Database error during admin validation for username='" + username + "'", e);
        }
        return null;
    }

    public static void seedDefaults() {
        final String exists = "SELECT COUNT(*) FROM Admin";
        final String insert = "INSERT INTO Admin(username,password) VALUES(?,?)";
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(exists)) {
            int count = (rs.next() ? rs.getInt(1) : 0);
            if (count == 0) {
                try (PreparedStatement ps = c.prepareStatement(insert)) {
                    ps.setString(1, "user1"); ps.setString(2, "pass1"); ps.executeUpdate();
                    ps.setString(1, "user2"); ps.setString(2, "pass2"); ps.executeUpdate();
                    LOG.info("Seeded default admin users (2 records).");
                }
            } else {
                LOG.fine("Admin table already seeded; count=" + count);
            }
        } catch (SQLException e) {
            LoggerUtil.logException("AdminDAO.seedDefaults", e);
            LOG.log(Level.SEVERE, "Failed to seed default admin users.", e);
        }
    }
}
