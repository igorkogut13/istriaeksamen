package db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FacilityDAO {

    private static final String FIND_KIND = "SELECT kind FROM Facility WHERE id = ?";

    private static final String FIND_COURT_ON_FACILITY = """
            SELECT id FROM Court
            WHERE id = ? AND facilityId = ?
            """;

    private static final String FIND_INSTRUCTOR_FOR_FACILITY = """
            SELECT Instructor.id FROM Instructor
            JOIN Facility ON Facility.name = Instructor.sport
            WHERE Instructor.id = ? AND Facility.id = ?
            """;

    public String findKind(int facilityId) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(FIND_KIND)) {
            ps.setInt(1, facilityId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString("kind") : null;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the facility.", e);
        }
    }

    public boolean hasCourt(int facilityId, int courtId) throws DataAccessException {
        return exists(FIND_COURT_ON_FACILITY, courtId, facilityId);
    }

    public boolean hasInstructor(int facilityId, int instructorId) throws DataAccessException {
        return exists(FIND_INSTRUCTOR_FOR_FACILITY, instructorId, facilityId);
    }

    private boolean exists(String sql, int id, int facilityId) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, facilityId);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            throw new DataAccessException("Could not look up the facility.", e);
        }
    }
}
