package db;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Finder sæsonprisen for hver nat i et ophold
public class SeasonPriceDAO {

    // Finder prisen for lejlighedstypen på en bestemt nat.
    // Ligger natten i flere sæsoner, bruges den, der starter senest
    private static final String FIND_PRICE = """
            SELECT TOP 1 pricePerNight FROM SeasonPrice
            WHERE apartmentTypeId = ? AND startDate <= ? AND endDate >= ?
            ORDER BY startDate DESC
            """;

    // Returnerer en pris for hver nat. Et ophold kan gå hen over to sæsoner med forskellig pris
    public List<Double> findPricesPerNight(int apartmentTypeId, LocalDate arrivalDate, int nights)
            throws DataAccessException {
        List<Double> prices = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getInstance().getConnection().prepareStatement(FIND_PRICE)) {
            // Én forespørgsel pr. nat med samme PreparedStatement
            for (int i = 0; i < nights; i++) {
                LocalDate nightDate = arrivalDate.plusDays(i);
                ps.setInt(1, apartmentTypeId);
                ps.setDate(2, Date.valueOf(nightDate));
                ps.setDate(3, Date.valueOf(nightDate));
                ResultSet rs = ps.executeQuery();
                // Ingen pris betyder, at der ikke er en sæson for den nat
                if (!rs.next()) {
                    throw new DataAccessException("No season price on " + nightDate, null);
                }
                prices.add(rs.getDouble("pricePerNight"));
            }
            return prices;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the season price.", e);
        }
    }
}
