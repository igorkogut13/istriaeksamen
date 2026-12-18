package db;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Læser oplysninger om faciliteterne: hvilken slags de er, deres baner og deres instruktører
public class FacilityDAO {

    // Finder facilitetens slags, fx "court" for baner
    private static final String FIND_KIND = "SELECT kind FROM Facility WHERE id = ?";

    // Tjekker at banen hører til faciliteten
    private static final String FIND_COURT_ON_FACILITY = """
            SELECT id FROM Court
            WHERE id = ? AND facilityId = ?
            """;

    // Tjekker at instruktøren underviser i facilitetens sport
    private static final String FIND_INSTRUCTOR_FOR_FACILITY = """
            SELECT Instructor.id FROM Instructor
            JOIN Facility ON Facility.name = Instructor.sport
            WHERE Instructor.id = ? AND Facility.id = ?
            """;

    // Returnerer facilitetens slags, eller null hvis faciliteten ikke findes
    public String findKind(int facilityId) throws DataAccessException {
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(FIND_KIND)) {
            ps.setInt(1, facilityId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getString("kind") : null;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the facility.", e);
        }
    }

    // Sand hvis banen hører til faciliteten
    public boolean hasCourt(int facilityId, int courtId) throws DataAccessException {
        return exists(FIND_COURT_ON_FACILITY, courtId, facilityId);
    }

    // Sand hvis instruktøren underviser på faciliteten
    public boolean hasInstructor(int facilityId, int instructorId) throws DataAccessException {
        return exists(FIND_INSTRUCTOR_FOR_FACILITY, instructorId, facilityId);
    }

    // Fælles hjælpemetode: sand hvis SQL-sætningen finder mindst én række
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
