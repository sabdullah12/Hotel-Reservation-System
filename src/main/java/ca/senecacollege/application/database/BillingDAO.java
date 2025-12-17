package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class BillingDAO {

    private static final Logger LOG = LoggerUtil.getLogger(BillingDAO.class);

    public static int insert(int reservationId, double amount, double tax, double total, double discount) throws SQLException {
        final String sql = "INSERT INTO Billing(reservationID,amount,tax,totalAmount,discount) VALUES(?,?,?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, reservationId);
            ps.setDouble(2, amount);
            ps.setDouble(3, tax);
            ps.setDouble(4, total);
            ps.setDouble(5, discount);

            int rows = ps.executeUpdate();
            int id = -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) id = keys.getInt(1);
            }
            LOG.info(String.format(
                    "Billing insert OK: billId=%d resId=%d amount=%.2f tax=%.2f total=%.2f discount=%.2f rows=%d",
                    id, reservationId, amount, tax, total, discount, rows));
            return id;
        } catch (SQLException e) {
            LoggerUtil.logException("BillingDAO.insert(resId=" + reservationId + ")", e);
            LOG.log(Level.SEVERE, "Failed to insert billing record for resId=" + reservationId, e);
            throw e;
        }
    }
}
