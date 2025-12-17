package ca.senecacollege.application.database;

import ca.senecacollege.application.util.LoggerUtil;

import java.sql.*;
import java.util.logging.Logger;

public class FeedbackDAO {

    private static final Logger LOG = LoggerUtil.getLogger(FeedbackDAO.class);

    public static int insert(int guestId, int reservationId, String comments, int rating) throws SQLException {
        String sql = "INSERT INTO Feedback(guestID, reservationID, comments, rating) VALUES(?, ?, ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, guestId);
            ps.setInt(2, reservationId);
            ps.setString(3, comments);
            ps.setInt(4, rating);

            int rows = ps.executeUpdate();

            int id = -1;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) id = keys.getInt(1);
            }

            LOG.info(String.format(
                    "Inserted feedback: id=%d, guestID=%d, reservationID=%d, rating=%d, rowsAffected=%d",
                    id, guestId, reservationId, rating, rows
            ));

            return id;
        } catch (SQLException e) {
            LoggerUtil.logException("FeedbackDAO.insert()", e);
            throw e;
        }
    }
}
