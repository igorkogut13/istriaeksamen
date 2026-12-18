package db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.sql.Statement;

// Hjælpeklasse til testene: nulstiller databasen, så hver test starter fra de samme data
public class TestUtilitiesDB {

	// Sletter tabellerne, laver dem igen og indsætter testdataene
	public static void resetDatabase() throws SQLException, IOException, DataAccessException {
		runScript("sql/istriaDropTables.sql");
		runScript("sql/istriaCreateTables.sql");
		runScript("sql/istriaInsertData.sql");
	}

	// Læser en SQL-fil og kører den mod databasen
	private static void runScript(String path) throws SQLException, IOException, DataAccessException {
		try (Statement stmt = DBConnection.getInstance().getConnection().createStatement()) {
			String sql = new String(Files.readAllBytes(Paths.get(path)));
			stmt.executeUpdate(sql);
		}
	}
}
